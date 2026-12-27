/* PrimmGram, GPL v2 or later. */
package com.primmgram.awards;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.content.SharedPreferences;

import com.primmgram.awards.Award.Count;
import com.primmgram.pet.Pets;
import com.primmgram.streak.Streaks;

import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.LaunchActivity;

import java.util.Calendar;

/** Counters for achievements. Only numbers, only on this device. UI thread. */
public final class Awards {
    private Awards() {}

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("primm_awards", Context.MODE_PRIVATE);
    }

    private static String key(int account, String name) {
        return UserConfig.getInstance(account).getClientUserId() + "." + name;
    }

    public static int value(int account, Count count) {
        final int saved = prefs().getInt(key(account, count.name()), 0);
        if (count == Count.STREAK) return Math.max(saved, Streaks.best(account));
        if (count == Count.PET) return Math.max(saved, Pets.life().level());
        return saved;
    }

    public static boolean earned(int account, Award award) {
        return prefs().contains(key(account, "earned." + award.name()));
    }

    /** When it was earned, in milliseconds. */
    public static long since(int account, Award award) {
        return prefs().getLong(key(account, "earned." + award.name()), 0);
    }

    public static int earned(int account) {
        int count = 0;
        for (Award award : Award.values()) if (earned(account, award)) count++;
        return count;
    }

    /** The server took a message of this person. */
    public static void sent(int account, TLRPC.Message message) {
        final Calendar calendar = Calendar.getInstance();
        final SharedPreferences.Editor edit = prefs().edit();
        add(account, edit, Count.SENT);
        final Count hour = Award.hour(calendar.get(Calendar.HOUR_OF_DAY));
        if (hour != null) add(account, edit, hour);
        if (MessageObject.isVoiceMessage(message)) add(account, edit, Count.VOICE);
        else if (MessageObject.isRoundVideoMessage(message)) add(account, edit, Count.ROUND);
        else if (MessageObject.isStickerMessage(message) || MessageObject.isAnimatedStickerMessage(message)) add(account, edit, Count.STICKER);
        final String day = key(account, "day");
        final int today = calendar.get(Calendar.YEAR) * 1000 + calendar.get(Calendar.DAY_OF_YEAR);
        if (prefs().getInt(day, 0) != today) {
            edit.putInt(day, today);
            add(account, edit, Count.DAYS);
        }
        edit.apply();
        check(account, true);
    }

    private static void add(int account, SharedPreferences.Editor edit, Count count) {
        final String key = key(account, count.name());
        edit.putInt(key, prefs().getInt(key, 0) + 1);
    }

    /** Writes down what has been reached. Several at once are announced as one. */
    private static void check(int account, boolean tell) {
        final SharedPreferences.Editor edit = prefs().edit();
        final int[] values = new int[Count.values().length];
        for (Count count : Count.values()) {
            values[count.ordinal()] = value(account, count);
            // A streak may break and a pet may be another one, but the best stays.
            if (count == Count.STREAK || count == Count.PET) edit.putInt(key(account, count.name()), values[count.ordinal()]);
        }
        Award fresh = null;
        for (Award award : Award.values()) {
            if (values[award.count.ordinal()] < award.target || earned(account, award)) continue;
            edit.putLong(key(account, "earned." + award.name()), System.currentTimeMillis());
            fresh = award;
        }
        edit.apply();
        if (tell && fresh != null) announce(account, fresh);
    }

    private static void announce(int account, Award award) {
        AndroidUtilities.runOnUIThread(() -> {
            final BaseFragment screen = LaunchActivity.getSafeLastFragment();
            if (screen == null || screen.getContext() == null || ApplicationLoader.mainInterfacePaused || account != UserConfig.selectedAccount) return;
            BulletinFactory.of(screen).createSimpleBulletin(screen.getContext().getResources().getDrawable(R.drawable.primm_medal).mutate(),
                    formatString(R.string.PgAwardNew, getString(award.title)), getString(R.string.Open),
                    () -> screen.presentFragment(new AwardsActivity(account))).show();
        }, 600);
    }

    /** Counts what the history on this device already holds, so that not everything starts from zero. */
    static void recount(int account, Runnable done) {
        final long self = UserConfig.getInstance(account).getClientUserId();
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            final int[] found = new int[4];
            SQLiteCursor cursor = null;
            try {
                // Bits 61 and 62 mark folders and secret chats.
                cursor = storage.getDatabase().queryFinalized("SELECT COUNT(*), SUM(CASE WHEN h<5 THEN 1 ELSE 0 END), SUM(CASE WHEN h>=5 AND h<8 THEN 1 ELSE 0 END), COUNT(DISTINCT d) FROM "
                        + "(SELECT CAST(strftime('%H',date,'unixepoch','localtime') AS INTEGER) AS h, date(date,'unixepoch','localtime') AS d FROM messages_v2 "
                        + "WHERE out=1 AND mid>0 AND send_state=0 AND uid<0x2000000000000000)");
                if (cursor.next()) for (int i = 0; i < found.length; i++) found[i] = cursor.intValue(i);
            } catch (Exception e) {
                FileLog.e(e);
            } finally {
                if (cursor != null) cursor.dispose();
            }
            AndroidUtilities.runOnUIThread(() -> {
                if (UserConfig.getInstance(account).getClientUserId() != self) return;
                final Count[] counts = {Count.SENT, Count.NIGHT, Count.MORNING, Count.DAYS};
                final SharedPreferences.Editor edit = prefs().edit();
                for (int i = 0; i < counts.length; i++) {
                    if (found[i] > prefs().getInt(key(account, counts[i].name()), 0)) edit.putInt(key(account, counts[i].name()), found[i]);
                }
                edit.apply();
                check(account, false);
                done.run();
            });
        });
    }
}

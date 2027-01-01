/* PrimmGram, GPL v2 or later. */
package com.primmgram.hidden;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.support.LongSparseIntArray;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Adapters.DialogsSearchAdapter;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.telegram.tlgen.TLGen_Chat;
import org.telegram.tlgen.TLGen_Dialog;
import org.telegram.tlgen.TLGen_TopPeer;
import org.telegram.tlgen.TLGen_User;

/**
 * Chats that this app shows only after the PIN. Kept for each account on this device alone: other Telegram apps
 * still show them, and signing out removes the list together with the PIN.
 */
public final class HiddenChats {
    private static final String IDS = "primm.hidden.ids", PIN = "primm.hidden.pin", FINGER = "primm.hidden.finger",
            WRONG = "primm.hidden.wrong", UNTIL = "primm.hidden.until";
    /** Long enough to pick a file or to answer a call, short enough for a phone left on a table. */
    private static final long AWAY = 60_000;

    /** Read on every thread; a set is never changed after it got here. */
    @SuppressWarnings("unchecked")
    private static final Set<Long>[] CHATS = new Set[UserConfig.MAX_ACCOUNT_COUNT];
    private static int openAccount = -1;
    private static long leftAt;
    /** Screens that show a hidden chat or the list of them. The last one to go locks them again. */
    private static final Set<BaseFragment> SCREENS = Collections.newSetFromMap(new java.util.WeakHashMap<>());

    private HiddenChats() {}

    private static SharedPreferences prefs(int account) {
        return UserConfig.getInstance(account).getPreferences();
    }

    // The list

    public static Set<Long> all(int account) {
        Set<Long> chats = CHATS[account];
        if (chats == null) {
            chats = new HashSet<>();
            for (String id : prefs(account).getString(IDS, "").split(",")) {
                try {
                    if (!id.isEmpty()) chats.add(Long.parseLong(id));
                } catch (NumberFormatException e) {
                    FileLog.e(e);
                }
            }
            CHATS[account] = chats = Collections.unmodifiableSet(chats);
        }
        return chats;
    }

    public static boolean isHidden(int account, long dialogId) {
        final Set<Long> chats = all(account);
        return !chats.isEmpty() && chats.contains(dialogId);
    }

    /** The same for anything a list or a search can hold. */
    public static boolean isHidden(int account, Object object) {
        if (all(account).isEmpty() || object == null) return false;
        if (object instanceof DialogsSearchAdapter.DialogSearchResult) object = ((DialogsSearchAdapter.DialogSearchResult) object).object;
        long id = 0;
        if (object instanceof TLGen_User) id = ((TLGen_User) object).id;
        else if (object instanceof TLGen_Chat) id = -((TLGen_Chat) object).id;
        else if (object instanceof TLRPC.EncryptedChat) id = DialogObject.makeEncryptedDialogId(((TLRPC.EncryptedChat) object).id);
        else if (object instanceof TLGen_Dialog) id = ((TLGen_Dialog) object).id;
        else if (object instanceof TLGen_TopPeer) id = DialogObject.getPeerDialogId(((TLGen_TopPeer) object).peer);
        else if (object instanceof MessageObject) id = ((MessageObject) object).getDialogId();
        else if (object instanceof TLRPC.Message) id = MessageObject.getDialogId((TLRPC.Message) object);
        return id != 0 && isHidden(account, id);
    }

    /** Takes hidden chats out of {@code list}, and what belongs to them out of {@code beside}. */
    public static void strip(int account, List<?> list, List<?> beside) {
        if (list == null || all(account).isEmpty()) return;
        for (int i = list.size() - 1; i >= 0; i--) {
            if (!isHidden(account, list.get(i))) continue;
            list.remove(i);
            if (beside != null && i < beside.size()) beside.remove(i);
        }
    }

    public static void hide(int account, long dialogId, boolean hide) {
        final Set<Long> chats = new HashSet<>(all(account));
        if (dialogId == 0 || !(hide ? chats.add(dialogId) : chats.remove(dialogId))) return;
        CHATS[account] = Collections.unmodifiableSet(chats);
        final StringBuilder ids = new StringBuilder();
        for (long id : chats) ids.append(ids.length() == 0 ? "" : ",").append(id);
        prefs(account).edit().putString(IDS, ids.toString()).apply();

        // Everything that may still show the chat is built again.
        if (hide) {
            final LongSparseIntArray read = new LongSparseIntArray();
            read.put(dialogId, 0);
            NotificationsController.getInstance(account).processDialogsUpdateRead(read);
        }
        final MediaDataController data = MediaDataController.getInstance(account);
        strip(account, data.hints, null);
        data.buildShortcuts();
        MessagesController.getInstance(account).sortDialogs(null);
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            storage.resetAllUnreadCounters(false);
            storage.updateWidgets(dialogId);
        });
        final NotificationCenter center = NotificationCenter.getInstance(account);
        center.postNotificationName(NotificationCenter.dialogsNeedReload);
        center.postNotificationName(NotificationCenter.reloadHints);
        com.primmgram.ui.StreakWidget.refresh();
    }

    /** After signing out nothing of the old account is left here. */
    public static void forget(int account) {
        CHATS[account] = null;
        if (openAccount == account) openAccount = -1;
    }

    // The lock

    public static boolean hasPin(int account) {
        return prefs(account).contains(PIN);
    }

    public static boolean finger(int account) {
        return prefs(account).getBoolean(FINGER, false);
    }

    public static void setFinger(int account, boolean on) {
        prefs(account).edit().putBoolean(FINGER, on).apply();
    }

    static void setPin(int account, String pin, Runnable done) {
        Utilities.globalQueue.postRunnable(() -> {
            try {
                final String lock = PinLock.lock(pin);
                AndroidUtilities.runOnUIThread(() -> {
                    prefs(account).edit().putString(PIN, lock).remove(WRONG).remove(UNTIL).apply();
                    open(account);
                    done.run();
                });
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    /** How long the PIN is not asked after too many wrong ones, in milliseconds. */
    static long wait(int account) {
        final long left = prefs(account).getLong(UNTIL, 0) - System.currentTimeMillis();
        // A clock that was moved back must not lock the owner out for longer than the pause itself.
        return Math.max(0, Math.min(left, PinLock.pause(prefs(account).getInt(WRONG, 0))));
    }

    static void tryPin(int account, String pin, Utilities.Callback<Boolean> done) {
        final String lock = prefs(account).getString(PIN, "");
        Utilities.globalQueue.postRunnable(() -> {
            boolean right = false;
            try {
                right = PinLock.opens(lock, pin);
            } catch (Exception e) {
                FileLog.e(e);
            }
            final boolean result = right;
            AndroidUtilities.runOnUIThread(() -> {
                if (result) {
                    prefs(account).edit().remove(WRONG).remove(UNTIL).apply();
                    open(account);
                } else {
                    final int wrong = prefs(account).getInt(WRONG, 0) + 1;
                    prefs(account).edit().putInt(WRONG, wrong).putLong(UNTIL, System.currentTimeMillis() + PinLock.pause(wrong)).apply();
                }
                done.run(result);
            });
        });
    }

    static void open(int account) {
        openAccount = account;
        HiddenNotice.clear();
    }

    public static boolean isOpen(int account) {
        return openAccount == account;
    }

    static void close() {
        openAccount = -1;
    }

    /** The app goes to the background. */
    public static void left() {
        leftAt = SystemClock.elapsedRealtime();
        final PowerManager power = (PowerManager) ApplicationLoader.applicationContext.getSystemService(Context.POWER_SERVICE);
        if (power != null && !power.isInteractive()) close();
    }

    /** The app is back; called before its screens are. */
    public static void back() {
        if (leftAt != 0 && SystemClock.elapsedRealtime() - leftAt > AWAY) close();
        leftAt = 0;
    }

    // Opening a chat

    private static long dialogId(Bundle args) {
        final long user = args.getLong("user_id", 0), chat = args.getLong("chat_id", 0);
        final int secret = args.getInt("enc_id", 0);
        return chat != 0 ? -chat : user != 0 ? user : secret != 0 ? DialogObject.makeEncryptedDialogId(secret) : 0;
    }

    /** Only what names the chat and the place in it: the rest belongs to the screen that was not opened. */
    private static Bundle address(Bundle args) {
        final Bundle address = new Bundle();
        for (String key : new String[]{"user_id", "chat_id"}) if (args.containsKey(key)) address.putLong(key, args.getLong(key));
        for (String key : new String[]{"enc_id", "message_id"}) if (args.containsKey(key)) address.putInt(key, args.getInt(key));
        return address;
    }

    /** True when the chat may not be opened yet; then the PIN is asked and the chat opens after it. */
    public static boolean refuses(BaseFragment screen, int account, Bundle args) {
        final long dialogId = args == null ? 0 : dialogId(args);
        if (dialogId == 0 || !isHidden(account, dialogId)) return false;
        if (isOpen(account)) {
            entered(screen);
            return false;
        }
        AndroidUtilities.runOnUIThread(() -> {
            final BaseFragment last = LaunchActivity.getSafeLastFragment();
            if (last != null && !(last instanceof HiddenChatsActivity)) last.presentFragment(new HiddenChatsActivity(account, address(args)));
        });
        return true;
    }

    static void entered(BaseFragment screen) {
        SCREENS.add(screen);
    }

    public static void leftScreen(BaseFragment screen) {
        if (SCREENS.remove(screen) && SCREENS.isEmpty()) close();
    }

    /** A chat that was open when the lock closed: it is covered at once, and the PIN takes its place. */
    public static void resumed(BaseFragment screen, int account, Bundle args) {
        if (args == null || !isHidden(account, dialogId(args)) || isOpen(account)) return;
        if (screen.getFragmentView() != null) screen.getFragmentView().setVisibility(View.INVISIBLE);
        AndroidUtilities.runOnUIThread(() -> {
            if (screen.getParentLayout() != null && screen.getParentLayout().getLastFragment() == screen) {
                screen.presentFragment(new HiddenChatsActivity(account, address(args)), true, true);
            }
        });
    }
}

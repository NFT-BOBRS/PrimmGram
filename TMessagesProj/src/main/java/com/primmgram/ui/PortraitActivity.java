/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.view.View;
import android.widget.ImageView;

import androidx.core.content.FileProvider;

import com.primmgram.ChatPortrait;

import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.Emoji;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import org.telegram.tlgen.TLGen_Chat;

/** Who writes more, when and with which words, drawn as a picture. Reads only what this phone already has. */
public final class PortraitActivity extends PrimmSettingsFragment {
    private static final int WORDS = 1, SHARE = 2, BATCH = 400, LIMIT = 12_000;
    private final long dialogId;
    private ChatPortrait data;
    private Bitmap picture;
    private ImageView view;
    private boolean words = true, failed, sharing;
    private int revision;

    public PortraitActivity(int account, long dialogId) {
        setCurrentAccount(account);
        this.dialogId = dialogId;
    }

    /** Not for secret chats, Saved Messages, channels and chats that forbid saving. */
    public static boolean available(int account, long dialogId) {
        if (dialogId == 0 || DialogObject.isEncryptedDialog(dialogId) || dialogId == UserConfig.getInstance(account).getClientUserId()) return false;
        final MessagesController controller = MessagesController.getInstance(account);
        final TLGen_Chat chat = dialogId < 0 ? controller.getChat(-dialogId) : null;
        return !controller.isPeerNoForwards(dialogId) && (dialogId > 0 || chat != null && !org.telegram.messenger.ChatObject.isChannelAndNotMegaGroup(chat));
    }

    @Override protected CharSequence getTitle() { return getString(R.string.PgPortrait); }

    @Override public boolean onFragmentCreate() {
        if (!super.onFragmentCreate() || !available(currentAccount, dialogId)) return false;
        read(new ChatPortrait(), Integer.MAX_VALUE);
        return true;
    }

    /** In small parts, so that the chats keep loading meanwhile. */
    private void read(ChatPortrait portrait, int before) {
        final MessagesStorage storage = MessagesStorage.getInstance(currentAccount);
        final long self = UserConfig.getInstance(currentAccount).getClientUserId();
        storage.getStorageQueue().postRunnable(() -> {
            int rows = 0, last = before;
            boolean ok = true;
            final Calendar calendar = Calendar.getInstance();
            SQLiteCursor cursor = null;
            try {
                cursor = storage.getDatabase().queryFinalized("SELECT mid, data FROM messages_v2 WHERE uid = " + dialogId
                        + " AND mid > 0 AND mid < " + before + " ORDER BY mid DESC LIMIT " + BATCH);
                while (cursor.next()) {
                    rows++;
                    last = cursor.intValue(0);
                    final NativeByteBuffer bytes = cursor.byteBufferValue(1);
                    if (bytes == null) continue;
                    final TLRPC.Message message = TLRPC.Message.TLdeserialize(bytes, bytes.readInt32(false), false);
                    bytes.reuse();
                    if (message != null && message.action == null) count(portrait, message, self, calendar);
                }
            } catch (Exception e) {
                FileLog.e(e);
                ok = false;
            } finally {
                if (cursor != null) cursor.dispose();
            }
            final boolean more = ok && rows == BATCH && portrait.total < LIMIT, done = ok;
            final int next = last;
            AndroidUtilities.runOnUIThread(() -> {
                if (isFinished || self != UserConfig.getInstance(currentAccount).getClientUserId()) return;
                if (more) {
                    read(portrait, next);
                    return;
                }
                data = done ? portrait : null;
                failed = !done;
                draw();
            });
        });
    }

    private void count(ChatPortrait portrait, TLRPC.Message message, long self, Calendar calendar) {
        final long from = message.out ? self : message.from_id != null ? DialogObject.getPeerDialogId(message.from_id) : dialogId;
        calendar.setTimeInMillis(message.date * 1000L);
        final int day = (int) Math.floorDiv(calendar.getTimeInMillis() + calendar.get(Calendar.ZONE_OFFSET) + calendar.get(Calendar.DST_OFFSET), 86_400_000L);
        boolean hidden = message.noforwards || message.ttl != 0 || message.ttl_period != 0;
        for (TLRPC.MessageEntity entity : message.entities) hidden |= entity instanceof TLRPC.TL_messageEntitySpoiler;
        final ArrayList<String> signs = new ArrayList<>();
        if (!hidden && message.message != null) {
            for (Emoji.EmojiSpanRange range : Emoji.parseEmojis(message.message)) signs.add(range.code.toString());
        }
        portrait.add(from, day, calendar.get(Calendar.HOUR_OF_DAY), hidden ? null : message.message, signs);
    }

    private void draw() {
        final int request = ++revision;
        if (data == null || data.total == 0) {
            if (listView != null) listView.adapter.update(false);
            return;
        }
        final ChatPortrait portrait = data;
        final PortraitCard.Texts texts = texts(portrait);
        final boolean withWords = words;
        Utilities.globalQueue.postRunnable(() -> {
            final Bitmap drawn = PortraitCard.draw(portrait, texts, withWords, AndroidUtilities.bold());
            AndroidUtilities.runOnUIThread(() -> {
                if (isFinished || request != revision) return;
                picture = drawn;
                if (listView != null) listView.adapter.update(false);
            });
        });
    }

    private PortraitCard.Texts texts(ChatPortrait portrait) {
        final PortraitCard.Texts texts = new PortraitCard.Texts();
        final long self = getUserConfig().getClientUserId();
        final int hour = portrait.busiestHour();
        final List<Long> people = portrait.topPeople(3);
        texts.title = DialogObject.getName(currentAccount, dialogId);
        texts.total = String.format(Locale.getDefault(), "%,d", portrait.total);
        texts.totalLabel = getString(R.string.PgPortraitTotal);
        texts.days = String.valueOf(portrait.days());
        texts.daysLabel = getString(R.string.PgPortraitDays);
        texts.run = String.valueOf(portrait.longestRun());
        texts.runLabel = getString(R.string.PgPortraitRun);
        texts.words = getString(R.string.PgPortraitWords);
        texts.emoji = getString(R.string.PgPortraitEmoji);
        texts.mood = getString(hour < 5 || hour == 23 ? R.string.PgPortraitNight : hour < 11 ? R.string.PgPortraitMorning
                : hour < 17 ? R.string.PgPortraitDay : R.string.PgPortraitEvening);
        texts.hours = formatString(R.string.PgPortraitHour, hour + ":00");
        texts.footer = getString(R.string.PgPortraitFooter);
        texts.names = new String[people.size()];
        for (int i = 0; i < texts.names.length; i++) {
            texts.names[i] = people.get(i) == self ? getString(R.string.PgPortraitMe) : DialogObject.getName(currentAccount, people.get(i));
        }
        return texts;
    }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (picture == null) {
            items.add(UItem.asShadow(failed ? getString(R.string.ErrorOccurred) : data != null && data.total == 0 ? getString(R.string.PgPortraitEmpty) : "…"));
            return;
        }
        if (view == null || view.getContext() != getContext()) {
            view = new ImageView(getContext());
            view.setScaleType(ImageView.ScaleType.FIT_CENTER);
            view.setContentDescription(getString(R.string.PgPortrait));
        }
        view.setImageBitmap(picture);
        final int width = (int) Math.min(420, AndroidUtilities.displaySize.x / AndroidUtilities.density - 24);
        items.add(UItem.asCustomShadow(view, width * picture.getHeight() / picture.getWidth()));
        items.add(UItem.asSwitchNoIcon(WORDS, getString(R.string.PgPortraitShowWords)).setChecked(words));
        items.add(UItem.asButton(SHARE, R.drawable.msg_share, getString(R.string.PgPortraitShare)).accent());
        items.add(UItem.asShadow(getString(R.string.PgPortraitInfo)));
    }

    @Override protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == WORDS) {
            words = !words;
            listView.adapter.update(true);
            draw();
        } else if (item.id == SHARE && !sharing) {
            share(picture);
        }
    }

    private void share(Bitmap bitmap) {
        sharing = true;
        Utilities.globalQueue.postRunnable(() -> {
            File saved = new File(FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE), "primm_portrait.png");
            try (FileOutputStream out = new FileOutputStream(saved)) {
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) saved = null;
            } catch (Exception e) {
                FileLog.e(e);
                saved = null;
            }
            final File file = saved;
            AndroidUtilities.runOnUIThread(() -> {
                sharing = false;
                if (isFinished || getParentActivity() == null) return;
                try {
                    final Uri uri = FileProvider.getUriForFile(getParentActivity(), ApplicationLoader.getApplicationId() + ".provider", file);
                    final Intent intent = new Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    intent.setClipData(android.content.ClipData.newRawUri(null, uri));
                    getParentActivity().startActivity(Intent.createChooser(intent, getString(R.string.PgPortraitShare)));
                } catch (Exception e) {
                    FileLog.e(e);
                    BulletinFactory.of(this).createErrorBulletin(getString(R.string.ErrorOccurred)).show();
                }
            });
        });
    }

    @Override protected boolean onLongClick(UItem item, View view, int position, float x, float y) { return false; }
}

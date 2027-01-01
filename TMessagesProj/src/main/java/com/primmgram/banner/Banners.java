/* PrimmGram, GPL v2 or later. */
package com.primmgram.banner;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.net.Uri;
import android.os.SystemClock;

import org.telegram.messenger.AccountInstance;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.ImageLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import org.telegram.tlgen.TLGen_Chat;
import org.telegram.tlgen.TLGen_MessagesFilter_inputMessagesFilterPhotos;
import org.telegram.tlgen.TLGen_UserFull;
import org.telegram.tlgen.TLGen_messages_Messages;
import org.telegram.tlgen.TLGen_Bool;
import org.telegram.tlgen.TLMethod_account_updatePersonalChannel;
import org.telegram.tlgen.TLMethod_messages_search;

/**
 * Pictures behind the profile photo. Telegram has no place for them, so a banner that others see is a post with
 * {@link #TAG} in the public channel the person shows in the profile. Main thread only, except the pictures.
 */
public final class Banners {
    public static final String TAG = "#PrimmBanner";
    private static final int SIDE = 1600;
    private static final long FRESH = 20 * 60_000;

    private static final class Found {
        final long time = SystemClock.elapsedRealtime();
        final long channel;
        final MessageObject message;

        Found(long channel, MessageObject message) {
            this.channel = channel;
            this.message = message;
        }
    }

    private static final HashMap<String, Found> found = new HashMap<>();

    private Banners() {}

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("primm_banner", Context.MODE_PRIVATE);
    }

    private static void changed() {
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.primmBannerChanged);
    }

    // The own picture on this device

    private static File file(long user, String end) {
        return new File(ApplicationLoader.applicationContext.getFilesDir(), "primm_banner_" + user + end);
    }

    private static File file(long user) {
        return file(user, ".jpg");
    }

    public static boolean hasOwn(long user) {
        return file(user).exists();
    }

    public static int shift(long user) {
        return prefs().getInt("shift_" + user, BannerCrop.STEPS / 2);
    }

    public static void setShift(long user, int shift) {
        prefs().edit().putInt("shift_" + user, shift).remove("shared_" + user).apply();
        changed();
    }

    /** Whether others get exactly the picture and the crop that are set now. */
    public static boolean shared(long user) {
        return prefs().getBoolean("shared_" + user, false);
    }

    public static boolean showOthers() {
        return prefs().getBoolean("others", true);
    }

    public static void setShowOthers(boolean show) {
        prefs().edit().putBoolean("others", show).apply();
        changed();
    }

    /** Not on the main thread. */
    public static boolean importPicture(long user, Uri uri) {
        final Bitmap picture = ImageLoader.loadBitmap(null, uri, SIDE, SIDE, false);
        return picture != null && write(picture, file(user));
    }

    private static boolean write(Bitmap picture, File file) {
        // Written aside first, so a full disk does not damage the old picture.
        final File fresh = new File(file.getPath() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(fresh)) {
            if (!picture.compress(Bitmap.CompressFormat.JPEG, 90, out)) return false;
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        }
        return fresh.renameTo(file);
    }

    public static void imported(long user) {
        prefs().edit().remove("shift_" + user).remove("shared_" + user).apply();
        changed();
    }

    /** The whole own picture, or null. Not on the main thread. */
    public static Bitmap own(long user) {
        return hasOwn(user) ? BitmapFactory.decodeFile(file(user).getPath()) : null;
    }

    // Banners in channels

    /** Finds the banner of a profile. The answer comes later, or at once when it is known. */
    public static void find(int account, long user, TLGen_UserFull full, Utilities.Callback<MessageObject> done) {
        final long channel = full == null ? 0 : full.personal_channel_id;
        final String key = account + "_" + user;
        final Found known = found.get(key);
        if (channel == 0) {
            done.run(null);
        } else if (known != null && known.channel == channel && SystemClock.elapsedRealtime() - known.time < FRESH) {
            done.run(known.message);
        } else {
            search(account, channel, posts -> {
                if (posts != null) found.put(key, new Found(channel, posts.isEmpty() ? null : posts.get(0)));
                done.run(posts == null || posts.isEmpty() ? null : posts.get(0));
            });
        }
    }

    /** All banner posts of a channel, the newest first; null when it could not be asked. */
    private static void search(int account, long channel, Utilities.Callback<ArrayList<MessageObject>> done) {
        final MessagesController controller = MessagesController.getInstance(account);
        final TLGen_Chat chat = controller.getChat(channel);
        if (chat == null) {
            done.run(null);
            return;
        }
        final TLMethod_messages_search request = new TLMethod_messages_search();
        request.peer = MessagesController.getInputPeer(chat);
        request.q = TAG;
        request.filter = new TLGen_MessagesFilter_inputMessagesFilterPhotos();
        request.limit = 30;
        ConnectionsManager.getInstance(account).sendRequest(request, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            if (!(response instanceof TLGen_messages_Messages)) {
                done.run(null);
                return;
            }
            final TLGen_messages_Messages answer = (TLGen_messages_Messages) response;
            controller.putUsers(answer.users, false);
            controller.putChats(answer.chats, false);
            final ArrayList<MessageObject> posts = new ArrayList<>();
            for (TLRPC.Message message : answer.messages) {
                if (isBanner(message)) posts.add(new MessageObject(account, message, false, false));
            }
            done.run(posts);
        }), ConnectionsManager.RequestFlagFailOnServerErrors);
    }

    /** Only posts that carry the tag and nothing else, so a post that merely mentions it is neither shown nor deleted. */
    private static boolean isBanner(TLRPC.Message message) {
        return message.message != null && TAG.equalsIgnoreCase(message.message.trim())
                && message.media instanceof TLRPC.TL_messageMediaPhoto && message.media.photo instanceof TLRPC.TL_photo;
    }

    /** Posts the own banner to a channel of the person, which is also set as the channel of the profile. */
    public static void share(int account, TLGen_Chat channel, Utilities.Callback<Boolean> done) {
        final long user = UserConfig.getInstance(account).getClientUserId();
        final int shift = shift(user);
        Utilities.globalQueue.postRunnable(() -> {
            final Bitmap whole = own(user);
            final File post = file(user, "_post.jpg");
            boolean written = false;
            if (whole != null) {
                final int[] part = BannerCrop.window(whole.getWidth(), whole.getHeight(), BannerCrop.WIDTH, BannerCrop.HEIGHT, shift);
                final Bitmap ready = Bitmap.createBitmap(BannerCrop.WIDTH, BannerCrop.HEIGHT, Bitmap.Config.ARGB_8888);
                new Canvas(ready).drawBitmap(whole, new Rect(part[0], part[1], part[2], part[3]),
                        new Rect(0, 0, BannerCrop.WIDTH, BannerCrop.HEIGHT), new Paint(Paint.FILTER_BITMAP_FLAG));
                written = write(ready, post);
            }
            final boolean ready = written;
            AndroidUtilities.runOnUIThread(() -> {
                if (!ready) done.run(false);
                else setChannel(account, user, channel, set -> {
                    if (!set) done.run(false);
                    else search(account, channel.id, old -> {
                        new Posting(account, user, channel.id, old, done);
                        SendMessagesHelper.prepareSendingPhoto(AccountInstance.getInstance(account), post.getPath(), null, -channel.id,
                                null, null, null, TAG, null, null, null, 0, null, false, 0, 0, null);
                    });
                });
            });
        });
    }

    private static void setChannel(int account, long user, TLGen_Chat channel, Utilities.Callback<Boolean> done) {
        final TLGen_UserFull full = MessagesController.getInstance(account).getUserFull(user);
        if (full != null && full.personal_channel_id == channel.id) {
            done.run(true);
            return;
        }
        final TLMethod_account_updatePersonalChannel request = new TLMethod_account_updatePersonalChannel();
        request.channel = MessagesController.getInputChannel(channel);
        ConnectionsManager.getInstance(account).sendRequest(request, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            final boolean set = TLGen_Bool.boolTrue.is(response);
            if (set && full != null) {
                full.flags2 |= 64;
                full.personal_channel_id = channel.id;
                full.personal_channel_message = 0;
                MessagesStorage.getInstance(account).updateUserInfo(full, false);
                NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.userInfoDidLoad, user, full);
            }
            done.run(set);
        }));
    }

    /** Waits for the post to arrive; only then the earlier banner posts go. */
    private static final class Posting implements NotificationCenter.NotificationCenterDelegate {
        private static final int WAIT = 90_000;
        private final int account;
        private final long user, channel;
        private final ArrayList<MessageObject> old;
        private final Utilities.Callback<Boolean> done;
        private final Runnable late = () -> finish(false);
        private boolean finished;

        Posting(int account, long user, long channel, ArrayList<MessageObject> old, Utilities.Callback<Boolean> done) {
            this.account = account;
            this.user = user;
            this.channel = channel;
            this.old = old;
            this.done = done;
            NotificationCenter.getInstance(account).addObserver(this, NotificationCenter.messageReceivedByServer);
            AndroidUtilities.runOnUIThread(late, WAIT);
        }

        @Override public void didReceivedNotification(int id, int account, Object... args) {
            if ((Long) args[3] != -channel || (Boolean) args[6] || !(args[2] instanceof TLRPC.Message) || !isBanner((TLRPC.Message) args[2])) return;
            found.put(account + "_" + user, new Found(channel, new MessageObject(account, (TLRPC.Message) args[2], false, false)));
            prefs().edit().putBoolean("shared_" + user, true).apply();
            if (old != null) delete(account, channel, old);
            finish(true);
        }

        private void finish(boolean sent) {
            if (finished) return;
            finished = true;
            AndroidUtilities.cancelRunOnUIThread(late);
            // Not while the centre goes through its observers.
            AndroidUtilities.runOnUIThread(() -> NotificationCenter.getInstance(account).removeObserver(this, NotificationCenter.messageReceivedByServer));
            changed();
            done.run(sent);
        }
    }

    private static void delete(int account, long channel, ArrayList<MessageObject> posts) {
        final ArrayList<Integer> ids = new ArrayList<>();
        for (MessageObject post : posts) ids.add(post.getId());
        if (!ids.isEmpty()) MessagesController.getInstance(account).deleteMessages(ids, null, null, -channel, 0, true, 0);
    }

    /** Takes the banner away here and for everybody. False when the posts in the channel could not be reached; then nothing changes. */
    public static void remove(int account, Utilities.Callback<Boolean> done) {
        final long user = UserConfig.getInstance(account).getClientUserId();
        final TLGen_UserFull full = MessagesController.getInstance(account).getUserFull(user);
        final Utilities.Callback<ArrayList<MessageObject>> last = posts -> {
            if (posts == null) {
                done.run(false);
                return;
            }
            if (!posts.isEmpty()) delete(account, full.personal_channel_id, posts);
            found.remove(account + "_" + user);
            if (full != null && full.personal_channel_id != 0) found.put(account + "_" + user, new Found(full.personal_channel_id, null));
            file(user).delete();
            file(user, "_post.jpg").delete();
            prefs().edit().remove("shift_" + user).remove("shared_" + user).apply();
            changed();
            done.run(true);
        };
        if (full == null || full.personal_channel_id == 0) last.run(new ArrayList<>());
        else search(account, full.personal_channel_id, last);
    }
}

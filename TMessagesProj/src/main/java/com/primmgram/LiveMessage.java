/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import android.os.SystemClock;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Components.BulletinFactory;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.telegram.tlgen.TLGen_Updates;
import org.telegram.tlgen.TLMethod_messages_editMessage;

/** Sends a text step by step: one ordinary message and a few ordinary edits, so every Telegram app shows it. */
public final class LiveMessage implements NotificationCenter.NotificationCenterDelegate {
    private static final long PAUSE = 1100, WAIT_FOR_SENDING = 60_000, FORGET = 600_000;
    private static final int LONGEST_FLOOD_WAIT = 90;
    /** Messages whose steps are not worth a place in the edit history. */
    private static final Set<String> PLAYED = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private static LiveMessage current;

    private final int account;
    private final long dialogId, self, armed = SystemClock.elapsedRealtime();
    private final List<String> frames;
    private int id, step;

    private LiveMessage(int account, long dialogId, List<String> frames) {
        this.account = account;
        this.dialogId = dialogId;
        this.frames = frames;
        self = UserConfig.getInstance(account).getClientUserId();
    }

    /** One at a time, so that Telegram does not take it for spam. */
    public static boolean busy() {
        return current != null && (current.id != 0 || SystemClock.elapsedRealtime() - current.armed < WAIT_FOR_SENDING);
    }

    /** Waits for the first frame, which the chat sends right after this call. */
    public static void play(int account, long dialogId, List<String> frames) {
        current = new LiveMessage(account, dialogId, frames);
        if (frames.size() > 1) {
            NotificationCenter.getInstance(account).addObserver(current, NotificationCenter.messageReceivedByServer);
        } else {
            current = null;
        }
    }

    static boolean played(int account, long dialogId, int id) {
        return PLAYED.contains(key(account, dialogId, id));
    }

    private static String key(int account, long dialogId, int id) {
        return account + "_" + dialogId + "_" + id;
    }

    @Override
    public void didReceivedNotification(int what, int account, Object... args) {
        if (id == 0 && SystemClock.elapsedRealtime() - armed > FORGET) {
            finish();
            return;
        }
        if (id != 0 || !(args[2] instanceof TLRPC.Message) || (long) args[3] != dialogId || (boolean) args[6]
                || !frames.get(0).equals(((TLRPC.Message) args[2]).message)) return;
        id = (int) args[1];
        PLAYED.add(key(account, dialogId, id));
        AndroidUtilities.runOnUIThread(this::next, PAUSE);
    }

    private void next() {
        if (self != UserConfig.getInstance(account).getClientUserId()) {
            finish();
            return;
        }
        step++;
        final boolean last = step == frames.size() - 1;
        final TLMethod_messages_editMessage request = new TLMethod_messages_editMessage();
        request.peer = MessagesController.getInstance(account).getInputPeer(dialogId);
        request.id = id;
        request.message = frames.get(step);
        request.flags |= 2048;
        request.no_webpage = !last;
        ConnectionsManager.getInstance(account).sendRequest(request, (response, error) -> {
            if (response instanceof TLGen_Updates) {
                MessagesController.getInstance(account).processUpdates((TLGen_Updates) response, false);
            }
            AndroidUtilities.runOnUIThread(() -> answered(error == null ? null : String.valueOf(error.text), last));
        }, ConnectionsManager.RequestFlagDoNotWaitFloodWait);
    }

    private void answered(String error, boolean last) {
        if (error == null || error.startsWith("MESSAGE_NOT_MODIFIED")) {
            if (last) finish();
            else AndroidUtilities.runOnUIThread(this::next, PAUSE);
            return;
        }
        FileLog.d("live message stopped: " + error);
        // Whatever went wrong, the person's text matters more than the effect: go straight to it.
        final int wait = floodWait(error);
        if (wait >= 0 && wait <= LONGEST_FLOOD_WAIT || !last && wait < 0 && !error.startsWith("MESSAGE_ID_INVALID")) {
            step = frames.size() - 2;
            AndroidUtilities.runOnUIThread(this::next, 1000L * (Math.max(0, wait) + 1));
            return;
        }
        finish();
        if (!error.startsWith("MESSAGE_ID_INVALID")) {
            AndroidUtilities.addToClipboard(frames.get(frames.size() - 1));
            BulletinFactory.global().createErrorBulletin(LocaleController.getString(R.string.PgLiveFailed)).show();
        }
    }

    /** Seconds, or -1 for any other error. */
    static int floodWait(String error) {
        if (!error.startsWith("FLOOD_WAIT_")) return -1;
        try {
            return Integer.parseInt(error.substring("FLOOD_WAIT_".length()));
        } catch (NumberFormatException e) {
            return LONGEST_FLOOD_WAIT + 1;
        }
    }

    private void finish() {
        NotificationCenter.getInstance(account).removeObserver(this, NotificationCenter.messageReceivedByServer);
        if (current == this) current = null;
    }
}

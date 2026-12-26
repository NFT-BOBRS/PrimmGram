/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import android.text.TextUtils;

import org.telegram.SQLite.SQLiteCursor;
import org.telegram.SQLite.SQLiteDatabase;
import org.telegram.SQLite.SQLiteException;
import org.telegram.SQLite.SQLitePreparedStatement;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.List;

/** Opt-in: keeps the text a message had before an edit, if the phone already had it. Never leaves the phone. */
public final class EditHistory {
    private static final String CREATE = "CREATE TABLE IF NOT EXISTS primm_edits (uid INTEGER, mid INTEGER, date INTEGER, body TEXT)";
    private static final String TRIM = "DELETE FROM primm_edits WHERE rowid NOT IN (SELECT rowid FROM primm_edits ORDER BY rowid DESC LIMIT 2000)";

    public static final class Version {
        public final int date;
        public final String text;

        Version(int date, String text) {
            this.date = date;
            this.text = text;
        }
    }

    private EditHistory() {}

    /** Secret chats, service accounts and chats that forbid saving are left out. */
    public static boolean available(int account, long dialogId) {
        return GhostMode.EDITS.enabled(account) && dialogId != 0 && !DialogObject.isEncryptedDialog(dialogId)
                && !UserObject.isService(dialogId) && dialogId != UserObject.VERIFY && dialogId != UserObject.OAUTH
                && !MessagesController.getInstance(account).isPeerNoForwards(dialogId);
    }

    private static boolean temporary(TLRPC.Message message) {
        return message.ttl != 0 || message.ttl_period != 0 || message.destroyTime != 0 || message.expire_date != 0
                || message.ephemeralReceiverBotId != 0 || message.noforwards || message.action != null
                || message.media != null && message.media.ttl_seconds != 0;
    }

    /** Must be called before the new texts are put on the storage queue. */
    public static void capture(int account, List<MessageObject> edited) {
        if (!GhostMode.EDITS.enabled(account)) return;
        final ArrayList<TLRPC.Message> fresh = new ArrayList<>();
        for (MessageObject object : edited) {
            final TLRPC.Message message = object.messageOwner;
            if (available(account, object.getDialogId()) && !temporary(message)
                    && !LiveMessage.played(account, object.getDialogId(), message.id)) fresh.add(message);
        }
        if (fresh.isEmpty()) return;
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            if (!GhostMode.EDITS.enabled(account)) return;
            try {
                final SQLiteDatabase db = storage.getDatabase();
                boolean added = false;
                for (TLRPC.Message message : fresh) added |= keep(db, message);
                if (added) db.executeFast(TRIM).stepThis().dispose();
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    private static boolean keep(SQLiteDatabase db, TLRPC.Message fresh) throws SQLiteException {
        TLRPC.Message old = null;
        SQLiteCursor cursor = db.queryFinalized("SELECT data FROM messages_v2 WHERE uid = " + fresh.dialog_id + " AND mid = " + fresh.id);
        try {
            if (cursor.next()) {
                final NativeByteBuffer data = cursor.byteBufferValue(0);
                if (data != null) {
                    old = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);
                    data.reuse();
                }
            }
        } finally {
            cursor.dispose();
        }
        if (old == null || temporary(old) || TextUtils.isEmpty(old.message) || old.message.equals(fresh.message)) return false;
        for (TLRPC.MessageEntity entity : old.entities) {
            if (entity instanceof TLRPC.TL_messageEntitySpoiler) return false;
        }
        db.executeFast(CREATE).stepThis().dispose();
        final SQLitePreparedStatement state = db.executeFast("INSERT INTO primm_edits(uid,mid,date,body) VALUES(?,?,?,?)");
        try {
            state.requery();
            state.bindLong(1, fresh.dialog_id);
            state.bindInteger(2, fresh.id);
            state.bindInteger(3, old.edit_date != 0 ? old.edit_date : old.date);
            state.bindString(4, old.message);
            state.step();
        } finally {
            state.dispose();
        }
        return true;
    }

    /** Newest first; null after an error. */
    public static void load(int account, long dialogId, int id, Utilities.Callback<ArrayList<Version>> done) {
        final long self = UserConfig.getInstance(account).getClientUserId();
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            ArrayList<Version> found = new ArrayList<>();
            SQLiteCursor cursor = null;
            try {
                final SQLiteDatabase db = storage.getDatabase();
                db.executeFast(CREATE).stepThis().dispose();
                cursor = db.queryFinalized("SELECT date, body FROM primm_edits WHERE uid = " + dialogId + " AND mid = " + id + " ORDER BY rowid DESC");
                while (cursor.next()) found.add(new Version(cursor.intValue(0), cursor.stringValue(1)));
            } catch (Exception e) {
                FileLog.e(e);
                found = null;
            } finally {
                if (cursor != null) cursor.dispose();
            }
            final ArrayList<Version> result = found;
            AndroidUtilities.runOnUIThread(() -> {
                if (self == UserConfig.getInstance(account).getClientUserId()) done.run(result);
            });
        });
    }

    /** A deleted message takes its history with it. On the storage queue, before the message is removed. */
    public static void forget(SQLiteDatabase db, int account, long dialogId, String ids) {
        if (!GhostMode.EDITS.enabled(account)) return;
        try {
            db.executeFast(CREATE).stepThis().dispose();
            db.executeFast("DELETE FROM primm_edits WHERE mid IN(" + ids + ") AND " + (dialogId != 0 ? "uid = " + dialogId
                    : "uid IN (SELECT uid FROM messages_v2 WHERE mid IN(" + ids + ") AND is_channel = 0)")).stepThis().dispose();
        } catch (SQLiteException e) {
            FileLog.e(e);
        }
    }

    public static void clearChat(SQLiteDatabase db, int account, long dialogId) {
        if (!GhostMode.EDITS.enabled(account)) return;
        try {
            db.executeFast(CREATE).stepThis().dispose();
            db.executeFast("DELETE FROM primm_edits WHERE uid = " + dialogId).stepThis().dispose();
        } catch (SQLiteException e) {
            FileLog.e(e);
        }
    }

    public static void clearAll(int account, Utilities.Callback<Boolean> done) {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            boolean ok = true;
            try {
                storage.getDatabase().executeFast("DROP TABLE IF EXISTS primm_edits").stepThis().dispose();
            } catch (Exception e) {
                FileLog.e(e);
                ok = false;
            }
            final boolean success = ok;
            AndroidUtilities.runOnUIThread(() -> done.run(success));
        });
    }
}

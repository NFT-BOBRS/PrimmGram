/* PrimmGram, GPL v2 or later */
package com.primmgram;

import java.util.ArrayList;
import java.util.HashSet;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.SQLite.SQLiteDatabase;
import org.telegram.SQLite.SQLiteException;
import org.telegram.SQLite.SQLitePreparedStatement;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.TLGen_UserFull;

/** A separate, bounded text cache. Never puts deleted rows back into Telegram history. */
public final class GhostArchive {
    private GhostArchive() {}

    private static final String CREATE = "CREATE TABLE IF NOT EXISTS primm_bin (uid INTEGER, mid INTEGER, sent INTEGER, body TEXT, seen INTEGER DEFAULT 0, PRIMARY KEY(uid,mid))";
    private static final String INSERT = "INSERT OR IGNORE INTO primm_bin(uid,mid,sent,body) VALUES(?,?,?,?)";
    private static final String TRIM = "DELETE FROM primm_bin WHERE rowid NOT IN (SELECT rowid FROM primm_bin ORDER BY rowid DESC LIMIT 200)";
    private static final String HISTORY = "SELECT mid,sent,body FROM primm_bin WHERE uid=? ORDER BY rowid DESC";
    private static final String PREVIEW = "SELECT mid,sent,body FROM primm_bin WHERE uid=? AND seen=0 ORDER BY rowid DESC LIMIT 1";

    public static final class Entry {
        public final long peer;
        public final int mid, date;
        public final String text;

        Entry(long peer, int mid, int date, String text) {
            this.peer = peer;
            this.mid = mid;
            this.date = date;
            this.text = text;
        }
    }

    public static boolean available(int account, long peer) {
        return GhostMode.BIN.enabled(account) && DialogObject.isUserDialog(peer)
                && peer != UserConfig.getInstance(account).getClientUserId()
                && !UserObject.isService(peer) && peer != UserObject.VERIFY && peer != UserObject.OAUTH
                && !MessagesController.getInstance(account).isUserNoForwards(peer);
    }

    public static void collect(ArrayList<Entry> batch, int account, long peer, int mid, TLRPC.Message m) {
        if (!(m instanceof TLRPC.TL_message) || m.out || m.action != null || m.noforwards || mid <= 0
                || m.ttl != 0 || m.ttl_period != 0 || m.destroyTime != 0 || m.expire_date != 0
                || m.ephemeralReceiverBotId != 0 || m.peer_id == null || m.peer_id.user_id == 0
                || (m.media != null && !(m.media instanceof TLRPC.TL_messageMediaEmpty))
                || m.message == null || m.message.isEmpty() || (m.restriction_reason != null && !m.restriction_reason.isEmpty())
                || !available(account, peer)) return;
        TLGen_UserFull full = MessagesController.getInstance(account).getUserFull(peer);
        if (full != null && full.ttl_period != 0) return;
        if (m.entities != null) for (TLRPC.MessageEntity entity : m.entities) {
            if (entity instanceof TLRPC.TL_messageEntitySpoiler) return;
        }
        if (batch.size() == 200) batch.remove(0);
        batch.add(new Entry(peer, mid, m.date, m.message));
    }

    // Runs on the account's storage queue after closing the original message cursor.
    public static void save(SQLiteDatabase db, int account, ArrayList<Entry> batch) {
        if (batch.isEmpty() || !GhostMode.BIN.enabled(account)) return;
        final long self = UserConfig.getInstance(account).getClientUserId();
        if (self == 0) return;
        HashSet<Long> peers = new HashSet<>();
        SQLitePreparedStatement statement = null;
        try {
            db.executeFast(CREATE).stepThis().dispose();
            statement = db.executeFast(INSERT);
            for (Entry entry : batch) {
                statement.requery();
                statement.bindLong(1, entry.peer);
                statement.bindInteger(2, entry.mid);
                statement.bindInteger(3, entry.date);
                statement.bindString(4, entry.text);
                statement.step();
                peers.add(entry.peer);
            }
            db.executeFast(TRIM).stepThis().dispose();
        } catch (Exception e) {
            FileLog.e(e);
            return;
        } finally {
            if (statement != null) statement.dispose();
        }
        AndroidUtilities.runOnUIThread(() -> {
            if (self != UserConfig.getInstance(account).getClientUserId() || !GhostMode.BIN.enabled(account)) return;
            for (Long peer : peers) {
                NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.primmBinChanged, peer);
            }
        });
    }

    public static void load(int account, long peer, boolean preview, Utilities.Callback<ArrayList<Entry>> callback) {
        if (!available(account, peer)) return;
        final long self = UserConfig.getInstance(account).getClientUserId();
        MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            SQLiteCursor cursor = null;
            ArrayList<Entry> result = new ArrayList<>();
            try {
                SQLiteDatabase db = storage.getDatabase();
                if (!GhostMode.BIN.enabled(account) || self != UserConfig.getInstance(account).getClientUserId()) return;
                db.executeFast(CREATE).stepThis().dispose();
                cursor = db.queryFinalized(preview ? PREVIEW : HISTORY, peer);
                while (cursor.next()) {
                    result.add(new Entry(peer, cursor.intValue(0), cursor.intValue(1), cursor.stringValue(2)));
                }
            } catch (Exception e) {
                FileLog.e(e);
                result = null;
            } finally {
                if (cursor != null) cursor.dispose();
            }
            final ArrayList<Entry> rows = result;
            AndroidUtilities.runOnUIThread(() -> {
                if (self == UserConfig.getInstance(account).getClientUserId() && available(account, peer)) callback.run(rows);
            });
        });
    }

    public static void seen(int account, Entry entry) {
        MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            if (!GhostMode.BIN.enabled(account)) return;
            try {
                storage.getDatabase().executeFast("UPDATE primm_bin SET seen=1 WHERE uid=" + entry.peer +
                        " AND rowid <= (SELECT rowid FROM primm_bin WHERE uid=" + entry.peer + " AND mid=" + entry.mid + ")").stepThis().dispose();
            } catch (SQLiteException e) { FileLog.e(e); }
        });
    }

    public static void clearChat(SQLiteDatabase db, int account, long peer) {
        if (!GhostMode.BIN.enabled(account) || !DialogObject.isUserDialog(peer)) return;
        try {
            db.executeFast(CREATE).stepThis().dispose();
            db.executeFast("DELETE FROM primm_bin WHERE uid=" + peer).stepThis().dispose();
        } catch (SQLiteException e) { FileLog.e(e); }
    }

    public static void clearAll(int account, Utilities.Callback<Boolean> done) {
        MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            try {
                storage.getDatabase().executeFast("DROP TABLE IF EXISTS primm_bin").stepThis().dispose();
                AndroidUtilities.runOnUIThread(() -> done.run(true));
            } catch (Exception e) {
                FileLog.e(e);
                AndroidUtilities.runOnUIThread(() -> done.run(false));
            }
        });
    }
}

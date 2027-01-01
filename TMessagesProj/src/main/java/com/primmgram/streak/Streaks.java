/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.streak;

import com.primmgram.PrimmGramSettings;
import java.util.List;
import java.util.TimeZone;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.TLGen_User;

/** UI thread only. Shares the account's logout lifecycle. No network requests or automatic sends. */
public final class Streaks {
    private Streaks() {}

    public static boolean eligible(int account, long peer, TLGen_User user) {
        return DialogObject.isUserDialog(peer) && user != null && user.id == peer && !user.self
                && peer != UserConfig.getInstance(account).getClientUserId()
                && !UserObject.isDeleted(user) && !UserObject.isBot(user) && !UserObject.isService(peer)
                && !UserObject.isReplyUser(user) && !UserObject.isAnonymous(user)
                && peer != UserObject.VERIFY && peer != UserObject.OAUTH && !MessagesController.isSupportUser(user);
    }

    /** UTC offsets in invitations are multiples of 15 minutes. */
    public static long untilBoundary(int account) {
        return (901L - now(account) % 900) * 1000L;
    }

    public static int now(int account) {
        return ConnectionsManager.getInstance(account).getCurrentTime();
    }

    private static String key(long self, long peer) {
        return "primm.streak.1." + self + "." + peer;
    }

    public static StreakLedger read(int account, long peer) {
        UserConfig u = UserConfig.getInstance(account);
        return StreakLedger.read(u.getPreferences().getString(key(u.getClientUserId(), peer), null));
    }

    public static int count(int account, long peer) {
        if (!DialogObject.isUserDialog(peer) || !PrimmGramSettings.showStreakCounters()) return 0;
        UserConfig u = UserConfig.getInstance(account);
        String data = u.getPreferences().getString(key(u.getClientUserId(), peer), null);
        return data == null ? 0 : StreakLedger.read(data).count(now(account));
    }

    public static int best(int account) {
        UserConfig user = UserConfig.getInstance(account);
        String prefix = "primm.streak.1." + user.getClientUserId() + ".";
        int best = 0, time = now(account);
        for (java.util.Map.Entry<String, ?> entry : user.getPreferences().getAll().entrySet()) {
            if (entry.getKey().startsWith(prefix) && entry.getValue() instanceof String) {
                best = Math.max(best, StreakLedger.read((String)entry.getValue()).count(time));
            }
        }
        return best;
    }

    private static void persist(int account, long peer, StreakLedger ledger) {
        UserConfig u = UserConfig.getInstance(account);
        long self = u.getClientUserId();
        u.getPreferences().edit().putString(key(self, peer), ledger.save()).apply();
        com.primmgram.ui.StreakWidget.refresh();
        // Deliver after the current Telegram update has finished mutating the UI.
        AndroidUtilities.runOnUIThread(() -> {
            if (u.getClientUserId() == self) {
                NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.primmStreakChanged, peer);
            }
        });
    }

    public static void stop(int account, long peer) {
        StreakLedger ledger = read(account, peer);
        ledger.stop(now(account));
        persist(account, peer, ledger);
    }

    public static String token(int account, long peer) {
        int date = now(account);
        int offset = TimeZone.getDefault().getOffset(date * 1000L) / 60000;
        return StreakLedger.code(UserConfig.getInstance(account).getClientUserId(), peer, date, offset);
    }

    private static boolean valid(TLRPC.Message m, long peer) {
        return m instanceof TLRPC.TL_message && m.action == null && m.date > 0 &&
                m.peer_id != null && m.peer_id.user_id > 0 && MessageObject.getDialogId(m) == peer;
    }

    private static boolean handle(StreakLedger ledger, long self, long peer, TLRPC.Message m, int now) {
        if (ledger.active()) return ledger.record(m.out, m.date, now);
        return m.fwd_from == null && m.edit_date == 0 && ledger.offer(self, peer, m.out, m.date, now, m.message);
    }

    /** Ignore local echoes until an actual server acknowledgement arrives. */
    public static void confirmed(int account, long peer, TLRPC.Message m) {
        if (!DialogObject.isUserDialog(peer) || !PrimmGramSettings.areStreaksEnabled()
                || !m.out || !valid(m, peer) || m.date < PrimmGramSettings.streaksFrom()) return;
        if (!eligible(account, peer, MessagesController.getInstance(account).getUser(peer))) return;
        StreakLedger ledger = read(account, peer);
        if (handle(ledger, UserConfig.getInstance(account).getClientUserId(), peer, m, now(account))) {
            persist(account, peer, ledger);
        }
    }

    /** Updates as well as loaded history. Replays are safe, including reversed cache pages. */
    public static void observe(int account, long peer, List<MessageObject> messages) {
        if (!DialogObject.isUserDialog(peer) || messages == null || messages.isEmpty()
                || !PrimmGramSettings.areStreaksEnabled()) return;
        int from = PrimmGramSettings.streaksFrom();
        if (!eligible(account, peer, MessagesController.getInstance(account).getUser(peer))) return;
        long self = UserConfig.getInstance(account).getClientUserId();
        int now = now(account);
        StreakLedger ledger = read(account, peer);
        boolean changed = false;
        if (!ledger.active()) {
            // Pair first so earlier entries on a newest-first page are counted too.
            for (int i = messages.size() - 1; i >= 0 && !ledger.active(); i--) {
                MessageObject o = messages.get(i);
                if (o == null || o.scheduled || o.messageOwner == null || o.messageOwner.id <= 0 || o.messageOwner.date < from) continue;
                TLRPC.Message m = o.messageOwner;
                if (StreakLedger.hasCode(m.message) && valid(m, peer)) {
                    changed |= handle(ledger, self, peer, m, now);
                }
            }
        }
        if (ledger.active()) {
            for (int i = 0; i < messages.size(); i++) {
                MessageObject o = messages.get(i);
                if (o == null || o.scheduled || o.messageOwner == null || o.messageOwner.id <= 0 || o.messageOwner.date < from) continue;
                TLRPC.Message m = o.messageOwner;
                if (valid(m, peer)) changed |= ledger.record(m.out, m.date, now);
            }
        }
        if (changed) persist(account, peer, ledger);
    }
}

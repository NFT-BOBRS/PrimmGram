/* PrimmGram, GPL v2 or later */
package com.primmgram;

import android.content.SharedPreferences;

import org.telegram.messenger.UserConfig;

import java.util.ArrayList;
import java.util.HashSet;

/**
 * Mentions the mention button has already led to. Telegram's server is not told about some of them: with read
 * receipts off, and for voice and video messages that were not played yet. It goes on counting those, so without
 * this list the button would come back and lead to the same message again. Kept on the device, per account.
 */
public final class SeenMentions {
    private static final int MOST = 100;
    private static final String KEY = "primm.mentions.";

    private final HashSet<Integer> seen = new HashSet<>();
    private final int below;

    SeenMentions(String kept, int below) {
        seen.addAll(parse(kept));
        this.below = below;
    }

    public static SeenMentions of(int account, long dialogId, long topicId) {
        final SharedPreferences preferences = UserConfig.getInstance(account).getPreferences();
        return new SeenMentions(preferences.getString(KEY + dialogId, ""), preferences.getInt(KEY + dialogId + "." + topicId, 0));
    }

    /** Returns false if it was there already. */
    public boolean add(int id) {
        return !contains(id) && seen.add(id);
    }

    public boolean contains(int id) {
        return id > 0 && id <= below || seen.contains(id);
    }

    public boolean isEmpty() {
        return below == 0 && seen.isEmpty();
    }

    /** A condition on the column {@code mid} that leaves these messages out. */
    public String sql() {
        final StringBuilder sql = new StringBuilder();
        if (below > 0) sql.append(" AND mid > ").append(below);
        if (!seen.isEmpty()) {
            sql.append(" AND mid NOT IN (");
            String comma = "";
            for (int id : seen) {
                sql.append(comma).append(id);
                comma = ",";
            }
            sql.append(")");
        }
        return sql.toString();
    }

    /** Remembers one message after the chat is closed. */
    public static void keep(int account, long dialogId, int id) {
        final SharedPreferences preferences = UserConfig.getInstance(account).getPreferences();
        final String was = preferences.getString(KEY + dialogId, ""), now = with(was, id);
        if (!now.equals(was)) preferences.edit().putString(KEY + dialogId, now).apply();
    }

    /** All mentions up to the message {@code id} were marked as read. */
    public static void keepAll(int account, long dialogId, long topicId, int id) {
        UserConfig.getInstance(account).getPreferences().edit().putInt(KEY + dialogId + "." + topicId, id).apply();
    }

    public static boolean kept(int account, long dialogId, int id) {
        return parse(UserConfig.getInstance(account).getPreferences().getString(KEY + dialogId, "")).contains(id);
    }

    static ArrayList<Integer> parse(String kept) {
        final ArrayList<Integer> ids = new ArrayList<>();
        for (String id : kept.split(",")) {
            try {
                if (!id.isEmpty()) ids.add(Integer.parseInt(id));
            } catch (NumberFormatException ignore) {
            }
        }
        return ids;
    }

    /** The newest {@link #MOST} stay. */
    static String with(String kept, int id) {
        final ArrayList<Integer> ids = parse(kept);
        if (ids.contains(id)) return kept;
        ids.add(id);
        final StringBuilder now = new StringBuilder();
        for (int i = Math.max(0, ids.size() - MOST); i < ids.size(); i++) {
            if (now.length() > 0) now.append(',');
            now.append(ids.get(i));
        }
        return now.toString();
    }
}

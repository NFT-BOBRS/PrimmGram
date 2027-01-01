/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.LongSparseArray;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Cells.Messages.ChatItemType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Folds messages of groups and channels into one line. They stay on the server, in the storage and in the unread counts,
 * and open on a tap. Telegram's own sponsored messages are never touched: its terms for clients forbid that.
 */
public final class MessageFilter {
    /** The state of {@link MessageObject#primmFiltered}. */
    public static final int SHOWN = 0, FOLDED = 1, FOLLOWER = 2;

    private MessageFilter() {}

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("primmgram", Context.MODE_PRIVATE);
    }

    public static boolean ads() {
        return prefs().getBoolean("filter_ads", false);
    }

    public static void setAds(boolean on) {
        prefs().edit().putBoolean("filter_ads", on).apply();
    }

    public static ArrayList<String> words() {
        return FilterWords.parse(prefs().getString("filter_words", ""));
    }

    public static void setWords(List<String> words) {
        prefs().edit().putString("filter_words", FilterWords.write(words)).apply();
    }

    private static boolean matches(MessageObject message, boolean ads, List<String> words) {
        final TLRPC.Message owner = message.messageOwner;
        if (owner == null || owner.action != null || owner.out || message.getDialogId() >= 0 || message.isSponsored()
                || owner.message == null || owner.message.isEmpty()) return false;
        if (FilterWords.has(owner.message, words)) return true;
        if (!ads) return false;
        final ArrayList<String> links = new ArrayList<>();
        if (owner.entities != null) for (TLRPC.MessageEntity entity : owner.entities) if (entity.url != null) links.add(entity.url);
        return FilterWords.isAd(owner.message, links);
    }

    /** Messages that may notify, without the ones the filter folds. */
    public static ArrayList<MessageObject> notifying(ArrayList<MessageObject> messages) {
        final boolean ads = ads();
        final ArrayList<String> words = words();
        if (messages == null || !ads && words.isEmpty()) return messages;
        final ArrayList<MessageObject> kept = new ArrayList<>(messages.size());
        // A mention or a reply to the person is worth a notification in any case.
        for (MessageObject message : messages) if (message.messageOwner != null && message.messageOwner.mentioned || !matches(message, ads, words)) kept.add(message);
        return kept;
    }

    /** What is folded and what was opened in one open chat. */
    public static final class Session {
        private final Set<Integer> opened = new HashSet<>();
        private final LongSparseArray<ArrayList<MessageObject>> albums = new LongSparseArray<>();
        private final LongSparseArray<Long> openedAlbums = new LongSparseArray<>();
        private final boolean ads = ads();
        private final ArrayList<String> words = words();

        public void apply(List<MessageObject> messages) {
            if (!ads && words.isEmpty()) return;
            for (MessageObject message : messages) {
                if (message.primmFiltered != SHOWN || opened.contains(message.getId()) || !matches(message, ads, words)) continue;
                final long album = message.messageOwner.grouped_id;
                if (album != 0) {
                    if (openedAlbums.get(album) != null) continue;
                    ArrayList<MessageObject> members = albums.get(album);
                    if (members != null) {
                        fold(message, FOLLOWER);
                        members.add(message);
                        continue;
                    }
                    albums.put(album, members = new ArrayList<>());
                    message.primmAlbum = album;
                }
                fold(message, FOLDED);
            }
            if (albums.size() == 0) return;
            // The other pictures of an album go under the line of the one with the text.
            for (MessageObject message : messages) {
                if (message.primmFiltered != SHOWN || message.messageOwner == null || message.messageOwner.grouped_id == 0) continue;
                final ArrayList<MessageObject> members = albums.get(message.messageOwner.grouped_id);
                if (members == null || opened.contains(message.getId())) continue;
                fold(message, FOLLOWER);
                members.add(message);
            }
        }

        private static void fold(MessageObject message, int state) {
            message.primmFiltered = state;
            message.setType();
        }

        /** Keeps the line when the folded message comes anew, for example after an edit. */
        public void carry(MessageObject old, MessageObject fresh) {
            if (old == null || old.primmFiltered == SHOWN || fresh.primmFiltered != SHOWN) return;
            fresh.primmAlbum = old.primmAlbum;
            fold(fresh, old.primmFiltered);
        }

        /** Everything behind the line, newest first, ready to be shown. */
        public ArrayList<MessageObject> open(MessageObject line) {
            final ArrayList<MessageObject> all = new ArrayList<>();
            all.add(line);
            if (line.primmAlbum != 0) {
                final ArrayList<MessageObject> members = albums.get(line.primmAlbum);
                if (members != null) all.addAll(members);
                albums.remove(line.primmAlbum);
                openedAlbums.put(line.primmAlbum, line.primmAlbum);
            }
            for (MessageObject message : all) {
                opened.add(message.getId());
                message.primmFiltered = SHOWN;
                message.contentType = ChatItemType.MESSAGE;
                if (line.primmAlbum != 0) message.messageOwner.grouped_id = line.primmAlbum;
                message.setType();
                message.resetLayout();
            }
            Collections.sort(all, (a, b) -> Integer.compare(b.getId(), a.getId()));
            return all;
        }
    }
}

/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

/**
 * Messages that Telegram's server sent as “unsupported”, without their content. The app keeps that
 * answer in its cache, so it is asked for again: once by itself, and whenever the user wants.
 */
public final class UnsupportedMessages {
    private static final String[] OFFICIAL = {"org.telegram.messenger", "org.telegram.messenger.web", "org.thunderdog.challegram"};
    private static final int BATCH = 100;

    private static final HashSet<String> asked = new HashSet<>();
    private static final HashMap<String, ArrayList<Integer>> queue = new HashMap<>();
    private static boolean scheduled;

    private UnsupportedMessages() {}

    /** Only messages with a server id in an ordinary chat can be requested. */
    static boolean canAsk(int id, long dialogId, boolean scheduled) {
        return id > 0 && !scheduled && dialogId != 0 && !DialogObject.isEncryptedDialog(dialogId);
    }

    private static boolean canAsk(MessageObject message) {
        return message != null && canAsk(message.getId(), message.getDialogId(), message.scheduled);
    }

    /** Asks for a shown message once per start of the app; neighbours go in one request. */
    public static void askOnce(MessageObject message) {
        if (!canAsk(message) || !message.isUnsupported()) return;
        final String chat = message.currentAccount + ":" + message.getDialogId();
        if (!asked.add(chat + ":" + message.getId())) return;
        ArrayList<Integer> ids = queue.get(chat);
        if (ids == null) queue.put(chat, ids = new ArrayList<>());
        ids.add(message.getId());
        if (scheduled) return;
        scheduled = true;
        AndroidUtilities.runOnUIThread(UnsupportedMessages::flush, 300);
    }

    private static void flush() {
        scheduled = false;
        for (Map.Entry<String, ArrayList<Integer>> entry : queue.entrySet()) {
            final String[] chat = entry.getKey().split(":");
            final ArrayList<Integer> ids = entry.getValue();
            for (int from = 0; from < ids.size(); from += BATCH) {
                MessagesController.getInstance(Integer.parseInt(chat[0])).reloadMessages(
                        new ArrayList<>(ids.subList(from, Math.min(ids.size(), from + BATCH))), Long.parseLong(chat[1]), 0, null);
            }
        }
        queue.clear();
    }

    /** The button of an unsupported message or of an unsupported part of one. */
    public static void press(BaseFragment fragment, MessageObject message) {
        if (fragment == null || fragment.getParentActivity() == null) return;
        if (!canAsk(message) || !message.isUnsupported()) {
            explain(fragment, message);
            return;
        }
        final int id = message.getId();
        final AlertDialog progress = new AlertDialog(fragment.getParentActivity(), AlertDialog.ALERT_TYPE_SPINNER);
        progress.showDelayed(250);
        MessagesController.getInstance(message.currentAccount).reloadMessages(
                new ArrayList<>(Collections.singletonList(id)), message.getDialogId(), 0, result -> {
            progress.dismiss();
            if (fragment.getParentActivity() == null) return;
            if (result == null) {
                BulletinFactory.of(fragment).createErrorBulletin(getString(R.string.PgUnsupportedFailed)).show();
                return;
            }
            for (MessageObject fresh : result) {
                if (fresh.getId() == id) {
                    if (fresh.isUnsupported()) explain(fragment, fresh);
                    return;
                }
            }
            BulletinFactory.of(fragment).createErrorBulletin(getString(R.string.PgUnsupportedGone)).show();
        });
    }

    /** For places where the message cannot be opened elsewhere, such as the log of admin actions. */
    public static void explain(BaseFragment fragment, MessageObject message) {
        if (fragment == null || fragment.getParentActivity() == null) return;
        final AlertDialog.Builder dialog = new AlertDialog.Builder(fragment.getParentActivity(), fragment.getResourceProvider())
                .setTitle(getString(R.string.PgUnsupportedTitle))
                .setMessage(getString(R.string.PgUnsupportedInfo));
        if (canAsk(message)) {
            final String link = link(message.getDialogId(), message.getId());
            dialog.setPositiveButton(getString(R.string.PgUnsupportedOpen), (d, w) -> {
                if (!open(fragment.getParentActivity(), link)) {
                    BulletinFactory.of(fragment).createErrorBulletin(getString(R.string.PgUnsupportedNoApp)).show();
                }
            });
            dialog.setNegativeButton(getString(R.string.Close), null);
        } else {
            dialog.setPositiveButton(getString(R.string.Close), null);
        }
        fragment.showDialog(dialog.create());
    }

    static String link(long dialogId, int id) {
        return "tg://openmessage?" + (dialogId > 0 ? "user_id=" + dialogId : "chat_id=" + -dialogId) + "&message_id=" + id;
    }

    private static boolean open(Activity activity, String link) {
        if (activity == null) return false;
        for (String app : OFFICIAL) {
            try {
                activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)).setPackage(app));
                return true;
            } catch (ActivityNotFoundException | SecurityException ignore) {
                // Not installed: try the next one.
            }
        }
        return false;
    }
}

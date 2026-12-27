/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import static org.telegram.messenger.LocaleController.getString;

import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/** What the message says about itself: the exact time, the numbers and the file. */
public final class MessageDetails {
    private MessageDetails() {}

    public static void show(BaseFragment fragment, MessageObject message) {
        if (fragment.getParentActivity() == null || message == null || message.messageOwner == null) return;
        final ArrayList<String[]> lines = lines(message);
        final SpannableStringBuilder text = new SpannableStringBuilder();
        final StringBuilder plain = new StringBuilder();
        for (String[] line : lines) {
            if (text.length() > 0) {
                text.append("\n");
                plain.append("\n");
            }
            final int from = text.length();
            text.append(line[0]).append("  ");
            text.setSpan(new ForegroundColorSpan(fragment.getThemedColor(Theme.key_dialogTextGray3)), from, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            text.append(line[1]);
            plain.append(line[0]).append(": ").append(line[1]);
        }
        fragment.showDialog(new AlertDialog.Builder(fragment.getParentActivity(), fragment.getResourceProvider())
                .setTitle(getString(R.string.PgDetails)).setMessage(text)
                .setPositiveButton(getString(R.string.Close), null)
                .setNegativeButton(getString(R.string.Copy), (dialog, which) -> {
                    AndroidUtilities.addToClipboard(plain);
                    BulletinFactory.of(fragment).createCopyBulletin(getString(R.string.TextCopied)).show();
                }).create());
    }

    private static void add(ArrayList<String[]> lines, int name, String value) {
        if (!TextUtils.isEmpty(value)) lines.add(new String[]{getString(name), value});
    }

    private static String time(int seconds) {
        return new SimpleDateFormat("d MMMM yyyy, HH:mm:ss", Locale.getDefault()).format(new Date(seconds * 1000L));
    }

    private static ArrayList<String[]> lines(MessageObject message) {
        final ArrayList<String[]> lines = new ArrayList<>();
        final TLRPC.Message owner = message.messageOwner;
        add(lines, R.string.PgDetailsSent, time(owner.date));
        if (owner.edit_date != 0 && !owner.edit_hide) add(lines, R.string.PgDetailsEdited, time(owner.edit_date));
        if (owner.fwd_from != null && owner.fwd_from.date != 0) add(lines, R.string.PgDetailsOriginal, time(owner.fwd_from.date));
        if (message.getId() > 0) add(lines, R.string.PgDetailsId, String.valueOf(message.getId()));
        if (owner.from_id != null) add(lines, R.string.PgDetailsFrom, String.valueOf(DialogObject.getPeerDialogId(owner.from_id)));
        if (!DialogObject.isEncryptedDialog(message.getDialogId())) add(lines, R.string.PgDetailsChat, String.valueOf(message.getDialogId()));
        if (owner.views > 0) add(lines, R.string.PgDetailsViews, String.format(Locale.getDefault(), "%,d", owner.views));
        if (owner.forwards > 0) add(lines, R.string.PgDetailsForwards, String.format(Locale.getDefault(), "%,d", owner.forwards));
        file(lines, message);
        return lines;
    }

    private static void file(ArrayList<String[]> lines, MessageObject message) {
        final TLRPC.MessageMedia media = MessageObject.getMedia(message.messageOwner);
        if (media instanceof TLRPC.TL_messageMediaPhoto && media.photo != null && media.photo.sizes != null) {
            final TLRPC.PhotoSize size = FileLoader.getClosestPhotoSizeWithSize(media.photo.sizes, Integer.MAX_VALUE);
            if (size != null) {
                if (size.size > 0) add(lines, R.string.PgDetailsSize, AndroidUtilities.formatFileSize(size.size));
                if (size.w > 0) add(lines, R.string.PgDetailsFrame, size.w + " × " + size.h);
            }
            return;
        }
        final TLRPC.Document document = message.getDocument();
        if (document == null) return;
        add(lines, R.string.PgDetailsFile, FileLoader.getDocumentFileName(document));
        if (document.size > 0) add(lines, R.string.PgDetailsSize, AndroidUtilities.formatFileSize(document.size));
        add(lines, R.string.PgDetailsType, document.mime_type);
        double length = 0;
        int width = 0, height = 0;
        for (TLRPC.DocumentAttribute attribute : document.attributes) {
            if (attribute.duration > 0) length = attribute.duration;
            if (attribute.w > 0) {
                width = attribute.w;
                height = attribute.h;
            }
        }
        if (width > 0) add(lines, R.string.PgDetailsFrame, width + " × " + height);
        if (length > 0) {
            add(lines, R.string.PgDetailsLength, AndroidUtilities.formatLongDuration((int) Math.round(length)));
            if (document.size > 0) add(lines, R.string.PgDetailsRate, Math.round(document.size * 8 / length / 1000) + " kbit/s");
        }
    }
}

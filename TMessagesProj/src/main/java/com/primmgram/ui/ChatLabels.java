/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;


import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.style.CharacterStyle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.graphics.ColorUtils;

import com.primmgram.design.NamePalette;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

public final class ChatLabels {
    private ChatLabels() {}
    private static final String[] ICONS = {"", "♥︎", "★", "⚡︎", "◆"};

    public static int style(int account, long peer) {
        if (peer <= 0) return 0;
        TLRPC.UserFull full = MessagesController.getInstance(account).getUserFull(peer);
        return full == null ? 0 : NamePalette.style(full.about);
    }

    private static final class Ink extends CharacterStyle {
        final int choice;
        Ink(int choice) { this.choice = choice; }
        @Override public void updateDrawState(TextPaint paint) {
            paint.setColor(ColorUtils.setAlphaComponent(NamePalette.color(0, choice, Theme.isCurrentThemeDark()), paint.getAlpha()));
        }
    }

    public static CharSequence decorate(CharSequence name, int style) {
        if (style == 0 || TextUtils.isEmpty(name)) return name;
        SpannableStringBuilder result = new SpannableStringBuilder(name);
        if (style % 10 != 0) result.append(" ").append(ICONS[style % 10]);
        if (style >= 10) result.setSpan(new Ink(style / 10), 0, result.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return result;
    }

    public static CharSequence fit(CharSequence name, TextPaint paint, int width, int style) {
        if (style % 10 == 0 || TextUtils.isEmpty(name)) return name;
        String suffix = " " + ICONS[style % 10];
        float available = width - paint.measureText(suffix);
        if (available < paint.getTextSize()*2) return name;
        CharSequence base = name.subSequence(0,name.length()-suffix.length());
        CharSequence cut = TextUtils.ellipsize(base, paint, available, TextUtils.TruncateAt.END);
        if (cut.length() == base.length()) return name;
        SpannableStringBuilder fitted = new SpannableStringBuilder(cut);
        fitted.append(suffix);
        if (style >= 10) fitted.setSpan(new Ink(style/10), cut.length(), fitted.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return fitted;
    }

    private static TextView line(LinearLayout parent, int size, int color) {
        TextView t = new TextView(parent.getContext());
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(dp(3), dp(6), dp(3), dp(6));
        parent.addView(t, -1, -2);
        return t;
    }

    // Only stages a draft in the account owner's profile editor. Never sends a request.
    public static void edit(BaseFragment owner, String name, String bio, int limit, Utilities.Callback<String> stage) {
        Context ctx = owner.getParentActivity();
        if (ctx == null) return;
        int initial = NamePalette.style(bio);
        int[] pick = {initial / 10, initial % 10};
        int ink = Theme.getColor(Theme.key_dialogTextBlack);
        int gray = Theme.getColor(Theme.key_dialogTextGray);
        boolean dark = Theme.isCurrentThemeDark();
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), 0, dp(18), dp(4));
        TextView preview = line(box, 22, ink);
        preview.setGravity(Gravity.CENTER);
        preview.setTypeface(Typeface.DEFAULT_BOLD);
        preview.setMaxLines(2);
        preview.setEllipsize(TextUtils.TruncateAt.END);
        int[][] labels = {
            {R.string.PrimmDefault, R.string.PrimmInkViolet, R.string.PrimmInkBlue, R.string.PrimmInkMint,
                R.string.PrimmInkGold, R.string.PrimmInkRose, R.string.PrimmInkBerry},
            {R.string.PrimmNone, R.string.PrimmHeart, R.string.PrimmStar, R.string.PrimmBolt, R.string.PrimmGem}
        };
        TextView[][] buttons = {new TextView[7], new TextView[5]};
        for (int r = 0; r < 2; r++) {
            LinearLayout row = new LinearLayout(ctx);
            box.addView(row, -1, -2);
            for (int i=0; i<buttons[r].length; i++) {
                TextView item = buttons[r][i] = new TextView(ctx);
                item.setGravity(Gravity.CENTER);
                item.setTextSize(r == 0 ? 16 : 22);
                item.setTypeface(Typeface.DEFAULT_BOLD);
                item.setContentDescription(getString(labels[r][i]));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(46), 1f);
                lp.setMargins(dp(2),dp(4),dp(2),dp(4));
                row.addView(item,lp);
            }
        }
        TextView counter = line(box, 13, gray);
        TextView about = line(box, 16, ink);
        TextView hint = line(box, 13, gray);
        hint.setText(getString(R.string.PrimmNotice));
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle(getString(R.string.PrimmLabels));
        b.setView(box);
        b.setNegativeButton(getString(R.string.Cancel), null);
        b.setPositiveButton(getString(R.string.PrimmStage), (d, i) -> {
            String draft = NamePalette.withStyle(bio,pick[0],pick[1]);
            if (draft.codePointCount(0,draft.length()) <= limit) stage.run(draft);
        });
        AlertDialog dialog = b.create();
        Runnable refresh = () -> {
            int accent = pick[0] == 0 ? ink : NamePalette.color(0,pick[0],dark);
            preview.setText(decorate(name, pick[0]*10 + pick[1]));
            for (int r=0; r<2; r++) for (int i=0; i<buttons[r].length; i++) {
                boolean selected = pick[r] == i;
                TextView item = buttons[r][i];
                item.setSelected(selected);
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(selected ? 22 : 13));
                if (r == 0 && i > 0) {
                    bg.setColor(NamePalette.color(0,i,dark));
                    item.setTextColor(dark ? 0xff15141a : 0xffffffff);
                    item.setText(selected ? "✓" : "");
                } else {
                    bg.setColor(ColorUtils.setAlphaComponent(accent,selected ? 38 : 14));
                    if (selected) bg.setStroke(dp(2),accent);
                    item.setTextColor(r == 0 ? ink : accent);
                    item.setText(r == 0 ? "A" : i == 0 ? "×" : ICONS[i]);
                }
                item.setBackground(bg);
            }
            String draft = NamePalette.withStyle(bio,pick[0],pick[1]);
            int used = draft.codePointCount(0,draft.length());
            about.setText(draft);
            counter.setText(getString(used > limit ? R.string.PrimmTooLong : R.string.PrimmPreview) + "  " + used + "/" + limit);
            counter.setTextColor(used > limit ? NamePalette.color(0,5,dark) : gray);
            android.view.View apply = dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE);
            if (apply != null) {
                apply.setEnabled(used <= limit);
                apply.setAlpha(used <= limit ? 1f : .4f);
            }
        };
        for (int r=0; r<2; r++) for (int i=0; i<buttons[r].length; i++) {
            final int row = r, index = i;
            buttons[r][i].setOnClickListener(v -> { pick[row] = index; refresh.run(); });
        }
        owner.showDialog(dialog);
        refresh.run();
    }
}

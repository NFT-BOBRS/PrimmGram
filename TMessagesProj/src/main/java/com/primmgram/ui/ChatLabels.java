/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputFilter;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.style.CharacterStyle;
import android.text.style.ReplacementSpan;
import android.view.Gravity;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;
import com.primmgram.PrimmGramSettings;
import com.primmgram.design.NamePalette;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

/** Local visual aliases only. Never change a Telegram user, title, message or verification marker. */
public final class ChatLabels {
    private ChatLabels() {}
    public static final int PERSON = 0, GROUP = 1, CHANNEL = 2, SAVED = 3;
    private static int revision;
    public static int revision() { return revision; }

    public static void changed() {
        revision++;
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.primmAppearanceChanged);
    }

    private static String key(int account, long peer) {
        return "primm.label." + UserConfig.getInstance(account).getClientUserId() + "." + peer;
    }

    private static final class Ink extends CharacterStyle {
        final long peer;
        final int choice;
        Ink(long peer, int choice) { this.peer = peer; this.choice = choice; }
        @Override public void updateDrawState(TextPaint paint) {
            paint.setColor(ColorUtils.setAlphaComponent(NamePalette.color(peer, choice, Theme.isCurrentThemeDark()), paint.getAlpha()));
        }
    }

    private static final class Badge extends ReplacementSpan {
        final long peer;
        final int choice;
        final String text;
        final TextPaint label = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        Badge(long peer, int choice, String text) {
            this.peer = peer;
            this.choice = choice;
            label.setTypeface(AndroidUtilities.bold());
            label.setTextSize(dp(10.5f));
            this.text = TextUtils.ellipsize(text, label, dp(76), TextUtils.TruncateAt.END).toString();
        }
        @Override public int getSize(Paint paint, CharSequence s, int start, int end, Paint.FontMetricsInt fm) {
            if (fm != null) paint.getFontMetricsInt(fm);
            return dp(16) + (int) Math.ceil(label.measureText(text));
        }
        @Override public void draw(Canvas canvas, CharSequence s, int start, int end, float x, int top,
                                   int y, int bottom, Paint paint) {
            int color = NamePalette.color(peer, choice, Theme.isCurrentThemeDark());
            float middle = y + (paint.ascent() + paint.descent()) * .5f;
            float left = x + dp(4), right = x + getSize(paint, s, start, end, null) - dp(2);
            label.setColor(ColorUtils.setAlphaComponent(color, paint.getAlpha() * 31 / 255));
            canvas.drawRoundRect(left, middle-dp(8), right, middle+dp(8), dp(6), dp(6), label);
            label.setColor(ColorUtils.setAlphaComponent(color, paint.getAlpha()));
            label.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(text, (left+right)*.5f, middle-(label.ascent()+label.descent())*.5f, label);
        }
    }

    public static CharSequence decorate(int account, long peer, CharSequence name, int kind) {
        if (peer == 0 || TextUtils.isEmpty(name)) return name;
        boolean colors = PrimmGramSettings.coloredNames(), tags = PrimmGramSettings.chatBadges();
        if (!colors && !tags) return name;
        SharedPreferences prefs = UserConfig.getInstance(account).getPreferences();
        String k = key(account, peer);
        int choice = prefs.getInt(k + ".ink", 0);
        String tag = tags ? prefs.getString(k + ".tag", "") : "";
        boolean star = tags && prefs.getBoolean(k + ".star", false);
        if (tags && tag.isEmpty()) {
            if (kind == GROUP) tag = getString(R.string.PrimmBadgeGroup);
            if (kind == CHANNEL) tag = getString(R.string.PrimmBadgeChannel);
            if (kind == SAVED) tag = getString(R.string.PrimmBadgeSaved);
        }
        if (star) tag = tag.isEmpty() ? "★" : "★ " + tag;
        SpannableStringBuilder out = new SpannableStringBuilder(name);
        if (colors) out.setSpan(new Ink(peer, choice), 0, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (!tag.isEmpty()) {
            int index = out.length();
            out.append('\ufffc');
            out.setSpan(new Badge(peer, choice, tag), index, index + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return out;
    }

    /** Reserve space for the entire label on a narrow row, never part of a chip. */
    public static CharSequence fit(CharSequence name, TextPaint paint, int available) {
        if (!(name instanceof Spanned) || name.length() < 2 || name.charAt(name.length()-1) != '\ufffc') return name;
        Spanned styled = (Spanned) name;
        int end = name.length() - 1;
        Badge[] chips = styled.getSpans(end, end+1, Badge.class);
        if (chips.length != 1) return name;
        int room = available - chips[0].getSize(paint, name, end, end+1, null) - dp(2);
        CharSequence title = name.subSequence(0, end);
        if (room < dp(72)) return title;
        return TextUtils.concat(TextUtils.ellipsize(title, paint, room, TextUtils.TruncateAt.END),
                name.subSequence(end, end+1));
    }

    public static void edit(BaseFragment owner, int account, long peer) {
        Context ctx = owner.getParentActivity();
        if (ctx == null || peer == 0) return;
        SharedPreferences prefs = UserConfig.getInstance(account).getPreferences();
        String k = key(account, peer);
        int[] choice = {prefs.getInt(k + ".ink", 0)};
        int ink = Theme.getColor(Theme.key_dialogTextBlack);
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(4), dp(20), dp(4));
        LinearLayout strip = new LinearLayout(ctx);
        int[] titles = {R.string.PrimmBadgeAuto, R.string.PrimmInkViolet, R.string.PrimmInkBlue, R.string.PrimmInkMint,
                R.string.PrimmInkGold, R.string.PrimmInkRose, R.string.PrimmInkBerry};
        TextView[] swatches = new TextView[titles.length];
        Runnable refresh = () -> {
            for (int i=0; i<swatches.length; i++) {
                TextView item = swatches[i];
                item.setSelected(choice[0] == i);
                item.setText(i == 0 ? getString(titles[0]) : choice[0] == i ? "✓" : "");
                item.setAlpha(i == 0 && choice[0] != 0 ? .52f : 1f);
            }
        };
        for (int i=0; i<swatches.length; i++) {
            final int index = i;
            TextView item = swatches[i] = new TextView(ctx);
            item.setGravity(Gravity.CENTER);
            item.setTypeface(Typeface.DEFAULT_BOLD);
            item.setTextSize(i == 0 ? 11 : 18);
            item.setSingleLine();
            item.setContentDescription(getString(titles[i]));
            item.setTextColor(Theme.isCurrentThemeDark() ? 0xff17151b : 0xffffffff);
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(14));
            bg.setColor(NamePalette.color(peer, i, Theme.isCurrentThemeDark()));
            item.setBackground(bg);
            item.setOnClickListener(v -> { choice[0] = index; refresh.run(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(40), i == 0 ? 1.6f : 1f);
            lp.setMargins(dp(2), dp(2), dp(2), dp(2));
            strip.addView(item, lp);
        }
        refresh.run();
        box.addView(strip, -1, -2);
        EditText tag = new EditText(ctx);
        tag.setSingleLine(true);
        tag.setFilters(new InputFilter[]{new InputFilter.LengthFilter(12)});
        tag.setHint(getString(R.string.PrimmBadgeHint));
        tag.setTextSize(16);
        tag.setTextColor(ink);
        tag.setHintTextColor(Theme.getColor(Theme.key_dialogTextGray));
        tag.setText(prefs.getString(k + ".tag", ""));
        box.addView(tag, -1, dp(56));
        CheckBox star = new CheckBox(ctx);
        star.setText(getString(R.string.PrimmBadgeFav));
        star.setTextColor(ink);
        star.setChecked(prefs.getBoolean(k + ".star", false));
        box.addView(star, -1, dp(48));
        TextView hint = new TextView(ctx);
        hint.setTextSize(13);
        hint.setTextColor(Theme.getColor(Theme.key_dialogTextGray));
        hint.setText(getString(R.string.PrimmBadgeLocal));
        box.addView(hint, -1, -2);
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle(getString(R.string.PrimmLabels));
        b.setView(box);
        b.setPositiveButton(getString(R.string.PrimmBadgeSave), (d, i) -> {
            prefs.edit().putInt(k + ".ink", choice[0]).putBoolean(k + ".star", star.isChecked())
                    .putString(k + ".tag", NamePalette.clean(tag.getText().toString())).apply();
            changed();
        });
        b.setNegativeButton(getString(R.string.Cancel), null);
        b.setNeutralButton(getString(R.string.PrimmBadgeReset), (d, i) -> {
            prefs.edit().remove(k + ".ink").remove(k + ".star").remove(k + ".tag").apply();
            changed();
        });
        owner.showDialog(b.create());
    }
}

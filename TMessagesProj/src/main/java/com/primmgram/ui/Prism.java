/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.CharacterStyle;
import android.text.style.ReplacementSpan;
import androidx.core.graphics.ColorUtils;
import com.primmgram.PrimmGramSettings;
import com.primmgram.PrimmGramStrings;
import com.primmgram.design.DesignEngine;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;


/** A folded prism, drawn at text size in the title and at display size on the mod's card. */
public final class Prism extends ReplacementSpan {
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path body = new Path(), fold = new Path(), base = new Path();

    public Prism() {
        body.moveTo(43, 12);
        body.quadTo(50, 0, 57, 12);
        body.lineTo(97, 80);
        body.quadTo(104, 93, 89, 93);
        body.lineTo(11, 93);
        body.quadTo(-4, 93, 3, 80);
        body.close();
        fold.moveTo(57, 12);
        fold.lineTo(97, 80);
        fold.quadTo(104, 93, 89, 93);
        fold.lineTo(50, 50);
        fold.close();
        base.moveTo(11, 93);
        base.lineTo(50, 50);
        base.lineTo(89, 93);
        base.close();
    }

    void mark(Canvas c, float left, float top, float size, int primary, int accent, int highlight) {
        if (DesignEngine.isPixel()) {
            PixelArt.mark(c,ink,left,top,size,primary,accent,highlight);
            return;
        }
        if (DesignEngine.isNothing()) {
            DotArt.mark(c, ink, left, top, size, primary);
            return;
        }
        int save = c.save();
        c.translate(left, top);
        c.scale(size / 100f, size / 100f);
        ink.setColor(primary);
        c.drawPath(body, ink);
        ink.setColor(accent);
        c.drawPath(fold, ink);
        ink.setColor(highlight);
        c.drawPath(base, ink);
        c.restoreToCount(save);
    }

    private static int accent() {
        return Theme.getColor(Theme.key_windowBackgroundWhiteBlueText);
    }

    public static CharSequence title() {
        String brand = PrimmGramStrings.chatsTitle();
        if (!DesignEngine.isMaterial() || !PrimmGramSettings.isBrandTitleEnabled()) return brand;
        SpannableString label = new SpannableString("\u00a0" + brand);
        label.setSpan(new Prism(), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (brand.endsWith("Gram")) {
            label.setSpan(new CharacterStyle() {
                @Override public void updateDrawState(TextPaint paint) {
                    int a = paint.getAlpha();
                    paint.setColor(accent());
                    paint.setAlpha(a);
                }
            }, label.length() - 4, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return label;
    }

    @Override public int getSize(Paint paint, CharSequence text, int start, int end, Paint.FontMetricsInt fm) {
        if (fm != null) paint.getFontMetricsInt(fm);
        return Math.round(paint.getTextSize() * 1.32f);
    }

    @Override public void draw(Canvas canvas, CharSequence text, int start, int end, float x,
                               int top, int y, int bottom, Paint paint) {
        float size = paint.getTextSize();
        int color = ColorUtils.setAlphaComponent(accent(), paint.getAlpha());
        float center = y + (paint.ascent() + paint.descent()) * .5f;
        mark(canvas, x, center - size * .5f, size, color,
                ColorUtils.blendARGB(color, paint.getColor(), .38f),
                ColorUtils.blendARGB(color, ColorUtils.setAlphaComponent(0xffffffff, paint.getAlpha()), .38f));
    }
}

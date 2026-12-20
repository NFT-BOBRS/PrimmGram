/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.style.CharacterStyle;
import android.text.style.ReplacementSpan;
import android.view.View;
import androidx.core.graphics.ColorUtils;
import com.primmgram.PrimmGramSettings;
import com.primmgram.PrimmGramStrings;
import com.primmgram.design.DesignEngine;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.ui.ActionBar.Theme;

import static org.telegram.messenger.AndroidUtilities.dp;

/** A folded prism, drawn at text size in the title and at display size on the colour picker. */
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

    private void mark(Canvas c, float left, float top, float size, int primary, int accent, int highlight) {
        if (DesignEngine.isPixel()) {
            PixelArt.mark(c,ink,left,top,size,primary,accent,highlight);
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

    /** The card doubles as a live colour preview and the button opening the existing picker. */
    public static final class PaletteCard extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint title = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint action = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final Prism prism = new Prism();
        private final String heading;
        private String label;
        private final Path clip = new Path();
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private CharSequence fitted;
        private int cachedWidth, cachedBase, cachedTint;
        private LinearGradient sky;
        private boolean pixel;

        public PaletteCard(Context context, String heading, String actionText) {
            super(context);
            this.heading = heading;
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeWidth(AndroidUtilities.dpf2(1.2f));
            setAction(actionText);
            setFocusable(true);
            title.setTextSize(dp(24));
            title.setTypeface(AndroidUtilities.bold());
            action.setTypeface(AndroidUtilities.bold());
            action.setTextSize(dp(14));
        }

        @Override public CharSequence getAccessibilityClassName() { return android.widget.Button.class.getName(); }

        public void setAction(String text) {
            if (TextUtils.equals(text, label)) return;
            label = text;
            setContentDescription(heading + ", " + label);
            if (getWidth() > 0) fit(getWidth());
            invalidate();
        }

        @Override protected void drawableStateChanged() {
            super.drawableStateChanged();
            invalidate();
        }

        @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            clip.reset();
            clip.addRoundRect(dp(12), dp(6), w - dp(12), h - dp(6), dp(26), dp(26), Path.Direction.CW);
            fit(w);
        }

        private void fit(int w) {
            float room = Math.max(1, w - dp(w < dp(310) ? 64 : 142));
            title.setTextSize(dp(24));
            title.setTextSize(Math.min(dp(24), dp(24) * room / title.measureText(heading)));
            fitted = TextUtils.ellipsize(label, action, Math.max(1f, room - dp(40)), TextUtils.TruncateAt.END);
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            boolean rtl = LocaleController.isRTL;
            if (pixel != DesignEngine.isPixel()) {
                pixel = DesignEngine.isPixel();
                title.setTypeface(PixelArt.heading());
                action.setTypeface(PixelArt.heading());
                fit(w);
            }
            int tint = accent();
            int bg = Theme.getColor(Theme.key_windowBackgroundWhite);
            int ink = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
            boolean dark = Theme.isCurrentThemeDark();
            if (sky == null || w != cachedWidth || bg != cachedBase || tint != cachedTint) {
                cachedWidth = w;
                cachedBase = bg;
                cachedTint = tint;
                sky = new LinearGradient(0, 0, w, h, ColorUtils.blendARGB(bg, tint, .09f),
                        ColorUtils.blendARGB(bg, tint, dark ? .27f : .24f), Shader.TileMode.CLAMP);
            }
            int save = c.save();
            if (rtl) c.scale(-1, 1, w * .5f, h * .5f);
            if (pixel) {
                paint.setColor(ColorUtils.blendARGB(bg,tint,.15f));
                PixelArt.box(c,paint,dp(12),dp(6),w-dp(12),h-dp(6),dp(5));
                PixelArt.bevel(c,paint,dp(12),dp(6),w-dp(12),h-dp(6),220,isPressed());
                if (w >= dp(310)) PixelArt.mark(c,paint,w-dp(108),dp(21),dp(72),tint,
                        dark ? 0xff67eede : 0xff097f84,ColorUtils.blendARGB(tint,ink,.45f));
            } else {
                c.clipPath(clip);
                paint.setColor(0xffffffff);
                paint.setShader(sky);
                c.drawRoundRect(dp(12), dp(6), w-dp(12), h-dp(6), dp(26), dp(26), paint);
                paint.setShader(null);
                if (w >= dp(310)) {
                    float x = w - dp(73), y = h * .5f;
                    paint.setColor(ColorUtils.setAlphaComponent(tint, 30));
                    c.drawCircle(x, y, dp(47), paint);
                    line.setColor(ColorUtils.setAlphaComponent(tint, 48));
                    for (int i = 0; i < 3; i++) {
                        c.drawCircle(x, y, dp(48 + i * 10), line);
                    }
                    int spin = c.save();
                    c.rotate(isPressed() ? 4 : 12, x, y);
                    prism.mark(c, x-dp(36), y-dp(36), dp(72), tint,
                            ColorUtils.blendARGB(tint, ink, .45f), ColorUtils.blendARGB(tint, bg, .48f));
                    c.restoreToCount(spin);
                    paint.setColor(tint);
                    c.drawCircle(x+dp(32), y-dp(29), dp(4), paint);
                    c.drawCircle(x-dp(39), y-dp(17), dp(2), paint);
                }
                line.setColor(ColorUtils.setAlphaComponent(tint, isFocused() ? 255 : DesignEngine.isGlass() ? 105 : 42));
                c.drawPath(clip, line);
            }
            c.restoreToCount(save);
            float edge = rtl ? w - dp(32) : dp(32);
            title.setColor(ink);
            title.setTextAlign(rtl ? Paint.Align.RIGHT : Paint.Align.LEFT);
            c.drawText(heading, edge, dp(48), title);
            if (fitted == null) return;
            String text = fitted.toString();
            float width = action.measureText(text) + dp(40);
            float x = rtl ? edge - width : edge;
            paint.setColor(isPressed() || isFocused() ? ColorUtils.blendARGB(bg, tint, .18f) : bg);
            if (pixel) PixelArt.box(c,paint,x,dp(61),x+width,dp(95),dp(3));
            else c.drawRoundRect(x, dp(61), x + width, dp(95), dp(17), dp(17), paint);
            action.setColor(tint);
            action.setTextAlign(Paint.Align.CENTER);
            float cy = dp(78);
            c.drawText(text, x + width * .5f + (rtl ? dp(6) : -dp(6)), cy - (action.ascent()+action.descent())*.5f, action);
            float tip = rtl ? x + dp(13) : x + width - dp(13);
            float tail = rtl ? tip + dp(4) : tip - dp(4);
            line.setColor(tint);
            c.drawLine(tail, cy - dp(4), tip, cy, line);
            c.drawLine(tip, cy, tail, cy + dp(4), line);
        }
    }
}

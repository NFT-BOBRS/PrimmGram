/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import com.primmgram.design.ColorRole;
import com.primmgram.design.DesignEngine;
import com.primmgram.design.StyleGeometry;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.ScaleStateListAnimator;

/** PrimmGram's own surfaces: dark graphite under one warm light, the same by day and by night. */
public final class Luxe {
    private Luxe() {}

    /** The light colour of the current scheme, for marks on graphite. */
    public static int metal() {
        return DesignEngine.isColorSchemeActive() ? DesignEngine.scheme(true).get(ColorRole.PRIMARY)
                : ColorUtils.blendARGB(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText), 0xffffffff, .45f);
    }

    static int accent() {
        return Theme.getColor(Theme.key_windowBackgroundWhiteBlueText);
    }

    static int ink() {
        return Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
    }

    public static float radius(int dp) {
        return dp(DesignEngine.isPixel() ? 6 : DesignEngine.isMaterial() ? DesignEngine.shapes().scaled(dp) : Math.min(dp, 14));
    }

    public static void outline(Path path, float l, float t, float r, float b, float radius) {
        path.rewind();
        if (DesignEngine.isPixel()) PixelArt.path(path, l, t, r, b, dp(4), true, true);
        else path.addRoundRect(l, t, r, b, radius, radius, Path.Direction.CW);
    }

    /** Graphite with two lights and a fan of hairlines; shaders are rebuilt only when the size or colour changes. */
    static final class Graphite {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Shader base, warm, cold, edge;
        private int width, height, metal;

        Graphite() {
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeWidth(dpf2(1));
        }

        private void dots(Canvas canvas) {
            canvas.drawColor(0xff0b0b0b);
            DotArt.halftone(canvas, width, height, Math.max(dp(6), height / 16f), ColorUtils.setAlphaComponent(metal, 74), paint);
            paint.setColor(0xffffffff);
        }

        private Water.Light net;
        private Water.Fill sea;

        /** The Water style: a look into deep water, under the same light as the chats. */
        private void water(Canvas canvas) {
            if (sea == null) {
                sea = new Water.Fill(false);
                net = new Water.Light();
                base = new LinearGradient(0, 0, width * .25f, height, 0xff12708d, 0xff042333, Shader.TileMode.CLAMP);
            }
            paint.setAlpha(255);
            fill(canvas, base);
            paint.setShader(null);
            net.draw(canvas, null, width, height, 0xffb9f3ff, .5f, .62f);
            sea.draw(canvas, 0, 0, width, height, .34f, dpf2(4), 0, .8f, 0x381fa9c9, 0x3062dbf4);
            paint.setColor(0xffffffff);
            for (int i = 0; i < 6; i++) {
                Water.bubble(canvas, paint, width * ((i * 37 + 52) % 100) / 100f, height * (.2f + .13f * (i * 3 % 5)), dpf2(1.6f + i % 3 * 1.3f), 0xffd9f8ff, .8f);
            }
            paint.setColor(0xffffffff);
        }

        private void fill(Canvas canvas, Shader shader) {
            paint.setShader(shader);
            canvas.drawRect(0, 0, width, height, paint);
        }

        void draw(Canvas canvas, Path shape, float left, float top, float right, float bottom, int metal) {
            final int w = (int) (right - left), h = (int) (bottom - top);
            if (w <= 0 || h <= 0) return;
            if (base == null || w != width || h != height || metal != this.metal) {
                width = w;
                height = h;
                this.metal = metal;
                sea = null;
                base = new LinearGradient(0, 0, w * .7f, h, 0xff222126, 0xff0c0c0f, Shader.TileMode.CLAMP);
                warm = new RadialGradient(w * .87f, h * .1f, Math.max(h * 1.35f, w * .5f), ColorUtils.setAlphaComponent(metal, 105),
                        ColorUtils.setAlphaComponent(metal, 0), Shader.TileMode.CLAMP);
                cold = new RadialGradient(w * .3f, h * 1.25f, h * 1.1f, 0x4a7f8dad, 0x007f8dad, Shader.TileMode.CLAMP);
                edge = new LinearGradient(0, 0, 0, h, new int[]{0x5cffffff, 0x14ffffff, ColorUtils.setAlphaComponent(metal, 70)}, null, Shader.TileMode.CLAMP);
            }
            canvas.save();
            canvas.clipPath(shape);
            canvas.translate(left, top);
            final boolean dots = DesignEngine.isNothing();
            final boolean water = DesignEngine.isWater();
            if (water) {
                water(canvas);
            } else if (dots) {
                dots(canvas);
            } else {
                fill(canvas, base);
                fill(canvas, warm);
                fill(canvas, cold);
            }
            line.setShader(null);
            for (int i = 0; i < (dots || water ? 0 : 7); i++) {
                line.setColor(ColorUtils.setAlphaComponent(metal, 34 - i * 4));
                final float r = h * (.52f + i * .19f);
                canvas.drawCircle(w - h * .5f, h * .5f, r, line);
            }
            canvas.restore();
            canvas.save();
            canvas.translate(left, top);
            shape.offset(-left, -top);
            line.setColor(0xffffffff);
            line.setShader(edge);
            canvas.drawPath(shape, line);
            shape.offset(left, top);
            canvas.restore();
        }
    }

    /** A graphite card with a lit floor for something to stand on. */
    public static final class Stage {
        private final Graphite graphite = new Graphite();
        private final Path shape = new Path();
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        /** Fills the view up to its margins; {@code floor} is where the feet are, or below the card for none. */
        public void draw(Canvas canvas, float w, float h, float floor) {
            final float l = dp(12), t = dp(6), r = w - dp(12), b = h - dp(6);
            outline(shape, l, t, r, b, radius(26));
            graphite.draw(canvas, shape, l, t, r, b, metal());
            for (int i = floor < h ? 3 : 0; i > 0; i--) {
                paint.setColor(ColorUtils.setAlphaComponent(metal(), 13));
                canvas.drawOval(w / 2 - dp(26 * i + 10), floor - dp(4 * i + 2), w / 2 + dp(26 * i + 10), floor + dp(4 * i + 2), paint);
            }
        }
    }

    /** The card that opens the mod's settings, and the head of the settings themselves. */
    public static final class Card extends View {
        private final Graphite graphite = new Graphite();
        private final Path shape = new Path();
        private final TextPaint title = new TextPaint(Paint.ANTI_ALIAS_FLAG), text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Prism mark = new Prism();
        private final String heading, badge;
        private String label;

        /** @param badge a word in a thin frame above the heading, or null for the low card */
        public Card(Context context, String heading, String label, String badge) {
            super(context);
            this.heading = heading;
            this.badge = badge;
            setFocusable(true);
            ScaleStateListAnimator.apply(this, .02f, 1.2f);
            setLabel(label);
        }

        public void setLabel(String label) {
            this.label = label;
            setContentDescription(heading + ", " + label);
            invalidate();
        }

        @Override public CharSequence getAccessibilityClassName() { return android.widget.Button.class.getName(); }

        @Override protected void drawableStateChanged() {
            super.drawableStateChanged();
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            final float w = getWidth(), h = getHeight(), l = dp(12), t = dp(6), r = w - dp(12), b = h - dp(6);
            final boolean rtl = LocaleController.isRTL;
            final int metal = metal();
            final float radius = radius(26);
            outline(shape, l, t, r, b, radius);
            canvas.save();
            if (rtl) canvas.scale(-1, 1, w / 2, 0);
            graphite.draw(canvas, shape, l, t, r, b, metal);
            final float side = badge == null ? dp(54) : dp(72);
            final float x = r - (b - t) / 2, y = (t + b) / 2;
            mark.mark(canvas, x - side / 2, y - side * .54f, side, metal, ColorUtils.blendARGB(metal, 0xff000000, .42f),
                    ColorUtils.blendARGB(metal, 0xffffffff, .55f));
            canvas.restore();

            final float room = r - l - (b - t) - dp(14), edge = rtl ? r - dp(20) : l + dp(20);
            final Paint.Align align = rtl ? Paint.Align.RIGHT : Paint.Align.LEFT;
            title.setTypeface(PixelArt.heading());
            title.setTextSize(dp(badge == null ? 21 : 27));
            title.setTextSize(Math.min(title.getTextSize(), title.getTextSize() * room / title.measureText(heading)));
            title.setTextAlign(align);
            title.setColor(0xfff7f5f1);
            text.setTypeface(PixelArt.body());
            text.setTextSize(dp(14));
            text.setTextAlign(align);
            text.setColor(0xb3f7f5f1);
            float base = badge == null ? y - dp(3) : y + dp(16);
            canvas.drawText(heading, edge, base, title);
            canvas.drawText(TextUtils.ellipsize(label, text, room, TextUtils.TruncateAt.END).toString(), edge, base + dp(22), text);
            if (badge != null) {
                text.setTextSize(dp(12));
                text.setColor(metal);
                final float width = text.measureText(badge) + dp(20), from = rtl ? edge - width : edge, up = t + dp(20);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dpf2(1));
                paint.setColor(ColorUtils.setAlphaComponent(metal, 120));
                final float corner = DesignEngine.isPixel() ? 0 : dp(12);
                canvas.drawRoundRect(from, up, from + width, up + dp(24), corner, corner, paint);
                text.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(badge, from + width / 2, up + dp(12) - (text.ascent() + text.descent()) / 2, text);
            }
            if (isPressed() || isFocused()) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(isFocused() ? 0x26ffffff : 0x12ffffff);
                canvas.drawPath(shape, paint);
            }
        }
    }

    /** What a screen is for: its sign in a halo and one or two sentences. */
    static final class Intro extends LinearLayout {
        private final TextView label;
        private final Medal medal;

        Intro(Context context, int icon, CharSequence text) {
            super(context);
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER_HORIZONTAL);
            setPadding(dp(32), dp(8), dp(32), dp(16));
            addView(medal = new Medal(context, icon), LayoutHelper.createLinear(96, 96));
            label = new TextView(context);
            label.setText(text);
            label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            label.setLineSpacing(dp(2), 1);
            label.setGravity(Gravity.CENTER_HORIZONTAL);
            label.setTypeface(PixelArt.body());
            addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 6, 0, 0));
            updateColors();
        }

        void updateColors() {
            label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            medal.invalidate();
        }
    }

    /** The sign of a screen alone, for a place 96dp wide. */
    public static View medal(Context context, int icon) {
        return new Medal(context, icon);
    }

    private static final class Medal extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path shape = new Path();
        private final Graphite graphite = new Graphite();
        private final Drawable icon;
        private Shader halo;
        private int tint;

        Medal(Context context, int icon) {
            super(context);
            this.icon = context.getResources().getDrawable(icon).mutate();
        }

        @Override protected void onDraw(Canvas canvas) {
            final float c = getWidth() / 2f, side = dp(64);
            final int metal = metal();
            if (halo == null || tint != metal) {
                tint = metal;
                halo = new RadialGradient(c, c, c, ColorUtils.setAlphaComponent(metal, 90), ColorUtils.setAlphaComponent(metal, 0), Shader.TileMode.CLAMP);
                icon.setColorFilter(new PorterDuffColorFilter(metal, PorterDuff.Mode.SRC_IN));
            }
            paint.setShader(halo);
            canvas.drawCircle(c, c, c, paint);
            outline(shape, c - side / 2, c - side / 2, c + side / 2, c + side / 2, StyleGeometry.control(DesignEngine.system(), side, side * .34f));
            graphite.draw(canvas, shape, c - side / 2, c - side / 2, c + side / 2, c + side / 2, metal);
            icon.setBounds((int) c - dp(16), (int) c - dp(16), (int) c + dp(16), (int) c + dp(16));
            icon.draw(canvas);
        }
    }
}

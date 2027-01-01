/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

import androidx.core.graphics.ColorUtils;

import com.primmgram.design.BallMotion;
import com.primmgram.design.BallMotion.Look;
import com.primmgram.design.DesignEngine;
import com.primmgram.design.Studio;

/** Draws the switches and sliders of both looks. Every view owns one instance. */
public final class BallArt {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF ball = new RectF(), track = new RectF(), lens = new RectF();
    private final Path clip = new Path();
    private GlassLens glass;
    private Canvas target;
    private LinearGradient rim;
    private int rimColor;
    private float rimTop, rimBottom;

    public BallArt() {
        line.setStyle(Paint.Style.STROKE);
    }

    /** The look chosen in Studio, or null where the design style draws its own switches. */
    public static Look look() {
        switch (Studio.Option.SWITCH.get()) {
            case 1: return Look.IPHONE;
            case 2: return Look.ANDROID;
            case 3: return null;
            default:
                if (DesignEngine.isPixel()) return null;
                return DesignEngine.isGlass() ? Look.IPHONE : DesignEngine.isMaterial() ? Look.ANDROID : null;
        }
    }

    public float ballX() {
        return ball.centerX();
    }

    /** A switch centred at the given point. {@code on} and {@code off} are the track colours. */
    public void toggle(Canvas canvas, float cx, float cy, BallMotion motion, Look look, int off, int on, int thumb, int background) {
        final float p = motion.position(), mix = Math.max(0, Math.min(1, p));
        final float e = motion.stretch(1);
        if (DesignEngine.isWater()) {
            vessel(canvas, cx, cy, motion, p, mix, e, off, on, background);
            return;
        }
        if (look == Look.IPHONE) {
            final float w = dpf2(44), h = dpf2(20), pad = dpf2(1.7f), ballW = dpf2(25), ballH = h - 2 * pad;
            track.set(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2);
            final int color = ColorUtils.blendARGB(ColorUtils.blendARGB(background, off, .42f), on, mix);
            fill.setColor(color);
            canvas.drawRoundRect(track, h / 2, h / 2, fill);
            final float x = track.left + pad + ballW / 2 + (w - 2 * pad - ballW) * p;
            place(x, cy, ballW * motion.size(look) * (1 + e), ballH * motion.size(look) / (1 + e));
            glass(canvas, motion.hold(), color, background, thumb, h * .62f);
        } else {
            final float w = dpf2(37), h = dpf2(22);
            track.set(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2);
            fill.setColor(ColorUtils.blendARGB(ColorUtils.blendARGB(background, off, .2f), on, mix));
            canvas.drawRoundRect(track, h / 2, h / 2, fill);
            if (mix < 1) {
                final float stroke = dpf2(1.5f);
                line.setShader(null);
                line.setStrokeWidth(stroke);
                line.setColor(off);
                line.setAlpha(Math.round(line.getAlpha() * (1 - mix)));
                track.inset(stroke / 2, stroke / 2);
                canvas.drawRoundRect(track, h / 2, h / 2, line);
                track.inset(-stroke / 2, -stroke / 2);
            }
            // Material's 16, 24 and 28 dp in a 32 dp track, at the height of a Telegram row.
            final float rest = h * (16 + 8 * mix) / 32, pressed = h * 28 / 32;
            final float size = rest + (pressed - rest) * motion.hold();
            place(cx + (w - h) * (p - .5f), cy, size * (1 + e), size / (1 + e));
            fill.setColor(ColorUtils.blendARGB(off, thumb, mix));
            canvas.drawRoundRect(ball, ball.height() / 2, ball.height() / 2, fill);
        }
    }

    private Water.Fill water;
    private StyleFinish drop;

    /** Water: a glass tube that fills up as it is switched on, and a drop that runs in it. */
    private void vessel(Canvas canvas, float cx, float cy, BallMotion motion, float p, float mix, float e, int off, int on, int background) {
        if (water == null) {
            water = new Water.Fill(false);
            drop = new StyleFinish();
        }
        final float w = dpf2(44), h = dpf2(24), pad = dpf2(3), size = h - 2 * pad;
        track.set(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2);
        fill.setColor(ColorUtils.blendARGB(background, off, .26f));
        canvas.drawRoundRect(track, h / 2, h / 2, fill);
        if (mix > 0) {
            clip.rewind();
            clip.addRoundRect(track, h / 2, h / 2, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clip);
            // full water leans after the drop while it runs
            canvas.rotate(Math.max(-14, Math.min(14, -motion.speed() * 2.4f)), cx, cy);
            water.draw(canvas, track.left - h, track.top - h, track.right + h, track.bottom + h, (h + h * 1.24f * mix) / (3 * h), dpf2(1.8f) * (1 - mix * mix),
                    p * 7, 0, on, ColorUtils.setAlphaComponent(on, 120));
            canvas.restore();
        }
        drop.round(canvas, track.left, track.top, track.right, track.bottom, h / 2, com.primmgram.design.DesignSystem.WATER, 120);
        final float swell = 1 + .16f * motion.hold();
        place(track.left + pad + size / 2 + (w - 2 * pad - size) * p, cy, size * swell * (1 + 1.5f * e), size * swell / (1 + e));
        fill.setColor(ColorUtils.blendARGB(ColorUtils.blendARGB(off, background, .12f), 0xffffffff, mix));
        fill.setShadowLayer(dpf2(2), 0, dpf2(.8f), 0x38000000);
        canvas.drawRoundRect(ball, ball.height() / 2, ball.height() / 2, fill);
        fill.clearShadowLayer();
        drop.round(canvas, ball.left, ball.top, ball.right, ball.bottom, ball.height() / 2, com.primmgram.design.DesignSystem.WATER, 210);
    }

    /** The ball of a slider on a thin track that has already been drawn between the given edges. */
    public void slider(Canvas canvas, float left, float right, float x, float cy, float trackH, BallMotion motion,
                       Look look, int filled, int rest, int background, boolean rtl) {
        track.set(left, cy - trackH / 2, right, cy + trackH / 2);
        final float size = motion.size(look), e = motion.stretch(Math.max(1, (right - left) / dpf2(30)));
        if (look == Look.IPHONE) {
            place(x, cy, dpf2(30) * size * (1 + e), dpf2(20) * size / (1 + e));
            glassLine(canvas, motion.hold(), filled, rest, background, x, trackH, rtl);
        } else {
            place(x, cy, dpf2(20) * size * (1 + e), dpf2(20) * size / (1 + e));
            fill.setColor(filled);
            canvas.drawRoundRect(ball, ball.height() / 2, ball.height() / 2, fill);
        }
    }

    private void place(float cx, float cy, float w, float h) {
        ball.set(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2);
    }

    private void shadow(Canvas canvas, int color, float clear) {
        fill.setColor(color);
        final int dark = ColorUtils.setAlphaComponent(0xff000000, Math.round(46 - 16 * clear));
        fill.setShadowLayer(dpf2(2.2f + 2 * clear), 0, dpf2(.8f + clear), dark);
        canvas.drawRoundRect(ball, ball.height() / 2, ball.height() / 2, fill);
        fill.clearShadowLayer();
    }

    /** White paint that clears under the finger and shows the track smaller, as through a lens. */
    private void glass(Canvas canvas, float hold, int color, int background, int paint, float innerH) {
        final float clear = Math.max(0, Math.min(1, hold));
        shadow(canvas, clear > 0 ? background : paint, clear);
        if (clear == 0) return;
        canvas = openLens(canvas, background);
        lens.set(track);
        lens.inset(track.height() * .32f, 0);
        lens.top = ball.centerY() - innerH / 2 * (1 + .25f * clear);
        lens.bottom = ball.centerY() + innerH / 2 * (1 + .25f * clear);
        fill.setColor(color);
        canvas.drawRoundRect(lens, lens.height() / 2, lens.height() / 2, fill);
        closeLens(canvas, clear, color, paint);
    }

    private void glassLine(Canvas canvas, float hold, int filled, int rest, int background, float x, float trackH, boolean rtl) {
        final float clear = Math.max(0, Math.min(1, hold));
        shadow(canvas, clear > 0 ? background : 0xffffffff, clear);
        if (clear == 0) return;
        canvas = openLens(canvas, background);
        fill.setColor(rest);
        canvas.drawRoundRect(track, trackH / 2, trackH / 2, fill);
        lens.set(track);
        final float tip = ball.width() * .18f;
        if (rtl) lens.left = x - tip; else lens.right = x + tip;
        fill.setColor(filled);
        canvas.drawRoundRect(lens, trackH / 2, trackH / 2, fill);
        closeLens(canvas, clear, filled, 0xffffffff);
    }

    /** The canvas for the picture in the ball: real glass where the phone can, else a clipped copy. */
    private Canvas openLens(Canvas canvas, int background) {
        target = canvas;
        if (GlassLens.allowed(canvas)) {
            if (glass == null) glass = new GlassLens();
            final Canvas inside = glass.begin(ball.left, ball.top, ball.right, ball.bottom);
            inside.drawColor(background);
            return inside;
        }
        clip.rewind();
        clip.addRoundRect(ball, ball.height() / 2, ball.height() / 2, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);
        return canvas;
    }

    private void closeLens(Canvas canvas, float clear, int color, int paint) {
        if (canvas != target) {
            glass.end(target, clear, ColorUtils.setAlphaComponent(paint, Math.round(255 * (1 - clear))));
            target = null;
            return;
        }
        target = null;
        canvas.restore();
        if (clear < 1) {
            fill.setColor(ColorUtils.setAlphaComponent(paint, Math.round(255 * (1 - clear))));
            canvas.drawRoundRect(ball, ball.height() / 2, ball.height() / 2, fill);
        }
        if (rim == null || rimColor != color || rimTop != ball.top || rimBottom != ball.bottom) {
            rimColor = color;
            rimTop = ball.top;
            rimBottom = ball.bottom;
            rim = new LinearGradient(0, rimTop, 0, rimBottom, new int[]{
                    ColorUtils.blendARGB(color, 0xff000000, .28f) | 0xff000000,
                    ColorUtils.setAlphaComponent(color, 70),
                    ColorUtils.blendARGB(color, 0xffffffff, .35f) | 0xff000000}, null, Shader.TileMode.CLAMP);
        }
        final float width = dpf2(1.2f);
        line.setShader(rim);
        line.setStrokeWidth(width);
        line.setColor(0xff000000);
        line.setAlpha(Math.round(230 * clear));
        ball.inset(width / 2, width / 2);
        canvas.drawRoundRect(ball, ball.height() / 2, ball.height() / 2, line);
        ball.inset(-width / 2, -width / 2);
        line.setShader(null);
    }
}

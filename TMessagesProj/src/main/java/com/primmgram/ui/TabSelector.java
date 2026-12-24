/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;

import androidx.core.graphics.ColorUtils;

import com.primmgram.design.BallMotion;
import com.primmgram.design.DesignEngine;
import com.primmgram.design.DesignSystem;

import org.telegram.messenger.Utilities;

/**
 * The one selection of a tab bar: slides between the tabs on a spring, and in the glass styles
 * lifts off the bar into a lens over the tabs while a finger holds it or it is on its way.
 */
public final class TabSelector {
    private static final float ZOOM = .1f;

    private final BallMotion motion = new BallMotion(0);
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final StyleFinish finish = new StyleFinish();
    private final RectF rest = new RectF(), shape = new RectF();
    private final Path clip = new Path();
    private GlassLens lens;
    private boolean placed, pressed;

    public void setPressed(boolean pressed) {
        this.pressed = pressed;
    }

    /**
     * Moves to the tab at {@code x} of a bar this wide; {@code follow} stays on it exactly (the pages follow
     * a finger). Returns whether the next frame moves too.
     */
    public boolean update(float x, float barWidth, float tabWidth, boolean follow) {
        final float to = x / barWidth;
        if (!placed || follow) motion.jump(to);
        else motion.moveTo(to);
        final boolean far = Math.abs(motion.position() - to) * barWidth > tabWidth * .35f;
        motion.press(DesignEngine.isGlass() && (pressed || far));
        if (!placed || !MotionPolicy.animationsEnabled()) motion.settle();
        placed = true;
        motion.update(SystemClock.uptimeMillis(), BallMotion.Look.TAB, DesignEngine.motion().speed);
        return motion.running();
    }

    /** The resting shape around the current place, for a tab bar of this size. */
    public void place(float barWidth, float cy, float width, float height) {
        final float x = motion.position() * barWidth, e = motion.stretch(barWidth / Math.max(1, width));
        rest.set(x - width * (1 + e) / 2, cy - height / 2, x + width * (1 + e) / 2, cy + height / 2);
        final float side = dpf2(1);
        if (rest.left < side) rest.left = side;
        if (rest.right > barWidth - side) rest.right = barWidth - side;
    }

    public boolean lifted() {
        return motion.hold() > .01f;
    }

    /** The plain selection, behind the tabs. */
    public void drawRest(Canvas canvas, int color) {
        fill(canvas, color, 1);
    }

    private void fill(Canvas canvas, int color, float alpha) {
        final float r = rest.height() / 2;
        paint.setColor(color);
        paint.setAlpha(Math.round(paint.getAlpha() * alpha));
        canvas.drawRoundRect(rest, r, r, paint);
        if (DesignEngine.isPrism()) {
            finish.round(canvas, rest.left, rest.top, rest.right, rest.bottom, r, DesignSystem.PRISM, Math.round(174 * alpha));
        }
    }

    /** The lens, over the tabs. {@code bar} draws the background of the bar, {@code tabs} the tabs. */
    public void drawLens(Canvas canvas, float barHeight, int color, Utilities.Callback<Canvas> bar, Utilities.Callback<Canvas> tabs) {
        final float lift = Math.max(0, Math.min(1, motion.hold()));
        final float side = dpf2(1);
        shape.set(rest);
        shape.inset(-dpf2(5) * lift, -dpf2(6) * lift);
        shape.top = Math.max(side, shape.top);
        shape.bottom = Math.min(barHeight - side, shape.bottom);
        final float r = shape.height() / 2;

        shadow.setColor(0);
        shadow.setShadowLayer(dpf2(5), 0, dpf2(1.5f), ColorUtils.setAlphaComponent(0xff000000, Math.round(52 * lift)));
        canvas.drawRoundRect(shape, r, r, shadow);

        if (GlassLens.allowed(canvas)) {
            if (lens == null) lens = new GlassLens();
            final Canvas inside = lens.begin(shape.left, shape.top, shape.right, shape.bottom);
            picture(inside, lift, color, bar, tabs);
            lens.end(canvas, lift, ColorUtils.setAlphaComponent(0xffffffff, Math.round(10 * lift)));
            return;
        }
        clip.rewind();
        clip.addRoundRect(shape, r, r, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);
        picture(canvas, lift, color, bar, tabs);
        canvas.restore();
        finish.round(canvas, shape.left, shape.top, shape.right, shape.bottom, r, DesignEngine.system(), Math.round(170 * lift));
    }

    private void picture(Canvas canvas, float lift, int color, Utilities.Callback<Canvas> bar, Utilities.Callback<Canvas> tabs) {
        final float zoom = 1 + ZOOM * lift;
        canvas.scale(zoom, zoom, shape.centerX(), shape.centerY());
        bar.run(canvas);
        if (lift < 1) fill(canvas, color, 1 - lift);
        tabs.run(canvas);
    }
}

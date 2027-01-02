/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

import androidx.core.graphics.ColorUtils;

import com.primmgram.design.BallMotion;
import com.primmgram.design.ColorRole;
import com.primmgram.design.DesignEngine;
import com.primmgram.design.WaterSurface;

/**
 * The tab bar of the Water style: a vessel with a little water in it. The water stands up under the chosen
 * tab; when another is chosen it runs there as a wave, beats against the walls and throws a few drops.
 */
public final class WaterBar {
    private static final int SPRAY = 7;

    private final BallMotion motion = new BallMotion(0);
    private final WaterSurface surface = new WaterSurface(44);
    private final Path shape = new Path(), path = new Path();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final float[] dropX = new float[SPRAY], dropY = new float[SPRAY], dropU = new float[SPRAY], dropV = new float[SPRAY], dropR = new float[SPRAY];
    private long sprayed = -1, before;
    private LinearGradient front;
    private int frontTop, frontBottom;
    private float frontHeight;
    private boolean placed, pressed;
    private float hill, wide, time, level, tall, lean;

    private final Water.Height near = this::near, far = this::far;

    public void setPressed(boolean pressed) {
        if (pressed && !this.pressed && MotionPolicy.animationsEnabled()) {
            surface.splash(motion.position(), .16f, -2.2f);
        }
        this.pressed = pressed;
    }

    /** The hill of water that holds up the chosen tab: flat on top, steep at the sides. */
    private float hill(float x, float width) {
        final float d = (x - hill) / width, q = d * d;
        return 1 / (1 + q * q * q * .55f + q * .05f);
    }

    private float near(float x) {
        final float up = hill(x, wide);
        return tall * up + (1 - .72f * up) * (dpf2(1.7f) * Water.strength() * WaterSurface.swell(x / dpf2(19), time)
                + dpf2(9) * surface.at((x - box.left) / box.width()) + lean(x));
    }

    private float far(float x) {
        final float up = hill(x - motion.stretch(4) * dpf2(20), wide * 1.16f);
        return tall * .93f * up + (1 - .6f * up) * (dpf2(2.3f) * Water.strength() * WaterSurface.swell(x / dpf2(27) + 2, -time * .8f)
                - dpf2(7) * surface.at((x - box.left) / box.width()) + lean(x) * .8f) + dpf2(2.5f);
    }

    private float lean(float x) {
        return lean * (2 * (x - box.left) / box.width() - 1);
    }

    /**
     * @param x the middle of the chosen tab, or the place between two tabs while the pages follow a finger
     */
    public void draw(Canvas canvas, View bar, float x, float tabWidth, boolean follow, boolean dark) {
        final float side = dpf2(org.telegram.ui.DialogsActivity.MAIN_TABS_MARGIN), w = bar.getWidth(), h = bar.getHeight();
        box.set(side, side, w - side, h - side);
        final float round = Math.min(box.height() / 2, dpf2(DesignEngine.corner(28, 28)));
        final boolean moves = MotionPolicy.animationsEnabled();
        final long now = SystemClock.uptimeMillis();
        final float to = (x - box.left) / box.width(), was = motion.position();
        if (!placed || follow) motion.jump(to);
        else if (Math.abs(motion.target() - to) > .01f && placed) {
            motion.moveTo(to);
            if (moves) {
                spray(box.left + was * box.width(), Math.signum(to - was), now);
                surface.splash(was, .12f, -3.4f);
            }
        } else motion.moveTo(to);
        if (!moves) motion.settle();
        motion.update(now, BallMotion.Look.WATER, DesignEngine.motion().speed);
        // the hill pushes a wave ahead and leaves a hollow behind
        final float moved = placed ? motion.position() - was : 0;
        if (moves && Math.abs(moved) > .0005f && Math.abs(moved) < .2f) {
            surface.splash(motion.position() + Math.signum(moved) * .07f, .1f, Math.abs(moved) * 30);
        }
        placed = true;
        final boolean rough = surface.advance(now);

        time = Water.seconds();
        lean = Water.lean(box.width(), box.height() * .2f);
        hill = box.left + motion.position() * box.width();
        wide = tabWidth * .5f * (1 + motion.stretch(4));
        // the calm surface runs between the signs and their labels and crosses neither
        level = box.bottom - box.height() * .37f;
        tall = (box.height() * .63f - dpf2(4.5f)) * (1 - .9f * motion.stretch(4));

        canvas.save();
        shape.rewind();
        shape.addRoundRect(box, round, round, Path.Direction.CW);
        canvas.clipPath(shape);
        final int primary = Water.color(ColorRole.PRIMARY, dark), body = Water.color(ColorRole.PRIMARY_CONTAINER, dark);
        paint.setShader(null);
        paint.setColor(ColorUtils.setAlphaComponent(primary, dark ? 62 : 54));
        Water.body(path, box.left, box.right, box.bottom, level, far);
        canvas.drawPath(path, paint);

        final int top = ColorUtils.blendARGB(body, dark ? primary : 0xffffffff, dark ? .2f : .34f), bottom = ColorUtils.blendARGB(body, primary, dark ? 0 : .07f);
        if (front == null || frontTop != top || frontBottom != bottom || frontHeight != h) {
            frontTop = top;
            frontBottom = bottom;
            frontHeight = h;
            front = new LinearGradient(0, box.top, 0, box.bottom, top, bottom, Shader.TileMode.CLAMP);
        }
        paint.setColor(0xffffffff);
        paint.setShader(front);
        paint.setAlpha(dark ? 236 : 242);
        Water.body(path, box.left, box.right, box.bottom, level, near);
        canvas.drawPath(path, paint);
        paint.setShader(null);

        // the light on the crest
        Water.top(path, box.left, box.right, level, near);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dpf2(1.4f));
        paint.setColor(dark ? 0xb8b9f4ff : 0xe6ffffff);
        canvas.drawPath(path, paint);
        paint.setStyle(Paint.Style.FILL);

        final boolean flying = drops(canvas, now, top);
        canvas.restore();
        if (motion.running() || rough || flying) bar.invalidate();
        else Water.next(bar);
    }

    private void spray(float x, float way, long now) {
        for (int i = 0; i < SPRAY; i++) {
            dropX[i] = x + dpf2(5) * (i - SPRAY / 2);
            dropY[i] = level - tall * .7f;
            dropU[i] = way * dpf2(70 + 34 * (i * 3 % SPRAY)) - dpf2(30) * way * (i % 2);
            dropV[i] = -dpf2(70 + 26 * (i * 5 % SPRAY));
            dropR[i] = dpf2(1.3f + .55f * (i * 4 % SPRAY) / 2);
        }
        sprayed = before = now;
    }

    private boolean drops(Canvas canvas, long now, int color) {
        if (sprayed < 0) return false;
        final float age = (now - sprayed) / 800f, dt = Math.min(.04f, (now - before) / 1000f);
        before = now;
        if (age >= 1) {
            sprayed = -1;
            return false;
        }
        paint.setColor(color);
        for (int i = 0; i < SPRAY; i++) {
            dropV[i] += dpf2(760) * dt;
            dropX[i] += dropU[i] * dt;
            dropY[i] += dropV[i] * dt;
            canvas.drawCircle(dropX[i], dropY[i], dropR[i] * (1 - age * .5f), paint);
        }
        return true;
    }
}

/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.primmgram.design.DesignEngine;
import com.primmgram.design.MotionTokens;
import com.primmgram.design.ShapeMath;
import com.primmgram.design.SpringCurve;

/**
 * Material 3 Expressive's loading indicator: a shape that morphs through Material's shape sequence
 * on a spring, turning as it goes, optionally inside a container circle. With animations turned off
 * in the system it rests as a still shape.
 */
public class LoadingIndicatorDrawable extends Drawable implements Animatable {

    /** One morph and its pause, as Material's indicator. */
    private static final float STEP_SECONDS = 0.65f;
    /** The shape fills this much of the container (Material: 38dp in 48dp). */
    private static final float INDICATOR_FRACTION = 38f / 48f;

    private final Paint indicatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint containerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float[][] buffer = new float[1][];
    private boolean contained;
    private boolean running;
    private long startTime;

    public LoadingIndicatorDrawable(int indicatorColor) {
        indicatorPaint.setColor(indicatorColor);
    }

    /** With a container: a circle behind the shape (Material's contained variant). */
    public LoadingIndicatorDrawable setContained(int containerColor, int indicatorColor) {
        contained = true;
        containerPaint.setColor(containerColor);
        indicatorPaint.setColor(indicatorColor);
        invalidateSelf();
        return this;
    }

    public void setColors(int indicatorColor, int containerColor) {
        indicatorPaint.setColor(indicatorColor);
        containerPaint.setColor(containerColor);
        invalidateSelf();
    }

    private static boolean animationsEnabled() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled();
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        final Rect b = getBounds();
        final float size = Math.min(b.width(), b.height());
        if (size <= 0) {
            return;
        }
        final float cx = b.exactCenterX(), cy = b.exactCenterY();
        if (contained) {
            canvas.drawCircle(cx, cy, size / 2f, containerPaint);
        }
        final float radius = size / 2f * INDICATOR_FRACTION * (contained ? 0.85f : 1f);

        if (DesignEngine.isWater()) {
            drawVessel(canvas, cx, cy, radius);
            return;
        }
        final ShapeMath.Shape[] seq = ShapeMath.LOADING_SEQUENCE;
        if (!running || !animationsEnabled()) {
            ExpressiveShapeDrawable.buildPath(path, buffer, seq[1], seq[1], 0, cx, cy, radius, 0);
            canvas.drawPath(path, indicatorPaint);
            return;
        }
        final float speed = Math.max(0.25f, DesignEngine.motion().speed);
        final float t = (SystemClock.elapsedRealtime() - startTime) / 1000f * speed;
        final int step = (int) (t / STEP_SECONDS);
        final float inStep = t - step * STEP_SECONDS;
        final ShapeMath.Shape from = seq[step % seq.length];
        final ShapeMath.Shape to = seq[(step + 1) % seq.length];
        final float p = SpringCurve.value(MotionTokens.EXPRESSIVE_FAST_SPATIAL, inStep);
        // each morph also turns the shape a quarter on the same spring, over a slow steady turn
        final float rotation = (step + p) * 90f + t * 40f;
        ExpressiveShapeDrawable.buildPath(path, buffer, from, to, p, cx, cy, radius, rotation);
        canvas.drawPath(path, indicatorPaint);
        invalidateSelf();
    }

    private Water.Fill water;
    private final Paint vesselPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    /** Water: a round vessel in which the water rocks and rises and falls. */
    private void drawVessel(Canvas canvas, float cx, float cy, float radius) {
        if (water == null) water = new Water.Fill(false);
        final boolean moves = running && animationsEnabled();
        final float t = moves ? (SystemClock.elapsedRealtime() - startTime) / 1000f * Math.max(.25f, DesignEngine.motion().speed) : 0;
        final int color = indicatorPaint.getColor(), alpha = indicatorPaint.getAlpha();
        final float wall = Math.max(1, radius * .11f), inner = radius - wall * 1.9f;
        vesselPaint.setColorFilter(indicatorPaint.getColorFilter());
        vesselPaint.setStyle(Paint.Style.STROKE);
        vesselPaint.setStrokeWidth(wall);
        vesselPaint.setColor(color);
        vesselPaint.setAlpha(alpha * 2 / 5);
        canvas.drawCircle(cx, cy, radius - wall / 2, vesselPaint);
        canvas.save();
        path.rewind();
        path.addCircle(cx, cy, inner, Path.Direction.CW);
        canvas.clipPath(path);
        canvas.rotate(9 * (float) Math.sin(t * 2.9f), cx, cy);
        final float level = .52f + .17f * (float) Math.sin(t * 1.7f);
        water.tint(indicatorPaint.getColorFilter());
        water.draw(canvas, cx - inner * 1.2f, cy - inner, cx + inner * 1.2f, cy + inner * 1.25f, level, inner * .17f, t * 3.4f, 0,
                color, androidx.core.graphics.ColorUtils.setAlphaComponent(color, alpha * 2 / 5));
        canvas.restore();
        if (moves) invalidateSelf();
    }

    @Override
    public void start() {
        if (!running) {
            running = true;
            startTime = SystemClock.elapsedRealtime();
            invalidateSelf();
        }
    }

    @Override
    public void stop() {
        running = false;
        invalidateSelf();
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public boolean setVisible(boolean visible, boolean restart) {
        final boolean changed = super.setVisible(visible, restart);
        if (!visible) {
            stop();
        } else if (restart || changed) {
            start();
        }
        return changed;
    }

    @Override
    public void setAlpha(int alpha) {
        indicatorPaint.setAlpha(alpha);
        containerPaint.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        indicatorPaint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}

/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.primmgram.design.ColorRole;
import com.primmgram.design.DesignEngine;
import com.primmgram.design.MotionTokens;
import com.primmgram.design.ShapeMath;
import com.primmgram.design.SpringValue;

/**
 * PrimmGram's empty-state illustrations (original artwork), drawn from Material expressive shapes
 * in the current colour scheme: a tonal cookie as the ground, an accent shape and a dot, and a
 * subject (two speech bubbles, an empty folder, or a folder taking a chat). The layers spring in
 * one after another when shown or tapped, then rest: nothing animates while idle.
 */
public class PrimmIllustrationDrawable extends Drawable {

    public enum Subject { CHATS, FOLDER_EMPTY, FOLDER_ADD }

    private static final float UNITS = 100f;
    private static final int LAYERS = 4;
    private static final long[] DELAYS_MS = {0, 70, 140, 110};

    private final Subject subject;
    private final SpringValue[] layers = new SpringValue[LAYERS];
    private final Path groundPath = new Path();
    private final Path accentPath = new Path();
    private final Path subjectPath = new Path();
    private final Path subjectBackPath = new Path();
    private final Path detailsPath = new Path();
    private final float[][] buffer = new float[1][];
    private final RectF rect = new RectF();
    private final Paint groundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint accentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subjectPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subjectBackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint detailsPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int alpha = 255;
    private int schemePrimary, schemeSurface;

    public PrimmIllustrationDrawable(Subject subject) {
        this.subject = subject;
        for (int i = 0; i < LAYERS; i++) {
            layers[i] = new SpringValue(MotionTokens.EXPRESSIVE_DEFAULT_SPATIAL, 1f);
        }
        ExpressiveShapeDrawable.buildPath(groundPath, buffer, ShapeMath.COOKIE_9, ShapeMath.COOKIE_9, 0, 0, 0, 40f, 0);
        ExpressiveShapeDrawable.buildPath(accentPath, buffer, ShapeMath.CLOVER_4, ShapeMath.CLOVER_4, 0, 0, 0, 11f, 0);
        buildSubject();
        detailsPaint.setStrokeCap(Paint.Cap.ROUND);
        detailsPaint.setStrokeWidth(3.6f);
        updateColors();
    }

    /** Re-reads the colour scheme (call after a theme change). */
    public void updateColors() {
        schemePrimary = DesignEngine.color(ColorRole.PRIMARY);
        schemeSurface = DesignEngine.color(ColorRole.SECONDARY_CONTAINER);
        groundPaint.setColor(DesignEngine.color(ColorRole.SECONDARY_CONTAINER));
        accentPaint.setColor(DesignEngine.color(ColorRole.TERTIARY_CONTAINER));
        dotPaint.setColor(DesignEngine.color(ColorRole.PRIMARY_CONTAINER));
        subjectPaint.setColor(DesignEngine.color(ColorRole.PRIMARY));
        subjectBackPaint.setColor(DesignEngine.color(ColorRole.TERTIARY));
        detailsPaint.setColor(DesignEngine.color(ColorRole.ON_PRIMARY));
        invalidateSelf();
    }

    /** Plays the entrance (layers spring in one after another). */
    public void play() {
        final boolean animate = MotionPolicy.animationsEnabled();
        final long now = SystemClock.elapsedRealtime();
        for (int i = 0; i < LAYERS; i++) {
            layers[i].setTarget(0f, now, false);
            layers[i].setTarget(1f, now + DELAYS_MS[i], animate);
        }
        invalidateSelf();
    }

    private void buildSubject() {
        switch (subject) {
            case CHATS: {
                // a back bubble (tail right) and a front bubble (tail left) with three dots
                bubble(subjectBackPath, 44f, 22f, 36f, 26f, true);
                bubble(subjectPath, 22f, 40f, 42f, 30f, false);
                for (int i = 0; i < 3; i++) {
                    detailsPath.addCircle(33f + i * 10f, 55f, 3.2f, Path.Direction.CW);
                }
                break;
            }
            case FOLDER_EMPTY:
            case FOLDER_ADD: {
                folder(subjectPath, 24f, 32f, 52f, 38f);
                if (subject == Subject.FOLDER_ADD) {
                    // a chat bubble dropping into the folder
                    bubble(subjectBackPath, 52f, 18f, 26f, 20f, true);
                } else {
                    // an empty tray line
                    detailsPath.moveTo(40f, 56f);
                    detailsPath.lineTo(60f, 56f);
                }
                break;
            }
        }
    }

    /** A soft speech bubble in the box (x, y, w, h); the tail sits at a lower corner. */
    private void bubble(Path out, float x, float y, float w, float h, boolean tailRight) {
        final float r = Math.min(w, h) * 0.42f;
        rect.set(x, y, x + w, y + h);
        out.addRoundRect(rect, r, r, Path.Direction.CW);
        final float tx = tailRight ? x + w - r * 0.6f : x + r * 0.6f;
        final float dir = tailRight ? 1f : -1f;
        out.moveTo(tx - dir * r * 0.5f, y + h - 1f);
        out.lineTo(tx + dir * r * 0.55f, y + h + r * 0.55f);
        out.lineTo(tx + dir * r * 0.35f, y + h - r * 0.9f);
        out.close();
    }

    private void folder(Path out, float x, float y, float w, float h) {
        final float r = 6f;
        out.moveTo(x, y + r);
        out.quadTo(x, y, x + r, y);
        out.lineTo(x + w * 0.34f, y);
        out.lineTo(x + w * 0.44f, y + 6f);
        out.lineTo(x + w - r, y + 6f);
        out.quadTo(x + w, y + 6f, x + w, y + 6f + r);
        out.lineTo(x + w, y + h - r);
        out.quadTo(x + w, y + h, x + w - r, y + h);
        out.lineTo(x + r, y + h);
        out.quadTo(x, y + h, x, y + h - r);
        out.close();
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        final Rect b = getBounds();
        if (b.isEmpty()) {
            return;
        }
        if (schemePrimary != DesignEngine.color(ColorRole.PRIMARY)
                || schemeSurface != DesignEngine.color(ColorRole.SECONDARY_CONTAINER)) {
            updateColors(); // the scheme changed (theme, accent or dark mode) since the last frame
        }
        final long now = SystemClock.elapsedRealtime();
        boolean running = false;
        final float unit = Math.min(b.width(), b.height()) / UNITS;
        final int save = canvas.save();
        canvas.translate(b.exactCenterX() - UNITS * unit / 2f, b.exactCenterY() - UNITS * unit / 2f);
        canvas.scale(unit, unit);

        // ground: turns into place while it grows
        final float g = layers[0].update(now);
        running |= layers[0].isRunning();
        if (g > 0.001f) {
            final int s = canvas.save();
            canvas.translate(50f, 52f);
            canvas.rotate(-50f * (1f - g));
            canvas.scale(g, g);
            groundPaint.setAlpha(alpha);
            canvas.drawPath(groundPath, groundPaint);
            canvas.restoreToCount(s);
        }
        // accent clover and dot
        final float a = layers[1].update(now);
        running |= layers[1].isRunning();
        if (a > 0.001f) {
            int s = canvas.save();
            canvas.translate(82f, 22f);
            canvas.rotate(90f * (1f - a));
            canvas.scale(a, a);
            accentPaint.setAlpha(alpha);
            canvas.drawPath(accentPath, accentPaint);
            canvas.restoreToCount(s);
            dotPaint.setAlpha(alpha);
            canvas.drawCircle(17f, 80f, 6f * a, dotPaint);
        }
        // subject back part (second bubble), then the front with its details
        final float back = layers[3].update(now);
        running |= layers[3].isRunning();
        if (back > 0.001f && !subjectBackPath.isEmpty()) {
            int s = canvas.save();
            canvas.translate(0, -12f * (1f - back));
            canvas.scale(back, back, 64f, 40f);
            subjectBackPaint.setAlpha(alpha);
            canvas.drawPath(subjectBackPath, subjectBackPaint);
            canvas.restoreToCount(s);
        }
        final float f = layers[2].update(now);
        running |= layers[2].isRunning();
        if (f > 0.001f) {
            int s = canvas.save();
            canvas.translate(0, 10f * (1f - f));
            canvas.scale(f, f, 46f, 56f);
            subjectPaint.setAlpha(alpha);
            canvas.drawPath(subjectPath, subjectPaint);
            if (!detailsPath.isEmpty()) {
                detailsPaint.setAlpha(alpha);
                detailsPaint.setStyle(subject == Subject.CHATS ? Paint.Style.FILL : Paint.Style.STROKE);
                canvas.drawPath(detailsPath, detailsPaint);
            }
            canvas.restoreToCount(s);
        }
        canvas.restoreToCount(save);
        if (running) {
            invalidateSelf();
        }
    }

    @Override
    public void setAlpha(int alpha) {
        if (this.alpha != alpha) {
            this.alpha = alpha;
            invalidateSelf();
        }
    }

    @Override
    public int getAlpha() {
        return alpha;
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        // the illustration keeps its scheme colours
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }

    @Override
    public int getIntrinsicWidth() {
        return -1;
    }

    @Override
    public int getIntrinsicHeight() {
        return -1;
    }
}

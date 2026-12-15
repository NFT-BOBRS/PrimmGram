/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.primmgram.design.ColorRole;
import com.primmgram.design.DesignEngine;
import com.primmgram.design.ShapeMath;

/**
 * The welcome screen's illustration: one expressive shape per page in the primary container
 * colour, morphing into the next page's shape as the pager scrolls, over a slowly turning shape in
 * the tertiary container colour; the page's icon sits in the middle. It follows the finger (no
 * timed transitions), and with animations turned off in the system the back shape stays still.
 */
public class WelcomeHeroView extends View {

    /** Turns of the back shape per second. */
    private static final float BACK_TURN_PER_SECOND = 360f / 24f;

    private final ShapeMath.Shape[] shapes;
    private final Drawable[] icons;
    private final Paint frontPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint backPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint accentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float[][] buffer = new float[1][];
    private final long startTime = SystemClock.elapsedRealtime();
    private int position;
    private float offset;
    private int iconColor;

    /**
     * @param shapes one shape per page
     * @param iconRes one icon per page (tinted with the on-container colour)
     */
    public WelcomeHeroView(Context context, ShapeMath.Shape[] shapes, int[] iconRes) {
        super(context);
        this.shapes = shapes;
        icons = new Drawable[iconRes.length];
        for (int i = 0; i < iconRes.length; i++) {
            Drawable d = ContextCompat.getDrawable(context, iconRes[i]);
            icons[i] = d == null ? null : d.mutate();
        }
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        updateColors();
    }

    public void updateColors() {
        frontPaint.setColor(DesignEngine.color(ColorRole.PRIMARY_CONTAINER));
        backPaint.setColor(DesignEngine.color(ColorRole.TERTIARY_CONTAINER));
        accentPaint.setColor(DesignEngine.color(ColorRole.SECONDARY));
        iconColor = DesignEngine.color(ColorRole.ON_PRIMARY_CONTAINER);
        final PorterDuffColorFilter filter = new PorterDuffColorFilter(iconColor, PorterDuff.Mode.SRC_IN);
        for (Drawable icon : icons) {
            if (icon != null) {
                icon.setColorFilter(filter);
            }
        }
        invalidate();
    }

    public void setPageOffset(int position, float offset) {
        this.position = position;
        this.offset = offset;
        invalidate();
    }

    public void setCurrentPage(int page) {
        position = page;
        offset = 0;
        invalidate();
    }

    private static boolean animationsEnabled() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        final float size = Math.min(getWidth(), getHeight());
        if (size <= 0) {
            return;
        }
        final float cx = getWidth() / 2f, cy = getHeight() / 2f;
        final boolean animate = animationsEnabled();
        final float seconds = (SystemClock.elapsedRealtime() - startTime) / 1000f * DesignEngine.motion().speed;
        final int count = shapes.length;
        final int from = Math.max(0, Math.min(count - 1, position));
        final int to = Math.min(count - 1, from + 1);
        final float t = offset;

        // back: a large soft shape turning slowly, a little offset so the composition is not static
        final float backRotation = animate ? seconds * BACK_TURN_PER_SECOND : 0;
        ExpressiveShapeDrawable.buildPath(path, buffer, ShapeMath.COOKIE_12, ShapeMath.COOKIE_12, 0,
                cx + size * 0.08f, cy - size * 0.06f, size * 0.44f, backRotation);
        canvas.drawPath(path, backPaint);

        // front: the page's shape, morphing into the next page's while scrolling, turning a quarter per page
        final float frontRotation = (from + t) * 45f;
        final float pulse = 1f - 0.08f * (float) Math.sin(Math.PI * t);
        ExpressiveShapeDrawable.buildPath(path, buffer, shapes[from], shapes[to], t,
                cx - size * 0.04f, cy + size * 0.04f, size * 0.38f * pulse, frontRotation);
        canvas.drawPath(path, frontPaint);

        // two small accent shapes orbiting with the pages
        final double orbit = Math.toRadians(-40 + (from + t) * 60);
        final float or = size * 0.46f;
        ExpressiveShapeDrawable.buildPath(path, buffer, ShapeMath.COOKIE_4, ShapeMath.COOKIE_4, 0,
                cx + (float) Math.sin(orbit) * or, cy - (float) Math.cos(orbit) * or, size * 0.05f, frontRotation);
        canvas.drawPath(path, accentPaint);
        final double orbit2 = orbit + Math.PI * 0.85;
        ExpressiveShapeDrawable.buildPath(path, buffer, ShapeMath.CIRCLE, ShapeMath.CIRCLE, 0,
                cx + (float) Math.sin(orbit2) * or * 0.92f, cy - (float) Math.cos(orbit2) * or * 0.92f, size * 0.03f, 0);
        canvas.drawPath(path, accentPaint);

        // icon: cross-fade with a small scale between the pages
        final float iconSize = size * 0.30f;
        drawIcon(canvas, from, 1f - t, cx - size * 0.04f, cy + size * 0.04f, iconSize);
        if (to != from) {
            drawIcon(canvas, to, t, cx - size * 0.04f, cy + size * 0.04f, iconSize);
        }

        if (animate && isShown()) {
            postInvalidateOnAnimation();
        }
    }

    private void drawIcon(Canvas canvas, int index, float alpha, float cx, float cy, float size) {
        if (index >= icons.length || icons[index] == null || alpha <= 0.01f) {
            return;
        }
        final Drawable icon = icons[index];
        final int iw = icon.getIntrinsicWidth(), ih = icon.getIntrinsicHeight();
        final float aspect = iw > 0 && ih > 0 ? iw / (float) ih : 1f;
        final float scale = 0.7f + 0.3f * alpha;
        final float w = (aspect >= 1 ? size : size * aspect) * scale;
        final float h = (aspect >= 1 ? size / aspect : size) * scale;
        icon.setBounds((int) (cx - w / 2), (int) (cy - h / 2), (int) (cx + w / 2), (int) (cy + h / 2));
        icon.setAlpha((int) (255 * alpha));
        icon.draw(canvas);
    }
}

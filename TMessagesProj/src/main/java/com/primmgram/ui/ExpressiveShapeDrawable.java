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
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.primmgram.design.ShapeMath;

/** One of Material's expressive shapes (or a morph between two), filled, fitted in its bounds. */
public class ExpressiveShapeDrawable extends Drawable {

    protected final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private float[] points = new float[0];
    private ShapeMath.Shape from, to;
    private float morph;
    private float rotation;
    private float scale = 1f;

    public ExpressiveShapeDrawable(ShapeMath.Shape shape, int color) {
        from = to = shape;
        paint.setColor(color);
    }

    public void setColor(int color) {
        if (paint.getColor() != color) {
            paint.setColor(color);
            invalidateSelf();
        }
    }

    public void setShape(ShapeMath.Shape shape) {
        setMorph(shape, shape, 0);
    }

    public void setMorph(ShapeMath.Shape from, ShapeMath.Shape to, float t) {
        this.from = from;
        this.to = to;
        this.morph = t;
        invalidateSelf();
    }

    public void setRotation(float degrees) {
        rotation = degrees;
        invalidateSelf();
    }

    /** Scale of the shape inside the bounds (1 fills them). */
    public void setScale(float scale) {
        this.scale = scale;
        invalidateSelf();
    }

    /** Builds the outline in {@code out} (centred at cx, cy). */
    public static void buildPath(Path out, float[][] buffer, ShapeMath.Shape from, ShapeMath.Shape to, float t, float cx, float cy, float radius, float rotation) {
        final int n = ShapeMath.pointsFor(from, to);
        if (buffer[0] == null || buffer[0].length < n * 2) {
            buffer[0] = new float[n * 2];
        }
        final float[] p = buffer[0];
        ShapeMath.sample(from, to, t, radius, rotation, n, p);
        out.rewind();
        out.moveTo(cx + p[0], cy + p[1]);
        for (int i = 1; i < n; i++) {
            out.lineTo(cx + p[i * 2], cy + p[i * 2 + 1]);
        }
        out.close();
    }

    private final float[][] buffer = new float[1][];

    @Override
    public void draw(@NonNull Canvas canvas) {
        final Rect b = getBounds();
        final float radius = Math.min(b.width(), b.height()) / 2f * scale;
        if (radius <= 0) {
            return;
        }
        buildPath(path, buffer, from, to, morph, b.exactCenterX(), b.exactCenterY(), radius, rotation);
        canvas.drawPath(path, paint);
    }

    @Override
    public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        paint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}

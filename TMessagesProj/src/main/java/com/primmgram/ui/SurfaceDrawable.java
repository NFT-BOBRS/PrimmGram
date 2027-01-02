/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import com.primmgram.design.DesignEngine;
import static org.telegram.messenger.AndroidUtilities.dp;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * A Material container: a rounded rectangle with the corner radius of its shape token, standing in
 * for one of Telegram's nine-patch popup backgrounds. It keeps the nine-patch's padding, so layouts
 * do not move, and takes the same colour filter Telegram tints the nine-patch with (a white fill
 * multiplied by the background colour). An optional soft shadow is drawn inside the padding, where
 * the nine-patch drew its own.
 */
public class SurfaceDrawable extends Drawable {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path();
    private final float[] corners = new float[8];
    private StyleFinish light;
    private Water.Shallows water;
    private Paint shadowPaint;
    private float shadowRadius, shadowDy;
    private int shadowColor;
    private int alpha = 255;
    private final Rect padding = new Rect();
    private final RectF rect = new RectF();
    private float radius;
    private boolean topCornersOnly;

    /** @param paddingOf the nine-patch whose padding (its shadow inset) this keeps */
    public SurfaceDrawable(@Nullable Drawable paddingOf, float radiusPx) {
        if (paddingOf != null) {
            paddingOf.getPadding(padding);
        }
        radius = radiusPx;
        paint.setColor(0xffffffff);
    }

    /** A soft shadow (Material's level-2 elevation is about 6dp of blur, 2dp down). */
    public SurfaceDrawable setShadow(float blurPx, float dyPx, int color) {
        shadowRadius = blurPx;
        shadowDy = dyPx;
        shadowColor = color;
        if (shadowPaint == null) {
            shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        }
        invalidateSelf();
        return this;
    }

    /** Rounds only the top corners (bottom sheets, which continue below the screen's edge). */
    public SurfaceDrawable setTopCornersOnly(boolean topOnly) {
        topCornersOnly = topOnly;
        invalidateSelf();
        return this;
    }

    public void setRadius(float radiusPx) {
        if (radius != radiusPx) {
            radius = radiusPx;
            invalidateSelf();
        }
    }

    public float getRadius() {
        return radius;
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        final Rect b = getBounds();
        rect.set(b.left + padding.left, b.top + padding.top, b.right - padding.right, b.bottom - padding.bottom);
        if (alpha == 0 || rect.isEmpty()) return;
        float r = Math.max(0,Math.min(radius, Math.min(rect.width(), rect.height()) / 2f));
        shape.rewind();
        if (DesignEngine.isPixel()) {
            PixelArt.path(shape,rect.left,rect.top,rect.right,rect.bottom,dp(4),true,!topCornersOnly);
        } else if (topCornersOnly && DesignEngine.isWater() && wave(r)) {
            invalidateSelf();
        } else {
            for (int i=0;i<8;i++) corners[i] = topCornersOnly && i>=4 ? 0 : r;
            shape.addRoundRect(rect,corners,Path.Direction.CW);
        }
        if (shadowPaint != null) drawShadow(canvas,r);
        canvas.drawPath(shape,paint);
        if (DesignEngine.isGlass()) {
            if (light == null) light = new StyleFinish();
            light.draw(canvas,shape,rect.left,rect.top,rect.right,rect.bottom,DesignEngine.system(),alpha/2);
            if (DesignEngine.isWater()) {
                if (water == null) water = new Water.Shallows();
                water.draw(canvas,shape,rect.left,rect.top,rect.right,rect.bottom,Math.min(dp(topCornersOnly ? 64 : 34),rect.height()*.3f),alpha);
                Water.next(this);
            }
        }
    }

    private com.primmgram.design.WaterSurface surface;
    private final RectF corner = new RectF();
    private boolean shown;

    @Override
    public boolean setVisible(boolean visible, boolean restart) {
        if (!visible) shown = false;
        return super.setVisible(visible, restart);
    }

    /** Water: a sheet comes up with a wave on its upper edge, which then comes to rest. Returns false once it is flat. */
    private boolean wave(float r) {
        if (!MotionPolicy.animationsEnabled()) return false;
        final long now = android.os.SystemClock.uptimeMillis();
        if (!shown) {
            shown = true;
            surface = new com.primmgram.design.WaterSurface(40);
            surface.advance(now);
            surface.splash(.28f, .34f, 9);
            surface.splash(.86f, .2f, -5);
        }
        if (surface == null || !surface.advance(now)) {
            surface = null;
            return false;
        }
        // the corners stay round; between them the edge follows the water, softly kept inside the room above the sheet
        final float l = rect.left + r, span = rect.width() - 2 * r, top = rect.top, high = Math.max(dp(6), padding.top);
        if (span <= 0) return false;
        final com.primmgram.design.WaterSurface water = surface;
        final int n = Math.max(8, Math.round(span / dp(7)));
        shape.moveTo(rect.left, rect.bottom);
        shape.lineTo(rect.left, top + r);
        corner.set(rect.left, top, rect.left + 2 * r, top + 2 * r);
        shape.arcTo(corner, 180, 90);
        float px = l, py = top;
        for (int i = 1; i <= n; i++) {
            final float at = (float) i / n, calm = Math.min(1, 7 * Math.min(at, 1 - at));
            final float x = l + span * at, y = top - high * (float) Math.tanh(water.at(at) * dp(26) / high) * calm * calm * (3 - 2 * calm);
            shape.quadTo(px, py, (px + x) / 2, (py + y) / 2);
            px = x;
            py = y;
        }
        corner.set(rect.right - 2 * r, top, rect.right, top + 2 * r);
        shape.lineTo(rect.right - r, top);
        shape.arcTo(corner, 270, 90);
        shape.lineTo(rect.right, rect.bottom);
        shape.close();
        return true;
    }

    private void drawShadow(Canvas canvas, float r) {
        final int a = (shadowColor >>> 24) * alpha / 255;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P || !canvas.isHardwareAccelerated()) {
            shadowPaint.setColor(0xff000000);
            shadowPaint.setAlpha(Math.max(1, a));
            shadowPaint.setShadowLayer(shadowRadius, 0, shadowDy, (a << 24) | (shadowColor & 0xffffff));
            canvas.drawPath(shape,shadowPaint);
        } else {
            // hardware canvases before Android 9 draw no shadow layers: a few widening translucent outlines instead
            shadowPaint.clearShadowLayer();
            final int steps = 4;
            for (int i = steps; i >= 1; i--) {
                final float grow = shadowRadius * i / steps / 2f;
                shadowPaint.setColor((a / (steps + 1) << 24) | (shadowColor & 0xffffff));
                canvas.drawRoundRect(rect.left - grow, rect.top - grow + shadowDy, rect.right + grow, rect.bottom + grow + shadowDy, r + grow, r + grow, shadowPaint);
            }
        }
    }

    @Override
    public boolean getPadding(@NonNull Rect padding) {
        padding.set(this.padding);
        return true;
    }

    @Override
    public void getOutline(@NonNull Outline outline) {
        final Rect b = getBounds();
        outline.setRoundRect(b.left + padding.left, b.top + padding.top, b.right - padding.right, b.bottom - padding.bottom, radius);
    }

    @Override
    public void setAlpha(int alpha) {
        this.alpha = alpha;
        paint.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public int getAlpha() {
        return alpha;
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

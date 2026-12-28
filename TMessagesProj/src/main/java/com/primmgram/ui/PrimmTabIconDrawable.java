/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.primmgram.design.DesignEngine;
import com.primmgram.design.DesignSystem;
import com.primmgram.design.MotionTokens;
import com.primmgram.design.SpringValue;

/**
 * A navigation-bar icon drawn from {@link PrimmGlyphs}: the outline form when the tab is not
 * selected, the filled form when it is. Selecting morphs between them on an expressive spring,
 * with a short swell of the glyph; the settings cookie also turns one lobe. Interruptible: a new
 * state starts from the frame shown. Paths are built once; drawing allocates nothing.
 *
 * Draws in white and takes the colour from {@link #setColorFilter} (the tab tints it SRC_IN).
 */
public class PrimmTabIconDrawable extends Drawable {

    private static final float UNITS = 24f;
    private static final float STROKE = 1.9f;

    private final PrimmGlyphs.Glyph glyph;
    private final Path outlinePath = new Path();
    private final Path detailsPath = new Path();
    private final Path facet = new Path();
    private final Path filledPath = new Path();
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final SpringValue selection = new SpringValue(DesignEngine.motion().scaled(MotionTokens.EXPRESSIVE_FAST_SPATIAL), 0f);
    private int alpha = 255;

    public PrimmTabIconDrawable(PrimmGlyphs.Glyph glyph) {
        this.glyph = glyph;
        facet.moveTo(0,0);
        facet.lineTo(22,0);
        facet.lineTo(6,24);
        facet.lineTo(0,24);
        facet.close();
        PrimmGlyphs.outline(glyph, outlinePath, 0);
        PrimmGlyphs.outlineDetails(glyph, detailsPath);
        PrimmGlyphs.filled(glyph, filledPath, 0);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        strokePaint.setColor(Color.WHITE);
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(Color.WHITE);
    }

    public PrimmGlyphs.Glyph getGlyph() {
        return glyph;
    }

    public void setSelected(boolean selected, boolean animated) {
        selection.setTarget(selected ? 1f : 0f, SystemClock.elapsedRealtime(),
                animated && MotionPolicy.animationsEnabled());
        invalidateSelf();
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        final Rect b = getBounds();
        if (b.isEmpty()) {
            return;
        }
        final float p = selection.update(SystemClock.elapsedRealtime());
        int mode = com.primmgram.design.Studio.Option.ICON.get();
        final float clamped = mode == 1 ? 0 : mode == 2 ? 1 : Math.max(0f, Math.min(1f, p));
        DesignSystem style = DesignEngine.system();
        if (style == DesignSystem.PIXEL) {
            fillPaint.setAlpha(alpha);
            PixelArt.tab(canvas,fillPaint,glyph,b.exactCenterX(),b.exactCenterY(),
                    Math.min(b.width(),b.height())*.86f,clamped>=.5f);
            if (selection.isRunning()) invalidateSelf();
            return;
        }
        if (style == DesignSystem.NOTHING) {
            fillPaint.setAlpha(alpha);
            PixelArt.dots(canvas, fillPaint, glyph, b.exactCenterX(), b.exactCenterY(), Math.min(b.width(), b.height()) * .92f, clamped);
            if (selection.isRunning()) invalidateSelf();
            return;
        }
        // swells mid-way; the spring's overshoot (p > 1) gives a short squash before it settles
        boolean classic = style == DesignSystem.CLASSIC;
        boolean glass = style == DesignSystem.LIQUID_GLASS;
        boolean prism = style == DesignSystem.PRISM;
        strokePaint.setStrokeWidth(classic ? 1.7f : glass ? 1.65f : prism ? 2 : STROKE);
        strokePaint.setStrokeJoin(prism ? Paint.Join.BEVEL : Paint.Join.ROUND);
        final float swell = classic ? .93f : 1f + (glass ? .18f : .28f) * p * (1f - p);
        final float unit = Math.min(b.width(), b.height()) / UNITS;

        final int save = canvas.save();
        canvas.translate(b.exactCenterX(), b.exactCenterY());
        canvas.scale(unit * swell, unit * swell);
        canvas.translate(-UNITS / 2f, -UNITS / 2f);
        if (!classic && glyph == PrimmGlyphs.Glyph.SETTINGS) {
            // six lobes: a 60 degree turn lands on the same shape
            canvas.rotate(60f * p, UNITS / 2f, UNITS / 2f);
        }

        final int outlineAlpha = (int) (alpha * (1f - clamped));
        final int fillAlpha = (int) (alpha * clamped);
        if (outlineAlpha > 0) {
            strokePaint.setAlpha(outlineAlpha);
            canvas.drawPath(outlinePath, strokePaint);
            if (!detailsPath.isEmpty()) {
                fillPaint.setAlpha(outlineAlpha);
                canvas.drawPath(detailsPath, fillPaint);
            }
        }
        if (fillAlpha > 0) {
            fillPaint.setAlpha(prism || glass ? fillAlpha * 2 / 3 : fillAlpha);
            canvas.drawPath(filledPath, fillPaint);
            if (prism || glass) {
                if (prism) canvas.clipPath(facet);
                else canvas.clipRect(0,0,24,10.5f);
                fillPaint.setAlpha(fillAlpha);
                canvas.drawPath(filledPath,fillPaint);
            }
        }
        canvas.restoreToCount(save);

        if (selection.isRunning()) {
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
        strokePaint.setColorFilter(colorFilter);
        fillPaint.setColorFilter(colorFilter);
        invalidateSelf();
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

/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;

import com.primmgram.design.ColorRole;
import com.primmgram.design.DesignEngine;
import com.primmgram.design.MotionTokens;
import com.primmgram.design.SpringValue;
import com.primmgram.design.TypeScale;

import org.telegram.messenger.AndroidUtilities;

/**
 * Material 3 Expressive common button: filled, tonal, outlined or text. Round at rest; pressing it
 * squares its corners on a fast spatial spring, as Material's shape-morphing buttons do. A state
 * layer of the label colour shows the press. Colours come from the active Material scheme
 * ({@link #updateColors()} after a theme change).
 */
public class ExpressiveButton extends TextView {

    public enum Style { FILLED, TONAL, OUTLINED, TEXT }

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint statePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final SpringValue press = new SpringValue(MotionTokens.EXPRESSIVE_FAST_SPATIAL, 0);
    private final android.graphics.Path outline = new android.graphics.Path();

    private void drawShape(Canvas c, float radius, Paint paint) {
        if (DesignEngine.isPixel()) {
            outline.rewind();
            PixelArt.path(outline,rect.left,rect.top,rect.right,rect.bottom,dp(3),true,true);
            c.drawPath(outline,paint);
        } else {
            c.drawRoundRect(rect,radius,radius,paint);
        }
    }

    private Style style;
    private int labelColor;

    public ExpressiveButton(Context context, Style style) {
        super(context);
        this.style = style;
        setGravity(Gravity.CENTER);
        setSingleLine(true);
        setTypeface(DesignEngine.isPixel() ? PixelArt.font(true) : AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, TypeScale.TITLE_MEDIUM);
        setPadding(dp(24), 0, dp(24), 0);
        setMinHeight(dp(40));
        setClickable(true);
        setFocusable(true);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(dp(1));
        updateColors();
    }

    public void setStyle(Style style) {
        this.style = style;
        updateColors();
    }

    /** Re-reads the Material scheme (call after the theme or colour source changes). */
    public void updateColors() {
        if (fillPaint == null || style == null) {
            return; // called by TextView's constructor, before this class's fields exist
        }
        final int container, label;
        switch (style) {
            case FILLED:
                container = DesignEngine.color(ColorRole.PRIMARY);
                label = DesignEngine.color(ColorRole.ON_PRIMARY);
                break;
            case TONAL:
                container = DesignEngine.color(ColorRole.SECONDARY_CONTAINER);
                label = DesignEngine.color(ColorRole.ON_SECONDARY_CONTAINER);
                break;
            default:
                container = 0;
                label = DesignEngine.color(ColorRole.PRIMARY);
                break;
        }
        fillPaint.setColor(container);
        strokePaint.setColor(DesignEngine.color(ColorRole.OUTLINE_VARIANT));
        labelColor = label;
        if (DesignEngine.hasCustomButtons() && (style == Style.FILLED || style == Style.TONAL)) {
            int tint = isEnabled() ? container : ColorUtils.setAlphaComponent(label, 31);
            if (getBackground() instanceof GlassButtonDrawable) {
                ((GlassButtonDrawable) getBackground()).setFillColor(tint);
            } else {
                setBackground(new GlassButtonDrawable(tint, ColorUtils.setAlphaComponent(label, 31)));
            }
        } else if (getBackground() instanceof GlassButtonDrawable) {
            setBackground(null);
        }
        setTextColor(isEnabled() ? label : ColorUtils.setAlphaComponent(DesignEngine.color(ColorRole.ON_SURFACE), 97));
        invalidate();
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        updateColors();
    }

    /** Corner radius when pressed: Material's pressed shape for the button size. */
    private float pressedRadius(float height) {
        if (height <= dp(40)) {
            return dp(8);
        } else if (height <= dp(56)) {
            return dp(12);
        }
        return dp(16);
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        if (press != null && !(getBackground() instanceof GlassButtonDrawable)) {
            press.setTarget(isPressed() || isFocused() ? 1f : 0f, SystemClock.elapsedRealtime(), MotionPolicy.animationsEnabled());
            invalidate();
        }
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        if (getBackground() instanceof GlassButtonDrawable) {
            super.draw(canvas);
            return;
        }
        final float p = press.update(SystemClock.elapsedRealtime());
        final float h = getHeight();
        final float round = com.primmgram.design.StyleGeometry.control(DesignEngine.system(), h, h / 2f);
        final float radius = round + (Math.min(round, pressedRadius(h)) - round) * Math.max(0f, Math.min(1.2f, p));
        rect.set(0, 0, getWidth(), h);
        final boolean enabled = isEnabled();
        // A single centred line is scrolled into the view; the shape must not scroll with it.
        canvas.save();
        canvas.translate(getScrollX(), getScrollY());
        if (style == Style.FILLED || style == Style.TONAL) {
            if (!enabled) {
                fillPaint.setAlpha(31);
            }
            drawShape(canvas, radius, fillPaint);
            fillPaint.setAlpha(255);
        } else if (style == Style.OUTLINED) {
            final float inset = strokePaint.getStrokeWidth() / 2f;
            rect.inset(inset, inset);
            drawShape(canvas, radius, strokePaint);
            rect.set(0, 0, getWidth(), h);
        }
        if (enabled && p > 0.01f) {
            // Material's pressed state layer: 10% of the label colour
            statePaint.setColor(ColorUtils.setAlphaComponent(labelColor, (int) (25 * Math.min(1f, p))));
            drawShape(canvas, radius, statePaint);
        }
        canvas.restore();
        super.draw(canvas);
        if (press.isRunning()) {
            invalidate();
        }
    }
}

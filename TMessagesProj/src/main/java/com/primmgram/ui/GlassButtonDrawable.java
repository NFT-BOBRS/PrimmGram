/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import android.animation.ValueAnimator;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.RoundRectShape;
import android.os.Build;
import android.os.SystemClock;
import android.util.StateSet;

import com.primmgram.design.DesignEngine;
import com.primmgram.design.MotionTokens;
import com.primmgram.design.SpringValue;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.Cells.BaseCell;

/** Keeps Telegram's ripple and recolourable first layer. Never takes over the view's touch listener. */
public final class GlassButtonDrawable extends BaseCell.RippleDrawableSafe {
    private final SpringValue press = new SpringValue(DesignEngine.motion().scaled(MotionTokens.EXPRESSIVE_FAST_SPATIAL), 0);
    private final android.graphics.Path pixelClip = new android.graphics.Path();
    private final Paint pixelEdge = new Paint();
    private final Paint light = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix matrix = new Matrix();
    private final RectF body = new RectF();
    private final float density = AndroidUtilities.density;
    private RadialGradient glow;
    private final Paint prism = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix spectrum = new Matrix();
    private float x, y;
    private boolean touched;

    public GlassButtonDrawable(int fill, int ripple) {
        super(ColorStateList.valueOf(ripple), capsule(fill), capsule(0xffffffff));
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(Math.max(1f, .85f * density));
    }

    public void setFillColor(int color) {
        Paint fill = ((ShapeDrawable) getDrawable(0)).getPaint();
        if (fill.getColor() != color) {
            fill.setColor(color);
            invalidateSelf();
        }
    }

    private static ShapeDrawable capsule(int color) {
        final float r = DesignEngine.isPixel() ? 0 : AndroidUtilities.dp(512);
        ShapeDrawable shape = new ShapeDrawable(new RoundRectShape(new float[]{r,r,r,r,r,r,r,r}, null, null));
        shape.getPaint().setColor(color);
        return shape;
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        super.onBoundsChange(bounds);
        if (body == null || bounds.isEmpty()) return;
        body.set(bounds);
        if (DesignEngine.isPixel()) {
            pixelClip.rewind();
            PixelArt.path(pixelClip,body.left,body.top,body.right,body.bottom,AndroidUtilities.dp(3),true,true);
            return;
        }
        float inset = edge.getStrokeWidth() / 2f;
        body.inset(inset, inset);
        edge.setShader(new LinearGradient(body.left, body.top, body.right, body.bottom,
                new int[]{0xcaffffff, 0x33ffffff, 0x18002650, 0x99ffffff},
                new float[]{0, .32f, .65f, 1}, Shader.TileMode.CLAMP));
        light.setShader(new LinearGradient(0, body.top, 0, body.bottom,
                new int[]{0x38ffffff, 0x03ffffff, 0x13002b60, 0x20ffffff},
                new float[]{0, .42f, .84f, 1}, Shader.TileMode.CLAMP));
        prism.setShader(new LinearGradient(body.left, body.top, body.right, body.bottom,
                new int[]{0x626b49fa, 0x4562e4ef, 0x55fc76b7, 0x626b49fa}, null, Shader.TileMode.REPEAT));
        glow = new RadialGradient(0, 0, Math.max(1, bounds.height() * 1.45f),
                0x77ffffff, 0x00ffffff, Shader.TileMode.CLAMP);
    }

    @Override
    public void setHotspot(float x, float y) {
        super.setHotspot(x, y);
        this.x = x;
        this.y = y;
        touched = true;
        invalidateSelf();
    }

    private static boolean motionEnabled() {
        return Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled();
    }

    @Override
    protected boolean onStateChange(int[] state) {
        boolean changed = super.onStateChange(state);
        if (press == null) return changed;
        boolean down = StateSet.stateSetMatches(PRESSED, state);
        press.setTarget(down ? 1 : 0, SystemClock.uptimeMillis(), motionEnabled());
        return true;
    }

    private static final int[] PRESSED = {android.R.attr.state_pressed};

    @Override
    public void draw(Canvas canvas) {
        if (body.isEmpty() || getBounds().isEmpty()) return;
        final float p = press.update(SystemClock.uptimeMillis());
        if (DesignEngine.isPixel()) {
            int layer = canvas.save();
            if (!pixelClip.isEmpty()) canvas.clipPath(pixelClip);
            super.draw(canvas);
            PixelArt.bevel(canvas,pixelEdge,body.left,body.top,body.right,body.bottom,getAlpha(),p>.45f);
            canvas.restoreToCount(layer);
            if (press.isRunning()) invalidateSelf();
            return;
        }
        final float fx = touched ? x : body.centerX();
        final float fy = touched ? y : body.centerY();
        final int save = canvas.save();
        // Leave room inside the hit box so clipping parents don't cut off the spring.
        if (motionEnabled()) {
            float pad = Math.min(2.5f * density, Math.min(body.height(), body.width()) * .06f);
            float growth = pad * (1 - .85f * p);
            float dx = (float) Math.tanh((fx - body.centerX()) / (90 * density));
            float dy = (float) Math.tanh((fy - body.centerY()) / (36 * density));
            canvas.translate(dx * pad * p, dy * pad * p);
            canvas.scale(1 - 2 * growth / body.width(), 1 - 2 * growth / body.height(),
                    body.centerX(), body.centerY());
        }
        Paint fill = ((ShapeDrawable) getDrawable(0)).getPaint();
        int alpha = fill.getAlpha();
        fill.setAlpha(Math.round(alpha * (.97f - .065f * DesignEngine.glassLevel())));
        super.draw(canvas);
        fill.setAlpha(alpha);
        float radius = Math.min(body.height(), body.width()) / 2;
        if (DesignEngine.isPrism() && prism.getShader() != null) {
            spectrum.setTranslate(body.width() * p * .48f, 0);
            prism.getShader().setLocalMatrix(spectrum);
            prism.setAlpha(getAlpha());
            canvas.drawRoundRect(body, radius, radius, prism);
        }
        light.setAlpha(getAlpha());
        canvas.drawRoundRect(body, radius, radius, light);
        if (p > 0 && glow != null) {
            matrix.setTranslate(fx, fy);
            glow.setLocalMatrix(matrix);
            Shader sheen = light.getShader();
            light.setShader(glow);
            light.setAlpha(Math.round(getAlpha() * Math.min(1f, p)));
            canvas.drawRoundRect(body, radius, radius, light);
            light.setShader(sheen);
        }
        edge.setAlpha(getAlpha());
        canvas.drawRoundRect(body, radius, radius, edge);
        canvas.restoreToCount(save);
        if (press.isRunning()) invalidateSelf();
        else if (p == 0) touched = false;
    }
}

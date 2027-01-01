/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.RoundRectShape;
import android.os.SystemClock;
import android.util.StateSet;

import com.primmgram.design.DesignEngine;
import com.primmgram.design.DesignSystem;
import com.primmgram.design.StyleGeometry;
import com.primmgram.design.MotionTokens;
import com.primmgram.design.SpringValue;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.Cells.BaseCell;
import org.telegram.ui.Cells.RippleDrawableSafe;

/** Keeps Telegram's ripple and recolourable first layer. Never takes over the view's touch listener. */
public final class GlassButtonDrawable extends RippleDrawableSafe {
    private final SpringValue press = new SpringValue(DesignEngine.motion().scaled(MotionTokens.EXPRESSIVE_FAST_SPATIAL), 0);
    private final android.graphics.Path pixelClip = new android.graphics.Path();
    private final Paint pixelEdge = new Paint();
    private final Paint light = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final StyleFinish finish = new StyleFinish();
    private DesignSystem rendered;
    private final Matrix matrix = new Matrix();
    private final RectF body = new RectF();
    private final float density = AndroidUtilities.density;
    private RadialGradient glow;
    private float x, y;
    private boolean touched;

    public GlassButtonDrawable(int fill, int ripple) {
        super(ColorStateList.valueOf(ripple), layer(fill), layer(0xffffffff));
    }

    public void setFillColor(int color) {
        Paint fill = ((ShapeDrawable) getDrawable(0)).getPaint();
        if (fill.getColor() != color) {
            fill.setColor(color);
            invalidateSelf();
        }
    }

    private static ShapeDrawable layer(int color) {
        ShapeDrawable shape = new ShapeDrawable(new RoundRectShape(new float[8], null, null));
        shape.getPaint().setColor(color);
        return shape;
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        super.onBoundsChange(bounds);
        rendered = null;
    }

    private void updateShape(Rect bounds) {
        rendered = DesignEngine.system();
        body.set(bounds);
        float size = Math.min(body.width(),body.height());
        float r = StyleGeometry.control(rendered,size,size/2);
        // Keep both the tintable fill and the ripple mask in sync across live style changes.
        float[] radii = {r,r,r,r,r,r,r,r};
        for (int i=0;i<getNumberOfLayers();i++) {
            if (getDrawable(i) instanceof ShapeDrawable) {
                ((ShapeDrawable)getDrawable(i)).setShape(new RoundRectShape(radii,null,null));
            }
        }
        pixelClip.rewind();
        if (rendered == DesignSystem.PIXEL) {
            PixelArt.path(pixelClip,body.left,body.top,body.right,body.bottom,AndroidUtilities.dp(3),true,true);
            return;
        }
        float inset = Math.min(size/4,Math.max(.5f,.45f*density));
        body.inset(inset,inset);
        glow = new RadialGradient(0,0,Math.max(1,bounds.height()*1.25f),
                rendered == DesignSystem.PRISM ? 0x7f97fffa : 0x73ffffff,0x00ffffff,android.graphics.Shader.TileMode.CLAMP);
    }

    @Override
    public void setHotspot(float x, float y) {
        super.setHotspot(x, y);
        this.x = x;
        this.y = y;
        touched = true;
        invalidateSelf();
    }

    @Override
    protected boolean onStateChange(int[] state) {
        boolean changed = super.onStateChange(state);
        if (press == null) return changed;
        boolean down = StateSet.stateSetMatches(PRESSED, state);
        if (down && water != null && press.target() == 0) water.splash(body.width() > 0 && touched ? (x - body.left) / body.width() : .5f, -5);
        press.setTarget(down ? 1 : 0, SystemClock.uptimeMillis(), MotionPolicy.animationsEnabled());
        return true;
    }

    private static final int[] PRESSED = {android.R.attr.state_pressed};

    @Override
    public void draw(Canvas canvas) {
        if (getBounds().isEmpty()) return;
        if (rendered != DesignEngine.system()) updateShape(getBounds());
        if (!DesignEngine.hasCustomButtons()) {
            super.draw(canvas);
            return;
        }
        final float p = press.update(SystemClock.uptimeMillis());
        if (DesignEngine.isPixel()) {
            int layer = canvas.save();
            if (!pixelClip.isEmpty()) canvas.clipPath(pixelClip);
            super.draw(canvas);
            if (((ShapeDrawable)getDrawable(0)).getPaint().getAlpha() > 0) {
                PixelArt.bevel(canvas,pixelEdge,body.left,body.top,body.right,body.bottom,getAlpha(),p>.45f);
            }
            canvas.restoreToCount(layer);
            if (press.isRunning()) invalidateSelf();
            return;
        }
        final float fx = touched ? x : body.centerX();
        final float fy = touched ? y : body.centerY();
        final int save = canvas.save();
        // Leave room inside the hit box so clipping parents don't cut off the spring.
        if (MotionPolicy.animationsEnabled()) {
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
        float radius = StyleGeometry.control(rendered,Math.min(body.height(),body.width()),body.height()/2);
        int intensity = getAlpha() * Math.min(255,alpha * 3) / 255;
        if (rendered == DesignSystem.WATER && intensity > 90) drawWater(canvas,radius,fill.getColor(),intensity);
        finish.round(canvas,body.left,body.top,body.right,body.bottom,radius,rendered,intensity);
        if (p > 0 && glow != null) {
            matrix.setTranslate(fx, fy);
            glow.setLocalMatrix(matrix);
            light.setShader(glow);
            light.setAlpha(Math.round(getAlpha() * Math.min(1f, p)));
            canvas.drawRoundRect(body,radius,radius,light);
        }
        canvas.restoreToCount(save);
        if (press.isRunning()) invalidateSelf();
        else if (p == 0) touched = false;
    }

    private Water.Fill water;
    private final android.graphics.Path vessel = new android.graphics.Path();

    /** The button is a vessel: the water in it rocks when it is pressed. */
    private void drawWater(Canvas canvas, float radius, int fill, int alpha) {
        if (water == null) water = new Water.Fill(true);
        final boolean rocks = water.advance();
        final boolean light = androidx.core.graphics.ColorUtils.calculateLuminance(fill) > .45;
        vessel.rewind();
        vessel.addRoundRect(body,radius,radius,android.graphics.Path.Direction.CW);
        canvas.save();
        canvas.clipPath(vessel);
        final int a = Math.min(255,alpha);
        water.draw(canvas,body.left,body.top,body.right,body.bottom,.5f,1.9f*density,Water.seconds(),body.width()%7,
                androidx.core.graphics.ColorUtils.setAlphaComponent(light ? 0xff005a75 : 0xffffffff,(light ? 30 : 34)*a/255),
                androidx.core.graphics.ColorUtils.setAlphaComponent(light ? 0xff005a75 : 0xffffffff,(light ? 20 : 22)*a/255));
        canvas.restore();
        if (rocks) invalidateSelf();
    }
}

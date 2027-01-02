/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import androidx.core.graphics.ColorUtils;
import com.primmgram.design.DesignSystem;
import com.primmgram.design.StyleGeometry;

/** Keeps the user's theme paint (including gradients) as the message background. */
public final class BubbleSkin {
    private final Paint overlay = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix transform = new Matrix();
    private final float[] radii = new float[8];
    private final Path sample = new Path();
    private StyleFinish light;
    private Water.Shallows water;
    private LinearGradient tint;
    private int accent;

    private float corner;

    /** The radius of the upper left corner, where a drop has its glint. */
    public BubbleSkin corner(float radius) {
        corner = radius;
        return this;
    }

    public void draw(Canvas canvas, Paint base, Path path, DesignSystem style, int fill, int color,
                     float l, float t, float r, float b) {
        int alpha = base.getAlpha();
        if (alpha == 0 || r <= l || b <= t) return;
        if (fill == 2) base.setAlpha(Math.round(alpha * .86f));
        canvas.drawPath(path,base);
        if (fill == 2) base.setAlpha(alpha);
        if (fill == 1) {
            if (tint == null || color != accent) {
                accent = color;
                tint = new LinearGradient(0,0,1,.4f,ColorUtils.setAlphaComponent(color,50),
                        ColorUtils.setAlphaComponent(color,3),Shader.TileMode.CLAMP);
            }
            transform.setScale(r-l,b-t);
            transform.postTranslate(l,t);
            tint.setLocalMatrix(transform);
            overlay.setShader(tint);
            overlay.setAlpha(alpha);
            canvas.drawPath(path,overlay);
            overlay.setShader(null);
        }
        if (style == DesignSystem.PIXEL) {
            int save = canvas.save();
            canvas.clipPath(path);
            PixelArt.bevel(canvas,overlay,l,t,r,b,alpha,false);
            canvas.restoreToCount(save);
        } else if (style == DesignSystem.NOTHING && fill != 2) {
            // a hairline, so that grey on black still reads as a card
            overlay.setStyle(Paint.Style.STROKE);
            overlay.setStrokeWidth(org.telegram.messenger.AndroidUtilities.dpf2(.8f));
            overlay.setColor(ColorUtils.setAlphaComponent(ColorUtils.calculateLuminance(base.getColor()) > .3 ? 0xff000000 : 0xffffffff, alpha * 26 / 255));
            canvas.drawPath(path, overlay);
            overlay.setStyle(Paint.Style.FILL);
        } else if (style == DesignSystem.WATER) {
            if (light == null) light = new StyleFinish();
            if (water == null) water = new Water.Shallows();
            // the time stands at the bottom, where a drop is brightest: on a dark bubble it would fade
            final boolean dark = ColorUtils.calculateLuminance(base.getColor()) < .3;
            water.draw(canvas,path,l,t,r,b,Math.min(org.telegram.messenger.AndroidUtilities.dpf2(15),(b - t) * .32f),alpha * (dark ? 4 : 7) / 10);
            light.draw(canvas,path,l,t,r,b,style,alpha * (dark ? 5 : 9) / 10);
            light.glint(canvas,l,t,r,b,corner,alpha * 2 / 3);
        } else if (style == DesignSystem.LIQUID_GLASS || style == DesignSystem.PRISM || fill == 2) {
            if (light == null) light = new StyleFinish();
            light.draw(canvas,path,l,t,r,b,style == DesignSystem.PRISM ? style : DesignSystem.LIQUID_GLASS,
                    fill == 2 ? alpha : alpha * 2 / 3);
        }
    }

    void preview(Canvas canvas, Paint base, DesignSystem style, int shape, int fill, int color,
                 float l, float t, float r, float b, float unit, float radius, boolean outgoing) {
        sample.rewind();
        float rad = Math.min(Math.min(b-t,r-l)/2,shape == 0 ? radius : unit*(shape == 1 ? 7 : 22));
        if (style == DesignSystem.PIXEL) {
            PixelArt.path(sample,l,t,r,b,StyleGeometry.step(shape,rad,unit),true,true);
        } else {
            StyleGeometry.bubble(radii,style,rad,0,unit,outgoing,false,false,false,true,true);
            sample.addRoundRect(l,t,r,b,radii,Path.Direction.CW);
            if (style == DesignSystem.CLASSIC && shape == 0) {
                float edge = outgoing ? r : l, dx = outgoing ? unit : -unit;
                sample.moveTo(edge-4*dx,b);
                if (outgoing) {
                    sample.lineTo(edge,b-9*unit);
                    sample.quadTo(edge,b-3*unit,edge+5*dx,b);
                } else {
                    sample.lineTo(edge+5*dx,b);
                    sample.quadTo(edge,b-3*unit,edge,b-9*unit);
                }
                sample.close();
            }
        }
        corner(rad).draw(canvas,base,sample,style,fill,color,l,t,r,b);
    }
}

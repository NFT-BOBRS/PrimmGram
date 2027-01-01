/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import com.primmgram.design.DesignSystem;
import org.telegram.messenger.AndroidUtilities;

/** Highlights in local surface coordinates. Keep one instance per drawing owner. */
public final class StyleFinish {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix transform = new Matrix();
    private final Path rounded = new Path();
    private DesignSystem cached;
    private LinearGradient body, rim;

    private void prepare(DesignSystem style) {
        if (style == cached) return;
        cached = style;
        if (style == DesignSystem.PRISM) {
            body = new LinearGradient(0, 0, 1, .32f,
                    new int[]{0x497e56ff,0x354cceef,0x113eeedb,0x409080ff,0x27fe78ac},
                    new float[]{0,.32f,.55f,.555f,1}, Shader.TileMode.CLAMP);
            rim = new LinearGradient(0, 0, 1, .55f,
                    new int[]{0xcc9e81ff,0xc658e5ec,0x829779ff,0xb6ff8fb7},null,Shader.TileMode.CLAMP);
        } else if (style == DesignSystem.WATER) {
            // a drop: the light comes in at the top and gathers at the bottom
            body = new LinearGradient(0, 0, .12f, 1,
                    new int[]{0x3affffff,0x10ffffff,0x00ffffff,0x12087a9c,0x0c62dbf4,0x48c9f6ff},
                    new float[]{0,.16f,.42f,.7f,.84f,1},Shader.TileMode.CLAMP);
            rim = new LinearGradient(0, 0, .4f, 1,
                    new int[]{0xf0ffffff,0x48d5f7ff,0x32087a9c,0xc4d9faff},null,Shader.TileMode.CLAMP);
        } else {
            body = new LinearGradient(0, 0, 0, 1,
                    new int[]{0x43ffffff,0x11ffffff,0x00ffffff,0x0d152954,0x21ffffff},
                    new float[]{0,.23f,.47f,.84f,1},Shader.TileMode.CLAMP);
            rim = new LinearGradient(0, 0, .35f, 1,
                    new int[]{0xe6ffffff,0x54ffffff,0x22083456,0x9dffffff},null,Shader.TileMode.CLAMP);
        }
    }

    public void round(Canvas canvas, float l, float t, float r, float b, float radius,
                      DesignSystem style, int alpha) {
        if (!has(style)) return;
        rounded.rewind();
        rounded.addRoundRect(l,t,r,b,radius,radius,Path.Direction.CW);
        draw(canvas,rounded,l,t,r,b,style,alpha);
        if (style == DesignSystem.WATER) glint(canvas,l,t,r,b,radius,alpha);
    }

    private static boolean has(DesignSystem style) {
        return style == DesignSystem.PRISM || style == DesignSystem.LIQUID_GLASS || style == DesignSystem.WATER;
    }

    /** The window in a drop: a short bright arc in its upper left corner and a dot behind it. */
    public void glint(Canvas canvas, float l, float t, float r, float b, float radius, int alpha) {
        final float side = Math.min(r - l, b - t), unit = AndroidUtilities.dpf2(1);
        final float corner = Math.min(radius, side / 2);
        if (side < 13 * unit || corner < 6 * unit || alpha <= 0) return;
        final float gap = Math.min(4.2f * unit, side * .13f), arc = corner - gap;
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(Math.min(2.1f * unit, side * .065f));
        paint.setColor(0xffffffff);
        paint.setAlpha(Math.min(255, alpha) * 205 / 255);
        canvas.drawArc(l + gap, t + gap, l + gap + 2 * arc, t + gap + 2 * arc, 207, 42, false, paint);
        canvas.drawArc(l + gap, t + gap, l + gap + 2 * arc, t + gap + 2 * arc, 190, 1, false, paint);
        paint.setStrokeCap(Paint.Cap.BUTT);
        paint.setColor(0xff000000);
    }

    public void draw(Canvas canvas, Path path, float l, float t, float r, float b,
                     DesignSystem style, int alpha) {
        if (alpha <= 0 || r <= l || b <= t || !has(style)) return;
        prepare(style);
        transform.setScale(r-l,b-t);
        transform.postTranslate(l,t);
        body.setLocalMatrix(transform);
        rim.setLocalMatrix(transform);
        paint.setAlpha(Math.min(255,alpha));
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(body);
        canvas.drawPath(path,paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1, AndroidUtilities.dpf2(.85f)));
        paint.setShader(rim);
        canvas.drawPath(path,paint);
    }
}

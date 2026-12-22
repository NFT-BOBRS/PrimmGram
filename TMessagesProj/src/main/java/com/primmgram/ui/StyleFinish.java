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
        if (style != DesignSystem.PRISM && style != DesignSystem.LIQUID_GLASS) return;
        rounded.rewind();
        rounded.addRoundRect(l,t,r,b,radius,radius,Path.Direction.CW);
        draw(canvas,rounded,l,t,r,b,style,alpha);
    }

    public void draw(Canvas canvas, Path path, float l, float t, float r, float b,
                     DesignSystem style, int alpha) {
        if (alpha <= 0 || r <= l || b <= t ||
                (style != DesignSystem.PRISM && style != DesignSystem.LIQUID_GLASS)) return;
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

/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

import androidx.core.graphics.ColorUtils;

import com.primmgram.design.ColorRole;
import com.primmgram.design.DesignEngine;
import com.primmgram.design.Studio;
import com.primmgram.design.WaterSurface;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.CubicBezierInterpolator;

/** The left edge of a page that comes in, or leaves, as a wave. It is steepest at the finger and straight when the page stands. */
public final class WaterEdge {
    private final Path path = new Path();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float x, width, height, amp, reach, centre, time;

    /** The wave starts softly and runs out softly, in the time that any page takes. */
    public static final CubicBezierInterpolator EASE = new CubicBezierInterpolator(.36, .04, .24, 1);

    public static boolean on() {
        return DesignEngine.isWater() && MotionPolicy.animationsEnabled();
    }

    /**
     * @param x the edge, from 0 (the page covers the screen) to {@code width} (it is gone)
     * @param lead 1 when the finger pulls the edge along with it, -1 when the page comes towards the finger
     */
    public void place(float x, float width, float height, float fingerY, float lead, float time) {
        this.width = width;
        this.height = height;
        this.time = time;
        final float part = Math.max(0, Math.min(1, x / Math.max(1, width)));
        final float open = (float) Math.sqrt(Math.sin(Math.PI * part));
        amp = dpf2(Studio.Option.WAVES.get() == 2 ? 17 : 11) * open;
        reach = dpf2(58) * open * lead;
        // never outside the page itself, which has nothing to show there
        this.x = x + amp + Math.max(.25f * reach, -.75f * reach);
        centre = fingerY < 0 || fingerY > height ? height * .6f : fingerY;
    }

    private float at(float y, float shift, float turn) {
        final float d = (y - centre) / (height * .24f);
        return x + reach / (1 + d * d) - reach * .25f + amp * WaterSurface.swell(y / dpf2(62) + turn, time * 2.6f) - shift;
    }

    private void build(float shift, float turn, boolean close) {
        final int n = 40;
        path.rewind();
        float py = -dpf2(2), px = at(py, shift, turn);
        path.moveTo(px, py);
        for (int i = 1; i <= n; i++) {
            final float y = height * i / n * 1.01f, nx = at(y, shift, turn);
            path.quadTo(px, py, (px + nx) / 2, (py + y) / 2);
            px = nx;
            py = y;
        }
        path.lineTo(px, py);
        if (!close) return;
        // far enough to the right for a page that is still on its way
        path.lineTo(width * 1.5f, py);
        path.lineTo(width * 1.5f, -dpf2(2));
        path.close();
    }

    /** The water in front of the page, over the page below. */
    public void drawWater(Canvas canvas) {
        final int color = Water.color(ColorRole.PRIMARY, Theme.isCurrentThemeDark());
        final float far = amp * 1.7f;
        paint.setStyle(Paint.Style.FILL);
        for (int i = 2; i > 0; i--) {
            build(far * i, .9f * i, true);
            paint.setColor(ColorUtils.setAlphaComponent(color, i == 2 ? 44 : 78));
            canvas.drawPath(path, paint);
        }
    }

    public void clip(Canvas canvas) {
        build(0, 0, true);
        canvas.clipPath(path);
    }

    /** Foam on the crest. */
    public void drawCrest(Canvas canvas) {
        build(0, 0, false);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dpf2(5));
        paint.setColor(0x38ffffff);
        canvas.drawPath(path, paint);
        paint.setStrokeWidth(dpf2(1.6f));
        paint.setColor(0xd8f2fdff);
        canvas.drawPath(path, paint);
    }
}

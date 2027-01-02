/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.Shader;
import android.view.View;

import com.primmgram.design.WaterSurface;

/** The head of the chat list in the Water style: a body of water with its surface turned down, over the list. */
public final class WaterHeader {
    private final Path front = new Path(), back = new Path(), edge = new Path();
    private final Rect box = new Rect();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private LinearGradient fill;
    private int width, height;
    private boolean dark, waves;
    private int solid, alpha;
    private float phase, lean, high, deep;
    private final Water.Height near = x -> high * WaterSurface.swell(x / dpf2(40) + phase, Water.seconds()) + tilt(x);
    private final Water.Height far = x -> high * 1.25f * WaterSurface.swell(x / dpf2(54) - phase * .7f + 2, -Water.seconds() * .8f) + tilt(x) * .7f;

    private float tilt(float x) {
        return lean * (2 * x / Math.max(1, width) - 1);
    }

    /**
     * Lays the two surfaces out. The front one is the clip for what lies under the header.
     * @param below how much deeper the water is than the header, for the folders and the panels that float under it
     */
    public Path shape(Rect box, float below, int scroll) {
        this.box.set(box);
        deep = box.bottom + below;
        width = box.width();
        high = dpf2(2.8f) * Water.strength();
        phase = scroll / dpf2(130);
        lean = Water.lean(width, dpf2(2.5f));
        // heights grow upwards, and this surface looks down: a hollow on top is a hump below
        Water.top(edge, box.left, box.right, deep + dpf2(2), near);
        Water.body(front, box.left, box.right, box.top, deep + dpf2(2), near);
        Water.body(back, box.left, box.right, box.top, deep + dpf2(6), far);
        return front;
    }

    /** @param solid how much of the list shows through, 255 for nothing */
    public void draw(Canvas canvas, View view, boolean dark, int solid, int alpha) {
        if (fill == null || height != (int) deep || this.dark != dark) {
            height = (int) deep;
            this.dark = dark;
            fill = new LinearGradient(0, 0, 0, Math.max(1, height), dark ? new int[]{0xff0f5f78, 0xff0a4153, 0xff072f3e} : new int[]{0xff86d2e6, 0xffa9e0ee, 0xffc9eef7},
                    new float[]{0, .55f, 1}, Shader.TileMode.CLAMP);
        }
        this.solid = solid;
        this.alpha = alpha;
        canvas.save();
        canvas.clipRect(box);
        paint.setShader(fill);
        paint.setAlpha(alpha * solid / 255);
        canvas.drawPath(front, paint);
        paint.setShader(null);
        canvas.restore();
        waves = true;
        Water.next(view);
    }

    /** The waves hang over the list, so they are drawn after it. */
    public void waves(Canvas canvas) {
        waves = false;
        canvas.save();
        canvas.clipRect(box.left, box.bottom, box.right, deep + dpf2(18));
        paint.setShader(fill);
        paint.setAlpha(alpha * 120 / 255);
        canvas.drawPath(back, paint);
        paint.setAlpha(alpha * solid / 255);
        canvas.drawPath(front, paint);
        paint.setShader(null);
        // the line of light on the surface
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dpf2(1.3f));
        paint.setColor(dark ? 0x8cb9f4ff : 0xe6ffffff);
        paint.setAlpha(paint.getAlpha() * alpha / 255);
        canvas.drawPath(edge, paint);
        paint.setStyle(Paint.Style.FILL);
        canvas.restore();
    }

    public boolean hasWaves() {
        return waves;
    }

    /** The water below the header, for what is blurred under it. */
    public void clipWaves(Canvas canvas, Rect place) {
        place.set(box.left, box.bottom, box.right, (int) (deep + dpf2(10)));
        canvas.clipRect(place);
        canvas.clipPath(front);
    }

    /** Before a frame that may have no header at all. */
    public void clear() {
        waves = false;
    }
}

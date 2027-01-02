/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;

import androidx.core.graphics.ColorUtils;

import com.primmgram.design.WaterSurface;

import org.telegram.ui.ActionBar.Theme;

/** The end of a list in the Water style: pulled further, water swells in from the edge, and runs back when let go. */
public final class WaterSwell {
    private final Path path = new Path();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float pulled, at = .5f, width, time, high;
    private boolean held;
    private long last;

    private final Water.Height near = x -> -high * hill(x) - dpf2(2) * swell(x, 1), far = x -> -high * 1.35f * hill(x) - dpf2(3) * swell(x, -1);

    private float hill(float x) {
        return .3f + .7f * WaterSurface.bump(x / width - at, .75f);
    }

    private float swell(float x, int way) {
        return Math.min(1, pulled * 5) * (1 + WaterSurface.swell(x / dpf2(30) + way, time * way));
    }

    /** @param delta a part of the list's height, @param where the finger is along the edge, 0 to 1 */
    public void pull(float delta, float where) {
        pulled = Math.max(0, Math.min(1, pulled + delta));
        at += (where - at) * .3f;
        held = true;
    }

    public void absorb(int velocity) {
        pulled = Math.max(pulled, Math.min(.5f, Math.abs(velocity) / 16000f));
        held = false;
    }

    public void release() {
        held = false;
    }

    /** Draws at the top of the canvas, over the whole width; returns whether it moves on. */
    public boolean draw(Canvas canvas, int width) {
        final long now = SystemClock.uptimeMillis();
        final float dt = Math.min(.05f, (now - last) / 1000f);
        last = now;
        if (!held) pulled *= (float) Math.exp(-dt / .13f);
        if (pulled < .004f) {
            pulled = 0;
            return false;
        }
        this.width = width;
        time = now % 100000 / 420f;
        high = Math.min(dpf2(104), width * .6f) * (1 - (float) Math.exp(-pulled * 2.3f));
        final boolean dark = Theme.isCurrentThemeDark();
        final int primary = Water.aqua(dark);
        Water.body(path, 0, width, -dpf2(4), 0, far);
        paint.setColor(ColorUtils.setAlphaComponent(primary, dark ? 46 : 60));
        canvas.drawPath(path, paint);
        Water.body(path, 0, width, -dpf2(4), 0, near);
        paint.setColor(ColorUtils.setAlphaComponent(primary, dark ? 92 : 120));
        canvas.drawPath(path, paint);
        return true;
    }
}

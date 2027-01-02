/* PrimmGram, GPL v2 or later. */
package com.primmgram.design;

import android.view.animation.Interpolator;

/**
 * An animation that a slow frame cannot throw forward. A frame that took long moves things only
 * as far as an ordinary one; what is missing is made up for on the rest of the way, so the
 * animation still ends when it was going to. One for each animation: animators of one length that
 * start together can share it, others need their own, they are at different times in the same frame.
 */
public final class Steady implements Interpolator {
    /** The longest frame that counts in full: a screen that shows 30 a second is not held back. */
    private static final float FRAME_MS = 34;

    private final Interpolator curve;
    private final float cap;
    private float last, lag, since;

    private Steady(Interpolator curve, float durationMs) {
        this.curve = curve;
        cap = FRAME_MS / Math.max(FRAME_MS, durationMs);
    }

    public static Steady of(Interpolator curve, float durationMs) {
        return new Steady(curve, durationMs);
    }

    /** The time to show at the time {@code t}, both from 0 to 1. */
    public float time(float t) {
        if (t >= 1) return 1;
        // A little back is not a new start, it is another animator that lasts longer.
        if (t <= 0 || t < last && t <= cap) {
            last = lag = since = 0;
            if (t <= 0) return 0;
        }
        if (t - last > cap) {
            lag = t - (shown(last) + cap);
            since = t;
        }
        last = Math.max(last, t);
        return shown(t);
    }

    private float shown(float t) {
        return Math.max(0, t - lag * (1 - t) / (1 - since));
    }

    @Override public float getInterpolation(float t) {
        return curve.getInterpolation(time(t));
    }
}

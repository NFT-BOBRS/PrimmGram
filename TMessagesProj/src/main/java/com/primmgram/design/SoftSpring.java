/* PrimmGram, GPL v2 or later. */
package com.primmgram.design;

import android.view.animation.Interpolator;

/**
 * Springs for code that animates with a duration: they start softly, or at the speed of the finger
 * that let go, and slow down without a visible stop. Always 0 at the start and exactly 1 at the end.
 */
public final class SoftSpring implements Interpolator {
    /** Moving something into place. */
    public static final SoftSpring SMOOTH = new SoftSpring(9, 1.5f);
    /** Sending something away: it is already moving. */
    public static final SoftSpring AWAY = new SoftSpring(7, 3);

    private final float force, start, end;

    /** {@code start}: the speed at the start, in distances per duration; no overshoot up to {@code force}. */
    public SoftSpring(float force, float start) {
        this.force = force;
        this.start = Math.max(0, Math.min(force, start));
        end = raw(1);
    }

    private float raw(float t) {
        return 1 - (1 + (force - start) * t) * (float) Math.exp(-force * t);
    }

    @Override
    public float getInterpolation(float t) {
        return t <= 0 ? 0 : t >= 1 ? 1 : raw(t) / end;
    }

    /** Goes on at the speed of a finger, in pixels per second towards the target. */
    public static SoftSpring released(float speed, float distance, long durationMs) {
        return new SoftSpring(8, distance <= 0 ? 0 : Math.max(1.5f, speed * durationMs / 1000f / distance));
    }

    /** How long a page let go {@code distance} pixels from its place takes to settle. */
    public static int snapMs(float distance, float width) {
        return width <= 0 ? 240 : 240 + (int) (160 * Math.min(1, Math.abs(distance) / width));
    }

    /** With a bounce: {@code damping} 1 has none, .5 passes the target by a sixth. */
    public static Interpolator bouncy(float damping) {
        final float z = Math.max(.35f, Math.min(.99f, damping)), w = 6 / z;
        final MotionTokens.Spring spring = new MotionTokens.Spring(z, w * w);
        final float rest = 1 - SpringCurve.value(spring, 1);
        return t -> t <= 0 ? 0 : t >= 1 ? 1 : SpringCurve.value(spring, t) + rest * t;
    }

    /** The same feel for code written with an overshoot tension. */
    public static Interpolator tension(float tension) {
        return bouncy(Math.max(.5f, .85f - .07f * tension));
    }
}

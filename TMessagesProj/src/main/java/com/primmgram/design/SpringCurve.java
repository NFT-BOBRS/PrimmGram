/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

/**
 * The position of an underdamped spring released from 0 towards 1, as a function of time: for
 * animations driven by a clock instead of a SpringAnimation (drawables, canvas-drawn cells). Uses
 * the same damping ratio and stiffness as {@link MotionTokens.Spring}.
 */
public final class SpringCurve {

    private SpringCurve() {
    }

    /** Position at {@code seconds} after release (1 = target; may overshoot for damping < 1). */
    public static float value(MotionTokens.Spring spring, float seconds) {
        if (seconds <= 0) {
            return 0;
        }
        final double w0 = Math.sqrt(spring.stiffness);
        final double z = spring.dampingRatio;
        if (z >= 1) {
            // critically damped (effects springs)
            final double e = Math.exp(-w0 * seconds);
            return (float) (1 - e * (1 + w0 * seconds));
        }
        final double wd = w0 * Math.sqrt(1 - z * z);
        final double e = Math.exp(-z * w0 * seconds);
        return (float) (1 - e * (Math.cos(wd * seconds) + z * w0 / wd * Math.sin(wd * seconds)));
    }

    /** Time after which the spring stays within {@code epsilon} of its target. */
    public static float settleSeconds(MotionTokens.Spring spring, float epsilon) {
        final double w0 = Math.sqrt(spring.stiffness);
        final double z = spring.dampingRatio;
        // the distance to the target never exceeds this envelope, which only decreases
        double t = 0;
        final double dt = 0.001;
        while (t < 60) {
            final double envelope = z >= 1
                ? Math.exp(-w0 * t) * (1 + w0 * t)
                : Math.exp(-z * w0 * t) / Math.sqrt(1 - z * z);
            if (envelope < epsilon) {
                break;
            }
            t += dt;
        }
        return (float) t;
    }
}

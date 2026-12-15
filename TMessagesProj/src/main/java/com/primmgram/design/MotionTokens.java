/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

/**
 * Material 3 Expressive motion: spring physics instead of fixed durations. Spatial springs (position,
 * size, shape) may overshoot; effects springs (colour, opacity) never do.
 */
public final class MotionTokens {

    /** A spring: damping ratio and stiffness, as used by {@code androidx.dynamicanimation}. */
    public static final class Spring {
        public final float dampingRatio;
        public final float stiffness;

        public Spring(float dampingRatio, float stiffness) {
            this.dampingRatio = dampingRatio;
            this.stiffness = stiffness;
        }
    }

    // Material 3 Expressive motion scheme, "expressive".
    public static final Spring EXPRESSIVE_FAST_SPATIAL = new Spring(0.6f, 800f);
    public static final Spring EXPRESSIVE_DEFAULT_SPATIAL = new Spring(0.8f, 380f);
    public static final Spring EXPRESSIVE_SLOW_SPATIAL = new Spring(0.8f, 200f);
    // Material 3 Expressive motion scheme, "standard" (calmer, for utilitarian transitions).
    public static final Spring STANDARD_FAST_SPATIAL = new Spring(0.9f, 1400f);
    public static final Spring STANDARD_DEFAULT_SPATIAL = new Spring(0.9f, 700f);
    public static final Spring STANDARD_SLOW_SPATIAL = new Spring(0.9f, 300f);
    // Effects (both schemes).
    public static final Spring FAST_EFFECTS = new Spring(1f, 3800f);
    public static final Spring DEFAULT_EFFECTS = new Spring(1f, 1600f);
    public static final Spring SLOW_EFFECTS = new Spring(1f, 800f);

    /** Animation speed from the design settings: 1 = Material, 2 = twice as fast, 0.5 = half. */
    public final float speed;

    public MotionTokens(float speed) {
        this.speed = Math.max(0.25f, Math.min(4f, speed));
    }

    /** Spring with stiffness scaled for the speed setting (a spring's period scales with 1/sqrt(stiffness)). */
    public Spring scaled(Spring spring) {
        return new Spring(spring.dampingRatio, spring.stiffness * speed * speed);
    }

    /** Duration for code that still animates with fixed durations, scaled for the speed setting. */
    public long duration(long materialMs) {
        return Math.max(1, Math.round(materialMs / speed));
    }
}

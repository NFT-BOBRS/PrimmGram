/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

/**
 * A value that follows its target on a Material spring, read by time while drawing (no animator
 * objects, nothing allocated per frame). A new target starts from the value shown at that moment.
 */
public final class SpringValue {

    private final MotionTokens.Spring spring;
    private float from, to, current;
    private long startMs;
    private float settleSeconds;
    private boolean running;

    public SpringValue(MotionTokens.Spring spring, float initial) {
        this.spring = spring;
        from = to = current = initial;
    }

    /** Moves towards {@code target}; {@code animate} false (or animations off) jumps there. */
    public void setTarget(float target, long nowMs, boolean animate) {
        if (target == to && (running || current == target)) {
            return;
        }
        if (!animate) {
            from = to = current = target;
            running = false;
            return;
        }
        update(nowMs);
        from = current;
        to = target;
        startMs = nowMs;
        settleSeconds = SpringCurve.settleSeconds(spring, 0.002f);
        running = true;
    }

    /** Updates and returns the value at {@code nowMs}. */
    public float update(long nowMs) {
        if (running) {
            final float t = (nowMs - startMs) / 1000f;
            if (t >= settleSeconds) {
                current = to;
                running = false;
            } else {
                current = from + (to - from) * SpringCurve.value(spring, Math.max(0, t));
            }
        }
        return current;
    }

    public boolean isRunning() {
        return running;
    }

    public float target() {
        return to;
    }
}

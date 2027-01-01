/* PrimmGram, GPL v2 or later */
package com.primmgram.design;

/** The time of the water. It flows while the phone is in use and dies down softly after the last touch, so a screen left alone costs nothing. */
public final class WaterClock {
    static final long AWAKE = 7000, SLOWING = 3000;

    private long touched = Long.MIN_VALUE / 2, last = -1;
    private double time;

    public void wake(long now) {
        touched = now;
    }

    /** 1 while the phone is in use, then down to 0. */
    public float rate(long now) {
        final long rest = now - touched - AWAKE;
        if (rest <= 0) return 1;
        if (rest >= SLOWING) return 0;
        return .5f + .5f * (float) Math.cos(Math.PI * rest / SLOWING);
    }

    /** Seconds of flow up to now. Several views may ask in one frame. */
    public float advance(long now) {
        if (last >= 0 && now > last) time += Math.min(100, now - last) / 1000. * rate(now);
        last = Math.max(last, now);
        return (float) time;
    }
}

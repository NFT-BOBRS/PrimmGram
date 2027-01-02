/* PrimmGram, GPL v2 or later */
package com.primmgram.design;

/**
 * The slope of water in a phone that is tilted: the surface stays level in the room, so on the screen it leans, and
 * it swings a few times before it comes to rest. Rise over run, positive when the right side is higher.
 */
public final class Slosh {
    private static final float MOST = .42f, STEP = 1 / 120f;
    /** About one and a half swings a second, and most of it gone after three. */
    private static final float PULL = 88, LOSS = 3.6f;

    private float target, slope, speed, left;
    private long last = -1;

    /** The accelerometer's reading at rest along the screen's own axes: {@code x} to the right, {@code y} upwards. */
    public void gravity(float x, float y) {
        final float across = (float) Math.hypot(x, y);
        // a phone lying on a table has no lower side
        final float held = Math.max(0, Math.min(1, (across - 1.5f) / 3.5f));
        target = Math.max(-MOST, Math.min(MOST, -x / Math.max(3, Math.abs(y)))) * held;
    }

    public float at(long now) {
        if (last < 0 || now < last) last = now;
        left = Math.min(.25f, left + (now - last) / 1000f);
        last = now;
        while (left >= STEP) {
            left -= STEP;
            speed += (PULL * (target - slope) - LOSS * speed) * STEP;
            slope += speed * STEP;
        }
        return slope;
    }
}

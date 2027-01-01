/* PrimmGram, GPL v2 or later */
package com.primmgram.design;

/**
 * The surface of water in a vessel: a row of columns joined by springs, so that a push in one place runs
 * to the walls and comes back. Heights and places are fractions; nothing is allocated after construction.
 */
public final class WaterSurface {
    private static final float STEP = 1 / 120f;
    /** Neighbour pull, return to level and loss, for a wave that crosses 40 columns in half a second. */
    private static final float PULL = 5600, LEVEL = 26, LOSS = 3.1f;
    private static final float QUIET = .0015f;

    private final float[] height, speed;
    private long last = -1;
    private float left;
    private boolean calm = true;

    public WaterSurface(int columns) {
        height = new float[Math.max(4, columns)];
        speed = new float[height.length];
    }

    /** Pushes the water around {@code at} (0 to 1) up, or down with a negative force; the rest gives way, so the volume stays. */
    public void splash(float at, float width, float force) {
        if (!(width > 0) || force == 0) return;
        final int n = height.length;
        float sum = 0;
        for (int i = 0; i < n; i++) {
            final float push = bump((i + .5f) / n - at, width) * force;
            speed[i] += push;
            sum += push;
        }
        for (int i = 0; i < n; i++) speed[i] -= sum / n;
        calm = false;
    }

    /** One round hill: 1 in the middle, 0 from {@code width} on. */
    public static float bump(float distance, float width) {
        final float d = Math.abs(distance) / width;
        return d >= 1 ? 0 : .5f + .5f * (float) Math.cos(Math.PI * d);
    }

    /** Runs the water up to now; returns whether it still moves. */
    public boolean advance(long now) {
        if (calm) {
            last = now;
            return false;
        }
        if (last < 0 || now < last) last = now;
        left = Math.min(.1f, left + (now - last) / 1000f);
        last = now;
        while (left >= STEP) {
            left -= STEP;
            step();
        }
        float most = 0;
        for (int i = 0; i < height.length; i++) most = Math.max(most, Math.max(Math.abs(height[i]), Math.abs(speed[i]) * .03f));
        if (most < QUIET) settle();
        return !calm;
    }

    private void step() {
        final int n = height.length;
        for (int i = 0; i < n; i++) {
            final float h = height[i];
            final float a = height[Math.max(0, i - 1)], b = height[Math.min(n - 1, i + 1)];
            speed[i] += (PULL * (a + b - 2 * h) - LEVEL * h - LOSS * speed[i]) * STEP;
        }
        for (int i = 0; i < n; i++) height[i] += speed[i] * STEP;
    }

    public void settle() {
        java.util.Arrays.fill(height, 0);
        java.util.Arrays.fill(speed, 0);
        left = 0;
        calm = true;
    }

    public boolean calm() {
        return calm;
    }

    /** The height above the level at a place from 0 to 1. */
    public float at(float x) {
        final int n = height.length;
        final float p = Math.max(0, Math.min(n - 1, x * n - .5f));
        final int i = Math.min(n - 2, (int) p);
        final float f = p - i;
        return height[i] + (height[i + 1] - height[i]) * f;
    }

    /** An endless swell between -1 and 1; {@code x} in radians, {@code t} in seconds. */
    public static float swell(float x, float t) {
        return .55f * (float) Math.sin(x + 1.15f * t) + .30f * (float) Math.sin(1.9f * x - 1.6f * t + 1.3f)
                + .15f * (float) Math.sin(3.1f * x + 2.2f * t + .7f);
    }
}

/* PrimmGram, GPL v2 or later */
package com.primmgram.design;

/**
 * The net of light on the bottom of a pool. Parallel rays fall on a wavy surface, each is bent by the slope
 * where it enters, and the floor is as bright as the rays are dense there. The waves repeat at the edges, so
 * the picture can be laid side by side.
 */
public final class Caustics {
    private Caustics() {}

    /** Whole waves across the picture, height and phase. */
    private static final float[][] WAVES = {
            {2, 1, 1, .3f}, {-1, 2, 1, 2.1f}, {3, -2, .62f, 4.4f}, {1, 4, .5f, 1.2f}, {-4, 1, .46f, 5.3f},
            {4, 3, .34f, .8f}, {-3, 5, .28f, 3.6f}, {6, -1, .22f, 2.7f}};
    private static final int RAYS = 2;

    /** Brightness of every point of a {@code size} by {@code size} picture: 0 is dark, 1 the brightest light. */
    public static float[] light(int size) {
        final float[] floor = new float[size * size];
        final int n = size * RAYS, count = WAVES.length;
        final float turn = (float) (2 * Math.PI / n);
        final float[] sine = new float[n];
        for (int i = 0; i < n; i++) sine[i] = (float) Math.sin(i * turn);
        final int[] start = new int[count];
        for (int k = 0; k < count; k++) start[k] = Math.round(WAVES[k][3] / turn);
        // How far the steepest places throw a ray: this decides where the light gathers.
        final float throwBy = size * .021f;
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                float dx = 0, dy = 0;
                for (int k = 0; k < count; k++) {
                    final float[] w = WAVES[k];
                    final float slope = sine[Math.floorMod((int) w[0] * x + (int) w[1] * y + start[k], n)] * w[2];
                    dx += slope * w[0];
                    dy += slope * w[1];
                }
                spread(floor, size, (float) x / RAYS + dx * throwBy / 2, (float) y / RAYS + dy * throwBy / 2);
            }
        }
        // One ray in every place would be an even floor of brightness RAYS * RAYS.
        final float even = RAYS * RAYS;
        for (int i = 0; i < floor.length; i++) {
            final float v = floor[i] / even;
            floor[i] = Math.max(0, Math.min(1, (v - .42f) / 3.1f));
        }
        return floor;
    }

    private static void spread(float[] floor, int size, float x, float y) {
        final int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        final float fx = x - ix, fy = y - iy;
        final int a = Math.floorMod(ix, size), b = Math.floorMod(ix + 1, size);
        final int c = Math.floorMod(iy, size) * size, d = Math.floorMod(iy + 1, size) * size;
        floor[c + a] += (1 - fx) * (1 - fy);
        floor[c + b] += fx * (1 - fy);
        floor[d + a] += (1 - fx) * fy;
        floor[d + b] += fx * fy;
    }

    /** The light as white pixels whose opacity is the brightness, a little soft, since it is always shown larger. */
    public static int[] pixels(int size) {
        final float[] light = light(size);
        final int[] out = new int[light.length];
        for (int y = 0; y < size; y++) {
            final int up = (y + size - 1) % size * size, down = (y + 1) % size * size;
            for (int x = 0; x < size; x++) {
                final int a = (x + size - 1) % size, b = (x + 1) % size;
                final float soft = (4 * light[y * size + x] + 2 * (light[y * size + a] + light[y * size + b] + light[up + x] + light[down + x])
                        + light[up + a] + light[up + b] + light[down + a] + light[down + b]) / 16;
                out[y * size + x] = Math.round(255 * (float) Math.sqrt(soft)) << 24 | 0xffffff;
            }
        }
        return out;
    }
}

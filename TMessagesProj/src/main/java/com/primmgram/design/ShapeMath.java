/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

/**
 * Material 3 Expressive's shape library as polar curves: a shape is a circle whose radius waves
 * {@code lobes} times around the centre, by {@code depth} of the radius. Depth 0 is a circle; a few
 * shallow lobes give Material's "cookie" and "clover" shapes, many give "sunny" and "soft burst".
 * The curves have no corners, so two shapes morph into each other by blending their radii at
 * each angle. Pure Java: drawing code samples it (see com.primmgram.ui.ExpressiveShapeDrawable).
 */
public final class ShapeMath {

    /** A shape of the library. */
    public static final class Shape {
        public final int lobes;
        public final float depth;
        /** Turns the shape (degrees) so a lobe, not a valley, points up, as Material draws them. */
        public final float rotation;

        public Shape(int lobes, float depth, float rotation) {
            if (lobes < 0) {
                throw new IllegalArgumentException("lobes < 0");
            }
            if (depth < 0 || depth >= 1) {
                throw new IllegalArgumentException("depth must be in [0, 1)");
            }
            this.lobes = lobes;
            this.depth = depth;
            this.rotation = rotation;
        }
    }

    public static final Shape CIRCLE = new Shape(0, 0, 0);
    public static final Shape COOKIE_4 = new Shape(4, 0.14f, 45);
    public static final Shape COOKIE_6 = new Shape(6, 0.11f, 0);
    public static final Shape COOKIE_9 = new Shape(9, 0.08f, 0);
    public static final Shape COOKIE_12 = new Shape(12, 0.06f, 0);
    public static final Shape CLOVER_4 = new Shape(4, 0.30f, 45);
    public static final Shape SUNNY = new Shape(8, 0.10f, 0);
    public static final Shape SOFT_BURST = new Shape(10, 0.12f, 0);
    public static final Shape FLOWER = new Shape(5, 0.22f, 0);

    /** The order Material's loading indicator morphs through. */
    public static final Shape[] LOADING_SEQUENCE = {SOFT_BURST, COOKIE_9, FLOWER, CLOVER_4, SUNNY, COOKIE_4, CIRCLE};

    private ShapeMath() {
    }

    /** Radius of the shape at an angle (radians), as a fraction of the outer radius: in [1 - depth, 1]. */
    public static float radiusAt(Shape shape, double angle) {
        if (shape.lobes == 0 || shape.depth == 0) {
            return 1f;
        }
        final double a = angle - Math.toRadians(shape.rotation);
        // 1 at a lobe, 1 - depth in a valley; cosine keeps the curve smooth everywhere
        return (float) (1 - shape.depth * (0.5 - 0.5 * Math.cos(shape.lobes * a)));
    }

    /** Radius of the morph between two shapes ({@code t} 0 = from, 1 = to) at an angle. */
    public static float radiusAt(Shape from, Shape to, float t, double angle) {
        final float tt = Math.max(0f, Math.min(1f, t));
        return radiusAt(from, angle) * (1 - tt) + radiusAt(to, angle) * tt;
    }

    /**
     * Samples the outline into {@code out} as x, y pairs (centre 0, 0, outer radius {@code radius}),
     * starting at the top and going clockwise on screen. Returns the number of points written.
     */
    public static int sample(Shape from, Shape to, float t, float radius, float rotationDegrees, int points, float[] out) {
        if (points < 3 || out.length < points * 2) {
            throw new IllegalArgumentException("need at least 3 points and room for them");
        }
        final double rotation = Math.toRadians(rotationDegrees);
        for (int i = 0; i < points; i++) {
            final double angle = 2 * Math.PI * i / points;
            final float r = radius * radiusAt(from, to, t, angle);
            // screen coordinates: y grows downwards, angle 0 points up
            final double screenAngle = angle + rotation;
            out[i * 2] = (float) (r * Math.sin(screenAngle));
            out[i * 2 + 1] = (float) (-r * Math.cos(screenAngle));
        }
        return points;
    }

    /** Points needed for a smooth outline: more lobes need more points. */
    public static int pointsFor(Shape a, Shape b) {
        return Math.max(48, 12 * Math.max(a.lobes, b.lobes));
    }
}

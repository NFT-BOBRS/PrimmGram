/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 */

package com.primmgram.design;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ShapeMathTest {

    @Test
    public void circleHasConstantRadius() {
        for (int i = 0; i < 100; i++) {
            assertEquals(1f, ShapeMath.radiusAt(ShapeMath.CIRCLE, i * 0.1), 0f);
        }
    }

    @Test
    public void radiusStaysWithinDepth() {
        for (ShapeMath.Shape s : ShapeMath.LOADING_SEQUENCE) {
            float min = 2, max = -1;
            for (int i = 0; i < 3600; i++) {
                final float r = ShapeMath.radiusAt(s, Math.toRadians(i / 10.0));
                min = Math.min(min, r);
                max = Math.max(max, r);
            }
            assertEquals(1f, max, 1e-3f);
            assertEquals(1f - s.depth, min, 1e-3f);
        }
    }

    @Test
    public void lobeCountIsVisible() {
        // count local maxima around the circle
        final ShapeMath.Shape s = ShapeMath.COOKIE_9;
        final int n = 3600;
        int maxima = 0;
        for (int i = 0; i < n; i++) {
            final float prev = ShapeMath.radiusAt(s, 2 * Math.PI * (i - 1) / n);
            final float cur = ShapeMath.radiusAt(s, 2 * Math.PI * i / n);
            final float next = ShapeMath.radiusAt(s, 2 * Math.PI * (i + 1) / n);
            if (cur > prev && cur >= next) {
                maxima++;
            }
        }
        assertEquals(9, maxima);
    }

    @Test
    public void lobePointsUpAfterRotation() {
        // a lobe (radius 1) at the top for every shape of the library
        for (ShapeMath.Shape s : new ShapeMath.Shape[]{ShapeMath.COOKIE_6, ShapeMath.COOKIE_9, ShapeMath.SUNNY, ShapeMath.FLOWER}) {
            assertEquals(1f, ShapeMath.radiusAt(s, Math.toRadians(s.rotation)), 1e-4f);
        }
    }

    @Test
    public void morphEndsAreTheShapes() {
        for (int i = 0; i < 360; i += 7) {
            final double a = Math.toRadians(i);
            assertEquals(ShapeMath.radiusAt(ShapeMath.COOKIE_4, a), ShapeMath.radiusAt(ShapeMath.COOKIE_4, ShapeMath.SUNNY, 0, a), 1e-6f);
            assertEquals(ShapeMath.radiusAt(ShapeMath.SUNNY, a), ShapeMath.radiusAt(ShapeMath.COOKIE_4, ShapeMath.SUNNY, 1, a), 1e-6f);
        }
    }

    @Test
    public void samplingStartsAtTopAndStaysInsideRadius() {
        final float[] out = new float[2 * 96];
        final int n = ShapeMath.sample(ShapeMath.CIRCLE, ShapeMath.CIRCLE, 0, 10, 0, 96, out);
        assertEquals(96, n);
        assertEquals(0f, out[0], 1e-4f);
        assertEquals(-10f, out[1], 1e-4f);
        // clockwise on screen: the next point is to the right of the top
        assertTrue(out[2] > 0);
        for (int i = 0; i < n; i++) {
            final double d = Math.hypot(out[i * 2], out[i * 2 + 1]);
            assertEquals(10.0, d, 1e-3);
        }
    }
}

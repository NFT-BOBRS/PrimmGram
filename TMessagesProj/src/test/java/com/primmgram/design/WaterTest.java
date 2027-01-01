/* PrimmGram, GPL v2 or later */
package com.primmgram.design;

import static org.junit.Assert.*;

import org.junit.Test;

public class WaterTest {
    private static float sum(WaterSurface water, int columns) {
        float sum = 0;
        for (int i = 0; i < columns; i++) sum += water.at((i + .5f) / columns);
        return sum;
    }

    @Test public void theStyleFitsInAThemeCode() {
        assertSame(DesignSystem.WATER, DesignSystem.fromId("water"));
        assertTrue(DesignSystem.WATER.usesMaterialLayout());
        final String code = "PG1:water:signature:ff7c3aed:11114000";
        assertEquals(code, ThemeCode.parse(code).encode());
    }

    @Test public void textIsReadableOnEverySurface() {
        final ColorRole[] surfaces = {ColorRole.SURFACE, ColorRole.SURFACE_CONTAINER_LOWEST, ColorRole.SURFACE_CONTAINER_LOW,
                ColorRole.SURFACE_CONTAINER, ColorRole.SURFACE_CONTAINER_HIGH};
        for (boolean dark : new boolean[]{false, true}) {
            final ColorScheme s = ColorScheme.water(dark);
            assertFalse(s.mono);
            for (ColorRole surface : surfaces) {
                final int c = s.get(surface);
                assertTrue(ColorMath.contrast(c, s.get(ColorRole.ON_SURFACE)) >= 7);
                assertTrue(ColorMath.contrast(c, s.get(ColorRole.ON_SURFACE_VARIANT)) >= 4.5);
                assertTrue(ColorMath.contrast(c, s.get(ColorRole.PRIMARY)) >= 4.5);
            }
            assertTrue(ColorMath.contrast(s.get(ColorRole.PRIMARY), s.get(ColorRole.ON_PRIMARY)) >= 4.5);
            assertTrue(ColorMath.contrast(s.get(ColorRole.PRIMARY_CONTAINER), s.get(ColorRole.ON_PRIMARY_CONTAINER)) >= 7);
            // the chosen tab stands in the water
            assertTrue(ColorMath.contrast(s.get(ColorRole.PRIMARY_CONTAINER), s.get(ColorRole.ON_SURFACE_VARIANT)) >= 4.5);
        }
    }

    @Test public void aSplashMovesWaterButMakesNone() {
        final int n = 48;
        final WaterSurface water = new WaterSurface(n);
        assertTrue(water.calm());
        water.splash(.3f, .2f, 4);
        float highest = 0, farthest = 0;
        long t = 1000;
        for (int i = 0; i < 45; i++) {
            water.advance(t += 16);
            assertEquals(0, sum(water, n), .01f);
            highest = Math.max(highest, water.at(.3f));
            farthest = Math.max(farthest, Math.abs(water.at(.98f)));
        }
        assertTrue(highest > .02f);
        // the ring reaches the far wall
        assertTrue(farthest > .004f);
    }

    @Test public void theWaterComesToRest() {
        for (int frame : new int[]{8, 16, 33, 90}) {
            final WaterSurface water = new WaterSurface(40);
            water.splash(.5f, .25f, -6);
            long t = 0;
            while (water.advance(t += frame) && t < 20000) {
                for (float x = 0; x <= 1; x += .1f) assertTrue(Math.abs(water.at(x)) < 1);
            }
            assertTrue("frame " + frame, water.calm() && t < 6000);
            assertEquals(0, water.at(.4f), 0);
        }
    }

    @Test public void aPushInTheMiddleRunsBothWaysAlike() {
        final WaterSurface water = new WaterSurface(40);
        water.splash(.5f, .2f, 5);
        long t = 0;
        for (int i = 0; i < 30; i++) {
            water.advance(t += 16);
            for (float x = 0; x < .5f; x += .05f) assertEquals(water.at(x), water.at(1 - x), 1e-3f);
        }
    }

    @Test public void theSwellStaysInItsBounds() {
        for (float x = -9; x < 9; x += .13f) for (float t = 0; t < 20; t += .7f) assertTrue(Math.abs(WaterSurface.swell(x, t)) <= 1);
    }

    @Test public void theFlowStopsAfterTheLastTouch() {
        final WaterClock clock = new WaterClock();
        assertEquals(0, clock.rate(5000), 0);
        clock.wake(5000);
        clock.advance(5000);
        float last = 0;
        long t = 5000;
        while (t < 5000 + WaterClock.AWAKE) {
            final float now = clock.advance(t += 20);
            assertTrue(now >= last && now - last <= .021f);
            last = now;
        }
        assertEquals(WaterClock.AWAKE / 1000f, last, .05f);
        for (int i = 0; i < 300; i++) last = clock.advance(t += 20);
        assertEquals(0, clock.rate(t), 0);
        assertEquals(last, clock.advance(t + 60000), 0);
        // several views in one frame share one time
        clock.wake(t += 120000);
        final float a = clock.advance(t);
        assertEquals(a, clock.advance(t), 0);
    }

    @Test public void theNetOfLightHasNoSeamsAndNoHoles() {
        final int n = 64;
        final float[] light = Caustics.light(n);
        float most = 0, sum = 0, inside = 0, across = 0;
        for (float v : light) {
            assertTrue(v >= 0 && v <= 1);
            most = Math.max(most, v);
            sum += v;
        }
        assertEquals(1, most, .35f);
        // mostly dark with bright lines
        assertTrue(sum / (n * n) > .02f && sum / (n * n) < .5f);
        for (int i = 0; i < n; i++) {
            for (int x = 1; x < n; x++) inside += Math.abs(light[i * n + x] - light[i * n + x - 1]);
            across += Math.abs(light[i * n] - light[i * n + n - 1]);
        }
        assertTrue(across / n < inside / (n * (n - 1)) * 2.2f);
    }
}

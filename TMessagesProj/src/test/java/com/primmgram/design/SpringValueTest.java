package com.primmgram.design;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SpringValueTest {

    @Test
    public void jumpsWithoutAnimation() {
        SpringValue v = new SpringValue(MotionTokens.EXPRESSIVE_FAST_SPATIAL, 0);
        v.setTarget(5, 1000, false);
        assertEquals(5f, v.update(1000), 0f);
        assertFalse(v.isRunning());
    }

    @Test
    public void movesTowardsTargetAndStops() {
        SpringValue v = new SpringValue(MotionTokens.STANDARD_DEFAULT_SPATIAL, 0);
        v.setTarget(1, 0, true);
        assertTrue(v.isRunning());
        assertEquals(0f, v.update(0), 1e-4f);
        float mid = v.update(40);
        assertTrue(mid > 0 && mid < 1.2f);
        assertEquals(1f, v.update(5000), 0f);
        assertFalse(v.isRunning());
    }

    @Test
    public void retargetStartsFromShownValue() {
        SpringValue v = new SpringValue(MotionTokens.STANDARD_DEFAULT_SPATIAL, 0);
        v.setTarget(1, 0, true);
        float shown = v.update(30);
        v.setTarget(0, 30, true);
        assertEquals(shown, v.update(30), 1e-4f);
        assertEquals(0f, v.update(10_000), 0f);
    }
}

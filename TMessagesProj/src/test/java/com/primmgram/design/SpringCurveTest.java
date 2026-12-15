/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 */

package com.primmgram.design;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SpringCurveTest {

    @Test
    public void startsAtZeroAndSettlesAtOne() {
        for (MotionTokens.Spring s : new MotionTokens.Spring[]{MotionTokens.EXPRESSIVE_FAST_SPATIAL, MotionTokens.STANDARD_DEFAULT_SPATIAL, MotionTokens.DEFAULT_EFFECTS}) {
            assertEquals(0f, SpringCurve.value(s, 0), 0f);
            final float settle = SpringCurve.settleSeconds(s, 0.001f);
            assertEquals(1f, SpringCurve.value(s, settle), 0.002f);
            assertEquals(1f, SpringCurve.value(s, settle * 2), 0.001f);
        }
    }

    @Test
    public void expressiveSpringOvershootsEffectsSpringDoesNot() {
        float maxExpressive = 0, maxEffects = 0;
        for (int i = 0; i < 2000; i++) {
            maxExpressive = Math.max(maxExpressive, SpringCurve.value(MotionTokens.EXPRESSIVE_FAST_SPATIAL, i / 1000f));
            maxEffects = Math.max(maxEffects, SpringCurve.value(MotionTokens.DEFAULT_EFFECTS, i / 1000f));
        }
        assertTrue("expressive overshoot " + maxExpressive, maxExpressive > 1.05f);
        assertTrue("effects overshoot " + maxEffects, maxEffects <= 1.0001f);
    }

    @Test
    public void fastExpressiveSpringSettlesWithinAStep() {
        // the loading indicator morphs every 0.65 s: the spring must have settled by then
        assertTrue(SpringCurve.settleSeconds(MotionTokens.EXPRESSIVE_FAST_SPATIAL, 0.01f) < 0.65f);
    }
}

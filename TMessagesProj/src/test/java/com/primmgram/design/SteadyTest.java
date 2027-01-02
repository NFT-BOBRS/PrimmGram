/* PrimmGram, GPL v2 or later */
package com.primmgram.design;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SteadyTest {
    @Test public void changesNothingWhileFramesAreInTime() {
        for (int ms : new int[]{8, 16, 33}) {
            final Steady s = Steady.of(SoftSpring.SMOOTH, 340);
            for (int t = 0; t <= 340; t += ms) assertEquals(SoftSpring.SMOOTH.getInterpolation(t / 340f), s.getInterpolation(t / 340f), 1e-6f);
        }
    }

    @Test public void aSlowFrameDoesNotJumpAndTheEndIsInTime() {
        final Steady s = Steady.of(SoftSpring.SMOOTH, 340);
        s.time(0);
        float last = s.time(16 / 340f);
        // 120 ms without a frame
        float now = s.time(136 / 340f);
        assertEquals(34 / 340f, now - last, 1e-5f);
        assertEquals(now, s.time(136 / 340f), 0);
        for (int t = 152; t < 340; t += 16) {
            last = now;
            now = s.time(t / 340f);
            assertTrue(now > last && now - last < .1f);
        }
        assertTrue(now > .93f);
        assertEquals(1, s.getInterpolation(1), 0);
    }

    /** The page that closes and the list behind it shared one and lasted 380 and 315 ms: the page stood still. */
    @Test public void animatorsOfDifferentLengthsDoNotHoldEachOther() {
        for (int ms : new int[]{8, 16}) {
            final Steady s = Steady.of(SoftSpring.SMOOTH, 380);
            for (int t = 0; t <= 380; t += ms) {
                assertEquals(t / 380f, s.time(t / 380f), .01f);
                if (t <= 315) assertEquals(t / 315f, s.time(t / 315f), .01f);
            }
        }
        // and after a slow frame nobody goes back
        final Steady s = Steady.of(SoftSpring.SMOOTH, 380);
        float page = 0, list = 0;
        for (int t = 0; t <= 380; t += t == 16 ? 120 : 8) {
            final float a = s.time(t / 380f), b = s.time(Math.min(1, t / 315f));
            assertTrue(t + " " + a + " " + page, a >= page && b >= list);
            page = a;
            list = b;
        }
        assertEquals(1, s.time(1), 0);
    }

    @Test public void startsAgain() {
        final Steady s = Steady.of(SoftSpring.SMOOTH, 340);
        s.time(.5f);
        s.time(1);
        assertEquals(.05f, s.time(.05f), 1e-6f);
    }

    @Test public void aPageKeepsTheSpeedOfTheFingerAndSettlesInTime() {
        assertEquals(400, SoftSpring.snapMs(1080, 1080));
        assertTrue(SoftSpring.snapMs(100, 1080) < 260);
        assertEquals(240, SoftSpring.snapMs(100, 0));
        // half a screen, let go at 3000 px/s
        final float v = SoftSpring.released(3000, 540, 320).getInterpolation(.001f) * 540;
        assertEquals(.96f, v, .03f);
    }
}

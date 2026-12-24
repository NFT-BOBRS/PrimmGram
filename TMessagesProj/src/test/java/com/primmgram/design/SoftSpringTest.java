package com.primmgram.design;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.animation.Interpolator;

import org.junit.Test;

public class SoftSpringTest {
    private static float peak(Interpolator curve) {
        float top = 0;
        for (int i = 0; i <= 1000; i++) top = Math.max(top, curve.getInterpolation(i / 1000f));
        return top;
    }

    @Test
    public void startsAndEndsExactly() {
        for (Interpolator c : new Interpolator[]{SoftSpring.SMOOTH, SoftSpring.AWAY, SoftSpring.bouncy(.5f),
                SoftSpring.tension(1.5f), SoftSpring.released(9000, 40, 300)}) {
            assertEquals(0, c.getInterpolation(0), 0);
            assertEquals(1, c.getInterpolation(1), 0);
            assertEquals(1, c.getInterpolation(.9999f), .002f);
        }
    }

    @Test
    public void placingNeverPassesTheTarget() {
        for (Interpolator c : new Interpolator[]{SoftSpring.SMOOTH, SoftSpring.AWAY, SoftSpring.released(9000, 40, 300)}) {
            float last = 0;
            for (int i = 1; i <= 1000; i++) {
                float v = c.getInterpolation(i / 1000f);
                assertTrue(v >= last - 1e-6f && v <= 1.00001f);
                last = v;
            }
        }
    }

    @Test
    public void screensArriveAsSoonAsBefore() {
        // the old curve: 214 ms, DecelerateInterpolator(1.5); nine tenths of the way after 115 ms
        assertTrue(SoftSpring.SMOOTH.getInterpolation(115 / 260f) > .89f);
    }

    @Test
    public void releaseKeepsTheSpeedOfTheFinger() {
        float speed = 5000, distance = 600;
        SoftSpring c = SoftSpring.released(speed, distance, 240);
        assertEquals(speed, c.getInterpolation(1 / 240f) * distance / .001f, speed * .1f);
    }

    @Test
    public void bouncePassesTheTargetOnlyALittle() {
        assertTrue(peak(SoftSpring.bouncy(.5f)) > 1.1f && peak(SoftSpring.bouncy(.5f)) < 1.2f);
        assertTrue(peak(SoftSpring.bouncy(.78f)) < 1.04f);
        assertTrue(peak(SoftSpring.tension(5)) < 1.2f);
    }

    @Test
    public void tabSelectionSettlesFast() {
        BallMotion m = new BallMotion(.125f);
        m.moveTo(.875f);
        long t = 1;
        m.update(t, BallMotion.Look.TAB, 1);
        float top = 0;
        while (t < 260) {
            m.update(t += 8, BallMotion.Look.TAB, 1);
            top = Math.max(top, m.position());
        }
        assertEquals(.875f, m.position(), .02f);
        assertTrue(top < .9f);
    }
}

/* PrimmGram, GPL v2 or later. */
package com.primmgram.design;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.primmgram.design.BallMotion.Look;

import org.junit.Test;

public class BallMotionTest {
    private static float run(BallMotion ball, Look look, long frame, int limit) {
        float peak = 0;
        long now = 1000;
        for (int i = 0; ball.running() && i < limit; i++, now += frame) {
            ball.update(now, look, 1);
            peak = Math.max(peak, ball.position());
        }
        return peak;
    }

    @Test public void settlesAtTheTargetAtAnyFrameRate() {
        for (Look look : Look.values()) for (long frame : new long[]{4, 8, 16, 33, 200}) {
            BallMotion ball = new BallMotion(0);
            ball.moveTo(1);
            float peak = run(ball, look, frame, 2000);
            assertFalse(look + " " + frame, ball.running());
            assertEquals(1, ball.position(), 0);
            assertTrue(peak < 1.2f);
        }
    }

    @Test public void androidOvershootsMoreThanIphone() {
        BallMotion a = new BallMotion(0), b = new BallMotion(0);
        a.moveTo(1);
        b.moveTo(1);
        assertTrue(run(a, Look.ANDROID, 8, 2000) > run(b, Look.IPHONE, 8, 2000));
    }

    @Test public void growsUnderTheFingerAndReturns() {
        BallMotion ball = new BallMotion(1);
        ball.press(true);
        run(ball, Look.IPHONE, 8, 2000);
        assertEquals(1.5f, ball.size(Look.IPHONE), .001f);
        ball.press(false);
        run(ball, Look.IPHONE, 8, 2000);
        assertEquals(1, ball.size(Look.IPHONE), 0);
    }

    @Test public void rubberGivesLessAndLessAndKeepsItsLimit() {
        assertEquals(.4f, BallMotion.rubber(.4f, .06f), 0);
        float near = BallMotion.rubber(1.05f, .06f), far = BallMotion.rubber(3, .06f);
        assertTrue(near > 1 && far > near && far < 1.06f);
        assertEquals(1 - far, BallMotion.rubber(-2, .06f), .0001f);
    }

    @Test public void avatarShapeGoesFromCircleToSquare() {
        assertEquals(28, AvatarShape.radius(40, 56, 0), 0);
        assertEquals(14, AvatarShape.radius(28, 56, 50), 0);
        assertEquals(0, AvatarShape.radius(28, 56, 100), 0);
        assertTrue(AvatarShape.radius(18, 56, 30) < AvatarShape.radius(28, 56, 30));
        assertEquals(0, AvatarShape.radius(0, 400, 30), 0);
    }
}

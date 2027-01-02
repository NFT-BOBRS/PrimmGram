/* PrimmGram, GPL v2 or later */
package com.primmgram.design;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SloshTest {
    private static float after(Slosh water, long from, long ms) {
        float slope = 0;
        for (long t = from; t <= from + ms; t += 16) slope = water.at(t);
        return slope;
    }

    @Test public void restsLevelInAnUprightPhone() {
        final Slosh water = new Slosh();
        water.gravity(0, 9.8f);
        assertEquals(0, after(water, 1000, 3000), .0001f);
    }

    @Test public void staysLevelInTheRoomWhenThePhoneTurns() {
        // turned clockwise by 10 degrees the right side is the lower one, and the water stands higher there
        final Slosh water = new Slosh();
        final double turn = Math.toRadians(10);
        water.gravity(-(float) (9.8 * Math.sin(turn)), (float) (9.8 * Math.cos(turn)));
        assertEquals(Math.tan(turn), after(water, 0, 6000), .004);
    }

    @Test public void swingsPastItsPlaceAndSettles() {
        final Slosh water = new Slosh();
        water.at(0);
        water.gravity(-2, 9.6f);
        float most = 0;
        for (long t = 0; t < 1500; t += 16) most = Math.max(most, water.at(t));
        assertTrue(most > .24f && most < .42f);
        assertEquals(2 / 9.6f, after(water, 1500, 6000), .004f);
    }

    @Test public void neverLeansTooFarAndLiesFlatOnATable() {
        final Slosh water = new Slosh();
        water.gravity(-9.8f, 0);
        assertEquals(.42f, after(water, 0, 8000), .004f);
        water.gravity(.4f, .2f);
        assertEquals(0, after(water, 8000, 8000), .004f);
    }

    @Test public void aLongPauseDoesNotThrowIt() {
        final Slosh water = new Slosh();
        water.gravity(-3, 9);
        water.at(0);
        assertTrue(Math.abs(water.at(600000)) < 1);
        assertTrue(Math.abs(water.at(5)) < 1);
    }
}

/* PrimmGram, GPL v2 or later. */
package com.primmgram.pet;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;

public class PetTest {
    private static final long HOUR = 3_600_000;

    @Test
    public void needsGrowAndCareHelps() {
        final PetLife pet = new PetLife(0);
        assertEquals(PetLife.Mood.HAPPY, pet.mood());
        pet.live(12 * HOUR);
        assertEquals(PetLife.Mood.HUNGRY, pet.mood());
        assertTrue(pet.feed());
        assertEquals(50, pet.food());
        pet.live(1000 * HOUR);
        assertEquals(0, pet.food() + pet.joy() + pet.energy());
        assertFalse(pet.play());
        while (pet.feed()) assertTrue(pet.food() <= 100);
        pet.sleep(true);
        assertEquals(PetLife.Mood.ASLEEP, pet.mood());
        pet.live(1003 * HOUR);
        assertEquals(50, pet.energy());
        pet.live(1006 * HOUR + 1000);
        assertFalse(pet.asleep());
        assertTrue(pet.play());
    }

    @Test
    public void clockMayGoBack() {
        final PetLife pet = new PetLife(100 * HOUR);
        pet.live(50 * HOUR);
        assertEquals(70, pet.food());
    }

    @Test
    public void levelsGrowWithCare() {
        final PetLife pet = new PetLife(0);
        assertEquals(1, pet.level());
        for (int i = 0; i < 25; i++) pet.message();
        assertEquals(2, pet.level());
        for (int i = 0; i < 75; i++) pet.message();
        assertEquals(3, pet.level());
    }

    @Test
    public void lifeSurvivesSaving() {
        final PetLife pet = new PetLife(0);
        pet.live(9 * HOUR);
        pet.message();
        pet.sleep(true);
        final PetLife same = PetLife.read(pet.write(), 9 * HOUR);
        assertEquals(pet.write(), same.write());
        for (String bad : new String[]{"", "a;b;c;d;e;f", "1;2"}) assertEquals(70, PetLife.read(bad, 5).food());
    }

    @Test
    public void plainBackgroundIsCleared() {
        final int[] picture = new int[100];
        Arrays.fill(picture, 0xfffafafa);
        for (int y = 3; y < 10; y++) for (int x = 3; x < 7; x++) picture[y * 10 + x] = 0xff203040;
        picture[55] = 0xffffffff; // a white spot inside stays
        assertTrue(PetCutout.clear(picture, 10, 10));
        assertEquals(0, picture[0]);
        assertEquals(0xffffffff, picture[55]);
        assertEquals(0x90203040, picture[33]);
        assertTrue(PetCutout.transparent(picture));
    }

    @Test
    public void busyBackgroundIsLeftAlone() {
        final int[] picture = new int[100];
        for (int i = 0; i < 100; i++) picture[i] = 0xff000000 | i * 170000;
        final int[] before = picture.clone();
        assertFalse(PetCutout.clear(picture, 10, 10));
        assertArrayEquals(before, picture);
        Arrays.fill(picture, -1);
        assertFalse(PetCutout.clear(picture, 10, 10));
    }
}

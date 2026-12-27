/* PrimmGram, GPL v2 or later. */
package com.primmgram.hidden;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PinLockTest {
    @Test public void opensOnlyWithItsPin() throws Exception {
        final String lock = PinLock.lock("2580");
        assertTrue(PinLock.opens(lock, "2580"));
        assertFalse(PinLock.opens(lock, "2581"));
        assertFalse(PinLock.opens(lock, "25800"));
        assertFalse(PinLock.opens("", "2580"));
        assertFalse(lock.contains("2580:") || lock.endsWith("2580"));
    }

    @Test public void samePinLocksDifferently() throws Exception {
        assertNotEquals(PinLock.lock("1234"), PinLock.lock("1234"));
    }

    @Test public void whatSuits() {
        assertTrue(PinLock.suits("0000"));
        assertTrue(PinLock.suits("1234567890"));
        assertFalse(PinLock.suits("123"));
        assertFalse(PinLock.suits("12345678901"));
        assertFalse(PinLock.suits("12a4"));
    }

    @Test public void waitsLongerEachTime() {
        assertEquals(0, PinLock.pause(4));
        assertEquals(30_000, PinLock.pause(5));
        assertEquals(60_000, PinLock.pause(6));
        assertEquals(3_600_000, PinLock.pause(12));
        assertEquals(3_600_000, PinLock.pause(5000));
    }
}

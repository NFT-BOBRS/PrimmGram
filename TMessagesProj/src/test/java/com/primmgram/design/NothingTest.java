/* PrimmGram, GPL v2 or later */
package com.primmgram.design;

import static org.junit.Assert.*;

import org.junit.Test;

public class NothingTest {
    @Test public void theStyleAndItsWallpaperFitInAThemeCode() {
        assertSame(DesignSystem.NOTHING, DesignSystem.fromId("nothing"));
        assertTrue(DesignSystem.NOTHING.usesMaterialLayout());
        final String code = "PG1:nothing:signature:ff7c3aed:11114000";
        assertEquals(code, ThemeCode.parse(code).encode());
    }

    @Test public void surfacesHaveNoHueAndTextIsReadable() {
        final ColorRole[] surfaces = {ColorRole.SURFACE, ColorRole.SURFACE_CONTAINER_LOWEST, ColorRole.SURFACE_CONTAINER_LOW,
                ColorRole.SURFACE_CONTAINER, ColorRole.SURFACE_CONTAINER_HIGH};
        for (boolean dark : new boolean[]{false, true}) {
            final ColorScheme s = ColorScheme.nothing(dark);
            assertTrue(s.mono);
            for (ColorRole surface : surfaces) {
                final int c = s.get(surface);
                assertEquals(c >> 16 & 255, c & 255);
                assertEquals(c >> 8 & 255, c & 255);
                assertTrue(ColorMath.contrast(c, s.get(ColorRole.ON_SURFACE)) >= 7);
                assertTrue(ColorMath.contrast(c, s.get(ColorRole.ON_SURFACE_VARIANT)) >= 4.5);
            }
            assertTrue(ColorMath.contrast(s.get(ColorRole.PRIMARY), s.get(ColorRole.ON_PRIMARY)) >= 7);
            assertTrue(ColorMath.contrast(s.get(ColorRole.SURFACE), s.signalText()) >= 4.5);
        }
        assertTrue(ColorMath.contrast(ColorScheme.SIGNAL, 0xffffffff) >= 4.5);
        assertFalse(ColorScheme.signature(true).mono);
    }
}

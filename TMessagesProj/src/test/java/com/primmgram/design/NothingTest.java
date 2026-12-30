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

    @Test public void aSignOnAButtonCanBeSeen() {
        assertEquals(0xffffffff, DesignEngine.onFill(ColorScheme.SIGNAL));
        assertEquals(0xffffffff, DesignEngine.onFill(0xff229af0));
        for (int fill : new int[]{0xffffffff, 0xffe7c894, 0xff0d0d0d, 0xffd0bcff, ColorScheme.SIGNAL}) {
            assertTrue(ColorMath.contrast(fill, DesignEngine.onFill(fill)) >= 2.4);
        }
    }

    @Test public void replacedColoursAlsoReplaceGradients() {
        final ColorOverrides plain = new ColorOverrides(new int[]{1, 2}, new boolean[]{true, false});
        assertFalse(plain.strict);
        final ColorOverrides flat = plain.strict().with(new int[]{1}, 0);
        assertFalse(plain.with(new int[]{1}, 0).strict);
        assertTrue(flat.strict && flat.has(1));
        assertEquals(0, flat.get(1));
        assertEquals(1, flat.get(0));
    }

    /** Telegram marks a colour that a theme does not have with plain red; as a real colour it covered highlighted messages. */
    @Test public void aMissingColourStaysMissing() {
        final int none = ThemeColorMapper.NO_ROLE;
        for (boolean dark : new boolean[]{false, true}) {
            final ColorOverrides colors = ThemeColorMapper.map(new int[]{0xffff0000, 0xff2d7ed5}, ColorScheme.nothing(dark), 250,
                    new int[]{none, none}, new int[]{none, none}, new boolean[2], new boolean[]{true, true});
            assertFalse(colors.has(0));
            assertTrue(colors.has(1));
        }
    }

    @Test public void theContentsOfALightBubbleAreDark() {
        final int container = ColorRole.PRIMARY_CONTAINER.ordinal(), none = ThemeColorMapper.NO_ROLE;
        final int[] base = {0xff2d7ed5, 0xffffffff, 0xffc7e6ff, 0xff2d7ed5};
        for (boolean dark : new boolean[]{false, true}) {
            final ColorScheme scheme = ColorScheme.nothing(dark);
            final int[] roles = {container, none, none, none};
            ColorOverrides colors = ThemeColorMapper.map(base, scheme, 250, roles, roles, new boolean[4], new boolean[]{true, true, true, true});
            colors = ThemeColorMapper.contents(colors, base, 0, new int[]{1, 2, 3}, scheme.primary);
            assertTrue(ColorMath.contrast(colors.get(0), colors.get(1)) >= 7);
            assertTrue(ColorMath.contrast(colors.get(0), colors.get(2)) >= 4.5);
            assertTrue(ColorMath.contrast(colors.get(1), colors.get(3)) >= 3);
        }
    }
}

/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DesignColorTest {

    private static final int[] SEEDS = {0xff7c3aed, 0xff3390ec, 0xff0ea5e9, 0xff10b981, 0xfff59e0b, 0xffef4444, 0xffec4899, 0xff6b7280};

    @Test
    public void toneOfBlackAndWhite() {
        assertEquals(0, ColorMath.tone(0xff000000), 0.01);
        assertEquals(100, ColorMath.tone(0xffffffff), 0.01);
        assertEquals(53.59, ColorMath.tone(0xff808080), 0.05); // CIE L* of sRGB 128 grey
    }

    @Test
    public void generatedTonesAreExact() {
        for (int seed : SEEDS) {
            final TonalPalette palette = new TonalPalette(ColorMath.hue(seed), 60);
            for (int t = 0; t <= 100; t += 5) {
                // 8-bit rounding moves L* by well under one unit
                assertEquals("seed " + Integer.toHexString(seed) + " tone " + t, t, ColorMath.tone(palette.tone(t)), 0.6);
            }
        }
    }

    @Test
    public void paletteKeepsHueWhereChromaAllows() {
        final int seed = 0xff7c3aed;
        final TonalPalette palette = new TonalPalette(ColorMath.hue(seed), 44);
        final int c = palette.tone(40);
        assertTrue(ColorMath.chroma(c) > 30);
        assertTrue(Math.abs(ColorMath.hueDifference(ColorMath.hue(c), ColorMath.hue(seed))) < 4);
    }

    @Test
    public void outOfGamutChromaIsReducedNotTone() {
        final int c = ColorMath.fromToneHueChroma(95, 290, 150);
        assertEquals(95, ColorMath.tone(c), 0.6);
    }

    @Test
    public void exactTonesOverrideGeneration() {
        final TonalPalette palette = new TonalPalette(120, 30).withExactTone(40, 0xff123456);
        assertEquals(0xff123456, palette.tone(40));
    }

    @Test
    public void schemePairsMeetContrast() {
        final ColorRole[][] pairs = {
            {ColorRole.PRIMARY, ColorRole.ON_PRIMARY},
            {ColorRole.PRIMARY_CONTAINER, ColorRole.ON_PRIMARY_CONTAINER},
            {ColorRole.SECONDARY_CONTAINER, ColorRole.ON_SECONDARY_CONTAINER},
            {ColorRole.TERTIARY_CONTAINER, ColorRole.ON_TERTIARY_CONTAINER},
            {ColorRole.ERROR, ColorRole.ON_ERROR},
            {ColorRole.SURFACE, ColorRole.ON_SURFACE},
            {ColorRole.SURFACE_CONTAINER_HIGH, ColorRole.ON_SURFACE},
            {ColorRole.SURFACE_CONTAINER, ColorRole.ON_SURFACE_VARIANT},
            {ColorRole.INVERSE_SURFACE, ColorRole.INVERSE_ON_SURFACE},
        };
        for (int seed : SEEDS) {
            for (boolean dark : new boolean[]{false, true}) {
                final ColorScheme scheme = ColorScheme.fromSeed(seed, dark);
                for (ColorRole[] pair : pairs) {
                    final double ratio = ColorMath.contrast(scheme.get(pair[0]), scheme.get(pair[1]));
                    assertTrue(Integer.toHexString(seed) + (dark ? " dark " : " light ") + pair[0] + "/" + pair[1] + " = " + ratio, ratio >= 4.5);
                }
            }
        }
    }

    @Test
    public void darkSurfacesAreDarkerThanContainers() {
        final ColorScheme dark = ColorScheme.fromSeed(0xff7c3aed, true);
        assertTrue(ColorMath.tone(dark.get(ColorRole.SURFACE)) < ColorMath.tone(dark.get(ColorRole.SURFACE_CONTAINER)));
        assertTrue(ColorMath.tone(dark.get(ColorRole.SURFACE_CONTAINER)) < ColorMath.tone(dark.get(ColorRole.SURFACE_CONTAINER_HIGHEST)));
    }

    @Test
    public void mapperRules() {
        final ColorScheme scheme = ColorScheme.fromSeed(0xff7c3aed, false);
        final int telegramBlue = 0xff3390ec;
        final int[] base = {0xffffffff, 0x80000000, telegramBlue, 0xffe53935, 0xff8e8e93, 0x00000000, 0xff4fae4e, telegramBlue, 0xff4fae4e};
        final int n = base.length;
        final int[] roleLight = new int[n], roleDark = new int[n];
        java.util.Arrays.fill(roleLight, ThemeColorMapper.NO_ROLE);
        java.util.Arrays.fill(roleDark, ThemeColorMapper.NO_ROLE);
        roleLight[0] = ColorRole.SURFACE_CONTAINER_LOWEST.ordinal();
        final boolean[] excluded = new boolean[n];
        excluded[7] = true;
        final boolean[] accentFamily = new boolean[n];
        accentFamily[8] = true;

        final ColorOverrides o = ThemeColorMapper.map(base, scheme, ColorMath.hue(telegramBlue), roleLight, roleDark, excluded, accentFamily);
        assertEquals(scheme.get(ColorRole.SURFACE_CONTAINER_LOWEST), o.get(0));          // explicit role
        assertEquals(0x80, ColorMath.alpha(o.get(1)));                                   // alpha kept
        assertEquals(ColorMath.tone(telegramBlue), ColorMath.tone(o.get(2)), 1.0);       // accent: same tone...
        assertTrue(Math.abs(ColorMath.hueDifference(ColorMath.hue(o.get(2)), ColorMath.hue(0xff7c3aed))) < 6); // ...scheme hue
        assertFalse(o.has(3));                                                           // red kept
        assertEquals(ColorMath.tone(0xff8e8e93), ColorMath.tone(o.get(4)), 1.0);         // neutral: same tone
        assertFalse(o.has(5));                                                           // transparent untouched
        assertFalse(o.has(6));                                                           // green kept
        assertFalse(o.has(7));                                                           // excluded
        assertTrue(o.has(8));                                                            // accent family: green -> primary
    }
}

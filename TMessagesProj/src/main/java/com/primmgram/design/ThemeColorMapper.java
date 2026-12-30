/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

/**
 * Turns a Telegram theme's colour table into a Material 3 one, key by key.
 *
 * <ol>
 *   <li>Keys with an explicit role (surfaces, containers, text, the floating action button, message
 *       bubbles, the composer, dialogs, menus, ...) take that role's colour.</li>
 *   <li>Excluded keys (avatars, charts, code highlighting, calls, premium artwork, wallpaper, ...)
 *       keep the theme's colour: they carry meaning or artwork of their own.</li>
 *   <li>Every other neutral (grey, black, white) colour moves to the neutral palette at the same
 *       tone, and every accent-hued colour to the primary palette at the same tone. The theme's
 *       light/dark structure and contrast are kept, now in the scheme's hue.</li>
 *   <li>Other colours (red, green, orange, ...) are kept.</li>
 * </ol>
 * Colours with an alpha channel keep it. Fully transparent keys (e.g. unused gradient stops) are
 * never changed.
 */
public final class ThemeColorMapper {

    /** Below this CIE chroma a colour counts as neutral. */
    static final double NEUTRAL_CHROMA = 6;
    /** Hue distance (degrees) within which a colour counts as the theme's accent. */
    static final double ACCENT_HUE_RANGE = 28;

    public static final int NO_ROLE = -1;
    /** What Telegram returns for a colour that the theme does not have. */
    static final int MISSING = 0xffff0000;

    private ThemeColorMapper() {
    }

    /**
     * @param base        the theme's colour for every key
     * @param scheme      the Material scheme to map to
     * @param accentHue   hue (degrees) of the theme's accent colour
     * @param roleLight   role ordinal per key in light schemes, or {@link #NO_ROLE}
     * @param roleDark    role ordinal per key in dark schemes, or {@link #NO_ROLE}
     * @param excluded    keys that keep the theme's colour
     * @param accentFamily keys whose every chromatic colour is treated as accent (the outgoing bubble's contents)
     */
    public static ColorOverrides map(int[] base, ColorScheme scheme, double accentHue,
                                     int[] roleLight, int[] roleDark, boolean[] excluded, boolean[] accentFamily) {
        final int n = base.length;
        final int[] out = new int[n];
        final boolean[] present = new boolean[n];
        final ColorRole[] roles = ColorRole.values();
        final int[] rolesForScheme = scheme.dark ? roleDark : roleLight;
        for (int key = 0; key < n; key++) {
            final int color = base[key];
            final int alpha = ColorMath.alpha(color);
            if (alpha == 0) {
                continue;
            }
            final int role = rolesForScheme[key];
            if (role != NO_ROLE) {
                // Night captions are white at 40%, which over graphite is too faint to read.
                final boolean text = roles[role] == ColorRole.ON_SURFACE_VARIANT;
                out[key] = ColorMath.withAlpha(scheme.get(roles[role]), text ? 0xff : alpha);
                present[key] = true;
                continue;
            }
            if (excluded[key] || color == MISSING) {
                continue;
            }
            final double[] lch = ColorMath.toLch(color | 0xff000000);
            final TonalPalette palette;
            if (lch[1] < NEUTRAL_CHROMA) {
                palette = scheme.neutral;
            } else if (accentFamily[key] || Math.abs(ColorMath.hueDifference(lch[2], accentHue)) <= ACCENT_HUE_RANGE) {
                palette = scheme.primary;
            } else {
                continue;
            }
            out[key] = ColorMath.withAlpha(palette.tone(lch[0]), alpha);
            present[key] = true;
        }
        return new ColorOverrides(out, present);
    }

    /**
     * The tone of something drawn on a bubble, when a dark bubble became a light one: what was white turns dark,
     * what had the colour of the bubble keeps it.
     */
    static double toneOnLight(double tone, double from, double to) {
        return tone > from ? to + (10 - to) * (tone - from) / (100 - from) : to + (100 - to) * (from - tone) / from;
    }

    /** Fits the contents of a bubble, if the theme made them for a dark one and the style paints a light one. */
    static ColorOverrides contents(ColorOverrides colors, int[] base, int bubbleKey, int[] keys, TonalPalette palette) {
        final double from = ColorMath.tone(base[bubbleKey]), to = ColorMath.tone(colors.get(bubbleKey));
        if (from > 70 || to < 80) {
            return colors;
        }
        final int[] fitted = new int[keys.length];
        for (int i = 0; i < keys.length; i++) {
            final int color = base[keys[i]];
            fitted[i] = color == MISSING ? color : ColorMath.withAlpha(palette.tone(toneOnLight(ColorMath.tone(color | 0xff000000), from, to)), ColorMath.alpha(color));
        }
        return colors.with(keys, fitted);
    }
}

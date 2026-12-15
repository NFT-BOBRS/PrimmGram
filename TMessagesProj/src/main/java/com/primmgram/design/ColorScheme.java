/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

/**
 * A complete Material 3 colour scheme (light or dark) built from six tonal palettes.
 */
public final class ColorScheme {

    /**
     * Palette chroma of the "tonal spot" scheme, Material's default for Android, in CIE LCh units
     * (see {@link ColorMath}): a calm, single-hue scheme with a hue-shifted tertiary accent.
     */
    public static final double CHROMA_PRIMARY = 44;
    public static final double CHROMA_SECONDARY = 18;
    public static final double CHROMA_TERTIARY = 28;
    public static final double TERTIARY_HUE_SHIFT = 60;
    public static final double CHROMA_NEUTRAL = 4;
    public static final double CHROMA_NEUTRAL_VARIANT = 9;
    public static final double ERROR_HUE = 30;
    public static final double CHROMA_ERROR = 70;

    public final boolean dark;
    public final TonalPalette primary, secondary, tertiary, neutral, neutralVariant, error;
    private final int[] colors;

    public ColorScheme(boolean dark, TonalPalette primary, TonalPalette secondary, TonalPalette tertiary,
                       TonalPalette neutral, TonalPalette neutralVariant, TonalPalette error) {
        this.dark = dark;
        this.primary = primary;
        this.secondary = secondary;
        this.tertiary = tertiary;
        this.neutral = neutral;
        this.neutralVariant = neutralVariant;
        this.error = error;
        final ColorRole[] roles = ColorRole.values();
        colors = new int[roles.length];
        for (ColorRole role : roles) {
            colors[role.ordinal()] = palette(role.palette).tone(role.tone(dark));
        }
    }

    /** The tonal-spot scheme of a seed colour. */
    public static ColorScheme fromSeed(int seed, boolean dark) {
        final double hue = ColorMath.hue(seed);
        return new ColorScheme(dark,
            new TonalPalette(hue, Math.max(CHROMA_PRIMARY, Math.min(ColorMath.chroma(seed), 60))),
            new TonalPalette(hue, CHROMA_SECONDARY),
            new TonalPalette(hue + TERTIARY_HUE_SHIFT, CHROMA_TERTIARY),
            new TonalPalette(hue, CHROMA_NEUTRAL),
            new TonalPalette(hue, CHROMA_NEUTRAL_VARIANT),
            new TonalPalette(ERROR_HUE, CHROMA_ERROR));
    }

    public TonalPalette palette(ColorRole.Palette palette) {
        switch (palette) {
            case PRIMARY: return primary;
            case SECONDARY: return secondary;
            case TERTIARY: return tertiary;
            case NEUTRAL: return neutral;
            case NEUTRAL_VARIANT: return neutralVariant;
            default: return error;
        }
    }

    public int get(ColorRole role) {
        return colors[role.ordinal()];
    }
}

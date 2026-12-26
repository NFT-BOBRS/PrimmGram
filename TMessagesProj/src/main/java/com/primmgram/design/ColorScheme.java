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
    /** PrimmGram's graphite and champagne scheme, whose screens use one metal instead of many hues. */
    public final boolean signature;
    public final TonalPalette primary, secondary, tertiary, neutral, neutralVariant, error;
    private final int[] colors;

    public ColorScheme(boolean dark, TonalPalette primary, TonalPalette secondary, TonalPalette tertiary,
                       TonalPalette neutral, TonalPalette neutralVariant, TonalPalette error) {
        this(dark, false, primary, secondary, tertiary, neutral, neutralVariant, error);
    }

    private ColorScheme(boolean dark, boolean signature, TonalPalette primary, TonalPalette secondary, TonalPalette tertiary,
                        TonalPalette neutral, TonalPalette neutralVariant, TonalPalette error) {
        this.dark = dark;
        this.signature = signature;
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

    public static final int CHAMPAGNE = 0xffe7c894;

    /**
     * Graphite and champagne: near-neutral layers and a single warm metal. The surfaces are set by
     * hand, since tonal-spot tones are either tinted or too close to each other for this look.
     */
    public static ColorScheme signature(boolean dark) {
        final double hue = ColorMath.hue(CHAMPAGNE);
        final ColorScheme s = new ColorScheme(dark, true,
            new TonalPalette(hue, 34),
            new TonalPalette(hue, 13),
            new TonalPalette(262, 16),
            new TonalPalette(dark ? 285 : hue, 1.6),
            new TonalPalette(hue, 4),
            new TonalPalette(ERROR_HUE, CHROMA_ERROR));
        if (dark) {
            s.set(ColorRole.PRIMARY, CHAMPAGNE);
            s.set(ColorRole.ACCENT, CHAMPAGNE);
            s.set(ColorRole.ON_PRIMARY, 0xff271c08);
            s.set(ColorRole.PRIMARY_CONTAINER, 0xff40341f);
            s.set(ColorRole.ON_PRIMARY_CONTAINER, 0xfffcefd8);
            s.set(ColorRole.SURFACE_CONTAINER_LOWEST, 0xff09090b);
            s.set(ColorRole.SURFACE, 0xff0c0c0f);
            s.set(ColorRole.SURFACE_CONTAINER_LOW, 0xff121215);
            s.set(ColorRole.SURFACE_CONTAINER, 0xff17171b);
            s.set(ColorRole.SURFACE_CONTAINER_HIGH, 0xff1f1f24);
            s.set(ColorRole.SURFACE_CONTAINER_HIGHEST, 0xff2a2a30);
            s.set(ColorRole.ON_SURFACE, 0xfff4f2ee);
            s.set(ColorRole.ON_SURFACE_VARIANT, 0xffa8a6a3);
            s.set(ColorRole.OUTLINE, 0xff777571);
            s.set(ColorRole.OUTLINE_VARIANT, 0xff2c2c31);
        } else {
            s.set(ColorRole.PRIMARY, 0xff1d1c21);
            s.set(ColorRole.ON_PRIMARY, 0xfffbf1de);
            s.set(ColorRole.ACCENT, 0xff966a14);
            s.set(ColorRole.PRIMARY_CONTAINER, 0xfff5e8d0);
            s.set(ColorRole.ON_PRIMARY_CONTAINER, 0xff2b1e07);
            s.set(ColorRole.SURFACE, 0xfffbfaf8);
            s.set(ColorRole.SURFACE_CONTAINER_LOW, 0xfff8f6f3);
            s.set(ColorRole.SURFACE_CONTAINER, 0xfff3f1ed);
            s.set(ColorRole.SURFACE_CONTAINER_HIGH, 0xffeeebe6);
            s.set(ColorRole.SURFACE_CONTAINER_HIGHEST, 0xffe6e2dc);
            s.set(ColorRole.ON_SURFACE, 0xff18171b);
            s.set(ColorRole.ON_SURFACE_VARIANT, 0xff66625c);
            s.set(ColorRole.OUTLINE, 0xff7e7971);
            s.set(ColorRole.OUTLINE_VARIANT, 0xffe5e1da);
        }
        return s;
    }

    private void set(ColorRole role, int color) {
        colors[role.ordinal()] = color;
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

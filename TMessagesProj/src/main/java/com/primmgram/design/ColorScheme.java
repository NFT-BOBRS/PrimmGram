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
    /** The Nothing style's black and white, where only a few signs are red. */
    public final boolean mono;
    public final TonalPalette primary, secondary, tertiary, neutral, neutralVariant, error;
    private final int[] colors;

    public ColorScheme(boolean dark, TonalPalette primary, TonalPalette secondary, TonalPalette tertiary,
                       TonalPalette neutral, TonalPalette neutralVariant, TonalPalette error) {
        this(dark, false, false, primary, secondary, tertiary, neutral, neutralVariant, error);
    }

    private ColorScheme(boolean dark, boolean signature, boolean mono, TonalPalette primary, TonalPalette secondary, TonalPalette tertiary,
                        TonalPalette neutral, TonalPalette neutralVariant, TonalPalette error) {
        this.dark = dark;
        this.signature = signature;
        this.mono = mono;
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
        final ColorScheme s = new ColorScheme(dark, true, false,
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

    /** The red of the Nothing style, dark enough for white text on it. */
    public static final int SIGNAL = 0xffd71921;

    public int signalText() {
        return dark ? 0xffff5257 : SIGNAL;
    }

    /** Pure black, paper white and greys without a hue. The surfaces are set by hand for the same reason as above. */
    public static ColorScheme nothing(boolean dark) {
        final TonalPalette grey = new TonalPalette(0, 0);
        final ColorScheme s = new ColorScheme(dark, true, true, grey, grey, grey, grey, grey, new TonalPalette(ERROR_HUE, CHROMA_ERROR));
        s.set(ColorRole.PRIMARY, dark ? 0xffffffff : 0xff0d0d0d);
        s.set(ColorRole.ACCENT, dark ? 0xffffffff : 0xff0d0d0d);
        s.set(ColorRole.ON_PRIMARY, dark ? 0xff000000 : 0xffffffff);
        s.set(ColorRole.PRIMARY_CONTAINER, dark ? 0xff333333 : 0xffdcdcdc);
        s.set(ColorRole.ON_PRIMARY_CONTAINER, dark ? 0xffffffff : 0xff0d0d0d);
        s.set(ColorRole.SURFACE_CONTAINER_LOWEST, dark ? 0xff000000 : 0xffffffff);
        s.set(ColorRole.SURFACE, dark ? 0xff000000 : 0xfffafafa);
        s.set(ColorRole.SURFACE_CONTAINER_LOW, dark ? 0xff0e0e0e : 0xfff6f6f6);
        s.set(ColorRole.SURFACE_CONTAINER, dark ? 0xff141414 : 0xfff1f1f1);
        s.set(ColorRole.SURFACE_CONTAINER_HIGH, dark ? 0xff1d1d1d : 0xffebebeb);
        s.set(ColorRole.SURFACE_CONTAINER_HIGHEST, dark ? 0xff2a2a2a : 0xffe2e2e2);
        s.set(ColorRole.ON_SURFACE, dark ? 0xffffffff : 0xff0d0d0d);
        s.set(ColorRole.ON_SURFACE_VARIANT, dark ? 0xffa3a3a3 : 0xff5f5f5f);
        s.set(ColorRole.OUTLINE, dark ? 0xff767676 : 0xff7c7c7c);
        s.set(ColorRole.OUTLINE_VARIANT, dark ? 0xff2b2b2b : 0xffdedede);
        return s;
    }

    public static final int LAGOON = 0xff1fa9c9;

    /** Deep water by night, a shallow lagoon by day. */
    public static ColorScheme water(boolean dark) {
        final double hue = ColorMath.hue(LAGOON);
        final ColorScheme s = new ColorScheme(dark, true, false,
            new TonalPalette(hue, 40),
            new TonalPalette(hue, 20),
            new TonalPalette(hue - 50, 30),
            new TonalPalette(hue, 7),
            new TonalPalette(hue, 12),
            new TonalPalette(ERROR_HUE, CHROMA_ERROR));
        s.set(ColorRole.PRIMARY, dark ? 0xff62dbf4 : 0xff006a86);
        s.set(ColorRole.ACCENT, dark ? 0xff74e2f8 : 0xff006580);
        s.set(ColorRole.ON_PRIMARY, dark ? 0xff00303c : 0xffffffff);
        s.set(ColorRole.PRIMARY_CONTAINER, dark ? 0xff0c4d63 : 0xffb0e6f6);
        s.set(ColorRole.ON_PRIMARY_CONTAINER, dark ? 0xffd9f7ff : 0xff00222c);
        s.set(ColorRole.SURFACE_CONTAINER_LOWEST, dark ? 0xff010b12 : 0xffffffff);
        s.set(ColorRole.SURFACE, dark ? 0xff03121c : 0xfff0f9fc);
        s.set(ColorRole.SURFACE_CONTAINER_LOW, dark ? 0xff071b27 : 0xffe6f4f9);
        s.set(ColorRole.SURFACE_CONTAINER, dark ? 0xff0a2331 : 0xffdbeff6);
        s.set(ColorRole.SURFACE_CONTAINER_HIGH, dark ? 0xff0f2d3e : 0xffcfe8f1);
        s.set(ColorRole.SURFACE_CONTAINER_HIGHEST, dark ? 0xff173b4f : 0xffc1dfea);
        s.set(ColorRole.ON_SURFACE, dark ? 0xffe7f6fb : 0xff092129);
        s.set(ColorRole.ON_SURFACE_VARIANT, dark ? 0xffa5c4d0 : 0xff3d5c68);
        s.set(ColorRole.OUTLINE, dark ? 0xff61818e : 0xff6a8792);
        s.set(ColorRole.OUTLINE_VARIANT, dark ? 0xff173341 : 0xffc5dee7);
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

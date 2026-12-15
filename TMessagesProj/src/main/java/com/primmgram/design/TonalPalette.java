/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

/**
 * A Material tonal palette: one hue and chroma at every tone from 0 (black) to 100 (white).
 * A palette can carry exact colours for some tones (Android's system palettes, which already
 * contain the device's Material You colours); other tones are generated.
 */
public final class TonalPalette {

    public final double hue;
    public final double chroma;
    private final int[] exact = new int[101];
    private final boolean[] hasExact = new boolean[101];
    private final int[] cache = new int[101];
    private final boolean[] cached = new boolean[101];

    public TonalPalette(double hue, double chroma) {
        this.hue = ((hue % 360) + 360) % 360;
        this.chroma = Math.max(0, chroma);
    }

    public static TonalPalette fromColor(int argb, double chroma) {
        return new TonalPalette(ColorMath.hue(argb), chroma);
    }

    /** Uses an exact colour for this tone instead of generating it. */
    public TonalPalette withExactTone(int tone, int argb) {
        if (tone >= 0 && tone <= 100) {
            exact[tone] = 0xff000000 | argb;
            hasExact[tone] = true;
            cached[tone] = false;
        }
        return this;
    }

    public synchronized int tone(int tone) {
        final int t = Math.max(0, Math.min(100, tone));
        if (hasExact[t]) {
            return exact[t];
        }
        if (!cached[t]) {
            cache[t] = ColorMath.fromToneHueChroma(t, hue, chroma);
            cached[t] = true;
        }
        return cache[t];
    }

    /** A tone that is not a whole number, e.g. the lightness of an existing theme colour. */
    public int tone(double tone) {
        final double t = Math.max(0, Math.min(100, tone));
        final int rounded = (int) Math.round(t);
        if (Math.abs(t - rounded) < 0.25 || hasExact[rounded]) {
            return tone(rounded);
        }
        return ColorMath.fromToneHueChroma(t, hue, chroma);
    }
}

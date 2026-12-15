/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

import android.annotation.TargetApi;
import android.content.Context;
import android.os.Build;

/**
 * Android 12+ Material You palettes. The system provides five tonal palettes (13 tones each) from
 * the wallpaper; PrimmGram uses those exact colours and generates the remaining tones (e.g. 98, 94
 * for surface containers) in the same hue and chroma.
 */
@TargetApi(Build.VERSION_CODES.S)
final class DynamicColors {

    private DynamicColors() {
    }

    /** Tone of each system palette entry, in resource order 0, 10, 50, 100, ..., 1000. */
    private static final int[] TONES = {100, 99, 95, 90, 80, 70, 60, 50, 40, 30, 20, 10, 0};

    private static final int[][] RES = {
        {android.R.color.system_accent1_0, android.R.color.system_accent1_10, android.R.color.system_accent1_50, android.R.color.system_accent1_100, android.R.color.system_accent1_200, android.R.color.system_accent1_300, android.R.color.system_accent1_400, android.R.color.system_accent1_500, android.R.color.system_accent1_600, android.R.color.system_accent1_700, android.R.color.system_accent1_800, android.R.color.system_accent1_900, android.R.color.system_accent1_1000},
        {android.R.color.system_accent2_0, android.R.color.system_accent2_10, android.R.color.system_accent2_50, android.R.color.system_accent2_100, android.R.color.system_accent2_200, android.R.color.system_accent2_300, android.R.color.system_accent2_400, android.R.color.system_accent2_500, android.R.color.system_accent2_600, android.R.color.system_accent2_700, android.R.color.system_accent2_800, android.R.color.system_accent2_900, android.R.color.system_accent2_1000},
        {android.R.color.system_accent3_0, android.R.color.system_accent3_10, android.R.color.system_accent3_50, android.R.color.system_accent3_100, android.R.color.system_accent3_200, android.R.color.system_accent3_300, android.R.color.system_accent3_400, android.R.color.system_accent3_500, android.R.color.system_accent3_600, android.R.color.system_accent3_700, android.R.color.system_accent3_800, android.R.color.system_accent3_900, android.R.color.system_accent3_1000},
        {android.R.color.system_neutral1_0, android.R.color.system_neutral1_10, android.R.color.system_neutral1_50, android.R.color.system_neutral1_100, android.R.color.system_neutral1_200, android.R.color.system_neutral1_300, android.R.color.system_neutral1_400, android.R.color.system_neutral1_500, android.R.color.system_neutral1_600, android.R.color.system_neutral1_700, android.R.color.system_neutral1_800, android.R.color.system_neutral1_900, android.R.color.system_neutral1_1000},
        {android.R.color.system_neutral2_0, android.R.color.system_neutral2_10, android.R.color.system_neutral2_50, android.R.color.system_neutral2_100, android.R.color.system_neutral2_200, android.R.color.system_neutral2_300, android.R.color.system_neutral2_400, android.R.color.system_neutral2_500, android.R.color.system_neutral2_600, android.R.color.system_neutral2_700, android.R.color.system_neutral2_800, android.R.color.system_neutral2_900, android.R.color.system_neutral2_1000},
    };

    /** A fingerprint of the current system palettes, to notice a wallpaper change. */
    static int fingerprint(Context context) {
        int h = 17;
        for (int[] palette : RES) {
            h = h * 31 + context.getColor(palette[7]);
            h = h * 31 + context.getColor(palette[3]);
        }
        return h;
    }

    private static TonalPalette palette(Context context, int index) {
        final int[] res = RES[index];
        final int mid = context.getColor(res[7]); // tone 50 carries the palette's hue and chroma
        final double[] lch = ColorMath.toLch(mid);
        final TonalPalette palette = new TonalPalette(lch[2], lch[1]);
        for (int i = 0; i < res.length; i++) {
            palette.withExactTone(TONES[i], context.getColor(res[i]));
        }
        return palette;
    }

    static ColorScheme scheme(Context context, boolean dark) {
        return new ColorScheme(dark,
            palette(context, 0), palette(context, 1), palette(context, 2),
            palette(context, 3), palette(context, 4),
            new TonalPalette(ColorScheme.ERROR_HUE, ColorScheme.CHROMA_ERROR));
    }
}

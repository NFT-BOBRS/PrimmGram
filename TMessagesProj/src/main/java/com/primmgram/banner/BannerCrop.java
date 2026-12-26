/* PrimmGram, GPL v2 or later. */
package com.primmgram.banner;

/** Which part of a picture becomes the banner. */
public final class BannerCrop {
    /** Of the picture that others get. */
    public static final int WIDTH = 1280, HEIGHT = 560;
    public static final int STEPS = 21;

    private BannerCrop() {}

    /** Left, top, right and bottom of the largest window of the wanted shape. The shift goes from 0 to STEPS - 1 along the free side. */
    public static int[] window(int width, int height, float wantedWidth, float wantedHeight, int shift) {
        final float scale = Math.min(width / wantedWidth, height / wantedHeight);
        final int w = Math.max(1, Math.min(width, Math.round(wantedWidth * scale))), h = Math.max(1, Math.min(height, Math.round(wantedHeight * scale)));
        final float share = Math.max(0, Math.min(STEPS - 1, shift)) / (float) (STEPS - 1);
        final int left = Math.round((width - w) * share), top = Math.round((height - h) * share);
        return new int[]{left, top, left + w, top + h};
    }
}

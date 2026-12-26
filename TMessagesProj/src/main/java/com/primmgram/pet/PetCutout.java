/* PrimmGram, GPL v2 or later. */
package com.primmgram.pet;

import java.util.ArrayDeque;

/** Takes a plain background away from a picture. Colours are ARGB. */
public final class PetCutout {
    private static final int SAME = 42, BORDER_SHARE = 85;

    private PetCutout() {}

    public static boolean transparent(int[] pixels) {
        int clear = 0;
        for (int pixel : pixels) if (pixel >>> 24 < 40) clear++;
        return clear > pixels.length / 50;
    }

    /** Clears what is joined to the border and looks like it. False, with nothing changed, when the background is not plain. */
    public static boolean clear(int[] pixels, int width, int height) {
        final int paper = pixels[0];
        int same = 0, border = 0;
        for (int i = 0; i < pixels.length; i++) {
            final int x = i % width, y = i / width;
            // The lower edge is left out: people and animals are often cut off by it.
            if (x != 0 && x != width - 1 && y != 0) continue;
            border++;
            if (near(pixels[i], paper)) same++;
        }
        if (same * 100 < border * BORDER_SHARE) return false;
        final boolean[] seen = new boolean[pixels.length];
        final ArrayDeque<Integer> next = new ArrayDeque<>();
        for (int i = 0; i < pixels.length; i++) {
            final int x = i % width, y = i / width;
            if ((x == 0 || x == width - 1 || y == 0 || y == height - 1) && near(pixels[i], paper)) {
                seen[i] = true;
                next.add(i);
            }
        }
        int cleared = 0;
        while (!next.isEmpty()) {
            final int i = next.poll(), x = i % width;
            cleared++;
            if (x > 0) visit(i - 1, pixels, paper, seen, next);
            if (x < width - 1) visit(i + 1, pixels, paper, seen, next);
            if (i >= width) visit(i - width, pixels, paper, seen, next);
            if (i < pixels.length - width) visit(i + width, pixels, paper, seen, next);
        }
        if (cleared > pixels.length * .97) return false;
        for (int i = 0; i < pixels.length; i++) {
            if (seen[i]) {
                pixels[i] = 0;
                continue;
            }
            // One softer pixel around the shape hides the steps of the cut.
            final int x = i % width;
            if (x > 0 && seen[i - 1] || x < width - 1 && seen[i + 1] || i >= width && seen[i - width] || i < pixels.length - width && seen[i + width]) {
                pixels[i] = pixels[i] & 0xffffff | 0x90000000;
            }
        }
        return true;
    }

    private static void visit(int i, int[] pixels, int paper, boolean[] seen, ArrayDeque<Integer> next) {
        if (seen[i] || !near(pixels[i], paper)) return;
        seen[i] = true;
        next.add(i);
    }

    private static boolean near(int a, int b) {
        return Math.abs((a >> 16 & 255) - (b >> 16 & 255)) <= SAME && Math.abs((a >> 8 & 255) - (b >> 8 & 255)) <= SAME
                && Math.abs((a & 255) - (b & 255)) <= SAME;
    }
}

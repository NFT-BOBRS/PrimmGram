/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

/** Stable colours in both theme modes. Choice 0 follows the conversation id. */
public final class NamePalette {
    private NamePalette() {}
    private static final int[] LIGHT = {0xff5834af,0xff13559a,0xff006255,0xff814408,0xffa62951,0xff843184};
    private static final int[] DARK = {0xffccbaff,0xff9cccff,0xff7de2ca,0xffffc886,0xffffacc3,0xffeeb0ef};

    public static int color(long id, int choice, boolean dark) {
        long mixed = id ^ (id >>> 32);
        int slot = choice >= 1 && choice <= LIGHT.length ? choice - 1
                : (int) ((mixed & 0x7fffffffL) % LIGHT.length);
        return (dark ? DARK : LIGHT)[slot];
    }

    // Only the exact, terminal seven-character token is reserved.
    public static int style(String bio) {
        if (bio == null) return 0;
        int p = bio.length() - 7;
        if (p < 0 || (p > 0 && bio.charAt(p-1) != ' ') ||
                !bio.startsWith("[PG:", p) || bio.charAt(p+6) != ']') return 0;
        int c = bio.charAt(p+4) - '0', w = bio.charAt(p+5) - '0';
        return c >= 0 && c <= 6 && w >= 0 && w <= 4 ? c*10+w : 0;
    }

    public static String withStyle(String bio, int color, int icon) {
        if (color < 0 || color > 6 || icon < 0 || icon > 4) throw new IllegalArgumentException();
        String base = bio == null ? "" : bio;
        if (style(base) != 0) base = base.substring(0, Math.max(0, base.length()-8));
        if (color == 0 && icon == 0) return base;
        return base + (base.isEmpty() ? "" : " ") + "[PG:" + color + icon + "]";
    }
}

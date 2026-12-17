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

    public static String clean(String text) {
        if (text == null) return "";
        StringBuilder value = new StringBuilder();
        int accepted = 0;
        for (int i = 0; i < text.length() && accepted < 12;) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            if (Character.isISOControl(cp) || Character.getType(cp) == Character.FORMAT ||
                    Character.getType(cp) == Character.SURROGATE || cp == 0x2028 || cp == 0x2029) continue;
            value.appendCodePoint(cp);
            accepted++;
        }
        return value.toString().trim();
    }
}

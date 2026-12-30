/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

/** An immutable table of colour overrides, indexed by theme colour key. */
public final class ColorOverrides {

    private final int[] values;
    private final boolean[] present;
    private final int count;
    /** Whether these colours also replace the theme's own gradients. */
    public final boolean strict;

    ColorOverrides(int[] values, boolean[] present) {
        this(values, present, false);
    }

    private ColorOverrides(int[] values, boolean[] present, boolean strict) {
        this.strict = strict;
        this.values = values;
        this.present = present;
        int n = 0;
        for (boolean p : present) {
            if (p) {
                n++;
            }
        }
        count = n;
    }

    public boolean has(int key) {
        return key >= 0 && key < present.length && present[key];
    }

    public int get(int key) {
        return values[key];
    }

    /** The same table with one colour for the given keys, or with one for each. */
    ColorOverrides with(int[] keys, int... color) {
        final int[] colors = values.clone();
        final boolean[] own = present.clone();
        for (int i = 0; i < keys.length; i++) {
            colors[keys[i]] = color[color.length == 1 ? 0 : i];
            own[keys[i]] = true;
        }
        return new ColorOverrides(colors, own, strict);
    }

    /** The same table, also used for the theme's gradients. */
    ColorOverrides strict() {
        return new ColorOverrides(values, present, true);
    }

    /** Number of keys this table overrides. */
    public int size() {
        return count;
    }
}

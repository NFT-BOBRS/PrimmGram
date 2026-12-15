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

    ColorOverrides(int[] values, boolean[] present) {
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

    /** Number of keys this table overrides. */
    public int size() {
        return count;
    }
}

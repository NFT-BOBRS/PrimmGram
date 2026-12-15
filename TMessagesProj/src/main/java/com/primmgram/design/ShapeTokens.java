/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

/**
 * Material 3 Expressive corner-radius scale (dp). Components ask for a role ("dialog", "menu",
 * "button"), not a number, so a design system or the user's corner setting can change all of
 * them together.
 */
public final class ShapeTokens {

    public static final float NONE = 0;
    public static final float EXTRA_SMALL = 4;
    public static final float SMALL = 8;
    public static final float MEDIUM = 12;
    public static final float LARGE = 16;
    public static final float LARGE_INCREASED = 20;
    public static final float EXTRA_LARGE = 28;
    public static final float EXTRA_LARGE_INCREASED = 32;
    public static final float EXTRA_EXTRA_LARGE = 48;
    /** Fully rounded: half the component's height. */
    public static final float FULL = 1000;

    /** Multiplier from the design settings (1 = the Material scale). */
    public final float scale;

    public ShapeTokens(float scale) {
        this.scale = Math.max(0f, Math.min(2f, scale));
    }

    public float scaled(float dp) {
        return dp >= FULL ? FULL : dp * scale;
    }

    /** Basic dialogs: extra-large. */
    public float dialog() {
        return scaled(EXTRA_LARGE);
    }

    /** Menus and popups: large. */
    public float menu() {
        return scaled(LARGE);
    }

    /** Bottom sheets: extra-large top corners. */
    public float sheet() {
        return scaled(EXTRA_LARGE);
    }

    /** Common buttons are fully rounded in Material 3 Expressive (round shape). */
    public float buttonDp(float heightDp) {
        return scale >= 1f ? heightDp / 2f : heightDp / 2f * scale;
    }

    /** Cards and grouped list containers: large. */
    public float card() {
        return scaled(LARGE);
    }

    /** Message bubbles: large-increased. */
    public float bubble() {
        return scaled(LARGE_INCREASED);
    }

    /** Text fields and the message composer: extra-large (a pill at single-line height). */
    public float field() {
        return scaled(EXTRA_LARGE);
    }

    /** Navigation-bar active indicator: fully rounded. */
    public float indicator() {
        return FULL;
    }
}

/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

/**
 * PrimmGram's design systems. The engine and settings are built for multiple systems; only systems whose
 * implementation is complete are offered to the user ({@link #isAvailable}).
 */
public enum DesignSystem {
    /** Material 3 Expressive: the default. */
    MATERIAL3_EXPRESSIVE("m3e", true),
    /** Telegram's native layout and theme, with independent PrimmGram features. */
    CLASSIC("classic", true),
    /** Matte: flat, opaque surfaces. Not implemented yet. */
    MATTE("matte", false),
    /** Liquid Glass: translucent, blurred surfaces (built on upstream's glass renderer). */
    LIQUID_GLASS("glass", true),
    PRISM("prism", true),
    PIXEL("pixel", true),
    /** Black, white and one red, with headings made of dots. */
    NOTHING("nothing", true),
    /** Water: tabs, buttons and pages flow, on the clear surfaces of Liquid Glass. */
    WATER("water", true);

    public final String id;
    private final boolean available;

    DesignSystem(String id, boolean available) {
        this.id = id;
        this.available = available;
    }

    /** Glass changes surface rendering over the same PrimmGram layout and colour system. */
    public boolean usesMaterialLayout() {
        return this == MATERIAL3_EXPRESSIVE || this == LIQUID_GLASS || this == PRISM || this == PIXEL || this == NOTHING || this == WATER;
    }

    public boolean isAvailable() {
        return available;
    }

    public static DesignSystem fromId(String id) {
        for (DesignSystem system : values()) {
            if (system.id.equals(id) && system.available) {
                return system;
            }
        }
        return MATERIAL3_EXPRESSIVE;
    }
}

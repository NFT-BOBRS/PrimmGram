/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

/**
 * Material 3 colour roles with their palette and tone in the light and dark scheme (the Material
 * 3 baseline tones, including the surface-container roles).
 */
public enum ColorRole {
    PRIMARY(Palette.PRIMARY, 40, 80),
    ON_PRIMARY(Palette.PRIMARY, 100, 20),
    PRIMARY_CONTAINER(Palette.PRIMARY, 90, 30),
    ON_PRIMARY_CONTAINER(Palette.PRIMARY, 10, 90),
    INVERSE_PRIMARY(Palette.PRIMARY, 80, 40),

    SECONDARY(Palette.SECONDARY, 40, 80),
    ON_SECONDARY(Palette.SECONDARY, 100, 20),
    SECONDARY_CONTAINER(Palette.SECONDARY, 90, 30),
    ON_SECONDARY_CONTAINER(Palette.SECONDARY, 10, 90),

    TERTIARY(Palette.TERTIARY, 40, 80),
    ON_TERTIARY(Palette.TERTIARY, 100, 20),
    TERTIARY_CONTAINER(Palette.TERTIARY, 90, 30),
    ON_TERTIARY_CONTAINER(Palette.TERTIARY, 10, 90),

    ERROR(Palette.ERROR, 40, 80),
    ON_ERROR(Palette.ERROR, 100, 20),
    ERROR_CONTAINER(Palette.ERROR, 90, 30),
    ON_ERROR_CONTAINER(Palette.ERROR, 10, 90),

    SURFACE(Palette.NEUTRAL, 98, 6),
    SURFACE_DIM(Palette.NEUTRAL, 87, 6),
    SURFACE_BRIGHT(Palette.NEUTRAL, 98, 24),
    SURFACE_CONTAINER_LOWEST(Palette.NEUTRAL, 100, 4),
    SURFACE_CONTAINER_LOW(Palette.NEUTRAL, 96, 10),
    SURFACE_CONTAINER(Palette.NEUTRAL, 94, 12),
    SURFACE_CONTAINER_HIGH(Palette.NEUTRAL, 92, 17),
    SURFACE_CONTAINER_HIGHEST(Palette.NEUTRAL, 90, 22),
    ON_SURFACE(Palette.NEUTRAL, 10, 90),
    INVERSE_SURFACE(Palette.NEUTRAL, 20, 90),
    INVERSE_ON_SURFACE(Palette.NEUTRAL, 95, 20),

    SURFACE_VARIANT(Palette.NEUTRAL_VARIANT, 90, 30),
    ON_SURFACE_VARIANT(Palette.NEUTRAL_VARIANT, 30, 80),
    OUTLINE(Palette.NEUTRAL_VARIANT, 50, 60),
    OUTLINE_VARIANT(Palette.NEUTRAL_VARIANT, 80, 30),

    SCRIM(Palette.NEUTRAL, 0, 0),
    /** Coloured text and thin marks: the primary colour, except where fills and text part ways. */
    ACCENT(Palette.PRIMARY, 40, 80);

    public enum Palette {PRIMARY, SECONDARY, TERTIARY, NEUTRAL, NEUTRAL_VARIANT, ERROR}

    public final Palette palette;
    public final int lightTone;
    public final int darkTone;

    ColorRole(Palette palette, int lightTone, int darkTone) {
        this.palette = palette;
        this.lightTone = lightTone;
        this.darkTone = darkTone;
    }

    public int tone(boolean dark) {
        return dark ? darkTone : lightTone;
    }
}

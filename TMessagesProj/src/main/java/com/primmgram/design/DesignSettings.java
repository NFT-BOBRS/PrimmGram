/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import org.telegram.messenger.ApplicationLoader;

/**
 * The design engine's settings. Device-local (never sent anywhere) and shared by all accounts.
 */
public final class DesignSettings {

    /** Where the colour scheme comes from. */
    public enum ColorSource {
        /** Graphite and champagne, PrimmGram's own look and the default. */
        SIGNATURE("signature"),
        /** Android 12+ wallpaper colours (Material You). */
        DYNAMIC("dynamic"),
        /** PrimmGram's own violet. */
        PRIMMGRAM("primmgram"),
        /** A colour the user picked. */
        CUSTOM("custom"),
        /** No Material colours: the Telegram theme's own colours (shapes and motion stay Material). */
        THEME("theme");

        public final String id;

        ColorSource(String id) {
            this.id = id;
        }

        static ColorSource fromId(String id) {
            for (ColorSource s : values()) {
                if (s.id.equals(id)) {
                    return s;
                }
            }
            return null;
        }
    }

    public static final int PRIMMGRAM_SEED = 0xff7c3aed;

    private static final String PREFS = "primmgram_design";

    private DesignSettings() {
    }

    static SharedPreferences prefs() {
        final Context context = ApplicationLoader.applicationContext;
        return context == null ? null : context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isDynamicColorSupported() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S;
    }

    public static DesignSystem designSystem() {
        final SharedPreferences p = prefs();
        return DesignSystem.fromId(p == null ? null : p.getString("system", DesignSystem.MATERIAL3_EXPRESSIVE.id));
    }

    static void setDesignSystem(DesignSystem system) {
        final SharedPreferences p = prefs();
        if (p != null) {
            p.edit().putString("system", system.id).apply();
        }
    }

    /** Nothing is black and white and Water is blue until told otherwise, so they remember their own choice of colours. */
    static String sourceKey(DesignSystem style) {
        return style == DesignSystem.NOTHING ? "color_source_nothing" : style == DesignSystem.WATER ? "color_source_water" : "color_source";
    }

    public static ColorSource colorSource() {
        final SharedPreferences p = prefs();
        ColorSource source = p == null ? null : ColorSource.fromId(p.getString(sourceKey(designSystem()), ""));
        if (source == null) {
            source = ColorSource.SIGNATURE;
        }
        if (source == ColorSource.DYNAMIC && !isDynamicColorSupported()) {
            source = ColorSource.SIGNATURE;
        }
        return source;
    }

    public static int customSeed() {
        final SharedPreferences p = prefs();
        return p == null ? PRIMMGRAM_SEED : p.getInt("custom_seed", PRIMMGRAM_SEED);
    }

    /** Corner-radius multiplier (1 = Material). Stored for the customisation studio. */
    public static float cornerScale() {
        final SharedPreferences p = prefs();
        return p == null ? 1f : Studio.scale(Studio.Option.CORNER);
    }

    /** Animation-speed multiplier (1 = Material). Stored for the customisation studio. */
    public static float motionSpeed() {
        final SharedPreferences p = prefs();
        return p == null ? 1f : Studio.scale(Studio.Option.SPEED);
    }

    static int glassLevel() {
        SharedPreferences p = prefs();
        return p == null ? 1 : Math.max(0, Math.min(2, p.getInt("glass_level", 1)));
    }

    static void setGlassLevel(int level) {
        SharedPreferences p = prefs();
        if (p != null) p.edit().putInt("glass_level", level).apply();
    }

    static void setColorSource(ColorSource source, int customSeed) {
        final SharedPreferences p = prefs();
        if (p != null) {
            p.edit().putString(sourceKey(designSystem()), source.id).putInt("custom_seed", 0xff000000 | customSeed).apply();
        }
    }
}

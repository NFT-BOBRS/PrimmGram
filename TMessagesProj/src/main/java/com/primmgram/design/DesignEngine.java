/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

import android.content.Context;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.NotificationCenter;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.LaunchActivity;

/**
 * PrimmGram's design engine: the active design system, its colour scheme, shapes and motion.
 *
 * <p>Colours reach every screen through Telegram's theme: after Telegram computes a theme's colour
 * table, {@link #buildThemeOverrides} maps it to the Material scheme, and {@code Theme.getColor}
 * returns the mapped colour. A settings change calls {@link #invalidate}, which refreshes the theme;
 * Telegram's own theme-change notification then redraws all open screens, so changes apply live.
 */
public final class DesignEngine {

    private DesignEngine() {
    }

    private static volatile ColorScheme lightScheme, darkScheme;
    private static volatile ShapeTokens shapes;
    private static volatile MotionTokens motion;
    private static int dynamicFingerprint;
    private static volatile DesignSystem system;

    /** The active design system (cached: it is read while drawing). */
    public static DesignSystem system() {
        DesignSystem s = system;
        if (s == null) {
            system = s = DesignSettings.designSystem();
        }
        return s;
    }

    public static boolean isGlass() {
        return system() == DesignSystem.LIQUID_GLASS || isPrism() || isWater();
    }

    /** Water is as clear as glass, so it also is {@link #isGlass}; what flows asks for this. */
    public static boolean isWater() {
        return system() == DesignSystem.WATER;
    }

    public static boolean isPixel() {
        return system() == DesignSystem.PIXEL;
    }

    public static boolean isNothing() {
        return system() == DesignSystem.NOTHING;
    }

    /** The styles that bring a typeface of their own; 0 for the usual one. */
    private static int face(DesignSystem style) {
        return style == DesignSystem.PIXEL ? 1 : style == DesignSystem.NOTHING ? 2 : 0;
    }

    public static boolean hasCustomButtons() {
        return isGlass() || isPixel();
    }

    public static boolean isPrism() {
        return system() == DesignSystem.PRISM;
    }

    public static void setDesignSystem(DesignSystem next) {
        if (next.isAvailable() && next != system()) {
            DesignSettings.setDesignSystem(next);
            invalidate();
        }
    }

    /** Shared Material geometry, branding and palette. Glass replaces only the surface layer. */
    public static boolean isMaterial() {
        return system().usesMaterialLayout();
    }

    private static volatile int glassLevel = -1;

    public static int glassLevel() {
        if (glassLevel < 0) glassLevel = DesignSettings.glassLevel();
        return glassLevel;
    }

    public static void setGlassLevel(int level) {
        if (level < 0 || level > 2 || level == glassLevel()) return;
        DesignSettings.setGlassLevel(level);
        glassLevel = level;
        invalidate();
    }

    /** Radius in dp for controls shared with Telegram, including the user's shape scale. */
    public static float corner(float materialDp, float originalDp) {
        return isMaterial() ? shapes().scaled(materialDp) : originalDp;
    }

    /** Whether Material colours replace the theme's colours. */
    public static boolean isColorSchemeActive() {
        return isMaterial() && DesignSettings.colorSource() != DesignSettings.ColorSource.THEME;
    }

    /** Graphite and champagne are on: icon tiles take the metal instead of their own hues. */
    public static boolean isSignature() {
        return isColorSchemeActive() && scheme().signature;
    }

    public static ShapeTokens shapes() {
        ShapeTokens s = shapes;
        if (s == null) {
            shapes = s = new ShapeTokens(isPixel() ? 0f : DesignSettings.cornerScale());
        }
        return s;
    }

    public static MotionTokens motion() {
        MotionTokens m = motion;
        if (m == null) {
            motion = m = new MotionTokens(DesignSettings.motionSpeed());
        }
        return m;
    }

    public static ColorScheme scheme(boolean dark) {
        ColorScheme s = dark ? darkScheme : lightScheme;
        if (s == null) {
            s = createScheme(dark);
            if (dark) {
                darkScheme = s;
            } else {
                lightScheme = s;
            }
        }
        return s;
    }

    /** The scheme of the current theme (light or dark). */
    public static ColorScheme scheme() {
        return scheme(Theme.isCurrentThemeDark());
    }

    public static int color(ColorRole role) {
        return scheme().get(role);
    }

    /** The seed of the scheme (for previews); the dynamic scheme's primary for Material You. */
    public static int seedColor() {
        switch (DesignSettings.colorSource()) {
            case SIGNATURE:
                return isNothing() ? ColorScheme.SIGNAL : isWater() ? ColorScheme.LAGOON : ColorScheme.CHAMPAGNE;
            case CUSTOM:
                return DesignSettings.customSeed();
            case DYNAMIC:
                return scheme(false).primary.tone(40);
            default:
                return DesignSettings.PRIMMGRAM_SEED;
        }
    }

    /** The colours a source would give, without choosing it. */
    public static ColorScheme preview(DesignSettings.ColorSource source, boolean dark) {
        return createScheme(source, dark);
    }

    private static ColorScheme createScheme(boolean dark) {
        return createScheme(DesignSettings.colorSource(), dark);
    }

    private static ColorScheme createScheme(DesignSettings.ColorSource source, boolean dark) {
        final Context context = ApplicationLoader.applicationContext;
        if (source == DesignSettings.ColorSource.DYNAMIC && context != null && DesignSettings.isDynamicColorSupported()) {
            try {
                dynamicFingerprint = DynamicColors.fingerprint(context);
                return DynamicColors.scheme(context, dark);
            } catch (Throwable e) {
                FileLog.e(e);
            }
        }
        if (source == DesignSettings.ColorSource.SIGNATURE) {
            return isNothing() ? ColorScheme.nothing(dark) : isWater() ? ColorScheme.water(dark) : ColorScheme.signature(dark);
        }
        return ColorScheme.fromSeed(source == DesignSettings.ColorSource.CUSTOM ? DesignSettings.customSeed() : DesignSettings.PRIMMGRAM_SEED, dark);
    }

    /**
     * Material overrides for a theme's colour table, or null when the theme keeps its own colours:
     * Material colours apply to Telegram's built-in themes (day and night variants); a custom or
     * cloud theme the user chose keeps its colours.
     */
    public static ColorOverrides buildThemeOverrides(Theme.ThemeInfo theme, int[] base, int accentColor) {
        if (!isColorSchemeActive() || theme == null || theme.info != null || theme.pathToFile != null && theme.assetName == null) {
            return null;
        }
        try {
            final TelegramThemeKeys keys = TelegramThemeKeys.get();
            if (keys.excluded.length != base.length) {
                return null;
            }
            double accentHue = ColorMath.hue(0xff3390ec);
            if (ColorMath.chroma(accentColor) >= ThemeColorMapper.NEUTRAL_CHROMA) {
                accentHue = ColorMath.hue(accentColor);
            }
            final ColorScheme scheme = scheme(theme.isDark());
            ColorOverrides colors = ThemeColorMapper.map(base, scheme, accentHue, keys.roleLight, keys.roleDark, keys.excluded, keys.accentFamily);
            // these two palettes also own the outgoing bubble, which the theme may paint with gradients of its accent
            final boolean water = isWater() && DesignSettings.colorSource() == DesignSettings.ColorSource.SIGNATURE;
            if (scheme.mono || water || base[Theme.key_chat_outBubbleGradient1] == 0) {
                colors = ThemeColorMapper.contents(colors, base, Theme.key_chat_outBubble, keys.outContents, scheme.primary);
            }
            // a highlighted message stays as readable as the others
            colors = colors.with(keys.outSelected, ColorUtils.blendARGB(colors.get(Theme.key_chat_outBubble), colors.get(Theme.key_chat_messageTextOut), .18f));
            if (isWater()) {
                // the small print stands in the water of a bubble or a row
                colors = colors.with(keys.smallIn, scheme.get(ColorRole.ON_SURFACE_VARIANT)).with(keys.smallAccent, scheme.get(ColorRole.PRIMARY))
                        .with(keys.smallOut, ColorUtils.blendARGB(colors.get(Theme.key_chat_outBubble), colors.get(Theme.key_chat_messageTextOut), .8f));
                // a voice message is a wave of its own, and the part that was played is the deeper one
                colors = colors.with(keys.voiceIn, ColorUtils.blendARGB(colors.get(Theme.key_chat_inBubble), scheme.get(ColorRole.PRIMARY), .32f))
                        .with(keys.voiceOut, ColorUtils.blendARGB(colors.get(Theme.key_chat_outBubble), scheme.get(ColorRole.PRIMARY), .36f))
                        .with(keys.voicePlayed, scheme.get(ColorRole.PRIMARY));
            }
            return scheme.mono ? colors.strict().with(keys.signalFill, ColorScheme.SIGNAL).with(keys.signalText, scheme.signalText())
                    .with(keys.signalInk, scheme.get(ColorRole.PRIMARY)).with(keys.onSignal, 0xffffffff).with(keys.flat, 0)
                    : water ? colors.strict().with(keys.signalInk, scheme.get(ColorRole.PRIMARY)).with(keys.flat, 0) : colors;
        } catch (Throwable e) {
            FileLog.e(e);
            return null;
        }
    }

    /** For signs that Telegram always draws white, on the colour of a button: dark when the button is light. */
    public static int onFill(int fill) {
        return ColorMath.contrast(fill | 0xff000000, 0xffffffff) < 2.4 ? 0xff141210 : 0xffffffff;
    }

    /**
     * Drops cached schemes and tokens and re-applies the current theme, live: through Telegram's
     * own theme switch (as a theme or accent change does), which recolours the open screens and
     * rebuilds the screens behind them; without a screen yet, by refreshing the colour table.
     */
    public static void invalidate() {
        lightScheme = null;
        darkScheme = null;
        DesignSystem previous = system;
        system = null;
        glassLevel = -1;
        shapes = null;
        motion = null;
        GlassPower.prepare();
        AndroidUtilities.runOnUIThread(() -> {
            com.primmgram.ui.WaterStage.refresh();
            if (face(previous) != face(system())) {
                Theme.applyPrimmChatFont();
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.primmAppearanceChanged);
            }
            final Theme.ThemeInfo theme = Theme.getActiveTheme();
            if (theme != null && LaunchActivity.instance != null) {
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needSetDayNightTheme, theme, Theme.isCurrentThemeNight(), null, -1);
            } else {
                Theme.refreshThemeColors();
            }
        });
    }

    /** Called on configuration changes: a new wallpaper changes the Material You palettes. */
    public static void onConfigurationChanged() {
        final Context context = ApplicationLoader.applicationContext;
        if (context == null || !DesignSettings.isDynamicColorSupported() || DesignSettings.colorSource() != DesignSettings.ColorSource.DYNAMIC) {
            return;
        }
        try {
            if (DynamicColors.fingerprint(context) != dynamicFingerprint) {
                invalidate();
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    public static void setColorSource(DesignSettings.ColorSource source, int customSeed) {
        DesignSettings.setColorSource(source, customSeed);
        invalidate();
    }
}

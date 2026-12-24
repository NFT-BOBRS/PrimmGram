/* PrimmGram, GPL v2 or later. */
package com.primmgram.design;

import android.content.SharedPreferences;
import android.os.Build;

import org.telegram.messenger.LiteMode;
import org.telegram.messenger.SharedConfig;

/** The bending of light, one of Telegram's power saving options, for the glass styles. */
public final class GlassPower {
    private static final String STARTED = "glass_light_started";

    private GlassPower() {}

    /** As in Telegram's power settings. */
    public static boolean available() {
        return Build.VERSION.SDK_INT >= 33 && SharedConfig.getDevicePerformanceClass() >= SharedConfig.PERFORMANCE_CLASS_AVERAGE;
    }

    public static boolean isOn() {
        return available() && LiteMode.isEnabledSetting(LiteMode.FLAG_LIQUID_GLASS) && LiteMode.isEnabledSetting(LiteMode.FLAG_CHAT_BLUR);
    }

    public static void set(boolean on) {
        LiteMode.toggleFlag(on ? LiteMode.FLAG_LIQUID_GLASS | LiteMode.FLAG_CHAT_BLUR : LiteMode.FLAG_LIQUID_GLASS, on);
    }

    /** Telegram leaves the option off, so a glass style turns it on, but only once: later the user's choice stays. */
    public static void prepare() {
        if (!DesignEngine.isGlass()) return;
        final SharedPreferences prefs = DesignSettings.prefs();
        if (prefs == null || prefs.getBoolean(STARTED, false) || !available()) return;
        prefs.edit().putBoolean(STARTED, true).apply();
        set(true);
    }
}

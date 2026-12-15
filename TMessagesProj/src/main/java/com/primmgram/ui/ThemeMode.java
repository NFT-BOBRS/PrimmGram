/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Build;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.NotificationCenter;
import org.telegram.ui.ActionBar.Theme;

/**
 * Light, dark or system theme, on top of Telegram's own day and night themes and auto-night
 * mode: nothing is stored besides what Telegram's theme settings store.
 */
public final class ThemeMode {

    public static final int LIGHT = 0, DARK = 1, SYSTEM = 2, SCHEDULED = 3;

    private ThemeMode() {
    }

    /** System mode follows Android's dark theme, which Android 10 introduced. */
    public static boolean isSystemSupported() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q;
    }

    public static int current() {
        switch (Theme.selectedAutoNightType) {
            case Theme.AUTO_NIGHT_TYPE_SYSTEM:
                return SYSTEM;
            case Theme.AUTO_NIGHT_TYPE_SCHEDULED:
            case Theme.AUTO_NIGHT_TYPE_AUTOMATIC:
                return SCHEDULED;
            default:
                return Theme.isCurrentThemeDark() ? DARK : LIGHT;
        }
    }

    public static void set(int mode) {
        if (mode == SYSTEM) {
            if (!isSystemSupported()) {
                return;
            }
            Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_SYSTEM;
            Theme.saveAutoNightThemeConfig();
            Theme.checkAutoNightThemeConditions(true);
            return;
        }
        if (mode != LIGHT && mode != DARK) {
            return;
        }
        if (Theme.selectedAutoNightType != Theme.AUTO_NIGHT_TYPE_NONE) {
            Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_NONE;
            Theme.saveAutoNightThemeConfig();
            Theme.cancelAutoNightThemeCallbacks();
        }
        final boolean dark = mode == DARK;
        if (Theme.isCurrentThemeDark() == dark) {
            return;
        }
        final Theme.ThemeInfo theme = dark ? lastTheme("lastDarkTheme", "Dark Blue", true) : lastTheme("lastDayTheme", "Blue", false);
        if (theme != null) {
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needSetDayNightTheme, theme, false, null, -1);
        }
    }

    /** The day or night theme the user used last, as Telegram's day/night switch picks it. */
    private static Theme.ThemeInfo lastTheme(String pref, String fallback, boolean dark) {
        final SharedPreferences preferences = ApplicationLoader.applicationContext.getSharedPreferences("themeconfig", Activity.MODE_PRIVATE);
        Theme.ThemeInfo theme = Theme.getTheme(preferences.getString(pref, fallback));
        if (theme == null || theme.isDark() != dark) {
            theme = Theme.getTheme(fallback);
        }
        return theme;
    }
}

/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;

/**
 * PrimmGram's own preferences. They are device-local: kept in a separate preference file,
 * never sent to Telegram's servers, and shared by all accounts on the device.
 */
public final class PrimmGramSettings {

    private static final String PREFS_NAME = "primmgram";

    private static final String KEY_SHOW_NEWS_TAB = "show_news_tab";

    private static final String KEY_SMOOTH_SCROLL = "scroll_blur";
    private static final String KEY_TITLE = "brand_title";
    private static final String KEY_STREAKS = "streaks";
    private static final String KEY_STREAKS_FROM = "streaks_from";
    private static final String KEY_COUNTERS = "streak_counters";

    private PrimmGramSettings() {
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Whether the user asked for Telegram's News tab. PrimmGram keeps the four main tabs
     * Chats, Contacts, Settings and Profile by default; when Telegram offers News to the account
     * (the {@code news_feed} app config), the user can switch it on from the Contacts tab's
     * long-press menu, and it then takes the Contacts place as it does upstream.
     */
    public static boolean isNewsTabEnabled() {
        return prefs().getBoolean(KEY_SHOW_NEWS_TAB, false);
    }

    public static void setNewsTabEnabled(boolean enabled) {
        prefs().edit().putBoolean(KEY_SHOW_NEWS_TAB, enabled).apply();
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (UserConfig.getInstance(a).isClientActivated()) {
                NotificationCenter.getInstance(a).postNotificationName(NotificationCenter.callTabsVisibleToggled);
            }
        }
    }

    public static boolean isSmoothScrollEnabled() {
        return prefs().getBoolean(KEY_SMOOTH_SCROLL, true);
    }

    public static void setSmoothScrollEnabled(boolean enabled) {
        prefs().edit().putBoolean(KEY_SMOOTH_SCROLL, enabled).apply();
    }

    public static boolean isBrandTitleEnabled() {
        return prefs().getBoolean(KEY_TITLE, true);
    }

    public static void setBrandTitleEnabled(boolean enabled) {
        prefs().edit().putBoolean(KEY_TITLE, enabled).apply();
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.primmChatTitleChanged);
    }

    public static boolean areStreaksEnabled() {
        return prefs().getBoolean(KEY_STREAKS, true);
    }

    public static int streaksFrom() {
        return prefs().getInt(KEY_STREAKS_FROM, 0);
    }

    public static void setStreaksEnabled(boolean enabled, int serverTime) {
        if (enabled == areStreaksEnabled()) return;
        SharedPreferences.Editor edit = prefs().edit().putBoolean(KEY_STREAKS, enabled);
        // Do not backfill messages sent during the pause when old history is loaded again.
        if (enabled) edit.putInt(KEY_STREAKS_FROM, serverTime);
        edit.apply();
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.primmStreakSettingsChanged);
    }

    public static boolean showStreakCounters() {
        return areStreaksEnabled() && prefs().getBoolean(KEY_COUNTERS, true);
    }

    public static void setShowStreakCounters(boolean enabled) {
        prefs().edit().putBoolean(KEY_COUNTERS, enabled).apply();
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.primmStreakSettingsChanged);
    }
}

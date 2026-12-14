/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;

/**
 * PrimmGram's own preferences. They are device-local: kept in a separate preference file,
 * never sent to Telegram's servers, and shared by all accounts on the device.
 */
public final class PrimmGramSettings {

    private static final String PREFS_NAME = "primmgram";

    private static final String KEY_SHOW_NEWS_TAB = "show_news_tab";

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
    }
}

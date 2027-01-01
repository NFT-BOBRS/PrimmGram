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

    public static int trailStrength() {
        return prefs().getInt("motion_trail", 2);
    }

    public static void setTrailStrength(int strength) {
        prefs().edit().putInt("motion_trail", Math.max(0, Math.min(3, strength))).apply();
    }

    /** The voice for new recordings. */
    public static VoiceMask.Voice voice() {
        final String name = prefs().getString("voice_mask", "");
        for (VoiceMask.Voice voice : VoiceMask.Voice.values()) {
            if (voice.name().equals(name)) return voice;
        }
        return VoiceMask.Voice.NORMAL;
    }

    public static void setVoice(VoiceMask.Voice voice) {
        prefs().edit().putString("voice_mask", voice.name()).apply();
    }

    /** Shapes of round videos without waiting for the server's switch. */
    public static boolean roundShapes() {
        return prefs().getBoolean("round_shapes", true);
    }

    public static void setRoundShapes(boolean enabled) {
        prefs().edit().putBoolean("round_shapes", enabled).apply();
    }

    public static boolean liveWords() {
        return prefs().getBoolean("live_words", true);
    }

    public static void setLiveWords(boolean enabled) {
        prefs().edit().putBoolean("live_words", enabled).apply();
    }

    public static java.util.ArrayList<LiveWords.Pair> ownWords() {
        return LiveWords.read(prefs().getString("live_words_own", ""));
    }

    public static void setOwnWords(java.util.List<LiveWords.Pair> pairs) {
        prefs().edit().putString("live_words_own", LiveWords.write(pairs)).apply();
    }

    public static boolean snowEnabled() {
        return prefs().getBoolean("chat_list_snow", false);
    }

    public static void setSnowEnabled(boolean enabled) {
        prefs().edit().putBoolean("chat_list_snow", enabled).apply();
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.primmSnowChanged);
    }

    public static int snowDensity() {
        return Math.max(0, Math.min(2, prefs().getInt("snow_density", 1)));
    }

    public static void setSnowDensity(int density) {
        prefs().edit().putInt("snow_density", Math.max(0, Math.min(2, density))).apply();
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.primmSnowChanged);
    }

    public static int chatFont() {
        return com.primmgram.design.DesignEngine.isPixel()
                ? prefs().getInt("pixel_chat_font", 4) : prefs().getInt("chat_font", 0);
    }

    public static void setChatFont(int font) {
        prefs().edit().putInt(com.primmgram.design.DesignEngine.isPixel() ? "pixel_chat_font" : "chat_font", font).apply();
    }

    public static android.graphics.Typeface typeface(int font, boolean bold) {
        String family;
        switch (font) {
            case 4: return com.primmgram.ui.PixelArt.font(bold);
            case 1: family = "serif"; break;
            case 2: family = "sans-serif-condensed"; break;
            case 3: family = "monospace"; break;
            default: return bold ? org.telegram.messenger.AndroidUtilities.bold() : null;
        }
        return android.graphics.Typeface.create(family, bold ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
    }

    public static boolean storiesHidden() {
        return prefs().getBoolean("hide_stories", false);
    }

    public static void setStoriesHidden(boolean hidden) {
        prefs().edit().putBoolean("hide_stories", hidden).apply();
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (UserConfig.getInstance(a).isClientActivated()) NotificationCenter.getInstance(a).postNotificationName(NotificationCenter.storiesUpdated);
        }
    }

    public static boolean phoneHidden() {
        return prefs().getBoolean("hide_phone", false);
    }

    public static void setPhoneHidden(boolean hidden) {
        prefs().edit().putBoolean("hide_phone", hidden).apply();
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (UserConfig.getInstance(a).isClientActivated()) {
                NotificationCenter.getInstance(a).postNotificationName(NotificationCenter.updateInterfaces, org.telegram.messenger.MessagesController.UPDATE_MASK_PHONE);
            }
        }
    }

    /** The number of the account itself as its own screens write it: only the last two digits while it is hidden. */
    public static String ownPhone(String phone) {
        if (!phoneHidden()) return org.telegram.PhoneFormat.PhoneFormat.getInstance().format("+" + phone);
        return phone == null || phone.length() < 6 ? "•••" : "+••• ••• •• " + phone.substring(phone.length() - 2);
    }

    /** The extra lines of the message menu. */
    public enum MessageItem {
        REPEAT, PLAIN, DETAILS;

        public boolean on() {
            return prefs().getBoolean("menu_" + name(), true);
        }

        public void set(boolean on) {
            prefs().edit().putBoolean("menu_" + name(), on).apply();
        }
    }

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
        com.primmgram.ui.StreakWidget.refresh();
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

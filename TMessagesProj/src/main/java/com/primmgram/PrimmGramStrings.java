/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram;

import androidx.annotation.StringRes;

import org.telegram.messenger.LocaleController;

import java.util.Locale;

/**
 * PrimmGram's own strings ({@code res/values*}/strings_primmgram.xml) are bundled with the app
 * and are not part of Telegram's downloadable language packs.
 */
public final class PrimmGramStrings {

    /** Languages for which PrimmGram ships its own translations. */
    private static final String[] TRANSLATED_LANGUAGES = {"en", "ru"};

    public static String chatsTitle() {
        return LocaleController.getString(PrimmGramSettings.isBrandTitleEnabled()
                ? org.telegram.messenger.R.string.PrimmWelcomeTitle
                : pick(org.telegram.messenger.R.string.PrimmTabChats, org.telegram.messenger.R.string.MainTabsChats));
    }

    private PrimmGramStrings() {
    }

    /** Whether PrimmGram ships its own translations for the current interface language. */
    public static boolean isCurrentLanguageTranslated() {
        final Locale locale = LocaleController.getInstance().getCurrentLocale();
        final String language = locale != null ? locale.getLanguage() : null;
        if (language == null) {
            return false;
        }
        for (String translated : TRANSLATED_LANGUAGES) {
            if (translated.equals(language)) {
                return true;
            }
        }
        return false;
    }

    /**
     * PrimmGram's own string where PrimmGram ships a translation for the current language;
     * otherwise the equivalent upstream string, which the Telegram language pack translates, so
     * other languages never fall back to English.
     */
    @StringRes
    public static int pick(@StringRes int primmGramRes, @StringRes int upstreamRes) {
        return isCurrentLanguageTranslated() ? primmGramRes : upstreamRes;
    }
}

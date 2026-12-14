/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram;

/**
 * Fixed PrimmGram values. Most are identifiers that must differ from the official Telegram app
 * so both can be installed on the same device without interfering with each other.
 *
 * <p>The same literal values are repeated in resources that cannot reference Java constants:
 * {@code res/xml/auth.xml}, {@code res/xml/sync_contacts.xml}, {@code res/xml/contacts.xml}
 * and the intent filters in {@code AndroidManifest.xml}. Change them together.
 */
public final class PrimmGramConfig {

    private PrimmGramConfig() {
    }

    /**
     * Android system account type used for contact sync. Upstream uses
     * {@code org.telegram.messenger}; sharing it would let either app remove the other's accounts.
     */
    public static final String SYSTEM_ACCOUNT_TYPE = "com.primmgram.messenger";

    /** Contact data rows ("Message", "Voice call", "Video call" in the system contacts app). */
    public static final String CONTACT_MIME_PROFILE = "vnd.android.cursor.item/vnd.com.primmgram.messenger.android.profile";
    public static final String CONTACT_MIME_CALL = "vnd.android.cursor.item/vnd.com.primmgram.messenger.android.call";
    public static final String CONTACT_MIME_VIDEO_CALL = "vnd.android.cursor.item/vnd.com.primmgram.messenger.android.call.video";

    /**
     * Interface language on first launch, before the user has chosen one. It is stored like a
     * user choice, so it does not follow later changes of the device language; every language
     * stays selectable in Settings &gt; Language.
     */
    public static final String DEFAULT_LANGUAGE = "ru";
}

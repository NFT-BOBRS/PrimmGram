/* PrimmGram, GPL v2 or later */
package com.primmgram;

import org.telegram.messenger.DialogObject;
import org.telegram.messenger.UserConfig;

/** Account preferences are removed by UserConfig.clearConfig on logout. */
public enum GhostMode {
    PRESENCE("primm.ghost.presence"),
    RECEIPTS("primm.ghost.receipts"),
    BIN("primm.ghost.bin"),
    /** Earlier texts of edited messages, see EditHistory. */
    EDITS("primm.edits");

    private final String key;

    GhostMode(String key) {
        this.key = key;
    }

    public boolean enabled(int account) {
        return UserConfig.getInstance(account).getPreferences().getBoolean(key, false);
    }

    public void set(int account, boolean on) {
        UserConfig.getInstance(account).getPreferences().edit().putBoolean(key, on).apply();
    }

    public static boolean silentRead(int account, long dialogId) {
        return !DialogObject.isEncryptedDialog(dialogId) && RECEIPTS.enabled(account);
    }
}

/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;

/** A question before something that is easy to do by accident. All are off until switched on. */
public enum Guard {
    CALL(R.string.PgGuardCall, R.string.PgGuardCallAsk, R.string.PgGuardCallYes),
    VOICE(R.string.PgGuardVoice, R.string.PgGuardVoiceAsk, R.string.Send),
    STICKER(R.string.PgGuardSticker, R.string.PgGuardStickerAsk, R.string.Send);

    public final int title;
    private final int question, yes;

    Guard(int title, int question, int yes) {
        this.title = title;
        this.question = question;
        this.yes = yes;
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("primmgram", Context.MODE_PRIVATE);
    }

    public boolean on() {
        return prefs().getBoolean("guard_" + name(), false);
    }

    public void set(boolean on) {
        prefs().edit().putBoolean("guard_" + name(), on).apply();
    }

    /** Runs {@code action} at once when this question is off, otherwise after "yes". */
    public void ask(Context context, Theme.ResourcesProvider provider, Runnable action) {
        if (!on() || context == null) {
            action.run();
            return;
        }
        try {
            new AlertDialog.Builder(context, provider)
                    .setTitle(getString(title))
                    .setMessage(getString(question))
                    .setNegativeButton(getString(R.string.Cancel), null)
                    .setPositiveButton(getString(yes), (dialog, which) -> action.run())
                    .show();
        } catch (Exception e) {
            // The window is closing, so there is nobody left to answer.
            FileLog.e(e);
        }
    }
}

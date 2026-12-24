/* PrimmGram, GPL v2 or later. */
package com.primmgram.plugins;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.text.Spanned;
import android.text.style.ReplacementSpan;
import android.text.style.URLSpan;
import android.widget.Toast;

import com.primmgram.plugins.PluginManifest.InvalidPlugin;
import com.primmgram.plugins.Plugins.MenuAction;
import com.primmgram.plugins.Plugins.Plugin;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.Emoji;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.QuoteSpan;
import org.telegram.ui.Components.TextStyleSpan;
import org.telegram.ui.LaunchActivity;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

/** Dialogs of the plugin system and the checks made before a plugin gets any text. */
public final class PluginUi {
    private PluginUi() {}

    /** Plugins return plain text, so a message with formatting, mentions or custom emoji is not given to them. */
    public static boolean isPlain(CharSequence text) {
        if (!(text instanceof Spanned)) return true;
        for (Object span : ((Spanned) text).getSpans(0, text.length(), Object.class)) {
            if (span instanceof Emoji.EmojiSpan) continue;
            if (span instanceof TextStyleSpan || span instanceof URLSpan || span instanceof QuoteSpan
                    || span instanceof ReplacementSpan) return false;
        }
        return true;
    }

    private static void toast(CharSequence text) {
        Toast.makeText(ApplicationLoader.applicationContext, text, Toast.LENGTH_LONG).show();
    }

    /** The message stays in the field; the broken plugin is off, so sending again works without it. */
    public static void sendingFailed(BaseFragment fragment, Plugin plugin, String error) {
        plugin.setEnabled(false);
        String text = formatString(R.string.PgPluginSendFailed, plugin.name(), error);
        if (fragment == null || fragment.getParentActivity() == null) {
            toast(text);
            return;
        }
        AlertDialog.Builder dialog = new AlertDialog.Builder(fragment.getParentActivity(), fragment.getResourceProvider());
        dialog.setTitle(getString(R.string.PgPluginOff));
        dialog.setMessage(text);
        dialog.setPositiveButton(getString(R.string.OK), null);
        fragment.showDialog(dialog.create());
    }

    /** @param insert puts text into the message field, or null when the person cannot write here */
    public static void run(BaseFragment fragment, MenuAction action, String text, Utilities.Callback<String> insert) {
        Plugins.run(action, text, (answer, failed, error) -> {
            if (fragment.getParentActivity() == null) return;
            AlertDialog.Builder dialog = new AlertDialog.Builder(fragment.getParentActivity(), fragment.getResourceProvider());
            dialog.setTitle(action.title());
            if (failed != null) {
                dialog.setMessage(formatString(R.string.PgPluginFailed, failed.name(), error));
                dialog.setPositiveButton(getString(R.string.OK), null);
            } else {
                dialog.setMessage(answer);
                dialog.setPositiveButton(getString(R.string.Copy), (d, which) -> AndroidUtilities.addToClipboard(answer));
                if (insert != null) dialog.setNeutralButton(getString(R.string.PgPluginInsert), (d, which) -> insert.run(answer));
                dialog.setNegativeButton(getString(R.string.Close), null);
            }
            fragment.showDialog(dialog.create());
        });
    }

    /** Takes over files with the plugin extension; everything else opens as before. */
    public static boolean open(File file, String name) {
        if (name == null || !name.toLowerCase(Locale.US).endsWith(Plugins.EXTENSION)) return false;
        BaseFragment fragment = LaunchActivity.getSafeLastFragment();
        if (fragment == null) return false;
        try (InputStream in = new FileInputStream(file)) {
            offer(fragment, Plugins.read(in), null);
        } catch (IOException e) {
            FileLog.e(e);
            toast(formatString(R.string.PgPluginInvalid, e.getMessage()));
        }
        return true;
    }

    /** Shows what the plugin is and what it may do. Nothing of it runs before the person agrees. */
    public static void offer(BaseFragment fragment, String source, Runnable installed) {
        if (fragment.getParentActivity() == null) return;
        final PluginManifest manifest;
        try {
            manifest = PluginManifest.parse(source);
        } catch (InvalidPlugin e) {
            toast(formatString(R.string.PgPluginInvalid, e.getMessage()));
            return;
        }
        Plugin old = Plugins.find(manifest.id);
        if (old != null && old.bundled) {
            toast(getString(R.string.PgPluginBuiltIn));
            return;
        }
        boolean russian = Plugins.russian();
        StringBuilder text = new StringBuilder();
        text.append(formatString(R.string.PgPluginAuthor, manifest.version, manifest.author));
        if (old != null) text.append("\n").append(formatString(R.string.PgPluginUpdates, old.name(), old.manifest.version));
        if (!manifest.description.get(russian).isEmpty()) text.append("\n\n").append(manifest.description.get(russian));
        text.append("\n\n").append(abilities(manifest)).append("\n\n").append(getString(R.string.PgPluginTrust));
        AlertDialog.Builder dialog = new AlertDialog.Builder(fragment.getParentActivity(), fragment.getResourceProvider());
        dialog.setTitle(manifest.name.get(russian));
        dialog.setMessage(text);
        dialog.setPositiveButton(getString(old == null ? R.string.PgPluginInstall : R.string.PgPluginUpdate), (d, which) -> {
            try {
                toast(formatString(R.string.PgPluginReady, Plugins.install(manifest, source).name()));
                if (installed != null) installed.run();
            } catch (IOException e) {
                FileLog.e(e);
                toast(formatString(R.string.PgPluginInvalid, e.getMessage()));
            }
        });
        dialog.setNegativeButton(getString(R.string.Cancel), null);
        fragment.showDialog(dialog.create());
    }

    static String abilities(PluginManifest manifest) {
        StringBuilder text = new StringBuilder(getString(R.string.PgPluginCan));
        if (manifest.send) text.append("\n• ").append(getString(R.string.PgPluginCanSend));
        for (PluginManifest.Action action : manifest.actions) {
            text.append("\n• ").append(formatString(R.string.PgPluginCanAction, action.title.get(Plugins.russian())));
        }
        return text.toString();
    }
}

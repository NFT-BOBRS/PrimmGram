/* PrimmGram, GPL v2 or later. */
package com.primmgram.plugins;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.Toast;

import com.primmgram.plugins.Plugins.Plugin;
import com.primmgram.ui.PrimmSettingsFragment;
import com.primmgram.ui.SwitchRow;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.io.InputStream;
import java.util.ArrayList;

/** Installed plugins: a tap opens one, its switch turns it on or off. */
public final class PluginsActivity extends PrimmSettingsFragment {
    private static final int FILE = 1, PASTE = 2, EXAMPLE = 3, FIRST = 100, PICK = 7301;

    @Override protected CharSequence getTitle() {
        return getString(R.string.PgPlugins);
    }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(intro(R.drawable.primm_widget, R.string.PgPluginsIntro));
        boolean added = false;
        items.add(UItem.asHeader(getString(R.string.PgPluginsBuiltIn)));
        for (int i = 0; i < Plugins.all().size(); i++) {
            Plugin plugin = Plugins.all().get(i);
            if (!plugin.bundled && !added) {
                added = true;
                items.add(UItem.asShadow(null));
                items.add(UItem.asHeader(getString(R.string.PgPluginsMine)));
            }
            items.add(SwitchRow.Factory.of(FIRST + i, plugin.bundled ? R.drawable.primm_sparkle : R.drawable.primm_widget, plugin.name(), plugin.bundled
                    ? plugin.manifest.description.get(Plugins.russian())
                    : formatString(R.string.PgPluginAuthor, plugin.manifest.version, plugin.manifest.author)).setChecked(plugin.enabled()));
        }
        items.add(note(R.string.PgPluginsNote, R.string.PgPlugins, R.string.PgPluginsInfo));
        items.add(row(FILE, R.drawable.msg_download, getString(R.string.PgPluginFile), null));
        items.add(row(PASTE, R.drawable.msg_copy, getString(R.string.PgPluginPaste), null));
        items.add(row(EXAMPLE, R.drawable.msg_edit, getString(R.string.PgPluginExample), null));
        items.add(UItem.asShadow(getString(R.string.PgPluginExampleInfo)));
    }

    @Override protected void onClick(UItem item, View view, int position, float x, float y) {
        int index = item.id - FIRST;
        if (index >= 0 && index < Plugins.all().size()) {
            Plugin plugin = Plugins.all().get(index);
            if (SwitchRow.onSwitch(view, x)) {
                plugin.setEnabled(!plugin.enabled());
                listView.adapter.update(true);
            } else {
                presentFragment(new PluginActivity(plugin.manifest.id));
            }
            return;
        }
        if (item.id == FILE) {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
            try {
                startActivityForResult(intent, PICK);
            } catch (Exception e) {
                FileLog.e(e);
            }
        } else if (item.id == PASTE) {
            ClipboardManager clipboard = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = clipboard.getPrimaryClip();
            CharSequence text = clip == null || clip.getItemCount() == 0 ? null : clip.getItemAt(0).getText();
            PluginUi.offer(this, text == null ? "" : text.toString(), this::refresh);
        } else if (item.id == EXAMPLE) {
            try {
                AndroidUtilities.addToClipboard(Plugins.asset("example" + Plugins.EXTENSION));
                Toast.makeText(getContext(), getString(R.string.PgPluginExampleCopied), Toast.LENGTH_LONG).show();
            } catch (java.io.IOException e) {
                FileLog.e(e);
            }
        }
    }

    @Override public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode != PICK || resultCode != Activity.RESULT_OK || data == null || data.getData() == null || getContext() == null) return;
        try (InputStream in = getContext().getContentResolver().openInputStream(data.getData())) {
            PluginUi.offer(this, in == null ? "" : Plugins.read(in), this::refresh);
        } catch (Exception e) {
            FileLog.e(e);
            Toast.makeText(getContext(), formatString(R.string.PgPluginInvalid, e.getMessage()), Toast.LENGTH_LONG).show();
        }
    }

    private void refresh() {
        if (listView != null) listView.adapter.update(true);
    }

    @Override public void onResume() {
        super.onResume();
        refresh();
    }

    @Override protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}

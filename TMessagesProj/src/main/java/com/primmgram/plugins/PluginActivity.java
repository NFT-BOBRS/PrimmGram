/* PrimmGram, GPL v2 or later. */
package com.primmgram.plugins;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import com.primmgram.plugins.PluginManifest.Option;
import com.primmgram.plugins.Plugins.Plugin;
import com.primmgram.ui.PrimmSettingsFragment;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;

/** One plugin: what it does, what it may read, and the settings it declares. */
final class PluginActivity extends PrimmSettingsFragment {
    private static final int ENABLED = 1, REMOVE = 2, FIRST = 100;
    private final String id;

    PluginActivity(String id) {
        this.id = id;
    }

    @Override protected CharSequence getTitle() {
        Plugin plugin = Plugins.find(id);
        return plugin == null ? getString(R.string.PgPlugins) : plugin.name();
    }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        Plugin plugin = Plugins.find(id);
        if (plugin == null) return;
        boolean russian = Plugins.russian();
        PluginManifest manifest = plugin.manifest;
        items.add(UItem.asSwitchNoIcon(ENABLED, getString(R.string.PgPluginEnabled)).setChecked(plugin.enabled()));
        items.add(UItem.asShadow(manifest.description.get(russian) + "\n\n" + PluginUi.abilities(manifest)
                + "\n\n" + formatString(R.string.PgPluginAuthor, manifest.version, manifest.author)));
        if (!manifest.options.isEmpty()) {
            items.add(UItem.asHeader(getString(R.string.PgPluginSettings)));
            for (int i = 0; i < manifest.options.size(); i++) {
                Option option = manifest.options.get(i);
                if (option.toggle) {
                    items.add(UItem.asSwitchNoIcon(FIRST + i, option.title.get(russian)).setChecked(plugin.get(option) == 1));
                } else {
                    items.add(slider(FIRST + i, option.title.get(russian), (option.max - option.min) / option.step + 1,
                            (plugin.get(option) - option.min) / option.step,
                            step -> String.valueOf(option.min + step * option.step), null,
                            step -> plugin.set(option, option.min + step * option.step)));
                }
            }
            items.add(UItem.asShadow(null));
        }
        if (!plugin.bundled) {
            items.add(danger(REMOVE, R.drawable.msg_delete, getString(R.string.PgPluginRemove)));
            items.add(UItem.asShadow(null));
        }
    }

    @Override protected void onClick(UItem item, View view, int position, float x, float y) {
        Plugin plugin = Plugins.find(id);
        if (plugin == null) return;
        int index = item.id - FIRST;
        if (item.id == ENABLED) {
            plugin.setEnabled(!plugin.enabled());
        } else if (item.id == REMOVE) {
            AlertDialog.Builder dialog = new AlertDialog.Builder(getContext());
            dialog.setTitle(getString(R.string.PgPluginRemove));
            dialog.setMessage(formatString(R.string.PgPluginRemoveInfo, plugin.name()));
            dialog.setPositiveButton(getString(R.string.Delete), (d, which) -> {
                Plugins.remove(plugin);
                finishFragment();
            });
            dialog.setNegativeButton(getString(R.string.Cancel), null);
            showDialog(dialog.create());
            return;
        } else if (index >= 0 && index < plugin.manifest.options.size() && plugin.manifest.options.get(index).toggle) {
            Option option = plugin.manifest.options.get(index);
            plugin.set(option, 1 - plugin.get(option));
        } else {
            return;
        }
        listView.adapter.update(true);
    }

    @Override protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}

/* PrimmGram, GPL v2 or later. */
package com.primmgram.plugins;

import android.content.Context;
import android.content.SharedPreferences;

import com.primmgram.plugins.PluginManifest.Action;
import com.primmgram.plugins.PluginManifest.InvalidPlugin;
import com.primmgram.plugins.PluginManifest.Option;

import org.json.JSONException;
import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Installed plugins, their settings and the two places where the app calls them. Main thread only. */
public final class Plugins {
    public static final String EXTENSION = ".pgplugin";
    private static final int MAX_INSTALLED = 30;
    private static final String[] BUNDLED = {"typography", "layout", "calculator"};
    private static List<Plugin> loaded;

    private Plugins() {}

    public static final class Plugin {
        public final PluginManifest manifest;
        public final boolean bundled;
        final String source;

        Plugin(PluginManifest manifest, String source, boolean bundled) {
            this.manifest = manifest;
            this.source = source;
            this.bundled = bundled;
        }

        public String name() {
            return manifest.name.get(russian());
        }

        public boolean enabled() {
            return prefs().getBoolean("on." + manifest.id, false);
        }

        public void setEnabled(boolean value) {
            prefs().edit().putBoolean("on." + manifest.id, value).apply();
            if (!value) PluginEngine.INSTANCE.stop(manifest.id);
        }

        public int get(Option option) {
            return option.clamp(prefs().getInt(key(option), option.initial));
        }

        public void set(Option option, int value) {
            prefs().edit().putInt(key(option), option.clamp(value)).apply();
        }

        private String key(Option option) {
            return "set." + manifest.id + "/" + option.id;
        }

        private JSONObject settings() {
            JSONObject json = new JSONObject();
            try {
                for (Option option : manifest.options) {
                    if (option.toggle) json.put(option.id, get(option) == 1);
                    else json.put(option.id, get(option));
                }
            } catch (JSONException e) {
                FileLog.e(e);
            }
            return json;
        }
    }

    public static final class MenuAction {
        public final Plugin plugin;
        public final Action action;

        MenuAction(Plugin plugin, Action action) {
            this.plugin = plugin;
            this.action = action;
        }

        public String title() {
            return action.title.get(russian());
        }
    }

    public interface Result {
        /** @param failed the plugin that did not answer, or null; then {@code text} is ready to use */
        void done(String text, Plugin failed, String error);
    }

    public static boolean russian() {
        return "ru".equals(LocaleController.getInstance().getCurrentLocale().getLanguage());
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("primmgram_plugins", Context.MODE_PRIVATE);
    }

    private static File directory() {
        return new File(ApplicationLoader.getFilesDirFixed(), "primm_plugins");
    }

    static String asset(String name) throws IOException {
        try (InputStream in = ApplicationLoader.applicationContext.getAssets().open("primm_plugins/" + name)) {
            return read(in);
        }
    }

    /** Reads at most one byte more than the limit, so that the parser reports a file that is too large. */
    public static String read(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int n;
        while (out.size() <= PluginManifest.MAX_BYTES && (n = in.read(buffer)) > 0) out.write(buffer, 0, n);
        if (out.size() > PluginManifest.MAX_BYTES) throw new IOException("file is too large");
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    public static List<Plugin> all() {
        if (loaded != null) return loaded;
        ArrayList<Plugin> list = new ArrayList<>();
        for (String name : BUNDLED) {
            try {
                String source = asset(name + EXTENSION);
                list.add(new Plugin(PluginManifest.parse(source), source, true));
            } catch (IOException | InvalidPlugin e) {
                FileLog.e(e);
            }
        }
        File[] files = directory().listFiles((dir, name) -> name.endsWith(EXTENSION));
        if (files != null) {
            java.util.Arrays.sort(files);
            for (File file : files) {
                try (InputStream in = new FileInputStream(file)) {
                    String source = read(in);
                    list.add(new Plugin(PluginManifest.parse(source), source, false));
                } catch (IOException | InvalidPlugin e) {
                    FileLog.e(e);
                }
            }
        }
        return loaded = Collections.unmodifiableList(list);
    }

    public static Plugin find(String id) {
        for (Plugin plugin : all()) if (plugin.manifest.id.equals(id)) return plugin;
        return null;
    }

    /** Installs or updates. The person has seen and accepted {@code manifest}, parsed from this source. */
    public static Plugin install(PluginManifest manifest, String source) throws IOException {
        Plugin old = find(manifest.id);
        if (old != null && old.bundled) throw new IOException("this id belongs to a built-in plugin");
        if (old == null && all().size() - BUNDLED.length >= MAX_INSTALLED) throw new IOException("too many plugins");
        File directory = directory();
        if (!directory.isDirectory() && !directory.mkdirs()) throw new IOException("no folder for plugins");
        File target = new File(directory, manifest.id + EXTENSION), part = new File(directory, manifest.id + ".part");
        try (FileOutputStream out = new FileOutputStream(part)) {
            out.write(source.getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        }
        if (!part.renameTo(target)) {
            part.delete();
            throw new IOException("could not save the plugin");
        }
        PluginEngine.INSTANCE.stop(manifest.id);
        loaded = null;
        Plugin plugin = find(manifest.id);
        if (plugin == null) throw new IOException("could not read the plugin");
        plugin.setEnabled(true);
        return plugin;
    }

    public static void remove(Plugin plugin) {
        if (plugin.bundled) return;
        PluginEngine.INSTANCE.stop(plugin.manifest.id);
        SharedPreferences.Editor editor = prefs().edit().remove("on." + plugin.manifest.id);
        for (Option option : plugin.manifest.options) editor.remove(plugin.key(option));
        editor.apply();
        if (!new File(directory(), plugin.manifest.id + EXTENSION).delete()) FileLog.e("plugin file was not deleted");
        loaded = null;
    }

    private static List<Plugin> senders() {
        ArrayList<Plugin> list = new ArrayList<>();
        for (Plugin plugin : all()) if (plugin.manifest.send && plugin.enabled()) list.add(plugin);
        return list;
    }

    public static boolean handlesSending() {
        return !senders().isEmpty();
    }

    /** Starts the sandbox early, so that the first message does not wait for it. */
    public static void warm() {
        for (Plugin plugin : senders()) PluginEngine.INSTANCE.warm(plugin.manifest.id, plugin.source);
    }

    public static void onSend(String text, Result result) {
        next(senders(), 0, text, result);
    }

    private static void next(List<Plugin> chain, int index, String text, Result result) {
        if (index == chain.size()) {
            result.done(text, null, null);
            return;
        }
        Plugin plugin = chain.get(index);
        PluginEngine.INSTANCE.call(plugin.manifest.id, plugin.source, "send", text, plugin.settings(), (changed, error) -> {
            if (error != null) result.done(text, plugin, error);
            else next(chain, index + 1, changed == null || changed.trim().isEmpty() ? text : changed, result);
        });
    }

    public static List<MenuAction> actions() {
        ArrayList<MenuAction> list = new ArrayList<>();
        for (Plugin plugin : all()) {
            if (!plugin.enabled()) continue;
            for (Action action : plugin.manifest.actions) list.add(new MenuAction(plugin, action));
        }
        return list;
    }

    public static void run(MenuAction item, String text, Result result) {
        Plugin plugin = item.plugin;
        PluginEngine.INSTANCE.call(plugin.manifest.id, plugin.source, "action:" + item.action.id, text, plugin.settings(),
                (answer, error) -> result.done(answer == null ? text : answer, error == null ? null : plugin, error));
    }
}

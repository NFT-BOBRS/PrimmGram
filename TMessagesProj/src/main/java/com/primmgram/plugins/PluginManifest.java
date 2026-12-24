/* PrimmGram, GPL v2 or later. */
package com.primmgram.plugins;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The header of a plugin file. It is read without running the plugin, so that a person sees what
 * the plugin asks for before any of its code starts. The format is described in docs/PLUGINS.md.
 */
public final class PluginManifest {
    public static final int MAX_BYTES = 256 * 1024;
    private static final int MAX_ACTIONS = 5, MAX_OPTIONS = 12, MAX_TEXT = 300;
    private static final String START = "// ==PrimmPlugin==", END = "// ==/PrimmPlugin==";

    /** Plain words for a person, in English with an optional Russian version. */
    public static final class Label {
        public final String en, ru;

        Label(String en, String ru) {
            this.en = en;
            this.ru = ru == null || ru.isEmpty() ? en : ru;
        }

        public String get(boolean russian) {
            return russian ? ru : en;
        }
    }

    public static final class Action {
        public final String id;
        public final Label title;

        Action(String id, Label title) {
            this.id = id;
            this.title = title;
        }
    }

    /** A switch has the range 0..1 and the step 1. */
    public static final class Option {
        public final String id;
        public final Label title;
        public final boolean toggle;
        public final int min, max, step, initial;

        Option(String id, Label title, boolean toggle, int min, int max, int step, int initial) {
            this.id = id;
            this.title = title;
            this.toggle = toggle;
            this.min = min;
            this.max = max;
            this.step = step;
            this.initial = initial;
        }

        public int clamp(int value) {
            int bounded = Math.max(min, Math.min(max, value));
            return min + Math.round((bounded - min) / (float) step) * step;
        }
    }

    public static final class InvalidPlugin extends Exception {
        InvalidPlugin(String message) {
            super(message);
        }
    }

    public final String id, version, author;
    public final Label name, description;
    /** Whether the plugin may read and change outgoing text. */
    public final boolean send;
    public final List<Action> actions;
    public final List<Option> options;

    private PluginManifest(String id, String version, String author, Label name, Label description,
                           boolean send, List<Action> actions, List<Option> options) {
        this.id = id;
        this.version = version;
        this.author = author;
        this.name = name;
        this.description = description;
        this.send = send;
        this.actions = Collections.unmodifiableList(actions);
        this.options = Collections.unmodifiableList(options);
    }

    public static PluginManifest parse(String source) throws InvalidPlugin {
        if (source == null || source.length() > MAX_BYTES) throw new InvalidPlugin("file is too large");
        if (source.startsWith("\uFEFF")) source = source.substring(1);
        String[] lines = source.split("\r?\n", -1);
        int row = 0;
        while (row < lines.length && lines[row].trim().isEmpty()) row++;
        if (row == lines.length || !lines[row].trim().equals(START)) throw new InvalidPlugin("no header");

        Map<String, String> values = new HashMap<>();
        List<Action> actions = new ArrayList<>();
        List<Option> options = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        boolean send = false, closed = false;
        for (row++; row < lines.length; row++) {
            String line = lines[row].trim();
            if (line.equals(END)) {
                closed = true;
                break;
            }
            if (!line.startsWith("//")) throw new InvalidPlugin("line " + (row + 1));
            line = line.substring(2).trim();
            if (line.isEmpty()) continue;
            if (!line.startsWith("@")) throw new InvalidPlugin("line " + (row + 1));
            int space = 1;
            while (space < line.length() && !Character.isWhitespace(line.charAt(space))) space++;
            String key = line.substring(1, space);
            String value = clean(line.substring(space));
            switch (key) {
                case "send":
                    send = true;
                    break;
                case "action": {
                    String[] part = fields(value, 2, 3, row);
                    unique(ids, part[0], row);
                    actions.add(new Action(part[0], label(part, 1, row)));
                    break;
                }
                case "switch": {
                    String[] part = fields(value, 3, 4, row);
                    unique(ids, part[0], row);
                    if (!part[1].equals("on") && !part[1].equals("off")) throw new InvalidPlugin("line " + (row + 1));
                    options.add(new Option(part[0], label(part, 2, row), true, 0, 1, 1, part[1].equals("on") ? 1 : 0));
                    break;
                }
                case "slider": {
                    String[] part = fields(value, 6, 7, row);
                    unique(ids, part[0], row);
                    int min = number(part[1], row), max = number(part[2], row), step = number(part[3], row);
                    if (max <= min || step <= 0 || (max - min) % step != 0) throw new InvalidPlugin("line " + (row + 1));
                    Option option = new Option(part[0], label(part, 5, row), false, min, max, step, number(part[4], row));
                    if (option.clamp(option.initial) != option.initial) throw new InvalidPlugin("line " + (row + 1));
                    options.add(option);
                    break;
                }
                default:
                    // Unknown keys are kept out: a newer plugin must not install with half of its abilities.
                    if (!key.matches("(id|name|name:ru|version|author|description|description:ru)")
                            || value.isEmpty() || values.put(key, value) != null) {
                        throw new InvalidPlugin("line " + (row + 1));
                    }
            }
        }
        if (!closed) throw new InvalidPlugin("header is not closed");
        if (actions.size() > MAX_ACTIONS || options.size() > MAX_OPTIONS) throw new InvalidPlugin("too many entries");
        String id = values.get("id"), name = values.get("name");
        if (id == null || !id.matches("[a-z0-9][a-z0-9._-]{2,63}") || id.contains("..")) throw new InvalidPlugin("@id");
        if (name == null) throw new InvalidPlugin("@name");
        if (!send && actions.isEmpty()) throw new InvalidPlugin("@send or @action");
        String description = values.get("description");
        return new PluginManifest(id, or(values.get("version"), "1"), or(values.get("author"), "?"),
                new Label(name, values.get("name:ru")),
                new Label(description == null ? "" : description, values.get("description:ru")), send, actions, options);
    }

    private static String or(String value, String other) {
        return value == null ? other : value;
    }

    /** Names are shown in trusted dialogs: no control or direction characters, no endless text. */
    private static String clean(String raw) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < raw.length() && s.length() < MAX_TEXT; i++) {
            char c = raw.charAt(i);
            int type = Character.getType(c);
            if (type == Character.CONTROL || type == Character.FORMAT || type == Character.LINE_SEPARATOR
                    || type == Character.PARAGRAPH_SEPARATOR) c = ' ';
            s.append(c);
        }
        return s.toString().trim();
    }

    private static String[] fields(String value, int min, int max, int row) throws InvalidPlugin {
        String[] part = value.split("\\|", -1);
        if (part.length < min || part.length > max) throw new InvalidPlugin("line " + (row + 1));
        for (int i = 0; i < part.length; i++) {
            part[i] = part[i].trim();
            if (part[i].isEmpty()) throw new InvalidPlugin("line " + (row + 1));
        }
        return part;
    }

    private static Label label(String[] part, int at, int row) throws InvalidPlugin {
        Label label = new Label(part[at], at + 1 < part.length ? part[at + 1] : null);
        if (label.en.length() > 60 || label.ru.length() > 60) throw new InvalidPlugin("line " + (row + 1));
        return label;
    }

    private static void unique(Set<String> ids, String id, int row) throws InvalidPlugin {
        if (!id.matches("[a-zA-Z][a-zA-Z0-9_]{0,31}") || !ids.add(id)) throw new InvalidPlugin("line " + (row + 1));
    }

    private static int number(String raw, int row) throws InvalidPlugin {
        if (!raw.matches("-?[0-9]{1,6}")) throw new InvalidPlugin("line " + (row + 1));
        return Integer.parseInt(raw);
    }
}

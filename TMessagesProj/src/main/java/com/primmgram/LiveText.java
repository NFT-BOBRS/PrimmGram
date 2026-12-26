/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;

/** Splits a text into the few steps in which a live message shows it. The last step is always the text itself. */
public final class LiveText {
    public enum Style { TYPING, DECODING, COUNTDOWN, HEARTS }

    public static final int MAX_TEXT = 200;
    /** Every step after the first is one edit, so there are few of them. */
    private static final int STEPS = 9;
    private static final String CURSOR = "▌", NOISE = "#%&@$*+=?§¥£∆◊";

    private LiveText() {}

    public static ArrayList<String> frames(String source, Style style) {
        final String text = source.trim();
        final ArrayList<String> frames = new ArrayList<>();
        if (text.isEmpty()) return frames;
        final List<String> signs = signs(text);
        final int steps = Math.min(STEPS, signs.size());
        switch (style) {
            case TYPING:
                for (int step = 1; step < steps; step++) {
                    final String typed = join(signs, signs.size() * step / steps).trim();
                    // The first step is sent as a message, where Telegram would turn these signs into formatting.
                    add(frames, step == 1 && typed.matches("(?s).*(\\*\\*|__|~~|\\|\\||`).*") ? CURSOR : typed + CURSOR);
                }
                break;
            case DECODING:
                for (int step = 0; step < steps; step++) {
                    final int open = signs.size() * step / steps;
                    final StringBuilder frame = new StringBuilder(join(signs, open));
                    for (int i = open; i < signs.size(); i++) {
                        final String sign = signs.get(i);
                        frame.append(sign.trim().isEmpty() ? sign : NOISE.charAt((i * 7 + step * 5) % NOISE.length()));
                    }
                    add(frames, frame.toString());
                }
                break;
            case COUNTDOWN:
                for (String sign : new String[]{"5️⃣", "4️⃣", "3️⃣", "2️⃣", "1️⃣", "💥"}) add(frames, sign);
                break;
            case HEARTS:
                for (String sign : new String[]{"🤍", "❤️", "🧡", "💛", "💚", "💙", "💜", "💖"}) add(frames, sign);
                break;
        }
        add(frames, text);
        return frames;
    }

    private static void add(ArrayList<String> frames, String frame) {
        if (frames.isEmpty() || !frames.get(frames.size() - 1).equals(frame)) frames.add(frame);
    }

    /** Whole characters as people see them, so an emoji never falls apart. */
    private static List<String> signs(String text) {
        final BreakIterator border = BreakIterator.getCharacterInstance();
        border.setText(text);
        final ArrayList<String> signs = new ArrayList<>();
        for (int from = border.first(), to = border.next(); to != BreakIterator.DONE; from = to, to = border.next()) {
            signs.add(text.substring(from, to));
        }
        return signs;
    }

    private static String join(List<String> signs, int count) {
        final StringBuilder text = new StringBuilder();
        for (int i = 0; i < count; i++) text.append(signs.get(i));
        return text.toString();
    }
}

/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Words that play an effect in the chat. Everything is looked up on the phone. */
public final class LiveWords {
    public enum Motion { FALL, RISE, FIREWORKS }

    public static final class Effect {
        public final Motion motion;
        public final String[] signs;

        Effect(Motion motion, String... signs) {
            this.motion = motion;
            this.signs = signs;
        }
    }

    /** A pair the user made. */
    public static final class Pair {
        public final String word, sign;

        public Pair(String word, String sign) {
            this.word = word;
            this.sign = sign;
        }
    }

    public static final int MAX_WORD = 40, MAX_SIGN = 16, MAX_PAIRS = 30;
    private static final int MAX_TEXT = 300;

    private static final Object[][] BUILT_IN = {
            {new Effect(Motion.FIREWORKS, "🎄", "❄️", "✨"), "с новым годом", "с наступающим", "happy new year"},
            {new Effect(Motion.FALL, "❄️", "🎄", "⭐"), "с рождеством", "merry christmas"},
            {new Effect(Motion.RISE, "🎈", "🎂", "🎁"), "с днем рождения", "с днюхой", "с др", "happy birthday"},
            {new Effect(Motion.FIREWORKS, "🎉", "🥳"), "поздравляю", "поздравляем", "congratulations", "congrats"},
            {new Effect(Motion.RISE, "❤️", "💜", "💖"), "люблю тебя", "я тебя люблю", "love you"},
            {new Effect(Motion.FALL, "🌙", "⭐", "💤"), "спокойной ночи", "сладких снов", "good night"},
            {new Effect(Motion.RISE, "☀️", "🌼", "☕"), "доброе утро", "с добрым утром", "good morning"},
            {new Effect(Motion.RISE, "🔥", "💪"), "красавчик", "красава", "well done"},
    };

    private LiveWords() {}

    /** The user's own words win over the built-in ones. Null when there is nothing to play. */
    public static Effect find(String text, List<Pair> own) {
        if (text == null || text.length() > MAX_TEXT) return null;
        final String line = normal(text);
        for (Pair pair : own) {
            if (has(line, normal(pair.word))) return new Effect(Motion.FALL, pair.sign);
        }
        for (Object[] row : BUILT_IN) {
            for (int i = 1; i < row.length; i++) {
                if (has(line, (String) row[i])) return (Effect) row[0];
            }
        }
        return null;
    }

    private static String normal(String text) {
        return text.toLowerCase(Locale.ROOT).replace('ё', 'е').trim().replaceAll("\\s+", " ");
    }

    /** Whole words only: "с др" must not be found in "с друзьями". */
    private static boolean has(String line, String word) {
        if (word.isEmpty()) return false;
        for (int i = line.indexOf(word); i >= 0; i = line.indexOf(word, i + 1)) {
            final int end = i + word.length();
            final boolean startsWord = i == 0 || !joins(line.codePointBefore(i), word.codePointAt(0));
            final boolean endsWord = end == line.length() || !joins(word.codePointBefore(word.length()), line.codePointAt(end));
            if (startsWord && endsWord) return true;
        }
        return false;
    }

    private static boolean joins(int left, int right) {
        return Character.isLetterOrDigit(left) && Character.isLetterOrDigit(right);
    }

    /** One pair a line, the word and its sign separated by a tab. */
    static String write(List<Pair> pairs) {
        final StringBuilder text = new StringBuilder();
        for (Pair pair : pairs) text.append(pair.word).append('\t').append(pair.sign).append('\n');
        return text.toString();
    }

    static ArrayList<Pair> read(String text) {
        final ArrayList<Pair> pairs = new ArrayList<>();
        for (String line : text.split("\n")) {
            final int tab = line.indexOf('\t');
            if (tab > 0 && tab < line.length() - 1) pairs.add(new Pair(line.substring(0, tab), line.substring(tab + 1)));
        }
        return pairs;
    }

    /** Null when one of the fields is empty or too long. */
    public static Pair pair(String word, String sign) {
        final String cleanWord = word.replaceAll("\\s+", " ").trim(), cleanSign = sign.replaceAll("\\s+", " ").trim();
        return cleanWord.isEmpty() || cleanSign.isEmpty() || cleanWord.length() > MAX_WORD || cleanSign.length() > MAX_SIGN
                ? null : new Pair(cleanWord, cleanSign);
    }
}

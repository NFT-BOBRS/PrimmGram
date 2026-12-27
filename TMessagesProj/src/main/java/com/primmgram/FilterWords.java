/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Decides by its text whether a message is hidden. */
public final class FilterWords {
    public static final int MAX_WORDS = 60, MAX_LENGTH = 40;

    /** Marks that advertising carries by law or by custom, not guesses about the text. */
    private static final Pattern AD = Pattern.compile(
            "(?:^|[^\\p{L}\\p{N}_])(?:"
                    + "erid(?:[\\s:=\\-–—]|$)"
                    + "|#(?:реклама|промо|ad|ads|sponsored)(?![\\p{L}\\p{N}_])"
                    + "|на правах рекламы"
                    + "|рекламодатель(?![\\p{L}\\p{N}_])"
                    + "|реклама\\s*[.,:|]?\\s*(?:ооо|оао|пао|ао|ип|инн)(?![\\p{L}\\p{N}_])"
                    + ")");
    private static final Pattern AD_LINK = Pattern.compile("[?&]erid=", Pattern.CASE_INSENSITIVE);

    private FilterWords() {}

    public static String clean(String text) {
        return text.toLowerCase(Locale.ROOT).replace('ё', 'е').replaceAll("\\s+", " ").trim();
    }

    public static boolean isAd(String text, List<String> links) {
        for (String link : links) if (AD_LINK.matcher(link).find()) return true;
        return AD_LINK.matcher(text).find() || AD.matcher(clean(text)).find();
    }

    /** Words are matched from their beginning, so "скидк" finds "скидка" and "скидки" but "кот" does not find "скот". */
    public static boolean has(String text, List<String> words) {
        if (words.isEmpty()) return false;
        final String clean = clean(text);
        for (String word : words) {
            for (int at = clean.indexOf(word); at >= 0; at = clean.indexOf(word, at + 1)) {
                if (at == 0 || !Character.isLetterOrDigit(clean.charAt(at - 1)) || !Character.isLetterOrDigit(word.charAt(0))) return true;
            }
        }
        return false;
    }

    /** Several words may come at once, one per line or with commas. */
    public static ArrayList<String> parse(String text) {
        final ArrayList<String> words = new ArrayList<>();
        for (String part : text.split("[,;\\n]")) {
            String word = clean(part);
            if (word.length() > MAX_LENGTH) word = word.substring(0, MAX_LENGTH).trim();
            if (word.length() >= 2 && !words.contains(word) && words.size() < MAX_WORDS) words.add(word);
        }
        return words;
    }

    public static String write(List<String> words) {
        final StringBuilder text = new StringBuilder();
        for (String word : words) text.append(text.length() == 0 ? "" : "\n").append(word);
        return text.toString();
    }
}

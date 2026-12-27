/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class FilterWordsTest {
    private static final List<String> NONE = Collections.emptyList();

    @Test public void marksOfAds() {
        assertTrue(FilterWords.isAd("Скидки! Реклама. ООО «Ромашка», ИНН 7700000000, erid: 2VtzqwAbC", NONE));
        assertTrue(FilterWords.isAd("Новый курс\n#реклама", NONE));
        assertTrue(FilterWords.isAd("Публикуется на правах рекламы", NONE));
        assertTrue(FilterWords.isAd("Смотри тут", Collections.singletonList("https://shop.example/?erid=2Vtzqw")));
    }

    @Test public void talkAboutAdsIsNotAnAd() {
        assertFalse(FilterWords.isAd("Реклама надоела, правда?", NONE));
        assertFalse(FilterWords.isAd("#рекламация по заказу", NONE));
        assertFalse(FilterWords.isAd("", NONE));
        assertFalse(FilterWords.isAd("Merida приехала", NONE));
    }

    @Test public void wordsMatchFromTheirBeginning() {
        final List<String> words = Arrays.asList("став", "казино");
        assertTrue(FilterWords.has("Лучшие СТАВКИ дня", words));
        assertTrue(FilterWords.has("(казино)", words));
        assertFalse(FilterWords.has("Мы заставили их", words));
        assertFalse(FilterWords.has("", words));
        assertFalse(FilterWords.has("Ставки", NONE));
    }

    @Test public void listSurvivesSaving() {
        final List<String> words = FilterWords.parse(FilterWords.write(Arrays.asList(" Ставки ", "ставки", "", "два слова")));
        assertEquals(Arrays.asList("ставки", "два слова"), words);
    }
}

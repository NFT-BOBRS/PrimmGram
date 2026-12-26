/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class ChatPortraitTest {
    @Test
    public void countsPeopleWordsAndDays() {
        final ChatPortrait chat = new ChatPortrait();
        chat.add(1, 10, 22, "Пицца, пицца! https://pizza.example/пицца", Arrays.asList("🍕", "🍕"));
        chat.add(1, 11, 22, "просто пицца", Collections.singletonList("😂"));
        chat.add(2, 12, 9, "Ёлки и елки, vasya@mail.ru vasya@mail.ru", Collections.emptyList());
        chat.add(1, 20, 1, null, Collections.emptyList());
        assertEquals(4, chat.total);
        assertEquals(Arrays.asList(1L, 2L), chat.topPeople(3));
        assertEquals(3, chat.from(1));
        assertEquals(2, chat.topWords(8).size());
        assertEquals("пицца", chat.topWords(8).get(0).name);
        assertEquals(3, chat.topWords(8).get(0).times);
        assertEquals("елки", chat.topWords(8).get(1).name);
        assertEquals("🍕", chat.topEmoji(1).get(0).name);
        assertEquals(4, chat.days());
        assertEquals(3, chat.longestRun());
        assertEquals(22, chat.busiestHour());
    }
}

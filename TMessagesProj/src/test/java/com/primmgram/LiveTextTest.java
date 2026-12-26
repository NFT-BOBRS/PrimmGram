/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;

public class LiveTextTest {
    @Test
    public void alwaysEndsWithTheTextInFewSteps() {
        final StringBuilder longest = new StringBuilder();
        while (longest.length() < LiveText.MAX_TEXT) longest.append("ab ");
        for (LiveText.Style style : LiveText.Style.values()) {
            for (String text : new String[]{"а", "Привет, как дела?", "  край  ", longest.toString(), "👨‍👩‍👧 семья 👍🏽"}) {
                final ArrayList<String> frames = LiveText.frames(text, style);
                assertEquals(text.trim(), frames.get(frames.size() - 1));
                assertTrue(frames.size() <= 10);
                for (int i = 0; i < frames.size(); i++) {
                    // Telegram trims a message and refuses an edit that changes nothing.
                    assertEquals(frames.get(i).trim(), frames.get(i));
                    if (i > 0) assertNotEquals(frames.get(i - 1), frames.get(i));
                }
            }
            assertTrue(LiveText.frames("   ", style).isEmpty());
        }
    }

    @Test
    public void typingGrowsAndDecodingHidesLetters() {
        final ArrayList<String> typing = LiveText.frames("Привет, как дела?", LiveText.Style.TYPING);
        assertEquals("П▌", typing.get(0));
        assertEquals("▌", LiveText.frames("**а** это жирный, очень жирный текст в начале строки", LiveText.Style.TYPING).get(0));
        final String first = LiveText.frames("да нет", LiveText.Style.DECODING).get(0);
        assertEquals(6, first.length());
        assertEquals(' ', first.charAt(2));
        assertTrue(!first.contains("д") && !first.contains("т"));
    }

    @Test
    public void floodWaitIsRead() {
        assertEquals(17, LiveMessage.floodWait("FLOOD_WAIT_17"));
        assertEquals(-1, LiveMessage.floodWait("MESSAGE_ID_INVALID"));
    }
}

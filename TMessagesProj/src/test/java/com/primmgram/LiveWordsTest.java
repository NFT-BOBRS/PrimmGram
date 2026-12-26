/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

public class LiveWordsTest {
    private static LiveWords.Effect find(String text) {
        return LiveWords.find(text, Collections.emptyList());
    }

    @Test
    public void findsPhrasesInAnyCase() {
        assertEquals(LiveWords.Motion.FIREWORKS, find("С НОВЫМ  ГОДОМ!!!").motion);
        assertNotNull(find("Витя, с днём рождения 🎂"));
        assertNotNull(find("с др"));
    }

    @Test
    public void wholeWordsOnly() {
        assertNull(find("поехали с друзьями"));
        assertNull(find("не поздравляюсь"));
        assertNull(find(""));
        assertNull(find(null));
    }

    @Test
    public void ownWordsComeFirst() {
        final LiveWords.Effect effect = LiveWords.find("с новым годом, утка", Arrays.asList(new LiveWords.Pair("Утка", "🦆")));
        assertEquals("🦆", effect.signs[0]);
    }

    @Test
    public void ownWordsSurviveSaving() {
        final ArrayList<LiveWords.Pair> back = LiveWords.read(LiveWords.write(Arrays.asList(
                LiveWords.pair(" го \t гулять\n", "🚶"), LiveWords.pair("ок", "👌"))));
        assertEquals(2, back.size());
        assertEquals("го гулять", back.get(0).word);
        assertEquals("👌", back.get(1).sign);
        assertNull(LiveWords.pair("  ", "👌"));
        assertEquals(0, LiveWords.read("").size());
    }
}

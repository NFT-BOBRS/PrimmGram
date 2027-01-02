/* PrimmGram, GPL v2 or later */
package com.primmgram;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class SeenMentionsTest {
    @Test public void countsAMentionOnce() {
        final SeenMentions seen = new SeenMentions("5,9", 0);
        assertTrue(seen.contains(5));
        assertFalse(seen.add(9));
        assertTrue(seen.add(12));
        assertFalse(seen.add(12));
        assertTrue(seen.contains(12));
        assertFalse(seen.contains(7));
    }

    @Test public void everythingUpToAMessageIsSeen() {
        final SeenMentions seen = new SeenMentions("", 40);
        assertFalse(seen.isEmpty());
        assertFalse(seen.add(40));
        assertTrue(seen.add(41));
        // a message that is still being sent has a negative number
        assertFalse(seen.contains(-3));
    }

    @Test public void leavesThemOutOfAQuery() {
        assertEquals("", new SeenMentions("", 0).sql());
        assertTrue(new SeenMentions("", 0).isEmpty());
        assertEquals(" AND mid > 40", new SeenMentions("", 40).sql());
        assertEquals(" AND mid NOT IN (7)", new SeenMentions("7", 0).sql());
        assertEquals(" AND mid > 3 AND mid NOT IN (7)", new SeenMentions("7", 3).sql());
    }

    @Test public void keepsTheNewestHundred() {
        String kept = "";
        for (int id = 1; id <= 130; id++) kept = SeenMentions.with(kept, id);
        assertEquals(100, SeenMentions.parse(kept).size());
        assertFalse(SeenMentions.parse(kept).contains(30));
        assertTrue(SeenMentions.parse(kept).contains(31));
        assertEquals(kept, SeenMentions.with(kept, 130));
    }

    @Test public void survivesADamagedList() {
        assertEquals(Collections.emptyList(), SeenMentions.parse(""));
        assertEquals(Arrays.asList(4, 6), SeenMentions.parse("4,,x,6,99999999999"));
    }
}

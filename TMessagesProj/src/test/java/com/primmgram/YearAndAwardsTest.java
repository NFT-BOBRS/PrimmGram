/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.primmgram.awards.Award;
import com.primmgram.year.YearStats;

import org.junit.Test;

import java.util.Calendar;
import java.util.GregorianCalendar;

public class YearAndAwardsTest {
    @Test public void yearAddsUp() {
        final YearStats stats = new YearStats(2026);
        stats.add(0, 1, 23, true, 5);
        stats.add(0, 2, 2, false, 7);
        stats.add(0, 3, 14, true, 1);
        stats.add(11, 365, 0, true, 20);
        stats.add(12, 400, 25, true, 1000); // no such time
        assertEquals(33, stats.total());
        assertEquals(26, stats.sent);
        assertEquals(4, stats.activeDays());
        assertEquals(3, stats.longestRun());
        assertEquals(364, YearStats.top(stats.days));
        assertEquals(11, YearStats.top(stats.months));
        assertEquals(0, YearStats.top(stats.hours));
        assertEquals(0, stats.kind());
    }

    @Test public void januaryLooksBack() {
        assertEquals(2026, YearStats.yearFor(new GregorianCalendar(2027, Calendar.JANUARY, 31)));
        assertEquals(2027, YearStats.yearFor(new GregorianCalendar(2027, Calendar.FEBRUARY, 1)));
        assertEquals(2026, YearStats.yearFor(new GregorianCalendar(2026, Calendar.DECEMBER, 27)));
    }

    @Test public void awardsKnowTheirHoursAndProgress() {
        assertEquals(Award.Count.NIGHT, Award.hour(0));
        assertEquals(Award.Count.NIGHT, Award.hour(4));
        assertEquals(Award.Count.MORNING, Award.hour(5));
        assertNull(Award.hour(8));
        assertEquals(.5f, Award.STREAK_100.progress(50), 0);
        assertEquals(1, Award.VOICE_1000.progress(5000), 0);
        assertEquals(0, Award.OWL.progress(-3), 0);
    }
}

/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.streak;

import org.junit.Test;
import static org.junit.Assert.*;

public class StreakLedgerTest {
    private static final int D = 86400, T = 20400 * D + 3600;
    private static final long A = 5000000001L, B = 6000000002L;

    private boolean send(StreakLedger s, boolean out, int sent, int offset) {
        long from = out ? A : B, to = out ? B : A;
        return s.offer(A, B, out, sent, sent, "🔥\n" + StreakLedger.code(from, to, sent, offset));
    }

    private StreakLedger pair() {
        StreakLedger s = new StreakLedger();
        assertTrue(send(s, true, T, 420));
        assertTrue(send(s, false, T + 1, -240));
        assertTrue(s.active());
        return s;
    }

    @Test public void invitationAloneDoesNotCount() {
        StreakLedger s = new StreakLedger();
        assertTrue(send(s, false, T, 0));
        assertTrue(s.invited(T));
        assertFalse(s.active());
        assertFalse(s.record(true, T + 1, T + 1));
        assertEquals(0, s.count(T + 1));
        assertFalse(s.invited(T + 8 * D));
        assertTrue(send(s, true, T + 8 * D, 0));
        assertTrue(s.waiting(T + 8 * D));
        assertFalse(s.active());
    }

    @Test public void copiedAndMalformedTokensCannotConfirm() {
        StreakLedger s = new StreakLedger();
        String tag = StreakLedger.code(A, B, T, 420);
        assertTrue(s.offer(A, B, true, T, T, tag));
        for (String text : new String[]{tag, null, "#PG1_x_y_bad", tag + "x", StreakLedger.code(B, A+1, T, 420)}) {
            assertFalse(s.offer(A, B, false, T, T, text));
        }
        assertFalse(s.offer(A, B, false, T, T + 8 * D, StreakLedger.code(B, A, T, 420)));
        assertFalse(s.active());
    }

    @Test public void bothDirectionsExactlyOnceAndReload() {
        StreakLedger s = pair();
        assertEquals(1, s.count(T + 5));
        assertTrue(s.record(true, T + D, T + D));
        assertFalse(s.record(true, T + D + 10, T + D + 10));
        assertEquals(1, s.today(T + D));
        assertEquals(1, s.count(T + D));
        s = StreakLedger.read(s.save());
        assertTrue(s.record(false, T + D + 15, T + D + 15));
        assertEquals(2, s.count(T + D + 15));
        assertFalse(s.record(false, T + D + 15, T + D + 15));
        assertEquals(3, s.today(T + D + 15));
    }

    @Test public void fixedMidnightAndMissedDay() {
        StreakLedger s = pair();
        int midnight = T + 16 * 3600;
        assertEquals("UTC+07:00", s.zone());
        assertEquals(3, s.today(midnight - 1));
        assertEquals(0, s.today(midnight));
        assertEquals(1, s.count(midnight));
        s.record(false, midnight + 20, midnight + 20);
        assertEquals(0, s.count(midnight + D));
        s.record(true, midnight + D, midnight + D);
        s.record(false, midnight + D, midnight + D);
        assertEquals(1, s.count(midnight + D));
        s.record(true, midnight + 5, midnight + D);
        assertEquals(3, s.count(midnight + D));
    }

    @Test public void inviteAndReplyAcrossMidnight() {
        StreakLedger s = new StreakLedger();
        send(s, true, T, 420);
        send(s, false, T + D, 0);
        assertEquals(2, s.today(T + D));
        assertEquals(0, s.count(T + D));
        assertFalse(s.record(true, T, T + D));
        assertFalse(s.record(true, T + 2 * D, T + D));
        assertTrue(s.record(true, T + D, T + D));
        assertEquals(1, s.count(T + D));
    }

    @Test public void bothClientsChooseSameZoneEvenWithTies() {
        StreakLedger a = new StreakLedger(), b = new StreakLedger();
        String x = StreakLedger.code(A, B, T, 345), y = StreakLedger.code(B, A, T, -240);
        a.offer(A, B, true, T, T, x);
        a.offer(A, B, false, T, T, y);
        b.offer(B, A, true, T, T, y);
        b.offer(B, A, false, T, T, x);
        assertEquals("UTC+05:45", b.zone());
        assertEquals(a.zone(), b.zone());
        assertEquals(1, b.count(T));
    }

    @Test public void resetSurvivesHistoryReplay() {
        StreakLedger s = pair();
        s.stop(T + 30);
        s = StreakLedger.read(s.save());
        assertFalse(send(s, true, T, 420));
        assertFalse(send(s, false, T + 1, 420));
        assertFalse(s.active());
        assertEquals(0, s.count(T + 31));
        assertFalse(StreakLedger.read("damaged").active());
    }
}

/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.streak;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

/** Shared calendar and per-direction daily receipts. No message text or contact data in the ledger. */
public final class StreakLedger {
    static final int DAY = 86400;
    private static final int WEEK = 7 * DAY;
    private static final String PREFIX = "#PG1_";
    private static final String HEX = "0123456789abcdef";

    private int mine, theirs, myOffset, theirOffset, since, offset, stopped;
    private final StringBuilder days = new StringBuilder();

    public boolean active() { return since > 0; }
    public boolean invited(int now) { return !active() && theirs > 0 && now - theirs <= WEEK; }
    public boolean waiting(int now) { return !active() && mine > 0 && now - mine <= WEEK; }

    // Public compatibility check, NOT authentication. A copied invite cannot act as the
    // other party's confirmation. Both peers have to send their own message.
    static String code(long from, long to, int now, int offsetMinutes) {
        return tag(from, to, now / DAY, offsetMinutes);
    }

    private static String tag(long from, long to, int stamp, int zone) {
        String head = PREFIX + stamp + "_" + (zone + 720) + "_";
        try {
            String input = head + from + ":" + to;
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder token = new StringBuilder(head);
            for (int i = 0; i < 8; i++) {
                token.append(HEX.charAt((hash[i] >> 4) & 15)).append(HEX.charAt(hash[i] & 15));
            }
            return token.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }

    static boolean hasCode(String text) {
        return text != null && text.length() < 512 && text.contains(PREFIX);
    }

    boolean offer(long self, long peer, boolean out, int date, int now, String text) {
        if (active() || date <= stopped || date <= 0 || date > now + 60L || now - date > WEEK ||
                self <= 0 || peer <= 0 || self == peer || !hasCode(text)) return false;
        String token = text.substring(text.lastIndexOf(PREFIX)).trim();
        String[] parts = token.split("_", -1);
        if (parts.length != 4 || parts[3].length() != 16) return false;
        int stamp, zone;
        try {
            stamp = Integer.parseInt(parts[1]);
            zone = Integer.parseInt(parts[2]) - 720;
        } catch (NumberFormatException invalid) {
            return false;
        }
        if (stamp < date / DAY - 1 || stamp > date / DAY || zone < -720 || zone > 840 || zone % 15 != 0 ||
                !token.equals(tag(out ? self : peer, out ? peer : self, stamp, zone))) return false;
        if (out) {
            if (mine >= date) return false;
            mine = date;
            myOffset = zone;
        } else {
            if (theirs >= date) return false;
            theirs = date;
            theirOffset = zone;
        }
        if (waiting(now) && invited(now)) {
            offset = mine < theirs || mine == theirs && self < peer ? myOffset : theirOffset;
            since = Math.max(mine, theirs);
            // A same-day invitation and acceptance are two real user-sent messages.
            if (day(mine) == day(theirs)) days.append('3');
            else days.append(mine > theirs ? '1' : '2');
        }
        return true;
    }

    private int day(int date) {
        return (int) ((date + 60L * offset) / DAY);
    }

    public String zone() {
        return String.format(Locale.ROOT, "UTC%s%02d:%02d", offset < 0 ? "-" : "+",
                Math.abs(offset) / 60, Math.abs(offset) % 60);
    }

    /** A 2-bit entry per calendar day makes replay and late delivery idempotent. */
    boolean record(boolean out, int date, int now) {
        if (!active() || date < since || date > now + 60L) return false;
        int index = day(date) - day(since);
        if (index < 0 || index > 25000) return false;
        while (days.length() <= index) days.append('0');
        int old = days.charAt(index) - '0';
        int next = old | (out ? 1 : 2);
        if (old == next) return false;
        days.setCharAt(index, (char) ('0' + next));
        return true;
    }

    public int today(int now) {
        int i = day(now) - day(since);
        return active() && i >= 0 && i < days.length() ? days.charAt(i) - '0' : 0;
    }

    public static int level(int days) {
        return days >= 365 ? 4 : days >= 100 ? 3 : days >= 30 ? 2 : days >= 7 ? 1 : 0;
    }

    public int count(int now) {
        if (!active()) return 0;
        int last = day(now) - day(since);
        if (today(now) != 3) last--;
        if (last >= days.length()) return 0;
        int n = 0;
        while (last >= 0 && days.charAt(last--) == '3') n++;
        return n;
    }

    public void stop(int now) {
        stopped = now;
        since = mine = theirs = myOffset = theirOffset = offset = 0;
        days.setLength(0);
    }

    String save() {
        return mine + "," + theirs + "," + myOffset + "," + theirOffset + "," +
                since + "," + offset + "," + stopped + "," + days;
    }

    static StreakLedger read(String data) {
        StreakLedger result = new StreakLedger();
        if (data == null || data.length() > 25200) return result;
        String[] p = data.split(",", 8);
        if (p.length != 8) return result;
        try {
            result.mine = Integer.parseInt(p[0]);
            result.theirs = Integer.parseInt(p[1]);
            result.myOffset = Integer.parseInt(p[2]);
            result.theirOffset = Integer.parseInt(p[3]);
            result.since = Integer.parseInt(p[4]);
            result.offset = Integer.parseInt(p[5]);
            result.stopped = Integer.parseInt(p[6]);
            result.days.append(p[7]);
            return result;
        } catch (NumberFormatException malformed) {
            return new StreakLedger();
        }
    }
}

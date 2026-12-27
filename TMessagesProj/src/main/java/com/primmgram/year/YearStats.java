/* PrimmGram, GPL v2 or later. */
package com.primmgram.year;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Numbers of one year of private chats. No text, only counts. */
public final class YearStats {
    public final int year;
    public int sent, received;
    public final int[] months = new int[12], hours = new int[24], days = new int[366];
    /** Chats with the most messages, best first: id and count. */
    public final List<long[]> people = new ArrayList<>();
    public int chats;

    public YearStats(int year) {
        this.year = year;
    }

    /** In January there is hardly a year to look at, so the previous one is shown. */
    public static int yearFor(Calendar now) {
        return now.get(Calendar.MONTH) == Calendar.JANUARY ? now.get(Calendar.YEAR) - 1 : now.get(Calendar.YEAR);
    }

    /** One group of the same local month, day of the year (from 1) and hour. */
    public void add(int month, int dayOfYear, int hour, boolean out, int count) {
        if (month < 0 || month > 11 || dayOfYear < 1 || dayOfYear > 366 || hour < 0 || hour > 23) return;
        if (out) sent += count;
        else received += count;
        months[month] += count;
        days[dayOfYear - 1] += count;
        hours[hour] += count;
    }

    public int total() {
        return sent + received;
    }

    /** The index of the largest value, the first one of equals. */
    public static int top(int[] values) {
        int best = 0;
        for (int i = 1; i < values.length; i++) if (values[i] > values[best]) best = i;
        return best;
    }

    public int activeDays() {
        int count = 0;
        for (int day : days) if (day > 0) count++;
        return count;
    }

    /** The longest run of days with messages. */
    public int longestRun() {
        int best = 0, run = 0;
        for (int day : days) {
            run = day > 0 ? run + 1 : 0;
            best = Math.max(best, run);
        }
        return best;
    }

    /** 0 a night person, 1 a morning one, 2 a day one, 3 an evening one: by the busiest six hours. */
    public int kind() {
        final int[] parts = new int[4];
        for (int i = 0; i < 24; i++) parts[i < 5 || i == 23 ? 0 : i < 11 ? 1 : i < 17 ? 2 : 3] += hours[i];
        return top(parts);
    }
}

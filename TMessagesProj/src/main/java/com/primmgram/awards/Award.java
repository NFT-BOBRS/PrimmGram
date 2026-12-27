/* PrimmGram, GPL v2 or later. */
package com.primmgram.awards;

import org.telegram.messenger.R;

/** What can be earned, and how much of what it takes. */
public enum Award {
    STREAK_WEEK(Count.STREAK, 7, R.drawable.primm_flame, R.string.PgAwardStreak7, R.string.PgAwardStreakInfo),
    STREAK_MONTH(Count.STREAK, 30, R.drawable.primm_flame, R.string.PgAwardStreak30, R.string.PgAwardStreakInfo),
    STREAK_100(Count.STREAK, 100, R.drawable.primm_flame, R.string.PgAwardStreak100, R.string.PgAwardStreakInfo),
    OWL(Count.NIGHT, 100, R.drawable.primm_moon, R.string.PgAwardOwl, R.string.PgAwardOwlInfo),
    LARK(Count.MORNING, 100, R.drawable.primm_sun, R.string.PgAwardLark, R.string.PgAwardLarkInfo),
    DAYS(Count.DAYS, 100, R.drawable.primm_year, R.string.PgAwardDays, R.string.PgAwardDaysInfo),
    VOICE_100(Count.VOICE, 100, R.drawable.primm_mic, R.string.PgAwardVoice100, R.string.PgAwardVoiceInfo),
    VOICE_1000(Count.VOICE, 1000, R.drawable.primm_mic, R.string.PgAwardVoice1000, R.string.PgAwardVoiceInfo),
    ROUND(Count.ROUND, 100, R.drawable.primm_record, R.string.PgAwardRound, R.string.PgAwardRoundInfo),
    SENT_1000(Count.SENT, 1000, R.drawable.primm_signature, R.string.PgAwardSent1, R.string.PgAwardSentInfo),
    SENT_10000(Count.SENT, 10_000, R.drawable.primm_signature, R.string.PgAwardSent10, R.string.PgAwardSentInfo),
    SENT_100000(Count.SENT, 100_000, R.drawable.primm_signature, R.string.PgAwardSent100, R.string.PgAwardSentInfo),
    STICKERS(Count.STICKER, 500, R.drawable.primm_sparkle, R.string.PgAwardStickers, R.string.PgAwardStickersInfo),
    PET_5(Count.PET, 5, R.drawable.primm_paw, R.string.PgAwardPet5, R.string.PgAwardPetInfo),
    PET_10(Count.PET, 10, R.drawable.primm_paw, R.string.PgAwardPet10, R.string.PgAwardPetInfo);

    public enum Count { STREAK, NIGHT, MORNING, DAYS, VOICE, ROUND, SENT, STICKER, PET }

    public final Count count;
    public final int target, icon, title, about;

    Award(Count count, int target, int icon, int title, int about) {
        this.count = count;
        this.target = target;
        this.icon = icon;
        this.title = title;
        this.about = about;
    }

    /** From 0 to 1. */
    public float progress(int value) {
        return Math.max(0, Math.min(1, value / (float) target));
    }

    /** Messages sent between midnight and five in the morning, and from five to eight. */
    public static Count hour(int hour) {
        return hour < 5 ? Count.NIGHT : hour < 8 ? Count.MORNING : null;
    }
}

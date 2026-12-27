/* PrimmGram, GPL v2 or later. */
package com.primmgram.year;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;

import androidx.core.graphics.ColorUtils;

import com.primmgram.ui.Luxe;
import com.primmgram.ui.PixelArt;

import org.telegram.messenger.R;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Draws the cards at any size: 360 units are the width of the screen or of the picture to share. */
final class YearCards {
    private enum Card { COVER, TOTAL, DAY, HOURS, PEOPLE, MONTHS, SUMMARY }

    private static final int WHITE = 0xfff7f5f1, PALE = 0x99f7f5f1;
    private static final int[] KINDS = {R.string.PgYearNight, R.string.PgYearMorning, R.string.PgYearDaytime, R.string.PgYearEvening};
    private final YearStats stats;
    private final String[] names;
    private final int awards;
    private final List<Card> cards = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private Shader base, light, cold;
    private float shaderHeight;
    private int metal;

    YearCards(YearStats stats, String[] names, int awards) {
        this.stats = stats;
        this.names = names;
        this.awards = awards;
        cards.add(Card.COVER);
        if (stats.total() == 0) return;
        cards.add(Card.TOTAL);
        cards.add(Card.DAY);
        cards.add(Card.HOURS);
        if (names.length > 0) cards.add(Card.PEOPLE);
        cards.add(Card.MONTHS);
        cards.add(Card.SUMMARY);
    }

    int count() {
        return cards.size();
    }

    private static String number(int value) {
        return String.format(Locale.getDefault(), "%,d", value);
    }

    private String day() {
        final Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(stats.year, Calendar.JANUARY, 1);
        calendar.add(Calendar.DAY_OF_YEAR, YearStats.top(stats.days));
        return new SimpleDateFormat("d MMMM", Locale.getDefault()).format(new Date(calendar.getTimeInMillis()));
    }

    private static String month(int month, String pattern) {
        final Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(2024, month, 1);
        return new SimpleDateFormat(pattern, Locale.getDefault()).format(calendar.getTime());
    }

    String describe(int page) {
        switch (cards.get(page)) {
            case COVER: return formatString(R.string.PgYearCover, stats.year);
            case TOTAL: return getString(R.string.PgYearTotal) + ": " + number(stats.total());
            case DAY: return getString(R.string.PgYearDay) + ": " + day() + ", " + number(stats.days[YearStats.top(stats.days)]);
            case HOURS: return getString(KINDS[stats.kind()]);
            case PEOPLE: return getString(R.string.PgYearPeople) + ": " + TextUtils.join(", ", names);
            case MONTHS: return getString(R.string.PgYearMonth) + ": " + month(YearStats.top(stats.months), "LLLL");
            default: return formatString(R.string.PgYearCover, stats.year);
        }
    }

    // Drawing

    /** @param appear how far the card has come in, from 0 to 1; {@code watched} how much of its time is over */
    void draw(Canvas canvas, int page, float width, float height, float appear, float watched) {
        canvas.save();
        final float unit = width / 360, h = height / unit;
        canvas.scale(unit, unit);
        final float soft = 1 - (1 - appear) * (1 - appear) * (1 - appear);
        back(canvas, h, page);
        final float gap = 4, side = (360 - 32 - gap * (count() - 1)) / count();
        for (int i = 0; i < count(); i++) {
            final float x = 16 + i * (side + gap);
            paint.setColor(0x40ffffff);
            canvas.drawRoundRect(x, 10, x + side, 12.5f, 1.2f, 1.2f, paint);
            paint.setColor(WHITE);
            if (i <= page) canvas.drawRoundRect(x, 10, x + side * (i < page ? 1 : watched), 12.5f, 1.2f, 1.2f, paint);
        }
        canvas.translate(0, 18 * (1 - soft));
        card(canvas, cards.get(page), h, soft);
        canvas.restore();
    }

    void drawSummary(Canvas canvas, float width, float height) {
        canvas.save();
        final float unit = width / 360;
        canvas.scale(unit, unit);
        back(canvas, height / unit, 0);
        card(canvas, Card.SUMMARY, height / unit, 1);
        write(canvas, "PrimmGram", 180, height / unit - 34, 15, 300, Luxe.metal(), true, 1);
        canvas.restore();
    }

    private void back(Canvas canvas, float h, int page) {
        if (base == null || shaderHeight != h || metal != Luxe.metal()) {
            shaderHeight = h;
            metal = Luxe.metal();
            base = new LinearGradient(0, 0, 220, h, 0xff25242a, 0xff0c0c0f, Shader.TileMode.CLAMP);
            light = new RadialGradient(0, 0, 330, ColorUtils.setAlphaComponent(metal, 96), ColorUtils.setAlphaComponent(metal, 0), Shader.TileMode.CLAMP);
            cold = new RadialGradient(0, 0, 330, 0x477f8dad, 0x007f8dad, Shader.TileMode.CLAMP);
        }
        paint.setStyle(Paint.Style.FILL);
        fill(canvas, base, 0, 0, h);
        // The lights stand elsewhere on every card.
        final float x = page % 2 == 0 ? 300 : 60;
        fill(canvas, light, x, h * (.12f + page % 3 * .12f), h);
        fill(canvas, cold, 360 - x, h * .92f, h);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(.8f);
        for (int i = 0; i < 6; i++) {
            paint.setColor(ColorUtils.setAlphaComponent(metal, 30 - i * 4));
            canvas.drawCircle(x, h * (.12f + page % 3 * .12f), 90 + i * 42, paint);
        }
        paint.setStyle(Paint.Style.FILL);
    }

    private void fill(Canvas canvas, Shader shader, float x, float y, float h) {
        canvas.save();
        canvas.translate(x, y);
        paint.setColor(0xffffffff);
        paint.setShader(shader);
        canvas.drawRect(-x, -y, 360 - x, h - y, paint);
        paint.setShader(null);
        canvas.restore();
    }

    private void write(Canvas canvas, String value, float x, float y, float size, float room, int color, boolean strong, float alpha) {
        text.setTypeface(strong ? PixelArt.heading() : PixelArt.body());
        text.setTextSize(size);
        text.setTextSize(Math.min(size, size * room / Math.max(1, text.measureText(value))));
        text.setTextAlign(Paint.Align.CENTER);
        text.setColor(color);
        text.setAlpha(Math.round((color >>> 24) * alpha));
        canvas.drawText(value, x, y, text);
    }

    /** Several lines in the middle; returns the bottom. */
    private float lines(Canvas canvas, String value, float y, float size, int color, boolean strong, float alpha) {
        text.setTypeface(strong ? PixelArt.heading() : PixelArt.body());
        text.setTextSize(size);
        text.setTextAlign(Paint.Align.LEFT);
        text.setColor(color);
        text.setAlpha(Math.round((color >>> 24) * alpha));
        final StaticLayout layout = StaticLayout.Builder.obtain(value, 0, value.length(), text, 296).setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(size * .12f, 1).build();
        canvas.save();
        canvas.translate(32, y);
        layout.draw(canvas);
        canvas.restore();
        return y + layout.getHeight();
    }

    private void card(Canvas canvas, Card card, float h, float in) {
        final float mid = h / 2;
        switch (card) {
            case COVER: {
                write(canvas, String.valueOf(stats.year), 180, mid - 8, 104, 300, metal, true, in);
                if (stats.total() == 0) lines(canvas, getString(R.string.PgYearEmpty), mid + 24, 17, WHITE, false, in);
                else {
                    final float y = lines(canvas, getString(R.string.PgYearHello), mid + 16, 22, WHITE, true, in);
                    lines(canvas, getString(R.string.PgYearWhere), y + 14, 14, PALE, false, in);
                }
                break;
            }
            case TOTAL: {
                lines(canvas, getString(R.string.PgYearTotal), mid - 190, 20, PALE, true, in);
                write(canvas, number(Math.round(stats.total() * in)), 180, mid - 60, 82, 312, metal, true, in);
                final float share = stats.sent / (float) stats.total(), l = 40, r = 320, y = mid + 6, cut = l + (r - l) * share * in;
                paint.setColor(0x24ffffff);
                canvas.drawRoundRect(l, y, r, y + 12, 6, 6, paint);
                paint.setColor(metal);
                canvas.drawRoundRect(l, y, Math.max(l + 12, cut), y + 12, 6, 6, paint);
                pair(canvas, y + 56, number(stats.sent), getString(R.string.PgSent), number(stats.received), getString(R.string.PgReceived), in);
                lines(canvas, formatString(R.string.PgYearPerDay, number(Math.round(stats.total() / (float) Math.max(1, stats.activeDays())))), y + 116, 16, WHITE, false, in);
                break;
            }
            case DAY: {
                lines(canvas, getString(R.string.PgYearDay), mid - 190, 20, PALE, true, in);
                write(canvas, day(), 180, mid - 64, 50, 312, metal, true, in);
                write(canvas, formatString(R.string.PgYearDayCount, number(stats.days[YearStats.top(stats.days)])), 180, mid - 26, 17, 300, WHITE, false, in);
                pair(canvas, mid + 50, number(stats.activeDays()), getString(R.string.PgActive), number(stats.longestRun()), getString(R.string.PgYearRun), in);
                break;
            }
            case HOURS: {
                lines(canvas, getString(R.string.PgYearHours), mid - 190, 20, PALE, true, in);
                lines(canvas, getString(KINDS[stats.kind()]), mid - 140, 34, metal, true, in);
                bars(canvas, stats.hours, mid + 110, 130, in);
                final String[] marks = {"0", "6", "12", "18"};
                for (int i = 0; i < 4; i++) write(canvas, marks[i] + ":00", 40 + 280 / 24f * (i * 6 + .5f), mid + 130, 12, 60, PALE, false, in);
                write(canvas, formatString(R.string.PgYearHour, YearStats.top(stats.hours)), 180, mid + 172, 16, 300, WHITE, false, in);
                break;
            }
            case PEOPLE: {
                lines(canvas, getString(R.string.PgYearPeople), mid - 190, 20, PALE, true, in);
                final int most = (int) stats.people.get(0)[1];
                for (int i = 0; i < names.length; i++) {
                    final float y = mid - 110 + i * 92, late = Math.max(0, Math.min(1, in * 1.6f - i * .3f));
                    paint.setColor(0x14ffffff);
                    canvas.drawRoundRect(24, y, 336, y + 80, 22, 22, paint);
                    paint.setColor(i == 0 ? metal : ColorUtils.setAlphaComponent(metal, 60));
                    canvas.drawCircle(62, y + 40, 21, paint);
                    write(canvas, String.valueOf(i + 1), 62, y + 47, 20, 30, i == 0 ? 0xff1b1a1e : WHITE, true, late);
                    text.setTypeface(PixelArt.heading());
                    text.setTextSize(18);
                    text.setTextAlign(Paint.Align.LEFT);
                    text.setColor(WHITE);
                    text.setAlpha(Math.round(255 * late));
                    canvas.drawText(TextUtils.ellipsize(names[i], text, 214, TextUtils.TruncateAt.END).toString(), 98, y + 34, text);
                    paint.setColor(0x1fffffff);
                    canvas.drawRoundRect(98, y + 50, 250, y + 56, 3, 3, paint);
                    paint.setColor(metal);
                    canvas.drawRoundRect(98, y + 50, 98 + Math.max(6, 152f * stats.people.get(i)[1] / most * late), y + 56, 3, 3, paint);
                    write(canvas, number((int) stats.people.get(i)[1]), 292, y + 59, 15, 70, WHITE, true, late);
                }
                lines(canvas, getString(R.string.PgYearOnlyYou), mid + 180, 13, PALE, false, in);
                break;
            }
            case MONTHS: {
                lines(canvas, getString(R.string.PgYearMonth), mid - 190, 20, PALE, true, in);
                final String best = month(YearStats.top(stats.months), "LLLL");
                write(canvas, best.substring(0, 1).toUpperCase(Locale.getDefault()) + best.substring(1), 180, mid - 96, 48, 312, metal, true, in);
                bars(canvas, stats.months, mid + 110, 130, in);
                for (int i = 0; i < 12; i++) write(canvas, month(i, "LLLL").substring(0, 1).toUpperCase(Locale.getDefault()), 40 + 280 / 12f * (i + .5f), mid + 131, 12, 22, PALE, false, in);
                write(canvas, formatString(R.string.PgYearDayCount, number(stats.months[YearStats.top(stats.months)])), 180, mid + 172, 16, 300, WHITE, false, in);
                break;
            }
            default: {
                // Without names, so it can be shown to anyone.
                write(canvas, formatString(R.string.PgYearCover, stats.year), 180, mid - 206, 24, 300, WHITE, true, in);
                write(canvas, number(stats.total()), 180, mid - 126, 72, 312, metal, true, in);
                write(canvas, getString(R.string.PgMonthTotal), 180, mid - 100, 15, 300, PALE, false, in);
                pair(canvas, mid - 40, number(stats.sent), getString(R.string.PgSent), number(stats.received), getString(R.string.PgReceived), in);
                pair(canvas, mid + 40, number(stats.activeDays()), getString(R.string.PgActive), number(stats.longestRun()), getString(R.string.PgYearRun), in);
                pair(canvas, mid + 120, number(stats.chats), getString(R.string.PgPeers), number(awards), getString(R.string.PgAwards), in);
                write(canvas, getString(KINDS[stats.kind()]), 180, mid + 190, 17, 300, metal, true, in);
            }
        }
    }

    private void pair(Canvas canvas, float y, String left, String leftName, String right, String rightName, float in) {
        write(canvas, left, 100, y, 30, 140, WHITE, true, in);
        write(canvas, leftName, 100, y + 21, 13, 140, PALE, false, in);
        write(canvas, right, 260, y, 30, 140, WHITE, true, in);
        write(canvas, rightName, 260, y + 21, 13, 140, PALE, false, in);
    }

    private void bars(Canvas canvas, int[] values, float floor, float tall, float in) {
        final int top = YearStats.top(values);
        final float step = 280f / values.length, wide = step * .62f;
        for (int i = 0; i < values.length; i++) {
            final float x = 40 + step * (i + .5f), late = Math.max(0, Math.min(1, in * 1.5f - .5f * i / values.length));
            final float height = Math.max(wide, tall * values[i] / values[top] * late);
            paint.setColor(i == top ? metal : 0x33ffffff);
            canvas.drawRoundRect(x - wide / 2, floor - height, x + wide / 2, floor, wide / 2, wide / 2, paint);
        }
    }
}

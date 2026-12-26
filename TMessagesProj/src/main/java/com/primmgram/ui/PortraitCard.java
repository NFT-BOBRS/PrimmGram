/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;

import com.primmgram.ChatPortrait;

import java.util.List;

/** The portrait of a chat as a picture. Sizes are pixels of the picture, not of the screen. */
public final class PortraitCard {
    public static final int WIDTH = 1080;
    private static final int SIDE = 72, INNER = WIDTH - 2 * SIDE;
    private static final int[] BARS = {0xffffd166, 0xff7af0d0, 0xffff9ecb};

    /** Everything the picture says, already translated. */
    public static final class Texts {
        public String title, total, totalLabel, days, daysLabel, run, runLabel, words, emoji, hours, mood, footer;
        public String[] names;
    }

    private final int height;
    private final Canvas canvas;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint ink = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface bold;

    private PortraitCard(Canvas canvas, int height, Typeface bold) {
        this.height = height;
        this.canvas = canvas;
        this.bold = bold;
    }

    public static Bitmap draw(ChatPortrait data, Texts texts, boolean withWords, Typeface bold) {
        final int height = 366 + 44 + 78 * texts.names.length + 28 + (data.topEmoji(1).isEmpty() ? 0 : 254)
                + (withWords && !data.topWords(1).isEmpty() ? 254 : 0) + 400 + 112;
        final Bitmap bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888);
        new PortraitCard(new Canvas(bitmap), height, bold).draw(data, texts, withWords);
        return bitmap;
    }

    private void draw(ChatPortrait data, Texts t, boolean withWords) {
        paint.setShader(new LinearGradient(0, 0, WIDTH, height, new int[]{0xff4636c9, 0xff7b35c4, 0xffc63d8b}, null, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, WIDTH, height, paint);
        glow(930, 120, 520, 0x5566b8ff);
        glow(90, height - 170, 560, 0x55ff9a5c);
        paint.setShader(null);

        text(t.title, SIDE, 138, 62, true, 0xffffffff, INNER, Paint.Align.LEFT);
        number(t.total, t.totalLabel, SIDE);
        number(t.days, t.daysLabel, SIDE + INNER / 3f + 8);
        number(t.run, t.runLabel, SIDE + 2 * INNER / 3f + 16);

        float y = 366;
        final List<Long> people = data.topPeople(t.names.length);
        final float row = 78;
        panel(y, y + 44 + row * t.names.length);
        for (int i = 0; i < t.names.length; i++) {
            final int count = data.from(people.get(i));
            final float top = y + 26 + row * i, share = count / (float) Math.max(1, data.total);
            text(t.names[i], SIDE + 34, top + 34, 34, true, 0xffffffff, INNER - 260, Paint.Align.LEFT);
            text(Math.round(share * 100) + "%", WIDTH - SIDE - 34, top + 34, 34, true, BARS[i % BARS.length], 160, Paint.Align.RIGHT);
            bar(SIDE + 34, top + 50, INNER - 68, 14, 1, 0x33ffffff);
            bar(SIDE + 34, top + 50, INNER - 68, 14, share, BARS[i % BARS.length]);
        }
        y += 44 + row * t.names.length + 28;

        final List<ChatPortrait.Count> emoji = data.topEmoji(5);
        if (!emoji.isEmpty()) {
            panel(y, y + 226);
            text(t.emoji, SIDE + 34, y + 52, 30, false, 0xccffffff, INNER - 68, Paint.Align.LEFT);
            for (int i = 0; i < emoji.size(); i++) {
                final float x = SIDE + INNER * (i + .5f) / 5;
                text(emoji.get(i).name, x, y + 142, 74, false, 0xffffffff, 170, Paint.Align.CENTER);
                text(String.valueOf(emoji.get(i).times), x, y + 196, 30, true, 0xffffffff, 170, Paint.Align.CENTER);
            }
            y += 254;
        }

        final List<ChatPortrait.Count> words = data.topWords(8);
        if (withWords && !words.isEmpty()) {
            panel(y, y + 226);
            text(t.words, SIDE + 34, y + 52, 30, false, 0xccffffff, INNER - 68, Paint.Align.LEFT);
            float x = SIDE + 34, line = y + 78;
            int lines = 1;
            for (int i = 0; i < words.size(); i++) {
                final float size = i == 0 ? 36 : 32;
                ink.setTextSize(size);
                ink.setTypeface(bold);
                final float width = Math.min(ink.measureText(words.get(i).name) + 44, INNER - 68);
                if (x + width > WIDTH - SIDE - 34) {
                    if (++lines > 2) break;
                    x = SIDE + 34;
                    line += 70;
                }
                paint.setColor(i == 0 ? 0xffffffff : 0x33ffffff);
                canvas.drawRoundRect(x, line, x + width, line + 58, 29, 29, paint);
                text(words.get(i).name, x + 22, line + 41, size, true, i == 0 ? 0xff5a2fb8 : 0xffffffff, width - 40, Paint.Align.LEFT);
                x += width + 14;
            }
            y += 254;
        }

        final float bottom = height - 112;
        panel(y, bottom);
        text(t.mood, SIDE + 34, y + 58, 36, true, 0xffffffff, INNER - 68, Paint.Align.LEFT);
        text(t.hours, SIDE + 34, y + 98, 28, false, 0xccffffff, INNER - 68, Paint.Align.LEFT);
        final int peak = data.busiestHour();
        final float floor = bottom - 56, tall = floor - y - 130, step = (INNER - 68) / 24f;
        for (int hour = 0; hour < 24; hour++) {
            final float column = Math.max(8, tall * data.hours[hour] / Math.max(1, data.hours[peak])), x = SIDE + 34 + step * hour;
            paint.setColor(hour == peak ? BARS[0] : 0x99ffffff);
            canvas.drawRoundRect(x + 4, floor - column, x + step - 4, floor, 8, 8, paint);
            if (hour % 6 == 0) text(hour + ":00", x + 4, bottom - 20, 24, false, 0xccffffff, 120, Paint.Align.LEFT);
        }
        text(t.footer, WIDTH / 2f, height - 48, 28, false, 0xccffffff, INNER, Paint.Align.CENTER);
    }

    private void glow(float x, float y, float radius, int color) {
        paint.setShader(new RadialGradient(x, y, radius, color, color & 0xffffff, Shader.TileMode.CLAMP));
        canvas.drawCircle(x, y, radius, paint);
    }

    private void number(String value, String label, float x) {
        text(value, x, 254, 70, true, 0xffffffff, INNER / 3f - 16, Paint.Align.LEFT);
        text(label, x, 302, 28, false, 0xccffffff, INNER / 3f - 16, Paint.Align.LEFT);
    }

    private void panel(float top, float bottom) {
        paint.setColor(0x26ffffff);
        canvas.drawRoundRect(SIDE, top, WIDTH - SIDE, bottom, 44, 44, paint);
    }

    private void bar(float x, float y, float width, float height, float share, int color) {
        paint.setColor(color);
        canvas.drawRoundRect(x, y, x + Math.max(height, width * share), y + height, height / 2, height / 2, paint);
    }

    private void text(String value, float x, float y, float size, boolean strong, int color, float width, Paint.Align align) {
        ink.setTextSize(size);
        ink.setTypeface(strong ? bold : Typeface.DEFAULT);
        ink.setColor(color);
        ink.setTextAlign(align);
        final CharSequence shown = TextUtils.ellipsize(value, ink, width, TextUtils.TruncateAt.END);
        canvas.drawText(shown, 0, shown.length(), x, y, ink);
    }
}

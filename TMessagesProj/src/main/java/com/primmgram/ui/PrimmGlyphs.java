/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import android.graphics.Path;
import android.graphics.RectF;

import com.primmgram.design.ShapeMath;

/**
 * PrimmGram's own glyphs, drawn in a 24-unit square (original artwork). The style: soft geometric
 * outlines, one asymmetric corner (the "tail" of PrimmGram's mark), and Material's expressive
 * shapes where a symbol needs a body. Each glyph has an outline form and a filled form; the filled
 * form cuts its details out (even-odd fill) so it reads on any background.
 */
public final class PrimmGlyphs {

    public enum Glyph { CHATS, CONTACTS, SETTINGS, NEWS, CALLS }

    private PrimmGlyphs() {
    }

    private static final RectF R = new RectF();
    private static final ShapeMath.Shape COG = new ShapeMath.Shape(6, 0.16f, 0);
    /** Sampling buffer (glyphs are built on the UI thread only). */
    private static final float[] COG_POINTS = new float[72 * 2];

    /** The glyph's body (for the filled form; details are holes with the even-odd rule). */
    public static void filled(Glyph glyph, Path out, float rotation) {
        out.rewind();
        out.setFillType(Path.FillType.EVEN_ODD);
        switch (glyph) {
            case CHATS:
                bubble(out);
                for (int i = 0; i < 3; i++) {
                    out.addCircle(8f + i * 4f, 11f, 1.3f, Path.Direction.CW);
                }
                break;
            case CONTACTS:
                out.addCircle(12f, 8.2f, 4.2f, Path.Direction.CW);
                person(out);
                break;
            case SETTINGS:
                cookie(out, rotation, 9.6f);
                out.addCircle(12f, 12f, 3.2f, Path.Direction.CW);
                break;
            case NEWS:
                sheet(out);
                R.set(7f, 7f, 17f, 11f);
                out.addRoundRect(R, 1.5f, 1.5f, Path.Direction.CW);
                R.set(7f, 13.5f, 17f, 15.3f);
                out.addRoundRect(R, 0.9f, 0.9f, Path.Direction.CW);
                break;
            case CALLS:
                handset(out);
                break;
        }
    }

    /** The outline form, stroked (2 units, round joins). */
    public static void outline(Glyph glyph, Path out, float rotation) {
        out.rewind();
        out.setFillType(Path.FillType.WINDING);
        switch (glyph) {
            case CHATS:
                bubble(out);
                break;
            case CONTACTS:
                out.addCircle(12f, 8.2f, 3.6f, Path.Direction.CW);
                person(out);
                break;
            case SETTINGS:
                cookie(out, rotation, 8.8f);
                out.addCircle(12f, 12f, 2.6f, Path.Direction.CW);
                break;
            case NEWS:
                sheet(out);
                out.moveTo(7.5f, 9f);
                out.lineTo(16.5f, 9f);
                out.moveTo(7.5f, 13f);
                out.lineTo(16.5f, 13f);
                out.moveTo(7.5f, 16.5f);
                out.lineTo(12.5f, 16.5f);
                break;
            case CALLS:
                handset(out);
                break;
        }
    }

    /** Details drawn filled on top of the outline form (dots of the chat bubble). */
    public static void outlineDetails(Glyph glyph, Path out) {
        out.rewind();
        if (glyph == Glyph.CHATS) {
            for (int i = 0; i < 3; i++) {
                out.addCircle(8f + i * 4f, 11f, 1.15f, Path.Direction.CW);
            }
        }
    }

    /** Speech bubble: a soft rectangle whose lower-left corner turns into a short tail. */
    private static void bubble(Path out) {
        out.moveTo(10f, 3.5f);
        out.lineTo(14f, 3.5f);
        out.cubicTo(18.4f, 3.5f, 21f, 6.1f, 21f, 10.5f);
        out.lineTo(21f, 11.5f);
        out.cubicTo(21f, 15.9f, 18.4f, 18.5f, 14f, 18.5f);
        out.lineTo(9.5f, 18.5f);
        out.lineTo(5.2f, 21.2f);
        out.cubicTo(4.5f, 21.6f, 3.8f, 21.1f, 4f, 20.3f);
        out.lineTo(4.6f, 17.2f);
        out.cubicTo(3.5f, 15.9f, 3f, 13.9f, 3f, 11.5f);
        out.lineTo(3f, 10.5f);
        out.cubicTo(3f, 6.1f, 5.6f, 3.5f, 10f, 3.5f);
        out.close();
    }

    /** Shoulders: a wide arch with a flat base. */
    private static void person(Path out) {
        out.moveTo(4.5f, 20f);
        out.cubicTo(4.5f, 16.2f, 7.6f, 14f, 12f, 14f);
        out.cubicTo(16.4f, 14f, 19.5f, 16.2f, 19.5f, 20f);
        out.cubicTo(19.5f, 20.6f, 19.1f, 21f, 18.5f, 21f);
        out.lineTo(5.5f, 21f);
        out.cubicTo(4.9f, 21f, 4.5f, 20.6f, 4.5f, 20f);
        out.close();
    }

    /** Settings: Material's six-lobed cookie (a soft cog), turned by {@code rotation}. */
    private static void cookie(Path out, float rotation, float radius) {
        final int n = COG_POINTS.length / 2;
        final float[] p = COG_POINTS;
        ShapeMath.sample(COG, COG, 0, radius, rotation, n, p);
        out.moveTo(12f + p[0], 12f + p[1]);
        for (int i = 1; i < n; i++) {
            out.lineTo(12f + p[i * 2], 12f + p[i * 2 + 1]);
        }
        out.close();
    }

    /** News: a page with a folded upper-right corner. */
    private static void sheet(Path out) {
        out.moveTo(7f, 3.5f);
        out.lineTo(15f, 3.5f);
        out.lineTo(20f, 8.5f);
        out.lineTo(20f, 17f);
        out.cubicTo(20f, 19f, 19f, 20.5f, 17f, 20.5f);
        out.lineTo(7f, 20.5f);
        out.cubicTo(5f, 20.5f, 4f, 19f, 4f, 17f);
        out.lineTo(4f, 7f);
        out.cubicTo(4f, 5f, 5f, 3.5f, 7f, 3.5f);
        out.close();
    }

    /** Calls: a handset drawn as one soft curve with rounded ends. */
    private static void handset(Path out) {
        out.moveTo(6.2f, 3.5f);
        out.cubicTo(7.2f, 3.2f, 8.1f, 3.7f, 8.5f, 4.6f);
        out.lineTo(9.7f, 7.4f);
        out.cubicTo(10.1f, 8.3f, 9.8f, 9.3f, 9.1f, 9.9f);
        out.lineTo(8.1f, 10.7f);
        out.cubicTo(9.1f, 12.9f, 11.1f, 14.9f, 13.3f, 15.9f);
        out.lineTo(14.1f, 14.9f);
        out.cubicTo(14.7f, 14.2f, 15.7f, 13.9f, 16.6f, 14.3f);
        out.lineTo(19.4f, 15.5f);
        out.cubicTo(20.3f, 15.9f, 20.8f, 16.8f, 20.5f, 17.8f);
        out.lineTo(20f, 19.4f);
        out.cubicTo(19.6f, 20.6f, 18.5f, 21.3f, 17.2f, 21.1f);
        out.cubicTo(10f, 20.1f, 3.9f, 14f, 2.9f, 6.8f);
        out.cubicTo(2.7f, 5.5f, 3.4f, 4.4f, 4.6f, 4f);
        out.close();
    }
}

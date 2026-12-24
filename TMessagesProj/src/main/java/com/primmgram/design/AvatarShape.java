/* PrimmGram, GPL v2 or later. */
package com.primmgram.design;

import android.graphics.Canvas;
import android.graphics.Paint;

/** One setting for the shape of all avatars: 0 is Telegram's circle, 100 is a square. */
public final class AvatarShape {
    private AvatarShape() {}

    private static volatile int preview = -1;

    /** Shows a value while the slider moves, before it is saved. A negative value ends the preview. */
    public static void preview(int level) {
        preview = level;
    }

    public static int level() {
        int shown = preview;
        return shown >= 0 ? shown : Studio.Option.AVATAR.get();
    }

    /**
     * Topic groups already have a rounded square: they keep their difference and get squarer too.
     * An avatar that opens to full screen lowers its own radius, so the change stays smooth.
     */
    public static float radius(float original, float size, int level) {
        return Math.min(original, size / 2) * (100 - level) / 100f;
    }

    /** A circle drawn around or behind an avatar. */
    public static void draw(Canvas canvas, float cx, float cy, float radius, Paint paint) {
        int level = level();
        if (level == 0) {
            canvas.drawCircle(cx, cy, radius, paint);
        } else {
            float corner = radius(radius, 2 * radius, level);
            canvas.drawRoundRect(cx - radius, cy - radius, cx + radius, cy + radius, corner, corner, paint);
        }
    }
}

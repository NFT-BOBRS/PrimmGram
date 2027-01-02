/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.View;

import androidx.core.graphics.ColorUtils;

import org.telegram.ui.ActionBar.Theme;

/** The message field of the Water style: it fills as a message is written, and runs out when the message is sent. */
public final class WaterInput {
    private final Water.Fill fill = new Water.Fill(true);
    private int length = -1;
    private float level;
    private long last;

    /** How full the field is for a text of that many letters. */
    static float fullness(int length) {
        return .13f + .55f * (1 - (float) Math.exp(-Math.max(0, length) / 70f));
    }

    public void draw(Canvas canvas, View view, Path shape, Rect box, int letters, int alpha) {
        if (alpha <= 0 || box.isEmpty()) return;
        final long now = SystemClock.uptimeMillis();
        final float to = fullness(letters);
        if (length < 0 || !MotionPolicy.animationsEnabled()) {
            level = to;
        } else if (letters != length) {
            if (letters == 0 && length > 1) {
                // off it goes, to the right, where the button is
                fill.splash(.92f, -6.5f);
                fill.splash(.2f, 3.2f);
            } else {
                fill.splash(.12f + .76f * (letters * 37 % 100) / 100f, letters > length ? 1.5f : -1.1f);
            }
        }
        length = letters;
        final float dt = Math.min(.1f, (now - last) / 1000f);
        last = now;
        level += (to - level) * (1 - (float) Math.exp(-dt / (to < level ? .2f : .28f)));
        final boolean settling = Math.abs(to - level) > .004f;
        if (!settling) level = to;
        final boolean splashing = fill.advance();

        final boolean dark = Theme.isCurrentThemeDark();
        final int primary = Water.aqua(dark);
        canvas.save();
        canvas.clipPath(shape);
        fill.draw(canvas, box.left, box.top, box.right, box.bottom, level, dpf2(2.2f) * Water.strength(), Water.seconds(), 0,
                ColorUtils.setAlphaComponent(primary, (dark ? 62 : 84) * alpha / 255), ColorUtils.setAlphaComponent(primary, (dark ? 36 : 46) * alpha / 255));
        canvas.restore();
        if (settling || splashing) view.postInvalidateOnAnimation();
        else Water.next(view);
    }
}

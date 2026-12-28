/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;

import androidx.core.graphics.ColorUtils;

import com.primmgram.design.ColorScheme;

import org.telegram.messenger.AndroidUtilities;

/** The Nothing style draws letters, signs and backdrops out of dots, with a single red one. */
public final class DotArt {
    private DotArt() {}

    public static Typeface font() {
        final Typeface face = AndroidUtilities.getTypeface("fonts/pgdots.ttf");
        return face != null ? face : Typeface.MONOSPACE;
    }

    /** A halftone: the dots grow towards one corner and vanish at the other. {@code pitch} in pixels. */
    static void halftone(Canvas canvas, float w, float h, float pitch, int color, Paint paint) {
        if (w <= 0 || h <= 0 || pitch < 2) return;
        final float x0 = w - h * .5f, y0 = h * .5f, reach = Math.max(h * 1.5f, w * .55f);
        paint.setShader(null);
        paint.setColor(color);
        for (float y = pitch / 2; y < h; y += pitch) {
            for (float x = w - pitch / 2; x > 0; x -= pitch) {
                final float far = (float) Math.hypot(x - x0, (y - y0) * 1.2f) / reach;
                // a ripple around the sign, as rings on water
                final float size = (1 - far) * (.62f + .38f * (float) Math.cos(far * 15));
                if (size > .08f) canvas.drawCircle(x, y, pitch * .36f * size, paint);
            }
        }
    }

    /** A triangle of dots, the last of them red. */
    static void mark(Canvas canvas, Paint paint, float x, float y, float size, int color) {
        final int old = paint.getColor(), rows = size < dp(30) ? 4 : 5;
        final float step = size / rows;
        for (int row = 0; row < rows; row++) {
            for (int i = 0; i <= row; i++) {
                paint.setColor(row == rows - 1 && i == row ? ColorUtils.setAlphaComponent(ColorScheme.SIGNAL, color >>> 24) : color);
                canvas.drawCircle(x + size / 2 + (i - row / 2f) * step, y + step * (.5f + row * .93f), step * .42f, paint);
            }
        }
        paint.setColor(old);
    }

    /** One sheet of dots under a chat; the tile is made again only for another colour. */
    /** What lies under the dots. */
    public static int ground(boolean dark) {
        return dark ? 0xff000000 : 0xfff1f1f1;
    }

    static final class Sheet {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int made;

        void draw(Canvas canvas, float w, float h, boolean dark) {
            final int ink = dark ? 0x2bffffff : 0x26000000;
            canvas.drawColor(ground(dark));
            if (made != ink) {
                made = ink;
                final int side = Math.max(6, dp(13));
                final Bitmap tile = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888);
                final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
                dot.setColor(ink);
                new Canvas(tile).drawCircle(side / 2f, side / 2f, Math.max(1, dpf2(1.35f)), dot);
                paint.setShader(new BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
            }
            canvas.drawRect(0, 0, w, h, paint);
        }
    }
}

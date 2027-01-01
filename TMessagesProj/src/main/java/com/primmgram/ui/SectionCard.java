/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import com.primmgram.design.DesignEngine;

import org.telegram.ui.ActionBar.Theme;

/** The card under a group of rows in the chosen style. It follows the list's animated bounds, also of a group cut by the screen. */
public final class SectionCard {
    private final Path path = new Path();
    private final float[] corners = new float[8];
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final StyleFinish finish = new StyleFinish();
    private final Theme.ResourcesProvider colors;

    public SectionCard(Theme.ResourcesProvider colors) {
        this.colors = colors;
    }

    public void draw(Canvas canvas, RectF box, float top, float bottom, float alpha) {
        if (box.isEmpty() || alpha <= 0) return;
        path.rewind();
        if (DesignEngine.isPixel()) {
            PixelArt.path(path, box.left, box.top, box.right, box.bottom, dp(4), top > 0, bottom > 0);
        } else {
            for (int i = 0; i < 8; i++) corners[i] = i < 4 ? top : bottom;
            path.addRoundRect(box, corners, Path.Direction.CW);
        }
        fill.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhite, colors), alpha));
        canvas.drawPath(path, fill);
        // a drop catches the light at any length, the other styles wait for the whole card
        if (top > 0 && bottom > 0 || DesignEngine.isWater()) {
            finish.draw(canvas, path, box.left, box.top, box.right, box.bottom, DesignEngine.system(), Math.round(78 * alpha));
        }
    }
}

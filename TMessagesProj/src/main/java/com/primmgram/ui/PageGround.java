/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;

import com.primmgram.design.DesignEngine;

import org.telegram.ui.ActionBar.Theme;

/**
 * The background of a page: one colour, and the floor of the sea on it in the Water style. It stays a ColorDrawable, so a
 * theme that paints the page again only changes the colour here.
 */
public final class PageGround extends ColorDrawable {
    private final int key;
    private final Theme.ResourcesProvider colors;
    private Water.Ground ground;

    /** A page that always shows this colour of the theme; in the Water style it lies on the grey one, like other pages. */
    public PageGround(int key, Theme.ResourcesProvider colors) {
        this.key = key;
        this.colors = colors;
    }

    private PageGround(int color) {
        super(color);
        key = -1;
        colors = null;
    }

    /** Puts the floor under a page which has the plain grey of the theme. */
    public static void under(View page) {
        final Drawable own = page == null || !DesignEngine.isWater() ? null : page.getBackground();
        if (own != null && own.getClass() == ColorDrawable.class && isGrey(((ColorDrawable) own).getColor())) {
            page.setBackground(new PageGround(((ColorDrawable) own).getColor()));
        }
    }

    public static boolean isGrey(int color) {
        return color == (Theme.getColor(Theme.key_windowBackgroundGray) | 0xff000000);
    }

    @Override public void draw(Canvas canvas) {
        final boolean water = DesignEngine.isWater();
        if (key >= 0) {
            final int color = Theme.getColor(water ? Theme.key_windowBackgroundGray : key, colors);
            if (getColor() != color) setColor(color);
        }
        super.draw(canvas);
        if (!water || !(getCallback() instanceof View) || !isGrey(getColor())) return;
        if (ground == null) ground = new Water.Ground();
        final Rect b = getBounds();
        ground.draw(canvas, (View) getCallback(), b.width(), b.height());
    }
}

/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import androidx.core.graphics.ColorUtils;
import androidx.viewpager.widget.ViewPager;

import com.primmgram.design.ColorRole;
import com.primmgram.design.DesignEngine;

import org.telegram.ui.Components.BottomPagesView;

/**
 * Material page indicator: dots, the current one stretched into a pill in the primary colour. It
 * follows the pager's scroll position continuously (the pill slides and stretches between pages).
 */
public class PageIndicatorView extends BottomPagesView {

    private static final float DOT_DP = 8, ACTIVE_DP = 24, GAP_DP = 8;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final int count;
    private int position;
    private float offset;

    public PageIndicatorView(Context context, ViewPager pager, int count) {
        super(context, pager, count);
        this.count = count;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** Width the view needs for {@code count} pages, in dp. */
    public static int widthDp(int count) {
        return (int) Math.ceil(ACTIVE_DP + (count - 1) * (DOT_DP + GAP_DP));
    }

    @Override
    public void setPageOffset(int position, float offset) {
        super.setPageOffset(position, offset);
        this.position = position;
        this.offset = offset;
        invalidate();
    }

    @Override
    public void setCurrentPage(int page) {
        super.setCurrentPage(page);
        position = page;
        offset = 0;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final int active = DesignEngine.color(ColorRole.PRIMARY);
        final int inactive = DesignEngine.color(ColorRole.OUTLINE_VARIANT);
        final float dot = dp(DOT_DP), gap = dp(GAP_DP), extra = dp(ACTIVE_DP - DOT_DP);
        final float total = dp(widthDp(count));
        float x = (getWidth() - total) / 2f;
        final float top = (getHeight() - dot) / 2f;
        for (int i = 0; i < count; i++) {
            // how "current" this dot is: 1 for the current page, shared by two pages while scrolling
            final float weight;
            if (i == position) {
                weight = 1f - offset;
            } else if (i == position + 1) {
                weight = offset;
            } else {
                weight = 0f;
            }
            final float w = dot + extra * weight;
            rect.set(x, top, x + w, top + dot);
            paint.setColor(ColorUtils.blendARGB(inactive, active, weight));
            canvas.drawRoundRect(rect, dot / 2f, dot / 2f, paint);
            x += w + gap;
        }
    }
}

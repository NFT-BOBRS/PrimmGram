/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.RadioButton;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.Utilities;
import org.telegram.ui.Components.ScaleStateListAnimator;

/** One choice out of a few, each shown by a small drawing instead of a line of text. */
public final class ChoiceGrid extends ViewGroup {
    public interface Art {
        void draw(Canvas canvas, RectF place, int index, int color, Paint paint);
    }

    private static final int CELL = 88, GAP = 8, SIDE = 14;
    private final int columns;
    private final Art art;
    private int selected = -1;

    ChoiceGrid(Context context, int columns, String[] labels, Art art, Utilities.Callback<Integer> choose) {
        super(context);
        this.columns = columns;
        this.art = art;
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            final Cell cell = new Cell(context, index, labels[i]);
            cell.setOnClickListener(v -> {
                if (index == selected) return;
                select(index);
                choose.run(index);
            });
            addView(cell);
        }
    }

    void select(int index) {
        selected = index;
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).setSelected(i == index);
            getChildAt(i).invalidate();
        }
    }

    static int height(int count, int columns) {
        final int rows = (count + columns - 1) / columns;
        return rows * CELL + (rows - 1) * GAP + SIDE * 2;
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        final int width = MeasureSpec.getSize(widthSpec), count = getChildCount();
        for (int i = 0; i < count; i++) {
            final int inRow = Math.min(columns, count - i / columns * columns);
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec((width - dp(SIDE) * 2 - dp(GAP) * (inRow - 1)) / inRow, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(dp(CELL), MeasureSpec.EXACTLY));
        }
        setMeasuredDimension(width, dp(height(count, columns)));
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        for (int i = 0; i < getChildCount(); i++) {
            final View cell = getChildAt(i);
            final int x = dp(SIDE) + i % columns * (cell.getMeasuredWidth() + dp(GAP)), y = dp(SIDE) + i / columns * dp(CELL + GAP);
            final int left = LocaleController.isRTL ? r - l - x - cell.getMeasuredWidth() : x;
            cell.layout(left, y, left + cell.getMeasuredWidth(), y + cell.getMeasuredHeight());
        }
    }

    private final class Cell extends View {
        private final int index;
        private final String label;
        private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path shape = new Path();
        private final RectF place = new RectF();

        Cell(Context context, int index, String label) {
            super(context);
            this.index = index;
            this.label = label;
            setFocusable(true);
            setContentDescription(label);
            ScaleStateListAnimator.apply(this, .04f, 1.2f);
        }

        @Override protected void drawableStateChanged() {
            super.drawableStateChanged();
            invalidate();
        }

        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            info.setClassName(RadioButton.class.getName());
            info.setCheckable(true);
            info.setChecked(isSelected());
        }

        @Override protected void onDraw(Canvas canvas) {
            final int w = getWidth(), h = getHeight(), ink = Luxe.ink(), accent = Luxe.accent();
            final boolean on = isSelected();
            final float line = dpf2(1.5f);
            Luxe.outline(shape, line, line, w - line, h - line, Luxe.radius(16));
            paint.setShader(null);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(ColorUtils.setAlphaComponent(on ? accent : ink, on ? 34 : 12));
            canvas.drawPath(shape, paint);
            if (on || isFocused()) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(isFocused() ? dpf2(2.5f) : line);
                paint.setColor(isFocused() ? ink : accent);
                canvas.drawPath(shape, paint);
                paint.setStyle(Paint.Style.FILL);
            }
            place.set(dp(8), dp(12), w - dp(8), dp(54));
            art.draw(canvas, place, index, on ? accent : ColorUtils.setAlphaComponent(ink, 190), paint);
            text.setTypeface(on ? PixelArt.heading() : PixelArt.body());
            text.setTextSize(dp(13));
            text.setTextSize(Math.max(dp(10), Math.min(dp(13), dp(13) * (w - dp(12)) / text.measureText(label))));
            text.setTextAlign(Paint.Align.CENTER);
            text.setColor(on ? ink : ColorUtils.setAlphaComponent(ink, 200));
            canvas.drawText(TextUtils.ellipsize(label, text, w - dp(8), TextUtils.TruncateAt.END).toString(), w / 2f, h - dp(15), text);
        }
    }
}

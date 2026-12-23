/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;
import android.widget.RadioButton;

import androidx.core.graphics.ColorUtils;

import com.primmgram.design.DesignEngine;
import com.primmgram.design.MaterialLayout;
import com.primmgram.design.MotionTokens;
import com.primmgram.design.SpringValue;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;

/** A discrete setting with native, individually accessible choices and a sliding highlight. */
public final class SegmentedChoice extends LinearLayout {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final SpringValue position;
    private final int slop;
    private int selected;
    private float startX, startY;
    private boolean dragging;
    private final StyleFinish finish = new StyleFinish();

    /** Standalone controls in the camera use the same selection state as list-backed settings. */
    public static SegmentedChoice create(Context context, String[] labels, int initial, Utilities.Callback<Integer> commit) {
        SegmentedChoice choice = new SegmentedChoice(context, labels, initial, commit);
        choice.refresh(initial);
        return choice;
    }

    SegmentedChoice(Context context, String[] labels, int initial, Utilities.Callback<Integer> commit) {
        super(context);
        setOrientation(HORIZONTAL);
        setPadding(dp(12), dp(4), dp(12), dp(12));
        setWillNotDraw(false);
        slop = ViewConfiguration.get(context).getScaledTouchSlop();
        position = new SpringValue(MotionTokens.EXPRESSIVE_FAST_SPATIAL, initial);
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            RadioButton button = new RadioButton(context);
            button.setButtonDrawable(null);
            button.setBackground(null);
            button.setMinWidth(0);
            button.setPadding(dp(2), 0, dp(2), 0);
            button.setGravity(Gravity.CENTER);
            button.setAllCaps(false);
            button.setText(labels[i]);
            button.setTextSize(TypedValue.COMPLEX_UNIT_DIP, labels.length > 3 ? 13 : 14);
            button.setIncludeFontPadding(false);
            button.setOnClickListener(v -> {
                boolean changed = selected != index;
                refresh(index);
                if (changed) commit.run(index);
            });
            addView(button, new LayoutParams(0, LayoutParams.MATCH_PARENT, 1));
        }
    }

    void refresh(int value) {
        selected = Math.max(0, Math.min(getChildCount() - 1, value));
        int text = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        for (int i = 0; i < getChildCount(); i++) {
            RadioButton button = (RadioButton) getChildAt(i);
            button.setChecked(i == selected);
            button.setTextColor(i == selected ? text : Theme.multAlpha(text, .73f));
            button.setTypeface(DesignEngine.isPixel() ? PixelArt.font(i == selected) : i == selected ? AndroidUtilities.bold() : android.graphics.Typeface.DEFAULT);
        }
        moveTo(selected);
    }

    private void moveTo(int index) {
        position.setTarget(index, SystemClock.uptimeMillis(), isAttachedToWindow() && MotionPolicy.animationsEnabled());
        invalidate();
    }

    private int nearest(float x) {
        return MaterialLayout.segmentAt(x, getPaddingLeft(), getWidth() - getPaddingRight(),
                getChildCount(), getLayoutDirection() == LAYOUT_DIRECTION_RTL);
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            dragging = false;
            startX = event.getX();
            startY = event.getY();
        } else if (event.getActionMasked() == MotionEvent.ACTION_MOVE) {
            float dx = Math.abs(event.getX() - startX);
            if (dx > slop && dx > Math.abs(event.getY() - startY)) {
                dragging = true;
                getParent().requestDisallowInterceptTouchEvent(true);
                moveTo(nearest(event.getX()));
                return true;
            }
        }
        return false;
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (!dragging) return super.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                moveTo(nearest(event.getX()));
                break;
            case MotionEvent.ACTION_UP:
                dragging = false;
                getChildAt(nearest(event.getX())).performClick();
                break;
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                moveTo(selected);
                break;
        }
        return true;
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float room = (w - getPaddingLeft() - getPaddingRight()) / (float) getChildCount() - dp(6);
        float size = dp(getChildCount() > 3 ? 13 : 14);
        android.text.TextPaint measure = new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG);
        measure.setTypeface(PixelArt.heading());
        measure.setTextSize(size);
        float widest = 1;
        for (int i = 0; i < getChildCount(); i++) {
            widest = Math.max(widest, measure.measureText(((RadioButton) getChildAt(i)).getText().toString()));
        }
        size = Math.max(dp(10), size * Math.min(1, room / widest));
        for (int i = 0; i < getChildCount(); i++) {
            ((RadioButton) getChildAt(i)).setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int base = Theme.getColor(Theme.key_windowBackgroundWhite);
        int accent = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText);
        boolean glass = DesignEngine.isGlass();
        boolean pixel = DesignEngine.isPixel();
        box.set(getPaddingLeft(), getPaddingTop(), getWidth()-getPaddingRight(), getHeight()-getPaddingBottom());
        float radius = com.primmgram.design.StyleGeometry.control(DesignEngine.system(), box.height(), box.height()*.5f);
        paint.setColor(ColorUtils.blendARGB(base, accent, glass ? .11f : .085f));
        if (pixel) PixelArt.box(canvas,paint,box.left,box.top,box.right,box.bottom,dp(3));
        else canvas.drawRoundRect(box, radius, radius, paint);

        float progress = Math.max(0, Math.min(getChildCount()-1, position.update(SystemClock.uptimeMillis())));
        View first = getChildAt(0);
        float step = getChildAt(1).getLeft() - first.getLeft();
        float left = first.getLeft() + step * progress;
        if (pixel) left = Math.round(left/dp(2))*dp(2);
        box.left = left;
        box.right = left + first.getWidth();
        box.inset(dp(3), dp(3));
        radius = Math.max(0,radius-dp(3));
        paint.setColor(ColorUtils.blendARGB(base, accent, glass ? .26f : .32f));
        if (pixel) {
            PixelArt.box(canvas,paint,box.left,box.top,box.right,box.bottom,dp(2));
            PixelArt.bevel(canvas,paint,box.left,box.top,box.right,box.bottom,255,false);
            if (position.isRunning()) postInvalidateOnAnimation();
            return;
        }
        canvas.drawRoundRect(box, radius, radius, paint);
        if (glass) finish.round(canvas,box.left,box.top,box.right,box.bottom,radius,DesignEngine.system(),215);
        if (hasFocus()) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(AndroidUtilities.dpf2(1));
            paint.setColor(accent);
            canvas.drawRoundRect(box, radius, radius, paint);
            paint.setStyle(Paint.Style.FILL);
        }
        if (position.isRunning()) postInvalidateOnAnimation();
    }
}

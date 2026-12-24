/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.text.TextPaint;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.LinearLayout;

import androidx.core.graphics.ColorUtils;

import com.primmgram.design.BallMotion;
import com.primmgram.design.BallMotion.Look;
import com.primmgram.design.Studio;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;

/** Two large working switches side by side: try one with a finger, and the whole app uses it. */
final class TogglePicker extends LinearLayout {
    TogglePicker(Context context, Utilities.Callback<Integer> choose) {
        super(context);
        setPadding(dp(12), dp(4), dp(12), 0);
        addView(new Sample(context, Look.IPHONE, 1, getString(R.string.PgSwitchIphone), choose), new LayoutParams(0, LayoutParams.MATCH_PARENT, 1));
        addView(new Sample(context, Look.ANDROID, 2, getString(R.string.PgSwitchAndroid), choose), new LayoutParams(0, LayoutParams.MATCH_PARENT, 1));
    }

    void refresh() {
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).invalidate();
    }

    private static final class Sample extends View {
        private static final float SCALE = 1.7f;
        private final Look look;
        private final int value;
        private final String name;
        private final Utilities.Callback<Integer> choose;
        private final BallMotion motion;
        private final BallArt art = new BallArt();
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final int slop;
        private boolean on = true, dragging;
        private float startX, startY, startPosition;

        Sample(Context context, Look look, int value, String name, Utilities.Callback<Integer> choose) {
            super(context);
            this.look = look;
            this.value = value;
            this.name = name;
            this.choose = choose;
            motion = new BallMotion(1);
            slop = ViewConfiguration.get(context).getScaledTouchSlop();
            setContentDescription(name);
            setOnClickListener(v -> turn(!on));
        }

        private void turn(boolean to) {
            on = to;
            motion.moveTo(on ? 1 : 0);
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
            invalidate();
            choose.run(value);
        }

        @SuppressLint("ClickableViewAccessibility")
        @Override public boolean onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    startX = event.getX();
                    startY = event.getY();
                    startPosition = on ? 1 : 0;
                    dragging = false;
                    motion.press(true);
                    break;
                case MotionEvent.ACTION_MOVE: {
                    float dx = event.getX() - startX;
                    if (!dragging && Math.abs(dx) > slop && Math.abs(dx) > Math.abs(event.getY() - startY)) {
                        dragging = true;
                        getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    if (dragging) motion.moveTo(BallMotion.rubber(startPosition + dx / (dp(18) * SCALE), .12f));
                    break;
                }
                case MotionEvent.ACTION_UP:
                    motion.press(false);
                    if (dragging) turn(motion.target() > .5f);
                    else performClick();
                    break;
                case MotionEvent.ACTION_CANCEL:
                    motion.press(false);
                    motion.moveTo(on ? 1 : 0);
                    break;
            }
            invalidate();
            return true;
        }

        @Override protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            motion.press(false);
            motion.moveTo(on ? 1 : 0);
            motion.settle();
        }

        @Override protected void onDraw(Canvas canvas) {
            if (MotionPolicy.animationsEnabled()) motion.update(SystemClock.uptimeMillis(), look, 1);
            else motion.settle();
            final int background = Theme.getColor(Theme.key_windowBackgroundWhite);
            final int accent = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText);
            final boolean chosen = Studio.Option.SWITCH.get() == value;
            if (chosen) {
                paint.setColor(ColorUtils.blendARGB(background, accent, .1f));
                canvas.drawRoundRect(dp(4), dp(4), getWidth() - dp(4), getHeight() - dp(4), dp(18), dp(18), paint);
            }
            canvas.save();
            canvas.translate(getWidth() / 2f, dp(44));
            canvas.scale(SCALE, SCALE);
            art.toggle(canvas, 0, 0, motion, look, Theme.getColor(Theme.key_switchTrack), Theme.getColor(Theme.key_switchTrackChecked),
                    look.glass ? 0xffffffff : background, background);
            canvas.restore();
            text.setTextSize(dp(14));
            text.setTextAlign(Paint.Align.CENTER);
            text.setTypeface(chosen ? AndroidUtilities.bold() : android.graphics.Typeface.DEFAULT);
            text.setColor(chosen ? accent : Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            canvas.drawText(name, getWidth() / 2f, getHeight() - dp(16), text);
            if (motion.running()) postInvalidateOnAnimation();
        }

        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            info.setClassName("android.widget.RadioButton");
            info.setCheckable(true);
            info.setChecked(Studio.Option.SWITCH.get() == value);
        }
    }
}

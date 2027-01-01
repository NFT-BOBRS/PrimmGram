/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import androidx.core.graphics.ColorUtils;

import com.primmgram.design.BallMotion;
import com.primmgram.design.BallMotion.Look;
import com.primmgram.design.DesignEngine;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;

/**
 * A setting with steps on a track. With a title, the chosen value stands beside it; without one, the
 * names of the steps stand under the track.
 */
public final class PrimmSlider extends View {
    private static final float OVERSHOOT = .06f;

    private final BallMotion motion = new BallMotion(0);
    private final BallArt art = new BallArt();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final int slop;
    private final CharSequence title;
    private String[] labels;
    private Utilities.CallbackReturn<Integer, String> format;
    private Utilities.Callback<Integer> commit, preview;
    private int count, saved, shown;
    private float startX, startY, grab;
    private boolean touching, dragging;

    PrimmSlider(Context context, CharSequence title, String[] labels, Utilities.Callback<Integer> commit) {
        this(context, title, labels.length, commit);
        this.labels = labels;
    }

    /** Steps are 0 to {@code count - 1}. */
    PrimmSlider(Context context, CharSequence title, int count, Utilities.Callback<Integer> commit) {
        super(context);
        this.title = title;
        this.count = count;
        this.commit = commit;
        slop = ViewConfiguration.get(context).getScaledTouchSlop();
        setFocusable(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    PrimmSlider format(Utilities.CallbackReturn<Integer, String> format) {
        this.format = format;
        return this;
    }

    /** Called at every step while the ball moves. The value is saved when the finger lifts. */
    PrimmSlider preview(Utilities.Callback<Integer> preview) {
        this.preview = preview;
        return this;
    }

    static int height(boolean titled) {
        return titled ? 78 : 72;
    }

    void bind(int value, String[] labels, Utilities.Callback<Integer> commit) {
        this.commit = commit;
        if (labels != null) {
            this.labels = labels;
            count = labels.length;
        }
        bind(value);
    }

    void bind(int value) {
        saved = Math.max(0, Math.min(count - 1, value));
        if (touching) return;
        shown = saved;
        motion.moveTo(place(shown));
        if (!isAttachedToWindow() || !MotionPolicy.animationsEnabled()) motion.settle();
        invalidate();
    }

    private float place(int value) {
        return count < 2 ? 0 : value / (float) (count - 1);
    }

    private String name(int value) {
        return labels != null ? labels[value] : format != null ? format.run(value) : String.valueOf(value);
    }

    private boolean rtl() {
        return getLayoutDirection() == LAYOUT_DIRECTION_RTL;
    }

    private float left() {
        return dp(36);
    }

    private float right() {
        return getWidth() - dp(36);
    }

    private float trackY() {
        return title != null ? dp(54) : dp(26);
    }

    private float fraction(float x) {
        float f = (x - left()) / Math.max(1, right() - left());
        return rtl() ? 1 - f : f;
    }

    private void show(int value, boolean byUser) {
        if (shown == value) return;
        shown = value;
        if (byUser) {
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
            sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SELECTED);
        }
        if (preview != null) preview.run(value);
    }

    private void save() {
        motion.moveTo(place(shown));
        if (!MotionPolicy.animationsEnabled()) motion.settle();
        invalidate();
        if (saved != shown) {
            saved = shown;
            commit.run(shown);
        }
    }

    private void step(int by) {
        show(Math.max(0, Math.min(count - 1, shown + by)), true);
        save();
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                // The title stays free for the list: a long press there pins a setting.
                if (title != null && event.getY() < dp(32)) return super.onTouchEvent(event);
                touching = true;
                dragging = false;
                startX = event.getX();
                startY = event.getY();
                grab = fraction(startX) - motion.position();
                if (Math.abs(grab) * (right() - left()) < dp(28)) {
                    motion.press(true);
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_MOVE: {
                if (!touching) break;
                float dx = event.getX() - startX;
                if (!dragging && Math.abs(dx) > slop && Math.abs(dx) > Math.abs(event.getY() - startY)) {
                    dragging = true;
                    // Do not jump by the distance that was needed to recognise the drag.
                    grab = Math.abs(grab) * (right() - left()) < dp(28) ? fraction(event.getX()) - motion.position() : 0;
                    motion.press(true);
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (dragging) {
                    float at = fraction(event.getX()) - grab;
                    motion.moveTo(BallMotion.rubber(at, OVERSHOOT));
                    if (!MotionPolicy.animationsEnabled()) motion.settle();
                    show(Math.max(0, Math.min(count - 1, Math.round(at * (count - 1)))), true);
                    invalidate();
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
                if (!touching) break;
                touching = false;
                if (!dragging) {
                    show(Math.max(0, Math.min(count - 1, Math.round(fraction(event.getX()) * (count - 1)))), true);
                    playSoundEffect(android.view.SoundEffectConstants.CLICK);
                }
                motion.press(false);
                save();
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (!touching) break;
                touching = false;
                motion.press(false);
                show(saved, false);
                save();
                return true;
        }
        return super.onTouchEvent(event);
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (touching) {
            touching = false;
            show(saved, false);
        }
        motion.press(false);
        motion.moveTo(place(shown));
        motion.settle();
    }

    @Override public boolean onKeyDown(int code, KeyEvent event) {
        boolean back = code == KeyEvent.KEYCODE_DPAD_LEFT, forward = code == KeyEvent.KEYCODE_DPAD_RIGHT;
        if (!back && !forward) return super.onKeyDown(code, event);
        step(forward != rtl() ? 1 : -1);
        return true;
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.SeekBar");
        info.setContentDescription(title == null ? name(shown) : title + ", " + name(shown));
        info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT, 0, count - 1, shown));
        if (shown < count - 1) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        if (shown > 0) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }

    @Override public boolean performAccessibilityAction(int action, Bundle arguments) {
        if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD || action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) {
            step(action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD ? 1 : -1);
            return true;
        }
        return super.performAccessibilityAction(action, arguments);
    }

    private Typeface face(boolean bold) {
        return DesignEngine.isPixel() ? PixelArt.font(bold) : bold ? AndroidUtilities.bold() : Typeface.DEFAULT;
    }

    @Override protected void onDraw(Canvas canvas) {
        final int background = Theme.getColor(Theme.key_windowBackgroundWhite);
        final int accent = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText);
        // The filled track is a control like a switch; the words keep the text accent.
        final int fill = Theme.getColor(Theme.key_switchTrackChecked);
        final int main = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        final int rest = ColorUtils.blendARGB(background, main, .16f);
        Look look = BallArt.look();
        final boolean pixel = look == null && DesignEngine.isPixel();
        if (look == null) look = Look.ANDROID;
        motion.update(SystemClock.uptimeMillis(), look, 1);

        final float left = left(), right = right(), y = trackY(), h = pixel ? dp(6) : dpf2(4);
        final boolean rtl = rtl();
        final float at = rtl ? 1 - motion.position() : motion.position();
        final float x = left + (right - left) * at;
        // Past an end the filled part follows the ball and gets thinner, like rubber.
        final float over = Math.max(0, Math.max(-motion.position(), motion.position() - 1)) / OVERSHOOT;
        final float thick = h * (1 - .3f * Math.min(1, over));

        final boolean wet = DesignEngine.isWater();
        paint.setColor(rest);
        if (!wet) track(canvas, left, right, y, h, pixel);
        else tube(canvas, left, right, x, y, rest, fill, rtl);
        if (count <= 11) {
            paint.setColor(ColorUtils.blendARGB(background, main, .3f));
            for (int i = 1; i < count - 1; i++) {
                canvas.drawCircle(left + (right - left) * place(i), y, dpf2(1.6f), paint);
            }
        }
        paint.setColor(fill);
        if (wet) {
            // the tube is filled already
        } else if (rtl) track(canvas, x, Math.max(right, x), y, thick, pixel);
        else track(canvas, Math.min(left, x), x, y, thick, pixel);
        if (pixel) {
            float s = dp(9), px = Math.round(x / dp(2)) * dp(2);
            PixelArt.box(canvas, paint, px - s, y - s, px + s, y + s, dp(2));
            PixelArt.bevel(canvas, paint, px - s, y - s, px + s, y + s, 240, touching);
        } else {
            art.slider(canvas, left, right, x, y, h, motion, look, fill, rest, background, rtl);
        }
        if (hasFocus() && !isInTouchMode()) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dpf2(1.5f));
            paint.setColor(accent);
            canvas.drawCircle(x, y, dp(18), paint);
            paint.setStyle(Paint.Style.FILL);
        }

        if (title != null) drawTitle(canvas, main, accent, rtl);
        else drawNames(canvas, main, accent, left, right, rtl);
        if (motion.running()) postInvalidateOnAnimation();
        else if (wet) Water.next(this);
    }

    private Water.Fill water;
    private final android.graphics.Path shape = new android.graphics.Path();
    private final StyleFinish glass = new StyleFinish();

    /** Water: a tube that is full up to the ball, with waves on top. */
    private void tube(Canvas canvas, float left, float right, float x, float y, int rest, int fill, boolean rtl) {
        final float half = dpf2(6.5f), l = left - half, r = right + half;
        if (water == null) water = new Water.Fill(false);
        canvas.drawRoundRect(l, y - half, r, y + half, half, half, paint);
        final float a = rtl ? Math.min(x, r) : l, b = rtl ? r : Math.max(x, l);
        if (b - a > 1) {
            shape.rewind();
            shape.addRoundRect(a, y - half, b, y + half, half, half, android.graphics.Path.Direction.CW);
            canvas.save();
            canvas.clipPath(shape);
            // the water leans back while the ball is pulled along
            canvas.rotate(Math.max(-3, Math.min(3, -motion.speed() * 1.2f)), (a + b) / 2, y);
            water.draw(canvas, l, y - half * 2, r, y + half * 2, .66f, dpf2(1.9f), Water.seconds() * 1.4f + motion.position() * 9, 0,
                    fill, ColorUtils.setAlphaComponent(fill, 110));
            canvas.restore();
        }
        glass.round(canvas, l, y - half, r, y + half, half, com.primmgram.design.DesignSystem.WATER, 130);
    }

    private void track(Canvas canvas, float left, float right, float y, float h, boolean pixel) {
        float r = pixel ? 0 : h / 2;
        canvas.drawRoundRect(left, y - h / 2, right, y + h / 2, r, r, paint);
    }

    private void drawTitle(Canvas canvas, int main, int accent, boolean rtl) {
        final float side = dp(21), base = dp(25);
        text.setTextSize(dp(16));
        text.setTypeface(face(false));
        text.setColor(accent);
        String value = name(shown);
        float valueWidth = text.measureText(value);
        text.setTextAlign(rtl ? Paint.Align.LEFT : Paint.Align.RIGHT);
        canvas.drawText(value, rtl ? side : getWidth() - side, base, text);
        text.setColor(main);
        text.setTextAlign(rtl ? Paint.Align.RIGHT : Paint.Align.LEFT);
        CharSequence shortTitle = TextUtils.ellipsize(title, text, getWidth() - 2 * side - valueWidth - dp(12), TextUtils.TruncateAt.END);
        canvas.drawText(shortTitle.toString(), rtl ? getWidth() - side : side, base, text);
    }

    private void drawNames(Canvas canvas, int main, int accent, float left, float right, boolean rtl) {
        if (labels == null) return;
        final float room = (right - left) / Math.max(1, count - 1);
        text.setTypeface(face(true));
        text.setTextSize(dp(13));
        float widest = 1;
        for (String label : labels) widest = Math.max(widest, text.measureText(label));
        text.setTextSize(Math.max(dp(10), dp(13) * Math.min(1, (room - dp(4)) / widest)));
        text.setTextAlign(Paint.Align.LEFT);
        for (int i = 0; i < count; i++) {
            boolean chosen = i == shown;
            text.setTypeface(face(chosen));
            text.setColor(chosen ? accent : Theme.multAlpha(main, .66f));
            float width = text.measureText(labels[i]);
            float x = left + (right - left) * (rtl ? 1 - place(i) : place(i)) - width / 2;
            canvas.drawText(labels[i], Math.max(left - dp(10), Math.min(right + dp(10) - width, x)), dp(58), text);
        }
    }
}

/* PrimmGram, GPL v2 or later. */
package com.primmgram.hidden;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.primmgram.ui.ExpressiveButton;
import com.primmgram.ui.Luxe;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.CustomPhoneKeyboardView;
import org.telegram.ui.Components.LayoutHelper;

/** Asks for the PIN, or for a new one twice. Typed on its own keys, so no keyboard app sees it. */
@SuppressLint("ViewConstructor")
final class PinView extends FrameLayout {
    private final int account;
    private final Runnable done;
    private final TextView title, about;
    private final Dots dots;
    private final EditText field;
    private final ExpressiveButton next, extra;
    private boolean choosing, busy;
    private String first;
    private final Runnable tick = this::refresh;

    /** @param finger asks for the fingerprint, or null */
    PinView(Context context, int account, boolean choosing, Runnable finger, Runnable done) {
        super(context);
        this.account = account;
        this.choosing = choosing;
        this.done = done;
        setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        setClickable(true); // nothing under it can be touched

        final LinearLayout top = new LinearLayout(context);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setGravity(Gravity.CENTER);
        top.addView(Luxe.medal(context, R.drawable.primm_lock), LayoutHelper.createLinear(96, 96));
        title = text(context, 22, Theme.key_windowBackgroundWhiteBlackText);
        title.setTypeface(AndroidUtilities.bold());
        top.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 24, 4, 24, 0));
        about = text(context, 15, Theme.key_windowBackgroundWhiteGrayText);
        about.setMinLines(2);
        top.addView(about, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 32, 6, 32, 0));
        top.addView(dots = new Dots(context), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 40, 0, 10, 0, 6));
        next = new ExpressiveButton(context, ExpressiveButton.Style.FILLED);
        next.setOnClickListener(v -> submit());
        top.addView(next, LayoutHelper.createLinear(200, 46));
        extra = new ExpressiveButton(context, ExpressiveButton.Style.TEXT);
        extra.setText(getString(finger != null ? R.string.PgHiddenFinger : R.string.PgHiddenForgot));
        extra.setOnClickListener(v -> {
            if (finger != null) finger.run();
            else HiddenChatsActivity.explainForgotten(context);
        });
        extra.setVisibility(choosing ? GONE : VISIBLE);
        top.addView(extra, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 42, Gravity.CENTER_HORIZONTAL, 0, 4, 0, 0));
        addView(top, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.TOP, 0, 0, 0, CustomPhoneKeyboardView.KEYBOARD_HEIGHT_DP + 8));

        field = new EditText(context);
        field.setShowSoftInputOnFocus(false);
        field.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        field.setSaveEnabled(false);
        field.setAlpha(0);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(PinLock.MAX)});
        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { refresh(); }
        });
        addView(field, LayoutHelper.createFrame(1, 1));
        final CustomPhoneKeyboardView keys = new CustomPhoneKeyboardView(context);
        keys.setEditText(field);
        addView(keys, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, CustomPhoneKeyboardView.KEYBOARD_HEIGHT_DP, Gravity.BOTTOM, 0, 0, 0, 8));
        say(0);
    }

    private static TextView text(Context context, int size, int color) {
        final TextView view = new TextView(context);
        view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size);
        view.setTextColor(Theme.getColor(color));
        view.setGravity(Gravity.CENTER_HORIZONTAL);
        return view;
    }

    /** @param problem what went wrong, or 0 */
    private void say(int problem) {
        title.setText(getString(!choosing ? R.string.PgHiddenEnter : first == null ? R.string.PgHiddenNew : R.string.PgHiddenAgain));
        about.setText(getString(problem != 0 ? problem : !choosing ? R.string.PgHiddenEnterInfo : first == null ? R.string.PgHiddenNewInfo : R.string.PgHiddenAgainInfo));
        about.setTextColor(Theme.getColor(problem != 0 ? Theme.key_text_RedRegular : Theme.key_windowBackgroundWhiteGrayText));
        next.setText(getString(choosing && first == null ? R.string.Next : R.string.Done));
        if (problem != 0) {
            AndroidUtilities.shakeViewSpring(dots, 6);
            announceForAccessibility(getString(problem));
        }
        field.setText("");
        refresh();
    }

    private void refresh() {
        removeCallbacks(tick);
        final int length = field.length();
        dots.show(length);
        final long wait = choosing ? 0 : HiddenChats.wait(account);
        if (wait > 0) {
            final int seconds = (int) ((wait + 999) / 1000);
            about.setText(formatString(R.string.PgHiddenWait, AndroidUtilities.formatShortDuration(seconds)));
            postDelayed(tick, 500);
        } else if (waiting) {
            about.setText(getString(R.string.PgHiddenEnterInfo));
            about.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        }
        waiting = wait > 0;
        next.setEnabled(!busy && !waiting && length >= PinLock.MIN);
    }

    private boolean waiting;

    private void submit() {
        final String pin = field.getText().toString();
        if (busy || waiting || !PinLock.suits(pin)) return;
        if (choosing) {
            if (first == null) {
                first = pin;
                say(0);
            } else if (!first.equals(pin)) {
                first = null;
                say(R.string.PgHiddenDiffer);
            } else {
                busy(true);
                HiddenChats.setPin(account, pin, done);
            }
            return;
        }
        busy(true);
        HiddenChats.tryPin(account, pin, right -> {
            busy(false);
            if (right) done.run();
            else say(R.string.PgHiddenWrong);
        });
    }

    private void busy(boolean on) {
        busy = on;
        refresh();
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        removeCallbacks(tick);
    }

    /** One dot for each digit, and pale ones up to the shortest PIN. */
    private static final class Dots extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int count;

        Dots(Context context) {
            super(context);
        }

        void show(int count) {
            this.count = count;
            setContentDescription(String.valueOf(count));
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            final int all = Math.max(PinLock.MIN, count), step = dp(24);
            float x = getWidth() / 2f - step * (all - 1) / 2f;
            for (int i = 0; i < all; i++, x += step) {
                paint.setColor(i < count ? Luxe.metal() : Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), .35f));
                canvas.drawCircle(x, getHeight() / 2f, dp(i < count ? 7 : 5), paint);
            }
        }
    }
}

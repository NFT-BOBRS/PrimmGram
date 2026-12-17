/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import com.primmgram.PrimmGramSettings;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LiteMode;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;

/** One non-interactive drawing surface per app window. No system overlay permission. */
public final class WindowSnow extends View implements View.OnAttachStateChangeListener,
        NotificationCenter.NotificationCenterDelegate {
    private final ViewGroup host;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ViewTreeObserver.OnWindowFocusChangeListener focusChanged = focused -> {
        if (focused) refresh();
        else invalidate();
    };
    private final Utilities.Callback<Boolean> powerChanged = ignored -> refresh();
    private final OnLayoutChangeListener resize = (v, l, t, r, b, ol, ot, or, ob) -> {
        if (r - l != or - ol || b - t != ob - ot) layout(0, 0, r - l, b - t);
    };
    private int count;
    private boolean showing, registered;
    private ViewTreeObserver observer;

    public static void install(View root) {
        if (!(root instanceof ViewGroup) || root.getTag(R.id.primm_window_snow) != null) return;
        WindowSnow snow = new WindowSnow((ViewGroup) root);
        root.setTag(R.id.primm_window_snow, snow);
        root.addOnAttachStateChangeListener(snow);
        if (root.isAttachedToWindow()) snow.onViewAttachedToWindow(root);
    }

    private WindowSnow(ViewGroup host) {
        super(host.getContext());
        this.host = host;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setClickable(false);
        setFocusable(false);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override public void onViewAttachedToWindow(View view) {
        if (registered || view.getRootView() != view) return;
        registered = true;
        observer = host.getViewTreeObserver();
        observer.addOnWindowFocusChangeListener(focusChanged);
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.primmSnowChanged);
        LiteMode.addOnPowerSaverAppliedListener(powerChanged);
        refresh();
    }

    @Override public void onViewDetachedFromWindow(View view) {
        if (!registered) return;
        registered = false;
        if (observer != null && observer.isAlive()) observer.removeOnWindowFocusChangeListener(focusChanged);
        observer = null;
        LiteMode.removeOnPowerSaverAppliedListener(powerChanged);
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.primmSnowChanged);
        hideSnow();
    }

    @Override public void didReceivedNotification(int id, int account, Object... args) {
        refresh();
    }

    private void hideSnow() {
        if (!showing) return;
        showing = false;
        host.removeOnLayoutChangeListener(resize);
        host.getOverlay().remove(this);
    }

    private void refresh() {
        if (!registered || !PrimmGramSettings.snowEnabled() || !MotionPolicy.ambientMotionEnabled()) {
            hideSnow();
            return;
        }
        int density = PrimmGramSettings.snowDensity();
        count = density == 0 ? 20 : density == 1 ? 40 : 68;
        if (!showing) {
            showing = true;
            host.addOnLayoutChangeListener(resize);
            layout(0, 0, host.getWidth(), host.getHeight());
            host.getOverlay().add(this);
        }
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (!showing || !host.hasWindowFocus() || host.getWindowVisibility() != VISIBLE ||
                !MotionPolicy.animationsEnabled()) return;
        float dp = AndroidUtilities.density;
        float width = getWidth(), height = getHeight() + 12f * dp;
        long now = SystemClock.uptimeMillis();
        boolean dark = Theme.isCurrentThemeDark();
        paint.setColor(dark ? 0xffe5f5ff : 0xff658db8);
        paint.setStrokeWidth(dp);
        for (int i = 0; i < count; i++) {
            int period = 11000 + (i * 1319 % 9800);
            float phase = ((now + 7571L * i) % period) / (float) period;
            float y = height * phase - 6 * dp;
            float x = width * ((i * 59 + 3) % 101) / 101f + 11 * dp * (float) Math.sin(phase * 12 + i);
            float r = dp * (.78f + (i % 4) * .35f);
            paint.setAlpha((dark ? 92 : 74) + 19 * (i % 4));
            if (i % 5 == 0) {
                r *= 2.7f;
                canvas.drawLine(x, y-r, x, y+r, paint);
                canvas.drawLine(x-.86f*r, y-.5f*r, x+.86f*r, y+.5f*r, paint);
                canvas.drawLine(x-.86f*r, y+.5f*r, x+.86f*r, y-.5f*r, paint);
            } else canvas.drawCircle(x, y, r, paint);
        }
        postInvalidateDelayed(16L);
    }
}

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
import com.primmgram.design.Studio;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LiteMode;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;

/** One non-interactive drawing surface per app window. No system overlay permission. */
public final class WindowSnow extends View implements View.OnAttachStateChangeListener,
        NotificationCenter.NotificationCenterDelegate, ViewTreeObserver.OnPreDrawListener {
    private final ViewGroup host;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int count, effect;
    private boolean registered, watching, focusLost;
    private ViewTreeObserver observer;
    private final ViewTreeObserver.OnWindowFocusChangeListener focusChanged = focused -> {
        focusLost = !focused;
        refresh();
    };
    private final Utilities.Callback<Boolean> powerChanged = ignored -> refresh();

    public static void install(View root) {
        if (!(root instanceof ViewGroup)) return;
        WindowSnow snow = (WindowSnow) root.getTag(R.id.primm_window_snow);
        if (snow == null) {
            snow = new WindowSnow((ViewGroup) root);
            root.setTag(R.id.primm_window_snow, snow);
            root.addOnAttachStateChangeListener(snow);
        }
        if (snow.registered) {
            // Android can reuse the same decor without another attach or layout.
            snow.focusLost = false;
            snow.refresh();
        } else if (root.isAttachedToWindow()) {
            snow.onViewAttachedToWindow(root);
        }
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
        focusLost = false;
        observer = host.getViewTreeObserver();
        observer.addOnWindowFocusChangeListener(focusChanged);
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.primmSnowChanged);
        LiteMode.addOnPowerSaverAppliedListener(powerChanged);
        refresh();
    }

    @Override public void onViewDetachedFromWindow(View view) {
        if (!registered) return;
        registered = false;
        stopWatching();
        if (observer != null && observer.isAlive()) observer.removeOnWindowFocusChangeListener(focusChanged);
        observer = null;
        LiteMode.removeOnPowerSaverAppliedListener(powerChanged);
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.primmSnowChanged);
    }

    @Override public void didReceivedNotification(int id, int account, Object... args) {
        refresh();
    }

    private void stopWatching() {
        if (watching && observer != null && observer.isAlive()) observer.removeOnPreDrawListener(this);
        watching = false;
        if (getParent() != null) host.getOverlay().remove(this);
    }

    private void refresh() {
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            host.post(this::refresh);
            return;
        }
        if (registered && (observer == null || !observer.isAlive())) {
            observer = host.getViewTreeObserver();
            watching = false;
            if (!observer.isAlive()) return;
            observer.addOnWindowFocusChangeListener(focusChanged);
        }
        if (!registered || focusLost || !PrimmGramSettings.snowEnabled() || LiteMode.isPowerSaverApplied()) {
            stopWatching();
            return;
        }
        effect = Studio.Option.EFFECT.get();
        int density = PrimmGramSettings.snowDensity();
        count = density == 0 ? 20 : density == 1 ? 40 : 68;
        if (!watching) {
            observer.addOnPreDrawListener(this);
            watching = true;
        }
        host.invalidate();
        invalidate();
    }

    // Attachment can precede both measurement and input focus. Use the first
    // drawable frame, including on windows that never receive input focus.
    @Override public boolean onPreDraw() {
        if (!watching) return true;
        int w = host.getWidth(), h = host.getHeight();
        if (w <= 0 || h <= 0 || host.getWindowVisibility() != VISIBLE || !host.isShown()
                || !MotionPolicy.animationsEnabled()) {
            if (getParent() != null) host.getOverlay().remove(this);
            return true;
        }
        if (getWidth() != w || getHeight() != h) layout(0, 0, w, h);
        if (getParent() == null) {
            host.getOverlay().add(this);
            invalidate();
        }
        return true;
    }

    @Override protected void onDraw(Canvas canvas) {
        if (!watching || host.getWindowVisibility() != VISIBLE) return;
        float dp = AndroidUtilities.density;
        float width = getWidth(), height = getHeight() + 12f * dp;
        long now = SystemClock.uptimeMillis() * (7 + 3 * Studio.Option.SPEED.get()) / 10;
        boolean dark = Theme.isCurrentThemeDark();
        paint.setColor(dark ? 0xffe5f5ff : 0xff658db8);
        paint.setStrokeWidth(dp);
        boolean pixel = com.primmgram.design.DesignEngine.isPixel();
        for (int i = 0; i < count; i++) {
            int period = 11000 + (i * 1319 % 9800);
            if (effect == 1) period /= 5;
            float phase = ((now + 7571L * i) % period) / (float) period;
            float y = height * phase - 6 * dp;
            float x = width * ((i * 59 + 3) % 101) / 101f + 11 * dp * (float) Math.sin(phase * 12 + i);
            float r = dp * (.78f + (i % 4) * .35f);
            paint.setAlpha((dark ? 92 : 74) + 19 * (i % 4));
            if (pixel) {
                int unit = Math.max(1,Math.round(dp*1.6f));
                x=Math.round(x/unit)*unit;
                y=Math.round(y/unit)*unit;
                if (effect==2) paint.setColor(i%2==0 ? 0xaaffb941 : 0xbddd6825);
                if (effect==3) paint.setColor(0xced3f85c);
                if (effect==4) paint.setColor(0xbaff8ebc);
                canvas.drawRect(x,y,x+unit,y+unit*(effect==1 ? 5 : 1),paint);
                if (effect!=1 && i%4==0) {
                    canvas.drawRect(x-unit,y,x+unit*2,y+unit,paint);
                    canvas.drawRect(x,y-unit,x+unit,y+unit*2,paint);
                }
            } else if (effect == 1) {
                canvas.drawLine(x,y,x-3*dp,y+11*dp,paint);
            } else if (effect == 2 || effect == 4) {
                paint.setColor(effect==2 ? (i%2==0 ? 0x99d5812c : 0x99a9512c) : 0xbaff8ebc);
                int save = canvas.save();
                canvas.rotate(i*47 + phase*720,x,y);
                canvas.drawOval(x-r*1.6f,y-r*3,x+r*1.6f,y+r*3,paint);
                if (effect == 4) {
                    paint.setColor(0x99ffdded);
                    canvas.drawOval(x-r,y-r*2,x+r,y,paint);
                }
                canvas.restoreToCount(save);
            } else if (effect == 3) {
                y = height-y;
                paint.setColor(0x22ffd43a);
                canvas.drawCircle(x,y,r*4,paint);
                paint.setColor(0xffffcc28);
                paint.setAlpha((int)(130+110*Math.sin(phase*19+i)));
                canvas.drawCircle(x,y,r*1.5f,paint);
            } else if (i % 5 == 0) {
                r *= 2.7f;
                canvas.drawLine(x, y-r, x, y+r, paint);
                canvas.drawLine(x-.86f*r, y-.5f*r, x+.86f*r, y+.5f*r, paint);
                canvas.drawLine(x-.86f*r, y+.5f*r, x+.86f*r, y-.5f*r, paint);
            } else canvas.drawCircle(x, y, r, paint);
        }
        postInvalidateDelayed(16L);
    }
}

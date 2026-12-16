/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.SharedConfig;

/** List-only motion blur. Sampling actual scroll displacement includes inertial flings. */
public final class ScrollBlur implements Runnable {
    private static final int STEPS = 20;
    private final View list;
    private final boolean supported = Build.VERSION.SDK_INT >= 31;
    private Api31 effects;
    private long lastMove, lastFrame;
    private float target, level;
    private int applied;
    private boolean posted;

    public ScrollBlur(View list) {
        this.list = list;
    }

    public void moved(int dy) {
        if (dy == 0) return;
        if (!com.primmgram.PrimmGramSettings.isScrollBlurEnabled() || !list.isHardwareAccelerated() || !MotionPolicy.ambientMotionEnabled() ||
                (supported && !SharedConfig.chatBlurEnabled())) {
            reset();
            return;
        }
        long now = SystemClock.uptimeMillis();
        long elapsed = now - lastMove;
        float dt = elapsed <= 0 || elapsed > 64 ? 16 : Math.max(6, elapsed);
        float speed = Math.abs((float) dy) / (AndroidUtilities.density * dt);
        target = Math.min(1f, speed / 1.55f);
        lastMove = now;
        if (!posted) {
            lastFrame = now - 8;
            schedule();
        }
    }

    private void schedule() {
        posted = true;
        list.postOnAnimation(this);
    }

    public void settle() {
        target = 0;
    }

    @Override public void run() {
        posted = false;
        long now = SystemClock.uptimeMillis();
        if (!list.isAttachedToWindow() || !MotionPolicy.ambientMotionEnabled()) {
            reset();
            return;
        }
        if (now - lastMove > 48) settle();
        long dt = Math.min(64, Math.max(1, now - lastFrame));
        lastFrame = now;
        level += (target - level) * (1f - (float) Math.exp(-dt / (target > level ? 42f : 64f)));
        int step = Math.round(level * STEPS);
        if (step != applied) {
            applied = step;
            if (supported && Build.VERSION.SDK_INT >= 31) {
                if (effects == null) effects = new Api31();
                effects.apply(list, step);
            } else {
                // No software bitmap capture on older devices. Soften the content slightly.
                list.setAlpha(1f - .08f * step / STEPS);
            }
        }
        if (target != 0 || step != 0) schedule();
        else level = 0;
    }

    public void reset() {
        if (posted) list.removeCallbacks(this);
        posted = false;
        if (applied != 0) {
            if (Build.VERSION.SDK_INT >= 31 && effects != null) effects.apply(list, 0);
            else list.setAlpha(1f);
        }
        target = level = applied = 0;
        lastMove = 0;
    }

    @android.annotation.TargetApi(31)
    private static final class Api31 {
        private final RenderEffect[] cache = new RenderEffect[STEPS + 1];
        void apply(View v, int step) {
            if (step > 0 && cache[step] == null) {
                float radius = AndroidUtilities.dpf2(2.8f) * step / STEPS;
                cache[step] = RenderEffect.createBlurEffect(Math.max(.1f, .45f * radius),
                        Math.max(.1f, radius), Shader.TileMode.CLAMP);
            }
            v.setRenderEffect(cache[step]);
        }
    }
}

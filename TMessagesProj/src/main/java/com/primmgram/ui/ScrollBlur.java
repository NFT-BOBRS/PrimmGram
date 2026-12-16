/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import android.graphics.Canvas;
import android.graphics.RenderNode;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import org.telegram.messenger.AndroidUtilities;


/** List-only motion blur. Sampling actual scroll displacement includes inertial flings. */
public final class ScrollBlur implements Runnable {
    private static final int STEPS = 14;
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
        // Sample settings once per gesture instead of consulting preferences for each scroll event.
        if (!posted && (!com.primmgram.PrimmGramSettings.isScrollBlurEnabled()
                || !list.isHardwareAccelerated() || !MotionPolicy.ambientMotionEnabled())) {
            reset();
            return;
        }
        long now = SystemClock.uptimeMillis();
        long elapsed = now - lastMove;
        float dt = elapsed <= 0 || elapsed > 64 ? 16 : Math.max(6, elapsed);
        float speed = Math.abs((float) dy) / (AndroidUtilities.density * dt);
        target = Math.min(1f, (float) Math.sqrt(speed / 1.15f));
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
        level += (target - level) * (1f - (float) Math.exp(-dt / (target > level ? 24f : 62f)));
        int step = Math.round(level * STEPS);
        if (step != applied) {
            applied = step;
            if (supported && Build.VERSION.SDK_INT >= 31) {
                if (step == 0 && effects != null) effects.release();
                list.invalidate();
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
            if (Build.VERSION.SDK_INT >= 31) {
                if (effects != null) effects.release();
                list.invalidate();
            } else list.setAlpha(1f);
        }
        target = level = applied = 0;
        lastMove = 0;
    }

    /** Record the ordinary list draw once, leaving the toolbar and other siblings sharp. */
    public Canvas begin(Canvas canvas) {
        if (applied == 0 || Build.VERSION.SDK_INT < 31 || !canvas.isHardwareAccelerated()
                || list.getWidth() <= 0 || list.getHeight() <= 0) return canvas;
        if (effects == null) effects = new Api31();
        return effects.begin(list.getWidth(), list.getHeight(), applied);
    }

    public void finish(Canvas canvas, Canvas recording) {
        if (canvas != recording && Build.VERSION.SDK_INT >= 31) effects.finish(canvas);
    }

    @android.annotation.TargetApi(31)
    private static final class Api31 {
        private final RenderEffect[] cache = new RenderEffect[STEPS + 1];
        private final RenderNode layer = new RenderNode("PrimmGram scrolling chats");
        private int previous;

        Canvas begin(int width, int height, int step) {
            // Half width and height: the GPU filters a quarter of the full-screen pixels.
            layer.setPosition(0, 0, (width + 1) / 2, (height + 1) / 2);
            if (step != previous) {
                if (cache[step] == null) {
                    float y = Math.max(.5f, AndroidUtilities.dpf2(3.2f) * step / STEPS);
                    cache[step] = RenderEffect.createBlurEffect(Math.max(.5f, .55f * y), y, Shader.TileMode.CLAMP);
                }
                layer.setRenderEffect(cache[step]);
                previous = step;
            }
            Canvas recording = layer.beginRecording();
            recording.scale(.5f, .5f);
            return recording;
        }

        void finish(Canvas canvas) {
            layer.endRecording();
            int save = canvas.save();
            canvas.scale(2f, 2f);
            canvas.drawRenderNode(layer);
            canvas.restoreToCount(save);
        }

        void release() {
            layer.discardDisplayList();
            layer.setRenderEffect(null);
            previous = 0;
        }
    }
}

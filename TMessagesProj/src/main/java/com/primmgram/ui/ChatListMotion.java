/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import android.graphics.RenderEffect;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import com.primmgram.PrimmGramSettings;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.Cells.DialogCell;

/** Keeps the chat moving with the finger. Only the row's own pixels trail its motion. */
public final class ChatListMotion implements Runnable {
    private final ViewGroup list;
    private int strength, step;
    private long previous, lastFrame;
    private float velocity, level;
    private boolean posted;
    private RowEffects effects;

    public ChatListMotion(ViewGroup list) {
        this.list = list;
    }

    public void refresh(boolean active) {
        stop();
        // Keep the requested strength across temporary power-saving pauses.
        strength = active && Build.VERSION.SDK_INT >= 31 ? PrimmGramSettings.trailStrength() : 0;
        list.invalidate();
    }

    public void moved(int dy) {
        if (strength == 0 || dy == 0 || !list.isHardwareAccelerated()) return;
        long now = SystemClock.uptimeMillis();
        float dt = previous == 0 || now - previous > 50 ? 12 : Math.max(6, now - previous);
        previous = now;
        float speed = Math.abs((float) dy) / (AndroidUtilities.density * dt);
        // RecyclerView's positive dy means the pixels move up, leaving a trail below.
        velocity = Math.copySign(Math.min(1f, (float) Math.sqrt(speed / 1.45f)), dy) * strength * 4;
        if (level * velocity < 0) level = 0;
        if (!posted) {
            lastFrame = now - 12;
            run();
        }
    }

    public void settle() { velocity = 0; }

    @Override public void run() {
        posted = false;
        if (!list.isAttachedToWindow() || !MotionPolicy.ambientMotionEnabled()) {
            resetTrail();
            return;
        }
        long now = SystemClock.uptimeMillis();
        if (now - previous > 38) settle();
        float dt = Math.min(64, Math.max(1, now - lastFrame));
        lastFrame = now;
        float tau = Math.abs(velocity) > Math.abs(level) ? 19f : 36f;
        level += (velocity - level) * (1f - (float) Math.exp(-dt / tau));
        apply(Math.round(level));
        if (velocity != 0 || step != 0) {
            posted = true;
            list.postOnAnimation(this);
        } else {
            level = 0;
            previous = 0;
        }
    }

    private void apply(int value) {
        value = Math.max(-12, Math.min(12, value));
        if (step == value || Build.VERSION.SDK_INT < 31) return;
        step = value;
        if (effects == null) effects = new RowEffects();
        for (int i = 0; i < list.getChildCount(); ++i) row(list.getChildAt(i), true);
    }

    public void row(View child, boolean attached) {
        if (Build.VERSION.SDK_INT >= 31 && effects != null && child instanceof DialogCell) {
            effects.set(child, attached ? step : 0);
        }
    }

    public void stop() {
        strength = 0;
        resetTrail();
    }

    private void resetTrail() {
        if (posted) list.removeCallbacks(this);
        posted = false;
        level = velocity = 0;
        previous = 0;
        apply(0);
    }

    @android.annotation.TargetApi(31)
    private static final class RowEffects {
        private final RenderEffect[] cache = new RenderEffect[25];
        private boolean fallback = Build.VERSION.SDK_INT < 33;
        private TrailShader shader;

        void set(View child, int step) {
            if (step == 0) {
                child.setRenderEffect(null);
                return;
            }
            int index = 12 + step;
            if (cache[index] == null) {
                float distance = step * .48f * AndroidUtilities.density;
                if (Build.VERSION.SDK_INT >= 33 && !fallback) {
                    try {
                        if (shader == null) shader = new TrailShader();
                        cache[index] = shader.create(distance);
                    } catch (RuntimeException unsupported) {
                        fallback = true;
                    }
                }
                if (cache[index] == null) {
                    cache[index] = RenderEffect.createBlurEffect(.1f, Math.max(.5f, Math.abs(distance) * .46f), Shader.TileMode.CLAMP);
                }
            }
            child.setRenderEffect(cache[index]);
        }
    }

    @android.annotation.TargetApi(33)
    private static final class TrailShader {
        private final RuntimeShader shader = new RuntimeShader(
            "uniform shader row; uniform float offsetY;" +
            "half4 main(float2 p) {" +
            " float2 d = float2(0.0, offsetY * 0.25);" +
            " return row.eval(p)*0.44 + row.eval(p-d)*0.24 + row.eval(p-2.0*d)*0.16" +
            " + row.eval(p-3.0*d)*0.10 + row.eval(p-4.0*d)*0.06; }");
        RenderEffect create(float distance) {
            shader.setFloatUniform("offsetY", distance);
            return RenderEffect.createRuntimeShaderEffect(shader, "row");
        }
    }
}

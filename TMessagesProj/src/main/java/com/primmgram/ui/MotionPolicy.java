/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.os.Build;
import android.view.View;

import org.telegram.messenger.LiteMode;
import org.telegram.messenger.Utilities;

/**
 * One place that decides how much PrimmGram animates. Motion that carries meaning (a state change)
 * follows the system's animator setting; decorative, continuous motion also stops while Telegram's
 * power saver is applied (low battery or the user's preset).
 */
public final class MotionPolicy {

    private MotionPolicy() {
    }

    /** A visible window can draw before it receives its first input focus event. */
    public static class AmbientView extends View {
        private boolean focusLost;
        private final Utilities.Callback<Boolean> powerChanged = ignored -> invalidate();

        public AmbientView(Context context) {
            super(context);
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            focusLost = false;
            LiteMode.addOnPowerSaverAppliedListener(powerChanged);
            invalidate();
        }

        @Override protected void onDetachedFromWindow() {
            LiteMode.removeOnPowerSaverAppliedListener(powerChanged);
            super.onDetachedFromWindow();
        }

        @Override public void onWindowFocusChanged(boolean focused) {
            super.onWindowFocusChanged(focused);
            focusLost = !focused;
            if (focused) invalidate();
        }

        @Override protected void onWindowVisibilityChanged(int visibility) {
            super.onWindowVisibilityChanged(visibility);
            if (visibility == VISIBLE) {
                focusLost = false;
                invalidate();
            }
        }

        public boolean canAnimate() {
            return !focusLost && getWindowVisibility() == VISIBLE && isShown() && ambientMotionEnabled();
        }
    }

    /** A temporary hint only. Android still chooses the actual display mode. */
    public static void moving(android.view.View view, boolean active) {
        if (Build.VERSION.SDK_INT < 35 || view == null) return;
        view.setRequestedFrameRate(active && ambientMotionEnabled()
                ? android.view.View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
                : android.view.View.REQUESTED_FRAME_RATE_CATEGORY_NO_PREFERENCE);
    }

    public static void during(android.view.View view, android.animation.Animator animator) {
        if (Build.VERSION.SDK_INT < 35 || view == null || animator == null || !ambientMotionEnabled()) return;
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationStart(android.animation.Animator animation) {
                moving(view, true);
            }

            @Override public void onAnimationEnd(android.animation.Animator animation) {
                moving(view, false);
                animation.removeListener(this);
            }
        });
    }

    /** False when the user turned animations off (Developer options or Accessibility "Remove animations"). */
    public static boolean animationsEnabled() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled();
    }

    /** Continuous decorative motion (ambient turning, shimmer, parallax): off on power saver too. */
    public static boolean ambientMotionEnabled() {
        return animationsEnabled() && !LiteMode.isPowerSaverApplied();
    }
}

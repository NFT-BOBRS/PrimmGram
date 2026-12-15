/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Build;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.FloatPropertyCompat;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import com.primmgram.design.ColorRole;
import com.primmgram.design.ColorScheme;
import com.primmgram.design.DesignEngine;
import com.primmgram.design.MotionTokens;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;

/**
 * A row of seed colours, each drawn as the Material scheme it produces (primary above, secondary
 * and tertiary containers below), as Android's own wallpaper-colour picker shows them. The chosen
 * one shrinks inside a ring, on a Material expressive spring.
 */
@SuppressLint("ViewConstructor")
public class ColorSwatchesView extends HorizontalScrollView {

    /** Seeds offered for a custom colour: hues spread around the wheel, Material 500-level tones. */
    public static final int[] SEEDS = {
        0xff1e88e5, 0xff3949ab, 0xff00897b, 0xff43a047, 0xff7cb342,
        0xfffdd835, 0xfffb8c00, 0xfff4511e, 0xffe53935, 0xffd81b60, 0xff8e24aa, 0xff6d4c41
    };

    private final LinearLayout row;
    private final Swatch[] swatches = new Swatch[SEEDS.length];
    private final Utilities.Callback<Integer> onSeedChosen;

    public ColorSwatchesView(Context context, Utilities.Callback<Integer> onSeedChosen) {
        super(context);
        this.onSeedChosen = onSeedChosen;
        setHorizontalScrollBarEnabled(false);
        setClipToPadding(false);
        setPadding(dp(14), 0, dp(14), 0);
        row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        addView(row);
        for (int i = 0; i < SEEDS.length; i++) {
            final Swatch swatch = new Swatch(context, SEEDS[i], i + 1);
            swatches[i] = swatch;
            row.addView(swatch, new LinearLayout.LayoutParams(dp(56), dp(64)));
        }
    }

    /** Marks the chosen seed (0 for none). */
    public void setSelectedSeed(int seed, boolean animated) {
        for (Swatch swatch : swatches) {
            swatch.setChosen((swatch.seed | 0xff000000) == (seed | 0xff000000) && seed != 0, animated);
        }
    }

    /** Colours follow the light or dark scheme of the current theme. */
    public void updateColors() {
        for (Swatch swatch : swatches) {
            swatch.invalidate();
        }
    }

    private static boolean animationsEnabled() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled();
    }

    private static final FloatPropertyCompat<Swatch> PROGRESS = new FloatPropertyCompat<Swatch>("chosen") {
        @Override
        public float getValue(Swatch swatch) {
            return swatch.progress;
        }

        @Override
        public void setValue(Swatch swatch, float value) {
            swatch.progress = value;
            swatch.invalidate();
        }
    };

    private class Swatch extends View {

        final int seed;
        final int index;
        float progress;
        boolean chosen;
        private SpringAnimation spring;
        private ColorScheme light, dark;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clip = new Path();
        private final RectF rect = new RectF();

        Swatch(Context context, int seed, int index) {
            super(context);
            this.seed = seed;
            this.index = index;
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(dp(2));
            setFocusable(true);
            setClickable(true);
            setContentDescription(LocaleController.formatString(R.string.PrimmSwatchColor, index));
            setOnClickListener(v -> {
                if (onSeedChosen != null) {
                    onSeedChosen.run(seed);
                }
            });
        }

        void setChosen(boolean chosen, boolean animated) {
            if (this.chosen == chosen && (spring == null || !spring.isRunning())) {
                progress = chosen ? 1 : 0;
                invalidate();
                return;
            }
            this.chosen = chosen;
            setSelected(chosen);
            final float target = chosen ? 1 : 0;
            if (!animated || !animationsEnabled() || !isAttachedToWindow()) {
                if (spring != null) {
                    spring.cancel();
                }
                progress = target;
                invalidate();
                return;
            }
            final MotionTokens.Spring tokens = DesignEngine.motion().scaled(MotionTokens.EXPRESSIVE_FAST_SPATIAL);
            if (spring == null) {
                spring = new SpringAnimation(this, PROGRESS);
                spring.setMinimumVisibleChange(DynamicAnimation.MIN_VISIBLE_CHANGE_SCALE);
            }
            spring.setSpring(new SpringForce(target).setDampingRatio(tokens.dampingRatio).setStiffness(tokens.stiffness));
            spring.start();
        }

        private ColorScheme scheme() {
            final boolean isDark = Theme.isCurrentThemeDark();
            if (isDark) {
                if (dark == null) {
                    dark = ColorScheme.fromSeed(seed, true);
                }
                return dark;
            }
            if (light == null) {
                light = ColorScheme.fromSeed(seed, false);
            }
            return light;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final ColorScheme scheme = scheme();
            final float cx = getWidth() / 2f, cy = getHeight() / 2f;
            final float p = Math.max(0, progress);
            // the chosen swatch shrinks inside a ring (it may overshoot on the spring)
            final float radius = dpf2(20) - dpf2(4) * p;

            clip.rewind();
            clip.addCircle(cx, cy, radius, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clip);
            rect.set(cx - radius, cy - radius, cx + radius, cy);
            paint.setColor(scheme.get(ColorRole.PRIMARY));
            canvas.drawRect(rect, paint);
            rect.set(cx - radius, cy, cx, cy + radius);
            paint.setColor(scheme.get(ColorRole.SECONDARY_CONTAINER));
            canvas.drawRect(rect, paint);
            rect.set(cx, cy, cx + radius, cy + radius);
            paint.setColor(scheme.get(ColorRole.TERTIARY_CONTAINER));
            canvas.drawRect(rect, paint);
            canvas.restore();

            if (p > 0) {
                ring.setColor(scheme.get(ColorRole.PRIMARY));
                ring.setAlpha((int) (255 * Math.min(1f, p)));
                canvas.drawCircle(cx, cy, dpf2(21), ring);
            }
        }

        @Override
        public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            info.setCheckable(true);
            info.setChecked(chosen);
        }
    }
}

/*
 * Modified for PrimmGram: with the Material 3 Expressive design system the main floating button is
 * a Material FAB (rounded square, primary container colours, elevation level 3).
 *
 * Modified for PrimmGram (unofficial client), 2026-12-16 to 2026-12-17: extended button label that collapses on scroll; glass press motion.
 */
package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;
import static org.telegram.messenger.AndroidUtilities.lerp;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.core.graphics.ColorUtils;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RawRes;

import org.telegram.messenger.LocaleController;
import com.primmgram.design.MaterialLayout;
import org.telegram.messenger.utils.ViewOutlineProviderImpl;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundColorProviderThemed;
import org.telegram.utils.glass.source.GlassSourceColor;

import com.primmgram.design.ColorRole;
import com.primmgram.design.DesignEngine;

import java.util.ArrayList;

import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;

@SuppressLint("ViewConstructor")
public class FragmentFloatingButton extends FrameLayout implements FactorAnimator.Target, Theme.Colorable {
    private final int ANIMATOR_ID_BUTTON_VISIBLE = 0;
    private final int ANIMATOR_ID_PROGRESS_VISIBLE = 1;

    private final BoolAnimator animatorButtonVisible = new BoolAnimator(ANIMATOR_ID_BUTTON_VISIBLE, this,
        CubicBezierInterpolator.EASE_OUT_QUINT, 380, true);

    private final BoolAnimator animatorProgressVisible = new BoolAnimator(ANIMATOR_ID_PROGRESS_VISIBLE, this,
        CubicBezierInterpolator.EASE_OUT_QUINT, 380);


    public final RLottieImageView imageView;
    public final RadialProgressView progressView;
    private final Theme.ResourcesProvider resourcesProvider;
    private ArrayList<View> additionalContentViews;
    private final boolean isSubButton;

    public FragmentFloatingButton(@NonNull Context context, Theme.ResourcesProvider resourcesProvider) {
        this(context, resourcesProvider, false);
    }

    public FragmentFloatingButton(@NonNull Context context, Theme.ResourcesProvider resourcesProvider, boolean isSubButton) {
        super(context);

        this.resourcesProvider = resourcesProvider;
        this.isSubButton = isSubButton;

        imageView = new RLottieImageView(context);
        imageView.setScaleType(ImageView.ScaleType.CENTER);
        addView(imageView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        progressView = new RadialProgressView(context);
        progressView.setSize(dp(18));
        progressView.setStrokeWidth(2);
        addView(progressView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        setAnimatedVisibility(progressView, 0);

        if (DesignEngine.isGlass()) {
            ScaleStateListAnimator.apply(this, -.045f, 1.5f);
        } else {
            ScaleStateListAnimator.apply(this);
        }
        if (!isSubButton) {
            if (DesignEngine.isMaterial()) {
                // PrimmGram: Material FAB, a rounded square at elevation level 3
                setOutlineProvider(new ViewOutlineProvider() {
                    @Override
                    public void getOutline(View view, Outline outline) {
                        outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), materialRadius());
                    }
                });
                setTranslationZ(dpf2(5f));
            } else {
                setOutlineProvider(ViewOutlineProviderImpl.BOUNDS_OVAL);
                setTranslationZ(dpf2(0.5f));
            }
        }

        if (isSubButton) {
            iBlur3ColorProviderTabs = new BlurredBackgroundColorProviderThemed(null, Theme.key_dialogBackground) {
                @Override
                public int getStrokeColorTop() {
                    return isDark() ? 0x06FFFFFF : 0x11000000;
                }

                @Override
                public int getStrokeColorBottom() {
                    return isDark() ? 0x11FFFFFF : 0x20000000;
                }

                @Override
                public int getShadowColor() {
                    return isDark() ? 0x04FFFFFF : 0x20000000;
                }
            };
            iBlur3SourceColor = new GlassSourceColor();
            iBlur3Background = new BlurredBackgroundDrawable(iBlur3SourceColor);
            iBlur3Background.setColorProvider(iBlur3ColorProviderTabs);
            iBlur3Background.setStrokeWidth(dpf2(0.4f), dpf2(0.4f));
            iBlur3Background.asMaterialSurface().setRadius(dp(DesignEngine.corner(14, 18)));
            iBlur3Background.setPadding(dp(5.66f));
        }

        updateColors();
    }

    // Only the two primary list actions opt in. The actual measured width follows the
    // label so a collapsed button never leaves an invisible tap target over the list.
    private android.widget.TextView actionLabel;
    private boolean expanded = true;

    public void setActionLabel(CharSequence text) {
        if (!DesignEngine.isMaterial() || isSubButton) return;
        if (actionLabel == null) {
            actionLabel = new android.widget.TextView(getContext());
            actionLabel.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14);
            actionLabel.setTypeface(org.telegram.messenger.AndroidUtilities.bold());
            actionLabel.setTextColor(themedIconColor);
            actionLabel.setSingleLine();
            actionLabel.setHorizontallyScrolling(false);
            actionLabel.setGravity(Gravity.CENTER_VERTICAL);
            actionLabel.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            // The button already exposes the localized name to TalkBack.
            final boolean rtl = LocaleController.isRTL;
            final int start = rtl ? Gravity.RIGHT : Gravity.LEFT;
            imageView.setLayoutParams(LayoutHelper.createFrame(56, 56, start | Gravity.CENTER_VERTICAL));
            addView(actionLabel, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT,
                    start | Gravity.CENTER_VERTICAL, rtl ? 20 : 56, 0, rtl ? 56 : 20, 0));
            if (getLayoutParams() != null) getLayoutParams().width = LayoutParams.WRAP_CONTENT;
        }
        actionLabel.setText(text);
        requestLayout();
    }

    public void setActionExpanded(boolean value) {
        if (actionLabel == null || expanded == value) return;
        expanded = value;
        requestLayout();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        if (actionLabel != null) {
            final int limit = MeasureSpec.getSize(widthMeasureSpec);
            final int side = dp(56);
            final int textWidth = (int) Math.ceil(android.text.Layout.getDesiredWidth(
                    actionLabel.getText(), actionLabel.getPaint()));
            final int width = side + textWidth + dp(22);
            // Keep a useful part of the list clear in split-screen and with long translations.
            final boolean show = expanded && !getProgressVisible()
                    && MaterialLayout.fitsLabel(limit, side, dp(22), textWidth, actionLabel.getLineHeight(), dp(8));
            actionLabel.setVisibility(show ? VISIBLE : GONE);
            widthMeasureSpec = MeasureSpec.makeMeasureSpec(Math.min(limit, show ? width : side), MeasureSpec.EXACTLY);
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    public void setProgressVisible(boolean visible, boolean animated) {
        if (actionLabel != null && getProgressVisible() != visible) requestLayout();
        animatorProgressVisible.setValue(visible, animated);
    }

    public void setButtonVisible(boolean visible, boolean animated) {
        animatorButtonVisible.setValue(visible, animated);
    }

    public boolean getButtonVisible() {
        return animatorButtonVisible.getValue();
    }

    public boolean getProgressVisible() {
        return animatorProgressVisible.getValue();
    }

    @Override
    public void onFactorChanged(int id, float factor, float fraction, FactorAnimator callee) {
        if (id == ANIMATOR_ID_BUTTON_VISIBLE) {
            setAnimatedVisibility(this, factor);
            setClickable(factor >= 0.99f);
            setAdditionalTranslationY(dp(isSubButton ? 64 : 40) * (1f - factor));
        } else if (id == ANIMATOR_ID_PROGRESS_VISIBLE) {
            setAnimatedVisibility(progressView, factor);
            setAnimatedVisibility(imageView, 1f - factor);
            if (additionalContentViews != null) {
                for (View v : additionalContentViews) {
                    setAnimatedVisibility(v, 1f - factor);
                }
            }
        }
    }

    public void setAnimation(@RawRes int animation, int size) {
        imageView.setAnimation(animation, size, size);
    }

    public void setImageResource(@DrawableRes int drawable) {
        imageView.setImageResource(drawable);
    }

    private GlassSourceColor iBlur3SourceColor;
    private BlurredBackgroundDrawable iBlur3Background;
    private BlurredBackgroundColorProviderThemed iBlur3ColorProviderTabs;

    private Drawable themedBackground;
    private int themedIconColor;
    private boolean themedIconColorSet;
    private int themedBackgroundColor, themedBackgroundPressedColor;

    @Override
    public void updateColors() {
        if (imageView == null || progressView == null) {
            return;
        }
        final boolean recolorBackground = themedBackground != null && getBackground() == themedBackground;
        if (isSubButton) {
            final int iconColor = Theme.getColor(Theme.key_actionBarDefaultIcon, resourcesProvider);
            if (iconColor != themedIconColor || !themedIconColorSet) {
                themedIconColor = iconColor;
                themedIconColorSet = true;
                imageView.setColorFilter(iconColor, PorterDuff.Mode.SRC_IN);
            }
            progressView.setProgressColor(Theme.getColor(Theme.key_actionBarDefaultIcon, resourcesProvider));

            if (iBlur3SourceColor != null) {
                iBlur3SourceColor.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            }
            if (iBlur3ColorProviderTabs != null) {
                iBlur3ColorProviderTabs.updateColors();
            }
            if (iBlur3Background != null) {
                iBlur3Background.updateColors();
            }
            invalidate();

            int rad = dp(18);
            int pressedColor = Theme.getColor(Theme.key_listSelector, resourcesProvider);
            if (recolorBackground) {
                if (pressedColor != themedBackgroundPressedColor) {
                    themedBackgroundPressedColor = pressedColor;
                    Theme.setSelectorDrawableColor(themedBackground, pressedColor, true);
                }
            } else {
                setBackground(themedBackground = Theme.createInsetRoundRectDrawable(themedBackgroundPressedColor = pressedColor, rad, dp(6)));
            }
        } else {
            final boolean materialColors = DesignEngine.isColorSchemeActive() && resourcesProvider == null;
            final int iconColor = materialColors ? DesignEngine.color(ColorRole.ON_PRIMARY) : Theme.getColor(Theme.key_chats_actionIcon, resourcesProvider);
            if (iconColor != themedIconColor || !themedIconColorSet) {
                themedIconColor = iconColor;
                themedIconColorSet = true;
                imageView.setColorFilter(iconColor, PorterDuff.Mode.SRC_IN);
            }
            if (actionLabel != null) actionLabel.setTextColor(iconColor);
            progressView.setProgressColor(iconColor);
            final int color = materialColors ? DesignEngine.color(ColorRole.PRIMARY) : Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider);
            // Material: the pressed state layer is the icon colour at 10%
            final int pressedColor = materialColors ? ColorUtils.blendARGB(color, iconColor, 0.10f) : Theme.getColor(Theme.key_featuredStickers_addButtonPressed, resourcesProvider);
            if (recolorBackground) {
                if (color != themedBackgroundColor || pressedColor != themedBackgroundPressedColor) {
                    themedBackgroundColor = color;
                    themedBackgroundPressedColor = pressedColor;
                    Theme.setSelectorDrawableColor(themedBackground, color, false);
                    Theme.setSelectorDrawableColor(themedBackground, pressedColor, true);
                    themedBackground.invalidateSelf();
                }
            } else {
                themedBackgroundColor = color;
                themedBackgroundPressedColor = pressedColor;
                setBackground(themedBackground = DesignEngine.isMaterial()
                        ? Theme.createSimpleSelectorRoundRectDrawable(materialRadius(), color, pressedColor)
                        : Theme.createSimpleSelectorCircleDrawable(dp(48), color, pressedColor));
            }
        }
    }

    /** Material FAB corner: 20dp, scaled by the corner setting. */
    private static int materialRadius() {
        return dp(DesignEngine.shapes().scaled(20));
    }

    /** The icon colour the button uses (for icons drawn by other views on top of it). */
    public int getIconColor() {
        return themedIconColor;
    }

    public static final int SIZE = 48;

    public static FrameLayout.LayoutParams createSubButtonLayoutParams() {
        return LayoutHelper.createFrame(48, 48,
                (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT) | Gravity.BOTTOM,
                20, 0, 20, 14);
    }

    public static FrameLayout.LayoutParams createDefaultLayoutParams() {
        return LayoutHelper.createFrame(48, 48,
                (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT) | Gravity.BOTTOM,
                20, 0, 20, 14);
    }


    public static FrameLayout.LayoutParams createDefaultLayoutParamsBig() {
        return LayoutHelper.createFrame(56, 56,
                (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT) | Gravity.BOTTOM,
                20 /*24*/, 0, 20 /*24*/, 14 /*16*/);
    }

    private float additionalTranslationY;
    private float internalTranslationY;
    private boolean setTranslationInternal;

    private void setAdditionalTranslationY(float translationY) {
        if (additionalTranslationY != translationY) {
            setTranslationInternal = true;
            super.setTranslationY(internalTranslationY + translationY);
            setTranslationInternal = false;
            additionalTranslationY = translationY;
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (iBlur3Background != null) {
            iBlur3Background.setBounds(0, 0, w, h);
        }
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        if (iBlur3Background != null) {
            iBlur3Background.draw(canvas);
        }
        super.draw(canvas);
    }

    @Override
    public void setTranslationY(float translationY) {
        if (internalTranslationY != translationY) {
            setTranslationInternal = true;
            super.setTranslationY(translationY + additionalTranslationY);
            setTranslationInternal = false;
            internalTranslationY = translationY;
        }
    }

    @Override
    public float getTranslationY() {
        if (setTranslationInternal) {
            return super.getTranslationY();
        }

        return internalTranslationY;
    }

    public void addAdditionalView(View view) {
        if (additionalContentViews == null) {
            additionalContentViews = new ArrayList<>();
        }
        additionalContentViews.add(view);
        setAnimatedVisibility(view, 1f - animatorProgressVisible.getFloatValue());
    }

    public static void setAnimatedVisibility(@Nullable View v, float f) {
        if (v == null) {
            return;
        }

        v.setAlpha(f);
        v.setScaleX(lerp(0.4f, 1f, f));
        v.setScaleY(lerp(0.4f, 1f, f));
        v.setVisibility(f > 0 ? VISIBLE : GONE);
    }
}

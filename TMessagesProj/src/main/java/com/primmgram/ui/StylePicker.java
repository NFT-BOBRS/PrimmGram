/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import com.primmgram.design.DesignEngine;
import com.primmgram.design.DesignSystem;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;

/** Local previews. Selecting one never touches account or chat preferences. */
public final class StylePicker extends LinearLayout {
    public static String currentName() {
        return nameOf(DesignEngine.system());
    }

    private static String nameOf(DesignSystem style) {
        switch (style) {
            case PIXEL: return getString(R.string.PgPixel);
            case PRISM: return "Prism UI";
            case NOTHING: return "Nothing";
            case WATER: return getString(R.string.PgWater);
            case LIQUID_GLASS: return getString(R.string.PrimmGlass);
            case CLASSIC: return getString(R.string.PrimmClassic);
            default: return getString(R.string.PrimmMaterial);
        }
    }

    StylePicker(Context context, Runnable onChange) {
        super(context);
        setOrientation(VERTICAL);
        LinearLayout row = null;
        setPadding(dp(9), dp(4), dp(9), dp(10));
        for (DesignSystem style : new DesignSystem[]{DesignSystem.WATER, DesignSystem.MATERIAL3_EXPRESSIVE,
                DesignSystem.LIQUID_GLASS, DesignSystem.NOTHING, DesignSystem.PRISM, DesignSystem.CLASSIC, DesignSystem.PIXEL}) {
            if (row == null || row.getChildCount() == 2 || style == DesignSystem.MATERIAL3_EXPRESSIVE) {
                row = new LinearLayout(context);
                addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
            }
            Tile tile = new Tile(context, style);
            tile.setOnClickListener(v -> {
                if (DesignEngine.system() == style) return;
                DesignEngine.setDesignSystem(style);
                refresh();
                onChange.run();
            });
            LayoutParams params = new LayoutParams(0, LayoutParams.MATCH_PARENT, 1);
            params.setMargins(dp(3), dp(3), dp(3), dp(3));
            row.addView(tile, params);
        }
        refresh();
    }

    void refresh() {
        for (int i = 0; i < getChildCount(); i++) {
            LinearLayout row = (LinearLayout) getChildAt(i);
            for (int j = 0; j < row.getChildCount(); j++) {
                Tile tile = (Tile) row.getChildAt(j);
                tile.setSelected(tile.style == DesignEngine.system());
                tile.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                tile.invalidate();
            }
        }
    }

    private static final class Tile extends TextView {
        final DesignSystem style;
        private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final StyleScene scene = new StyleScene();
        private final Path border = new Path();

        Tile(Context context, DesignSystem style) {
            super(context);
            this.style = style;
            String label = nameOf(style);
            setText(style == DesignSystem.MATERIAL3_EXPRESSIVE ? label.replace("3 ", "3\n") : label);
            setContentDescription(label);
            setGravity(Gravity.CENTER);
            setPadding(dp(4), dp(82), dp(4), dp(3));
            setMaxLines(2);
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            setTypeface(style == DesignSystem.PIXEL ? PixelArt.font(true) : style == DesignSystem.NOTHING ? DotArt.font() : AndroidUtilities.bold());
            setFocusable(true);
            setBackground(null);
            setIncludeFontPadding(false);
        }

        @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            float longest = 1;
            for (String word : getText().toString().split("[ \n]")) {
                longest = Math.max(longest, getPaint().measureText(word) / getTextSize());
            }
            setTextSize(TypedValue.COMPLEX_UNIT_PX, Math.max(1, Math.min(dp(13), (w - dp(10)) / longest)));
        }

        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            info.setClassName(RadioButton.class.getName());
            info.setCheckable(true);
            info.setChecked(isSelected());
        }

        @Override protected void onDraw(Canvas c) {
            int bg = Theme.getColor(Theme.key_windowBackgroundWhite);
            int accent = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText);
            int ink = getCurrentTextColor();
            int w = getWidth(), h = getHeight(), pad = dp(2);
            boolean pixel = style == DesignSystem.PIXEL;
            float radius = dp(style == DesignSystem.PRISM ? 15 : style == DesignSystem.CLASSIC ? 12 : 22);
            border.rewind();
            if (pixel) PixelArt.path(border,pad,pad,w-pad,h-pad,dp(4),true,true);
            else border.addRoundRect(pad,pad,w-pad,h-pad,radius,radius,Path.Direction.CW);
            brush.setColor(ColorUtils.blendARGB(bg,isSelected() ? accent : ink,isSelected() ? .15f : .065f));
            c.drawPath(border,brush);
            int save = c.save();
            c.clipPath(border);
            scene.draw(c,this,style,w,dp(82),bg,accent,Theme.isCurrentThemeDark(),true);
            if (isPressed()) c.drawColor(ColorUtils.setAlphaComponent(ink,27));
            c.restoreToCount(save);
            if (isSelected() || isFocused()) {
                brush.setStyle(Paint.Style.STROKE);
                brush.setStrokeWidth(AndroidUtilities.dpf2(isFocused() ? 2.5f : 2));
                brush.setColor(isFocused() ? ink : accent);
                c.drawPath(border,brush);
                brush.setStyle(Paint.Style.FILL);
            }
            if (isSelected()) {
                float x = org.telegram.messenger.LocaleController.isRTL ? dp(19) : w-dp(19);
                float y = dp(19);
                brush.setColor(bg);
                c.drawCircle(x,y,dp(10),brush);
                brush.setColor(accent);
                c.drawCircle(x,y,dp(8.5f),brush);
                brush.setColor(ColorUtils.calculateLuminance(accent) > .18 ? 0xff101018 : 0xffffffff);
                brush.setStrokeWidth(AndroidUtilities.dpf2(1.8f));
                brush.setStrokeCap(Paint.Cap.ROUND);
                c.drawLine(x-dp(4),y,x-dp(1),y+dp(3),brush);
                c.drawLine(x-dp(1),y+dp(3),x+dp(4),y-dp(3),brush);
            }
            super.onDraw(c);
        }
    }
}

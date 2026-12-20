/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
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
        for (DesignSystem style : new DesignSystem[]{DesignSystem.MATERIAL3_EXPRESSIVE,
                DesignSystem.LIQUID_GLASS, DesignSystem.PRISM, DesignSystem.CLASSIC, DesignSystem.PIXEL}) {
            if (row == null || row.getChildCount() == 2) {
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
                tile.setTextColor(tile.landscape != null ? 0xffffffff : Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                tile.invalidate();
            }
        }
    }

    private static final class Tile extends TextView {
        final DesignSystem style;
        private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final android.graphics.Path border = new android.graphics.Path();
        private final PixelWallpaper landscape;

        Tile(Context context, DesignSystem style) {
            super(context);
            this.style = style;
            landscape = style == DesignSystem.PIXEL ? new PixelWallpaper() : null;
            String label = nameOf(style);
            setText(style == DesignSystem.MATERIAL3_EXPRESSIVE ? label.replace("3 ", "3\n") : label);
            setContentDescription(label);
            setGravity(Gravity.CENTER);
            setPadding(dp(2), dp(61), dp(2), dp(6));
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            setTypeface(style == DesignSystem.PIXEL ? PixelArt.font(true) : AndroidUtilities.bold());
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
            setTextSize(TypedValue.COMPLEX_UNIT_PX, Math.max(1, Math.min(dp(12), (w - dp(6)) / longest)));
        }

        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            info.setClassName(RadioButton.class.getName());
            info.setCheckable(true);
            info.setChecked(isSelected());
        }

        private void shape(Canvas c, float left, float top, float right, float bottom, float r, int color) {
            rect.set(left, top, right, bottom);
            brush.setColor(color);
            c.drawRoundRect(rect, r, r, brush);
        }

        @Override protected void onDraw(Canvas c) {
            int bg = Theme.getColor(Theme.key_windowBackgroundWhite);
            int accent = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText);
            int ink = getCurrentTextColor();
            int surface = ColorUtils.blendARGB(bg, isSelected() ? accent : ink,
                    isPressed() ? .21f : isSelected() ? .13f : .055f);
            float w = getWidth(), h = getHeight();
            if (landscape != null) {
                int count = c.save();
                border.rewind();
                PixelArt.path(border,dp(2),dp(2),w-dp(2),h-dp(2),dp(4),true,true);
                c.clipPath(border);
                landscape.draw(c,0,0,(int)w,(int)h,Theme.isCurrentThemeDark());
                brush.setColor(isPressed() ? 0xff322856 : 0xf51b1937);
                PixelArt.box(c,brush,w/2-dp(85),dp(59),w/2+dp(85),h-dp(7),dp(2));
                c.restoreToCount(count);
            } else {
                shape(c, dp(1), dp(1), w-dp(1), h-dp(1), dp(18), surface);
            }
            if (isSelected() || isFocused()) {
                brush.setStyle(Paint.Style.STROKE);
                brush.setStrokeWidth(AndroidUtilities.dpf2(isFocused() ? 2 : 1.5f));
                brush.setColor(isFocused() ? ink : accent);
                if (landscape != null) c.drawPath(border, brush);
                else c.drawRoundRect(rect, dp(18), dp(18), brush);
                brush.setStyle(Paint.Style.FILL);
            }
            int save = c.save();
            c.translate(w / 2, dp(33));
            float scale = Math.min(w / 82f, dp(44) / 44f);
            c.scale(scale, scale);
            int soft = ColorUtils.blendARGB(surface, accent, .32f);
            if (landscape != null) {
                PixelArt.mark(c,brush,-24,-23,48,0xffffffff,0xff65e6ce,0xff9672ff);
            } else if (style == DesignSystem.PRISM) {
                brush.setColor(0xff8766ef);
                c.drawCircle(-9, -3, 14, brush);
                brush.setColor(0xff22c9c4);
                c.drawCircle(10, 5, 13, brush);
                shape(c,-25,-5,25,9,7,0x90ffffff);
            } else if (style == DesignSystem.LIQUID_GLASS) {
                brush.setColor(accent);
                c.drawCircle(-12, -3, 16, brush);
                brush.setColor(soft);
                c.drawCircle(13, 7, 12, brush);
                shape(c, -30, -8, 30, 12, 10, 0x78ffffff);
                brush.setStyle(Paint.Style.STROKE);
                brush.setStrokeWidth(1.2f);
                brush.setColor(0xeeffffff);
                c.drawRoundRect(rect, 10, 10, brush);
                brush.setStyle(Paint.Style.FILL);
            } else if (style == DesignSystem.MATERIAL3_EXPRESSIVE) {
                shape(c, -29, -17, 5, 17, 13, accent);
                shape(c, 8, -17, 29, -2, 6, soft);
                shape(c, 8, 1, 29, 17, 8, accent);
                shape(c, -19, -1, -5, 1, 1, bg);
                shape(c, -13, -7, -11, 7, 1, bg);
            } else {
                for (int i = -1; i <= 1; i++) {
                    float y = i * 13;
                    brush.setColor(accent);
                    c.drawCircle(-21, y, 5, brush);
                    shape(c, -11, y-3, i == 1 ? 15 : 26, y+2, 2, soft);
                }
            }
            c.restoreToCount(save);
            if (isSelected()) {
                float x = org.telegram.messenger.LocaleController.isRTL ? dp(13) : w - dp(13);
                float y = dp(13);
                brush.setColor(accent);
                c.drawCircle(x, y, dp(7), brush);
                brush.setColor(bg);
                brush.setStrokeWidth(AndroidUtilities.dpf2(1.6f));
                c.drawLine(x - dp(3), y, x - dp(1), y + dp(2), brush);
                c.drawLine(x - dp(1), y + dp(2), x + dp(3), y - dp(2), brush);
            }
            super.onDraw(c);
        }
    }
}

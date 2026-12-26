/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import com.primmgram.design.DesignEngine;
import com.primmgram.design.StyleGeometry;

import org.telegram.messenger.LocaleController;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.Switch;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

/** A sign, a name, up to two lines about it, and a switch. */
public final class SwitchRow extends LinearLayout {
    private final Sign sign;
    private final TextView title, about;
    private final Switch toggle;
    private int id;

    private SwitchRow(Context context, Theme.ResourcesProvider provider) {
        super(context);
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(dp(14), dp(11), dp(14), dp(11));
        sign = new Sign(context);
        final LinearLayout words = new LinearLayout(context);
        words.setOrientation(VERTICAL);
        title = new TextView(context);
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        title.setTypeface(PixelArt.heading());
        title.setLetterSpacing(DesignEngine.isPixel() ? 0 : -.012f);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        about = new TextView(context);
        about.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        about.setTypeface(PixelArt.body());
        about.setMaxLines(3);
        about.setEllipsize(TextUtils.TruncateAt.END);
        words.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        words.addView(about, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));
        toggle = new Switch(context, provider);
        toggle.setColors(Theme.key_switchTrack, Theme.key_switchTrackChecked, Theme.key_windowBackgroundWhite, Theme.key_windowBackgroundWhite);
        final View[] order = LocaleController.isRTL ? new View[]{toggle, words, sign} : new View[]{sign, words, toggle};
        for (View view : order) {
            if (view == words) addView(words, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 13, 0, 13, 0));
            else if (view == sign) addView(sign, LayoutHelper.createLinear(40, 40));
            else addView(toggle, LayoutHelper.createLinear(37, 40));
        }
        title.setGravity(LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT);
        about.setGravity(LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT);
    }

    /** Whether a touch at {@code x} is on the switch rather than on the words. */
    public static boolean onSwitch(View view, float x) {
        return LocaleController.isRTL ? x < dp(68) : x > view.getWidth() - dp(68);
    }

    private void set(UItem item) {
        final boolean same = id == item.id;
        id = item.id;
        sign.set(item.iconResId, item.checked && item.enabled);
        title.setText(item.text);
        about.setText(item.subtext);
        title.setTextColor(Luxe.ink());
        about.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        toggle.setChecked(item.checked, same && isAttachedToWindow());
        setAlpha(item.enabled ? 1 : .5f);
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        super.onMeasure(MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthSpec), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName(android.widget.Switch.class.getName());
        info.setCheckable(true);
        info.setChecked(toggle.isChecked());
        info.setContentDescription(title.getText() + ", " + about.getText());
    }

    private static final class Sign extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Drawable icon;
        private int res;
        private boolean on;

        Sign(Context context) {
            super(context);
        }

        void set(int res, boolean on) {
            this.on = on;
            if (res != this.res) {
                this.res = res;
                icon = getResources().getDrawable(res).mutate();
            }
            icon.setColorFilter(new PorterDuffColorFilter(on ? Luxe.accent() : Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), PorterDuff.Mode.SRC_IN));
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            final float side = getWidth(), corner = StyleGeometry.control(DesignEngine.system(), side, side * .36f);
            paint.setColor(ColorUtils.setAlphaComponent(on ? Luxe.accent() : Luxe.ink(), on ? 38 : 16));
            if (DesignEngine.isPixel()) PixelArt.box(canvas, paint, 0, 0, side, side, dp(3));
            else canvas.drawRoundRect(0, 0, side, side, corner, corner, paint);
            final int half = dp(12), c = (int) (side / 2);
            icon.setBounds(c - half, c - half, c + half, c + half);
            icon.draw(canvas);
        }
    }

    public static final class Factory extends UItem.UItemFactory<SwitchRow> {
        static { setup(new Factory()); }

        @Override public SwitchRow createView(Context context, org.telegram.ui.Components.RecyclerListView listView, int account, int guid, Theme.ResourcesProvider provider) {
            return new SwitchRow(context, provider);
        }

        @Override public void bindView(View view, UItem item, boolean divider, UniversalAdapter adapter, UniversalRecyclerView listView) {
            ((SwitchRow) view).set(item);
        }

        public static UItem of(int id, int icon, CharSequence title, CharSequence about) {
            final UItem item = UItem.ofFactory(Factory.class);
            item.id = id;
            item.iconResId = icon;
            item.text = title;
            item.subtext = about;
            return item;
        }
    }
}

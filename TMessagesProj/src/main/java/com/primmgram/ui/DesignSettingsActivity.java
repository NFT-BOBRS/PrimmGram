/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import androidx.core.graphics.ColorUtils;

import com.primmgram.design.ColorRole;
import com.primmgram.design.ColorScheme;
import com.primmgram.design.DesignEngine;
import com.primmgram.design.DesignSettings;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.ThemeActivity;

import java.util.ArrayList;

/**
 * Settings, Appearance: light, dark or system theme, and where the Material colours come from.
 * Every option applies at once and is kept on this device only.
 */
public class DesignSettingsActivity extends PrimmSettingsFragment implements NotificationCenter.NotificationCenterDelegate {

    private static final int ID_STYLE = 30, ID_GLASS_LEVEL = 33, ID_WAVES = 34;
    private StylePicker stylePicker;
    private static final int ID_LIGHT = 1, ID_SCHEDULED = 4;
    private static final int ID_DYNAMIC = 10, ID_SWATCHES = 14;
    private static final int ID_CHAT_THEMES = 20;

    private final java.util.EnumMap<DesignSettings.ColorSource, ColorScheme> previews = new java.util.EnumMap<>(DesignSettings.ColorSource.class);
    private ColorSwatchesView swatches;
    private FrameLayout glassChatThemes;

    @Override
    public boolean onFragmentCreate() {
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.didSetNewTheme);
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.didSetNewTheme);
        super.onFragmentDestroy();
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.didSetNewTheme) {
            // the theme switched (here, by auto-night or by the system): the choices follow it
            if (swatches != null) {
                swatches.updateColors();
            }
            if (listView != null) {
                listView.adapter.update(true);
            }
        }
    }

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.PrimmDesignTitle);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        addStyles(items);
        addColors(items);
        addMode(items);
        addChatThemes(items);
    }

    protected final void addStyles(ArrayList<UItem> items) {
        items.add(UItem.asHeader(getString(R.string.PrimmDesignSystem)));
        if (stylePicker == null || stylePicker.getContext() != getContext()) {
            stylePicker = new StylePicker(getContext(), () -> {
                if (listView != null) {
                    styleSections(listView);
                    listView.adapter.update(true);
                }
            });
        }
        stylePicker.refresh();
        items.add(UItem.asCustom(stylePicker, 542).setId(ID_STYLE));
        if (DesignEngine.isWater()) {
            items.add(UItem.asHeader(getString(R.string.PgWaves)));
            items.add(segments(ID_WAVES, getString(R.string.PgWavesList).split(","), com.primmgram.design.Studio.Option.WAVES.get(),
                    com.primmgram.design.Studio.Option.WAVES::set));
            items.add(UItem.asShadow(getString(R.string.PgWavesInfo)));
        }
        if (DesignEngine.isGlass()) {
            items.add(UItem.asHeader(getString(R.string.PrimmGlassTransparency)));
            items.add(slider(ID_GLASS_LEVEL, null, new String[]{getString(R.string.PrimmGlassLow),
                    getString(R.string.PrimmGlassMedium), getString(R.string.PrimmGlassHigh)},
                    DesignEngine.glassLevel(), DesignEngine::setGlassLevel));
            addGlassEdge(items);
        }
        int description = DesignEngine.isPrism() ? R.string.PgPrismInfo
                : DesignEngine.isWater() ? R.string.PgWaterInfo
                : DesignEngine.isGlass() ? R.string.PrimmGlassInfo
                : DesignEngine.isPixel() ? R.string.PgPixelInfo
                : DesignEngine.isNothing() ? R.string.PgNothingInfo
                : DesignEngine.isMaterial() ? R.string.PgMaterialInfo : R.string.PgClassicInfo;
        items.add(UItem.asShadow(getString(description)));
    }

    protected final void addMode(ArrayList<UItem> items) {
        final int mode = ThemeMode.current();
        items.add(UItem.asHeader(getString(R.string.PrimmThemeMode)));
        final ArrayList<Integer> modes = new ArrayList<>(java.util.Arrays.asList(ThemeMode.LIGHT, ThemeMode.DARK));
        if (ThemeMode.isSystemSupported()) modes.add(ThemeMode.SYSTEM);
        // Telegram's own night schedule: shown while it is on, and edited in its own screen
        if (mode == ThemeMode.SCHEDULED) modes.add(ThemeMode.SCHEDULED);
        final String[] names = new String[modes.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = getString(modes.get(i) == ThemeMode.LIGHT ? R.string.PrimmThemeLight : modes.get(i) == ThemeMode.DARK ? R.string.PrimmThemeDark
                    : modes.get(i) == ThemeMode.SYSTEM ? R.string.PgThemeSystem : R.string.PgThemeScheduled);
        }
        items.add(choice(ID_LIGHT, names.length, names, modes.indexOf(mode), 
                (canvas, place, index, color, paint) -> drawMode(canvas, place, modes.get(index), color, paint), index -> {
            ThemeMode.set(modes.get(index));
            listView.adapter.update(true);
        }));
        if (mode == ThemeMode.SCHEDULED) items.add(row(ID_SCHEDULED, R.drawable.primm_timer, getString(R.string.PrimmThemeScheduled), null));
        items.add(UItem.asShadow(null));
    }

    private void addChatThemes(ArrayList<UItem> items) {
        if (!DesignEngine.isGlass()) {
            items.add(row(ID_CHAT_THEMES, R.drawable.primm_settings_design, getString(R.string.PrimmChatThemes), null));
        } else {
            // Let the user try the press and drag effect without leaving Appearance.
            if (glassChatThemes == null || glassChatThemes.getContext() != getContext()) {
                glassChatThemes = new FrameLayout(getContext());
                ButtonWithCounterView button = new ButtonWithCounterView(getContext(), null);
                button.setText(getString(R.string.PrimmChatThemes));
                button.setOnClickListener(v -> presentFragment(new ThemeActivity(ThemeActivity.THEME_TYPE_BASIC)));
                glassChatThemes.addView(button, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 52, Gravity.CENTER, 20, 0, 20, 0));
            }
            items.add(UItem.asCustom(glassChatThemes, 76).setId(ID_CHAT_THEMES));
        }
        items.add(UItem.asShadow(null));
    }

    private static final DesignSettings.ColorSource[] SOURCES = {DesignSettings.ColorSource.SIGNATURE, DesignSettings.ColorSource.PRIMMGRAM,
            DesignSettings.ColorSource.DYNAMIC, DesignSettings.ColorSource.CUSTOM, DesignSettings.ColorSource.THEME};
    private static final int[] SOURCE_NAMES = {R.string.PgColorSignature, R.string.PgColorViolet, R.string.PgColorDynamic, R.string.PgColorCustom, R.string.PgColorTheme};

    /** Only the Material style takes its colours from a set. */
    protected final void addColors(ArrayList<UItem> items) {
        if (!DesignEngine.isMaterial()) return;
        final DesignSettings.ColorSource source = DesignSettings.colorSource();
        final ArrayList<Integer> offered = new ArrayList<>();
        for (int i = 0; i < SOURCES.length; i++) {
            if (SOURCES[i] != DesignSettings.ColorSource.DYNAMIC || DesignSettings.isDynamicColorSupported()) offered.add(i);
        }
        final String[] names = new String[offered.size()];
        int chosen = 0;
        for (int i = 0; i < names.length; i++) {
            names[i] = getString(DesignEngine.isNothing() && offered.get(i) == 0 ? R.string.PgColorMono
                    : DesignEngine.isWater() && offered.get(i) == 0 ? R.string.PgColorWater : SOURCE_NAMES[offered.get(i)]);
            if (SOURCES[offered.get(i)] == source) chosen = i;
        }
        previews.clear();
        items.add(UItem.asHeader(getString(R.string.PrimmColors)));
        items.add(choice(ID_DYNAMIC, 3, names, chosen, (canvas, place, index, color, paint) -> drawColors(canvas, place, SOURCES[offered.get(index)], paint), index -> {
            DesignEngine.setColorSource(SOURCES[offered.get(index)], DesignSettings.customSeed());
            listView.adapter.update(true);
        }));
        if (source == DesignSettings.ColorSource.CUSTOM) {
            if (swatches == null || swatches.getContext() != getContext()) {
                swatches = new ColorSwatchesView(getContext(), seed -> DesignEngine.setColorSource(DesignSettings.ColorSource.CUSTOM, seed));
            }
            swatches.setSelectedSeed(DesignSettings.customSeed(), true);
            items.add(UItem.asCustom(swatches, 64).setId(ID_SWATCHES));
        }
        items.add(UItem.asShadow(getString(R.string.PrimmColorsInfo)));
    }

    /** The surface, the message and the accent of a colour set, as a coin. */
    private void drawColors(Canvas canvas, RectF place, DesignSettings.ColorSource source, Paint paint) {
        final float r = place.height() / 2, x = place.centerX(), y = place.centerY();
        final int base, bubble, accent;
        if (source == DesignSettings.ColorSource.THEME) {
            base = 0xff17212b;
            bubble = 0xff2b5278;
            accent = 0xff64b5ef;
        } else {
            ColorScheme scheme = previews.get(source);
            if (scheme == null) previews.put(source, scheme = DesignEngine.preview(source, true));
            base = scheme.get(ColorRole.SURFACE_CONTAINER);
            bubble = scheme.get(ColorRole.PRIMARY_CONTAINER);
            accent = scheme.get(ColorRole.PRIMARY);
        }
        paint.setColor(accent);
        canvas.drawCircle(x, y, r, paint);
        paint.setColor(base);
        canvas.drawCircle(x, y, r - AndroidUtilities.dpf2(2), paint);
        paint.setColor(bubble);
        canvas.drawArc(x - r + dp(5), y - r + dp(5), x + r - dp(5), y + r - dp(5), 0, 180, true, paint);
        paint.setColor(accent);
        canvas.drawCircle(x, y, r * .38f, paint);
    }

    /** A small chat by day, by night, or cut in half. */
    private static void drawMode(Canvas canvas, RectF place, int mode, int color, Paint paint) {
        final float half = dp(27), l = place.centerX() - half, r = place.centerX() + half;
        final float corner = dp(9);
        if (mode == ThemeMode.SCHEDULED) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(color);
            final float x = place.centerX(), y = place.centerY();
            canvas.drawCircle(x, y, dp(16), paint);
            canvas.drawLine(x, y, x, y - dp(9), paint);
            canvas.drawLine(x, y, x + dp(6), y + dp(4), paint);
            paint.setStyle(Paint.Style.FILL);
            return;
        }
        for (int side = 0; side < 2; side++) {
            final boolean dark = mode == ThemeMode.DARK || mode == ThemeMode.SYSTEM && side == 1;
            canvas.save();
            canvas.clipRect(side == 0 ? l : place.centerX(), place.top, side == 0 ? place.centerX() : r, place.bottom);
            paint.setColor(dark ? 0xff17171b : 0xffffffff);
            canvas.drawRoundRect(l, place.top, r, place.bottom, corner, corner, paint);
            paint.setColor(dark ? 0xff34343b : 0xffe6e2dc);
            canvas.drawRoundRect(l + dp(6), place.top + dp(8), l + dp(34), place.top + dp(18), dp(5), dp(5), paint);
            paint.setColor(DesignEngine.isNothing() ? ColorScheme.SIGNAL : DesignEngine.isWater() ? ColorScheme.LAGOON : dark ? 0xffe7c894 : 0xffd8b67c);
            canvas.drawRoundRect(r - dp(32), place.top + dp(23), r - dp(6), place.top + dp(33), dp(5), dp(5), paint);
            canvas.restore();
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(AndroidUtilities.dpf2(1));
        paint.setColor(ColorUtils.setAlphaComponent(color, 80));
        canvas.drawRoundRect(l, place.top, r, place.bottom, corner, corner, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (clickGlass(item)) return;
        switch (item.id) {
            case ID_SCHEDULED:
                presentFragment(new ThemeActivity(ThemeActivity.THEME_TYPE_NIGHT));
                break;
            case ID_CHAT_THEMES:
                presentFragment(new ThemeActivity(ThemeActivity.THEME_TYPE_BASIC));
                break;
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}

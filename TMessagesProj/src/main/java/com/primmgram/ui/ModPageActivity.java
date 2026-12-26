/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Build;
import android.view.View;

import com.primmgram.KeepAlive;
import com.primmgram.PrimmGramSettings;
import com.primmgram.design.DesignEngine;
import com.primmgram.design.Studio;
import com.primmgram.streak.Streaks;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.camera.CaptureSettings;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.AppIconsSelectorCell;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.RoundVideoSettingsActivity;
import org.telegram.ui.UserInfoActivity;

import java.util.ArrayList;

/** One section of the mod's settings. */
public final class ModPageActivity extends PrimmSettingsFragment {
    public enum Page {
        FONT(R.string.PgFontIcon), EFFECTS(R.string.PgEffectsPage), LIST(R.string.PgListPage),
        CAMERA(R.string.PgCameraPage), STREAKS(R.string.PrimmModStreaks), BACKGROUND(R.string.PgBackgroundPage);

        final int title;

        Page(int title) {
            this.title = title;
        }
    }

    private static final int NAME = 1, SNOW = 2, SNOW_LEVEL = 3, SCROLL = 4, TRAIL = 5, BRAND = 6, NEWS = 7, SPEED = 8, ROUND = 9, MEDIA = 10;
    private static final int STREAKS = 11, COUNTERS = 12, WIDGET = 13, KEEP = 14, BATTERY = 15, FONTS = 16;
    private static final int[] FONT_NAMES = {R.string.PrimmFontDefault, R.string.PrimmFontSerif,
            R.string.PrimmFontNarrow, R.string.PrimmFontMono, R.string.PgPixelFont};
    private static final String[] FAMILIES = {"sans-serif", "serif", "sans-serif-condensed", "monospace"};

    private final Page page;
    private AppIconsSelectorCell icons;

    public ModPageActivity(Page page) {
        this.page = page;
    }

    @Override protected CharSequence getTitle() { return getString(page.title); }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        switch (page) {
            case FONT: fillFont(items); break;
            case EFFECTS: fillEffects(items); break;
            case LIST: fillList(items); break;
            case CAMERA: fillCamera(items); break;
            case STREAKS: fillStreaks(items); break;
            default: fillBackground(items);
        }
    }

    private void fillFont(ArrayList<UItem> items) {
        final String[] names = new String[FONT_NAMES.length];
        for (int i = 0; i < names.length; i++) names[i] = getString(FONT_NAMES[i]);
        items.add(UItem.asHeader(getString(R.string.PrimmFont)));
        items.add(choice(FONTS, 3, names, Math.max(0, Math.min(names.length - 1, PrimmGramSettings.chatFont())), ModPageActivity::drawFont, this::chooseFont));
        items.add(UItem.asShadow(getString(R.string.PrimmFontInfo)));
        items.add(UItem.asHeader(getString(R.string.PrimmModIcons)));
        if (icons == null || icons.getContext() != getContext()) icons = new AppIconsSelectorCell(getContext(), this, currentAccount, true);
        items.add(UItem.asCustom(icons, 110));
        items.add(UItem.asShadow(getString(R.string.PrimmModIconsHint)));
        items.add(row(NAME, R.drawable.primm_signature, getString(R.string.PrimmLabels), null));
        items.add(UItem.asShadow(getString(R.string.PrimmLabelsHint)));
    }

    private static final Typeface[] FACES = new Typeface[FAMILIES.length];

    private static void drawFont(Canvas canvas, RectF place, int index, int color, Paint paint) {
        if (index < FACES.length && FACES[index] == null) FACES[index] = Typeface.create(FAMILIES[index], Typeface.NORMAL);
        paint.setTypeface(index < FACES.length ? FACES[index] : PixelArt.font(false));
        paint.setTextSize(AndroidUtilities.dp(29));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(color);
        canvas.drawText("Аа", place.centerX(), place.centerY() - (paint.ascent() + paint.descent()) / 2, paint);
    }

    private void chooseFont(int font) {
        PrimmGramSettings.setChatFont(font);
        Theme.applyPrimmChatFont();
        appearanceChanged();
        DesignEngine.invalidate();
    }

    private void fillEffects(ArrayList<UItem> items) {
        items.add(UItem.asHeader(getString(R.string.PgWeather)));
        items.add(UItem.asSwitchNoIcon(SNOW, getString(Studio.Option.EFFECT.get() == 0 ? R.string.PrimmSnow : R.string.PgWeatherOn)).setChecked(PrimmGramSettings.snowEnabled()));
        if (PrimmGramSettings.snowEnabled()) {
            items.add(slider(SNOW_LEVEL, null, new String[]{getString(R.string.PrimmSnowLight), getString(R.string.PrimmSnowMedium),
                    getString(R.string.PrimmSnowHeavy)}, PrimmGramSettings.snowDensity(), value -> {
                        if (PrimmGramSettings.snowDensity() != value) PrimmGramSettings.setSnowDensity(value);
                    }));
        }
        items.add(UItem.asShadow(getString(MotionPolicy.ambientMotionEnabled() ? R.string.PgWeatherInfo : R.string.PrimmModScrollPaused)));
        items.add(UItem.asSwitchNoIcon(SCROLL, getString(R.string.PrimmModScroll)).setChecked(PrimmGramSettings.isSmoothScrollEnabled()));
        items.add(UItem.asShadow(getString(R.string.PrimmModScrollInfo)));
        if (Build.VERSION.SDK_INT >= 31) {
            items.add(UItem.asHeader(getString(R.string.PrimmTrail)));
            items.add(slider(TRAIL, null, new String[]{getString(R.string.PrimmTrailOff), getString(R.string.PrimmTrailLow),
                    getString(R.string.PrimmTrailMid), getString(R.string.PrimmTrailHigh)}, PrimmGramSettings.trailStrength(), value -> {
                        if (PrimmGramSettings.trailStrength() == value) return;
                        PrimmGramSettings.setTrailStrength(value);
                        appearanceChanged();
                    }));
            items.add(UItem.asShadow(getString(R.string.PrimmTrailInfo)));
        }
    }

    private void fillList(ArrayList<UItem> items) {
        items.add(UItem.asSwitchNoIcon(BRAND, getString(R.string.PrimmModBrand)).setChecked(PrimmGramSettings.isBrandTitleEnabled()));
        items.add(UItem.asShadow(null));
        final boolean available = getMessagesController().newsFeedAllowed(), news = PrimmGramSettings.isNewsTabEnabled();
        items.add(UItem.asHeader(getString(R.string.PrimmModTabs)));
        items.add(UItem.asSwitchNoIcon(NEWS, getString(R.string.PrimmModNews)).setChecked(news).setEnabled(available || news));
        items.add(UItem.asShadow(getString(available ? R.string.PrimmModNewsInfo : R.string.PrimmModNewsUnavailable)));
    }

    private void fillCamera(ArrayList<UItem> items) {
        items.add(UItem.asHeader(getString(R.string.PgCamera)));
        items.add(slider(SPEED, null, new String[]{getString(R.string.PgCameraSafe), "30 FPS", "60 FPS"}, CaptureSettings.requested(), CaptureSettings::set));
        items.add(note(R.string.PgCameraShort, R.string.PgCamera, R.string.PgCameraInfo));
        items.add(row(ROUND, R.drawable.primm_record, getString(R.string.PgRoundQuality), null));
        items.add(row(MEDIA, R.drawable.primm_timer, getString(R.string.PgVideoMedia), null));
        items.add(UItem.asShadow(null));
    }

    private void fillStreaks(ArrayList<UItem> items) {
        final boolean on = PrimmGramSettings.areStreaksEnabled();
        items.add(UItem.asSwitchNoIcon(STREAKS, getString(R.string.PrimmModStreaks)).setChecked(on));
        if (on) items.add(UItem.asSwitchNoIcon(COUNTERS, getString(R.string.PrimmModCounters)).setChecked(PrimmGramSettings.showStreakCounters()));
        items.add(on ? note(R.string.PgStreakShort, R.string.PrimmModStreaks, R.string.PrimmModStreakInfo) : UItem.asShadow(getString(R.string.PrimmModStreakOff)));
        items.add(row(WIDGET, R.drawable.primm_widget, getString(R.string.PgWidget), null));
        items.add(UItem.asShadow(getString(R.string.PgWidgetHint)));
    }

    private void fillBackground(ArrayList<UItem> items) {
        items.add(UItem.asSwitchNoIcon(KEEP, getString(R.string.PgBackground)).setChecked(KeepAlive.enabled()));
        items.add(row(BATTERY, R.drawable.settings_power, getString(R.string.PgBattery),
                getString(KeepAlive.batteryUnrestricted(getContext()) ? R.string.PgBatteryFree : R.string.PgBatteryLimited)));
        items.add(note(R.string.PgBackgroundShort, R.string.PgBackground, R.string.PgBackgroundInfo));
    }

    private static void appearanceChanged() {
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.primmAppearanceChanged);
    }

    @Override protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case NAME: presentFragment(new UserInfoActivity()); return;
            case ROUND: presentFragment(new RoundVideoSettingsActivity()); return;
            case MEDIA: presentFragment(new CameraEffectsActivity()); return;
            case WIDGET: StreakWidget.pin(this); return;
            case BATTERY: KeepAlive.openBatterySettings(getContext()); return;
            case KEEP: KeepAlive.setEnabled(!KeepAlive.enabled()); break;
            case SNOW: PrimmGramSettings.setSnowEnabled(!PrimmGramSettings.snowEnabled()); break;
            case SCROLL: PrimmGramSettings.setSmoothScrollEnabled(!PrimmGramSettings.isSmoothScrollEnabled()); break;
            case BRAND: PrimmGramSettings.setBrandTitleEnabled(!PrimmGramSettings.isBrandTitleEnabled()); break;
            case COUNTERS: PrimmGramSettings.setShowStreakCounters(!PrimmGramSettings.showStreakCounters()); break;
            case STREAKS: PrimmGramSettings.setStreaksEnabled(!PrimmGramSettings.areStreaksEnabled(), Streaks.now(currentAccount)); break;
            case NEWS:
                if (!getMessagesController().newsFeedAllowed() && !PrimmGramSettings.isNewsTabEnabled()) return;
                PrimmGramSettings.setNewsTabEnabled(!PrimmGramSettings.isNewsTabEnabled());
                break;
            default: return;
        }
        listView.adapter.update(true);
    }

    @Override public void onResume() {
        super.onResume();
        if (listView != null) listView.adapter.update(false);
    }

    @Override protected boolean onLongClick(UItem item, View view, int position, float x, float y) { return false; }
}

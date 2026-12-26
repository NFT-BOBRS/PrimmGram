/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import com.primmgram.KeepAlive;
import org.telegram.messenger.camera.CaptureSettings;
import static org.telegram.messenger.LocaleController.getString;

import android.view.View;
import android.os.Build;
import org.telegram.messenger.NotificationCenter;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.AppIconsSelectorCell;

import com.primmgram.PrimmGramSettings;
import com.primmgram.design.DesignEngine;
import com.primmgram.streak.Streaks;

import org.telegram.messenger.R;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;

/** PrimmGram controls shared by accounts on this device. */
public class ModSettingsActivity extends PrimmSettingsFragment {
    private static final int STYLE = 1, TITLE = 3, SCROLL = 4;
    private static final int BACKGROUND = 60, BATTERY = 61, PLUGINS = 62, TRICKS = 63, PET = 64, BANNER = 65;
    private static final int STREAKS = 5, COUNTERS = 6, NEWS = 7, SNOW = 8, SNOW_LEVEL = 10, TRAIL_LEVEL = 11, FONT = 20;
    private AppIconsSelectorCell icons;
    private Prism.PaletteCard paletteCard;
    private boolean fontsExpanded;
    private static final int FONT_PICKER = 9, MY_STYLE = 41;
    private static final int[] FONT_NAMES = {R.string.PrimmFontDefault, R.string.PrimmFontSerif,
            R.string.PrimmFontNarrow, R.string.PrimmFontMono, R.string.PgPixelFont};
    private static final String[] FAMILIES = {"sans-serif", "serif", "sans-serif-condensed", "monospace"};

    private CharSequence sample(int i) {
        android.text.SpannableString label = new android.text.SpannableString(getString(FONT_NAMES[i]));
        label.setSpan(i == 4 ? new org.telegram.ui.Components.TypefaceSpan(PixelArt.font(false))
                        : new android.text.style.TypefaceSpan(FAMILIES[i]), 0, label.length(),
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return label;
    }

    private void appearanceChanged() {
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.primmAppearanceChanged);
    }

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.PrimmModTitle);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (paletteCard == null || paletteCard.getContext() != getContext()) {
            paletteCard = new Prism.PaletteCard(getContext(), "PrimmGram", getString(R.string.PrimmModPalette));
            paletteCard.setOnClickListener(v -> presentFragment(new DesignSettingsActivity()));
        }
        paletteCard.invalidate();
        items.add(UItem.asCustomShadow(paletteCard, 116));
        items.add(UItem.asButton(PET, R.drawable.primm_paw, getString(R.string.PgPet), com.primmgram.pet.Pets.shown() ? com.primmgram.pet.Pets.name() : getString(R.string.PgPetNone)));
        items.add(UItem.asButton(BANNER, R.drawable.msg_photos, getString(R.string.PgBanner)));
        items.add(UItem.asButton(TRICKS, R.drawable.primm_tricks, getString(R.string.PgTricks), getString(R.string.PgTricksShort)));
        items.add(UItem.asButton(50, R.drawable.primm_studio, getString(R.string.PgStudio)));
        items.add(UItem.asButton(53, R.drawable.primm_ghost, getString(R.string.PgGhost)));
        items.add(UItem.asButton(PLUGINS, R.drawable.primm_widget, getString(R.string.PgPlugins)));
        items.add(UItem.asButton(51, R.drawable.primm_wrapped, getString(R.string.PgWrapped)));
        items.add(UItem.asShadow(getString(R.string.PgStudioInfo)));
        items.add(UItem.asHeader(getString(R.string.PrimmDesignTitle)));
        items.add(UItem.asButton(STYLE, R.drawable.primm_settings_design, getString(R.string.PrimmDesignSystem), StylePicker.currentName()));
        int font = Math.max(0, Math.min(FONT_NAMES.length - 1, PrimmGramSettings.chatFont()));
        items.add(UItem.asButton(FONT_PICKER, R.drawable.primm_font, getString(R.string.PrimmFont), sample(font)));
        if (fontsExpanded) {
            for (int i = 0; i < FONT_NAMES.length; i++) {
                items.add(UItem.asRadio(FONT + i, sample(i)).setChecked(font == i));
            }
        }
        items.add(UItem.asShadow(getString(fontsExpanded ? R.string.PrimmFontInfo : R.string.PrimmModScope)));

        items.add(UItem.asButton(MY_STYLE, R.drawable.primm_signature, getString(R.string.PrimmLabels)));
        items.add(UItem.asShadow(getString(R.string.PrimmLabelsHint)));

        items.add(UItem.asHeader(getString(R.string.PgCamera)));
        items.add(slider(54, null, new String[]{getString(R.string.PgCameraSafe), "30 FPS", "60 FPS"},
                CaptureSettings.requested(), CaptureSettings::set));
        items.add(UItem.asButton(56, R.drawable.primm_timer, getString(R.string.PgVideoMedia)));
        items.add(UItem.asButton(55, R.drawable.primm_record, getString(R.string.PgRoundQuality)));
        items.add(UItem.asShadow(getString(R.string.PgCameraInfo)));

        items.add(UItem.asHeader(getString(R.string.PrimmEffects)));
        UItem snow = UItem.asSwitchNoIcon(SNOW, getString(com.primmgram.design.Studio.Option.EFFECT.get() == 0 ? R.string.PrimmSnow : R.string.PgWeatherOn)).setChecked(PrimmGramSettings.snowEnabled());
        snow.hideDivider = true;
        items.add(snow);
        if (PrimmGramSettings.snowEnabled()) {
            items.add(slider(SNOW_LEVEL, null, new String[]{getString(R.string.PrimmSnowLight),
                    getString(R.string.PrimmSnowMedium), getString(R.string.PrimmSnowHeavy)},
                    PrimmGramSettings.snowDensity(), value -> {
                        if (PrimmGramSettings.snowDensity() != value) PrimmGramSettings.setSnowDensity(value);
                    }));
        }
        items.add(UItem.asShadow(getString(MotionPolicy.ambientMotionEnabled()
                ? R.string.PgWeatherInfo : R.string.PrimmModScrollPaused)));

        items.add(UItem.asHeader(getString(R.string.PrimmModIcons)));
        if (icons == null || icons.getContext() != getContext()) {
            icons = new AppIconsSelectorCell(getContext(), this, currentAccount, true);
        }
        items.add(UItem.asCustom(icons, 110));
        items.add(UItem.asShadow(getString(R.string.PrimmModIconsHint)));

        items.add(UItem.asHeader(getString(R.string.PrimmModList)));
        items.add(UItem.asSwitchNoIcon(TITLE, getString(R.string.PrimmModBrand)).setChecked(PrimmGramSettings.isBrandTitleEnabled()));
        items.add(UItem.asSwitchNoIcon(SCROLL, getString(R.string.PrimmModScroll)).setChecked(PrimmGramSettings.isSmoothScrollEnabled()));
        items.add(UItem.asShadow(getString(R.string.PrimmModScrollInfo)));

        if (Build.VERSION.SDK_INT >= 31) {
            items.add(UItem.asHeader(getString(R.string.PrimmTrail)));
            items.add(slider(TRAIL_LEVEL, null, new String[]{getString(R.string.PrimmTrailOff), getString(R.string.PrimmTrailLow),
                    getString(R.string.PrimmTrailMid), getString(R.string.PrimmTrailHigh)}, PrimmGramSettings.trailStrength(),
                    value -> {
                        if (PrimmGramSettings.trailStrength() != value) {
                            PrimmGramSettings.setTrailStrength(value);
                            appearanceChanged();
                        }
                    }));
            items.add(UItem.asShadow(getString(R.string.PrimmTrailInfo)));
        }

        items.add(UItem.asButton(52, R.drawable.primm_widget, getString(R.string.PgWidget)));
        items.add(UItem.asShadow(getString(R.string.PgWidgetHint)));
        items.add(UItem.asHeader(getString(R.string.PrimmModPrivate)));
        items.add(UItem.asSwitchNoIcon(STREAKS, getString(R.string.PrimmModStreaks)).setChecked(PrimmGramSettings.areStreaksEnabled()));
        if (PrimmGramSettings.areStreaksEnabled()) {
            items.add(UItem.asSwitchNoIcon(COUNTERS, getString(R.string.PrimmModCounters)).setChecked(PrimmGramSettings.showStreakCounters()));
        }
        items.add(UItem.asShadow(getString(PrimmGramSettings.areStreaksEnabled()
                ? R.string.PrimmModStreakInfo : R.string.PrimmModStreakOff)));

        final boolean available = getMessagesController().newsFeedAllowed();
        final boolean news = PrimmGramSettings.isNewsTabEnabled();
        items.add(UItem.asHeader(getString(R.string.PrimmModTabs)));
        items.add(UItem.asSwitchNoIcon(NEWS, getString(R.string.PrimmModNews)).setChecked(news).setEnabled(available || news));
        items.add(UItem.asShadow(getString(available ? R.string.PrimmModNewsInfo : R.string.PrimmModNewsUnavailable)));

        if (!KeepAlive.hasPush()) {
            items.add(UItem.asHeader(getString(R.string.PgBackgroundHeader)));
            items.add(UItem.asSwitchNoIcon(BACKGROUND, getString(R.string.PgBackground)).setChecked(KeepAlive.enabled()));
            items.add(UItem.asButton(BATTERY, getString(R.string.PgBattery), getString(
                    KeepAlive.batteryUnrestricted(getContext()) ? R.string.PgBatteryFree : R.string.PgBatteryLimited)));
            items.add(UItem.asShadow(getString(R.string.PgBackgroundInfo)));
        }

        items.add(UItem.asHeader(getString(R.string.PgSupport)));
        items.add(UItem.asButton(58, R.drawable.primm_health, getString(R.string.PgCrashLog)));
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case BANNER: presentFragment(new com.primmgram.banner.BannerActivity()); return;
            case PET: presentFragment(new com.primmgram.pet.PetActivity()); return;
            case TRICKS: presentFragment(new TricksActivity(currentAccount)); return;
            case PLUGINS: presentFragment(new com.primmgram.plugins.PluginsActivity()); return;
            case 56: presentFragment(new CameraEffectsActivity()); return;
            case BATTERY: KeepAlive.openBatterySettings(getContext()); return;
            case BACKGROUND: KeepAlive.setEnabled(!KeepAlive.enabled()); break;
            case 58: com.primmgram.LocalDiagnostics.show(this); return;
            case 55: presentFragment(new org.telegram.ui.RoundVideoSettingsActivity()); return;
            case 53: presentFragment(new GhostSettingsActivity(currentAccount)); return;
            case 52: StreakWidget.pin(this); return;
            case 50: presentFragment(new StudioActivity()); return;
            case 51: presentFragment(new WrappedActivity()); return;
            case STYLE:
                presentFragment(new DesignSettingsActivity());
                return;
            case TITLE:
                PrimmGramSettings.setBrandTitleEnabled(!PrimmGramSettings.isBrandTitleEnabled());
                break;
            case FONT_PICKER:
                fontsExpanded = !fontsExpanded;
                break;
            case FONT: case FONT + 1: case FONT + 2: case FONT + 3: case FONT + 4:
                fontsExpanded = false;
                if (item.id - FONT == PrimmGramSettings.chatFont()) break;
                PrimmGramSettings.setChatFont(item.id - FONT);
                Theme.applyPrimmChatFont();
                appearanceChanged();
                DesignEngine.invalidate();
                break;
            case SNOW:
                PrimmGramSettings.setSnowEnabled(!PrimmGramSettings.snowEnabled());
                break;
            case SCROLL:
                PrimmGramSettings.setSmoothScrollEnabled(!PrimmGramSettings.isSmoothScrollEnabled());
                break;
            case MY_STYLE:
                presentFragment(new org.telegram.ui.UserInfoActivity());
                return;
            case STREAKS:
                PrimmGramSettings.setStreaksEnabled(!PrimmGramSettings.areStreaksEnabled(), Streaks.now(currentAccount));
                break;
            case COUNTERS:
                PrimmGramSettings.setShowStreakCounters(!PrimmGramSettings.showStreakCounters());
                break;
            case NEWS:
                if (getMessagesController().newsFeedAllowed() || PrimmGramSettings.isNewsTabEnabled()) {
                    PrimmGramSettings.setNewsTabEnabled(!PrimmGramSettings.isNewsTabEnabled());
                }
                break;
            default:
                return;
        }
        if (listView != null) listView.adapter.update(true);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listView != null) listView.adapter.update(false);
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}

/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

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
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/** PrimmGram controls shared by accounts on this device. */
public class ModSettingsActivity extends UniversalFragment {
    private static final int MATERIAL = 1, TITLE = 3, SCROLL = 4;
    private static final int STREAKS = 5, COUNTERS = 6, NEWS = 7, SNOW = 8, FONT = 20;
    private AppIconsSelectorCell icons;
    private Prism.PaletteCard paletteCard;
    private boolean fontsExpanded;
    private static final int FONT_PICKER = 9, COLORS = 41, BADGES = 42;
    private static final int[] FONT_NAMES = {R.string.PrimmFontDefault, R.string.PrimmFontSerif,
            R.string.PrimmFontNarrow, R.string.PrimmFontMono};
    private static final String[] FAMILIES = {"sans-serif", "serif", "sans-serif-condensed", "monospace"};

    private CharSequence sample(int i) {
        android.text.SpannableString label = new android.text.SpannableString(getString(FONT_NAMES[i]));
        label.setSpan(new android.text.style.TypefaceSpan(FAMILIES[i]), 0, label.length(),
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
        if (DesignEngine.isMaterial()) {
            if (paletteCard == null || paletteCard.getContext() != getContext()) {
                paletteCard = new Prism.PaletteCard(getContext(), getString(R.string.PrimmModPalette));
                paletteCard.setOnClickListener(v -> presentFragment(new DesignSettingsActivity()));
            }
            paletteCard.invalidate();
            items.add(UItem.asCustom(paletteCard, 120));
        }
        items.add(UItem.asHeader(getString(R.string.PrimmDesignTitle)));
        items.add(UItem.asSwitchNoIcon(MATERIAL, getString(R.string.PrimmMaterial)).setChecked(DesignEngine.isMaterial()));
        int font = Math.max(0, Math.min(FONT_NAMES.length - 1, PrimmGramSettings.chatFont()));
        items.add(UItem.asButton(FONT_PICKER, getString(R.string.PrimmFont), sample(font)));
        if (fontsExpanded) {
            for (int i = 0; i < FONT_NAMES.length; i++) {
                items.add(UItem.asRadio(FONT + i, sample(i)).setChecked(font == i));
            }
        }
        items.add(UItem.asShadow(getString(fontsExpanded ? R.string.PrimmFontInfo : R.string.PrimmModScope)));

        items.add(UItem.asHeader(getString(R.string.PrimmEffects)));
        items.add(UItem.asSwitchNoIcon(SNOW, getString(R.string.PrimmSnow)).setChecked(PrimmGramSettings.snowEnabled()));
        if (PrimmGramSettings.snowEnabled()) {
            items.add(UItem.asSlideView(new String[]{getString(R.string.PrimmSnowLight),
                    getString(R.string.PrimmSnowMedium), getString(R.string.PrimmSnowHeavy)},
                    PrimmGramSettings.snowDensity(), value -> {
                        if (PrimmGramSettings.snowDensity() != value) PrimmGramSettings.setSnowDensity(value);
                    }).setId(10));
        }
        items.add(UItem.asShadow(getString(MotionPolicy.ambientMotionEnabled()
                ? R.string.PrimmSnowHint : R.string.PrimmModScrollPaused)));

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
            items.add(UItem.asSlideView(new String[]{getString(R.string.PrimmTrailOff), getString(R.string.PrimmTrailLow),
                    getString(R.string.PrimmTrailMid), getString(R.string.PrimmTrailHigh)}, PrimmGramSettings.trailStrength(),
                    value -> {
                        if (PrimmGramSettings.trailStrength() != value) {
                            PrimmGramSettings.setTrailStrength(value);
                            appearanceChanged();
                        }
                    }));
            items.add(UItem.asShadow(getString(R.string.PrimmTrailInfo)));
        }

        items.add(UItem.asHeader(getString(R.string.PrimmLabels)));
        items.add(UItem.asSwitchNoIcon(COLORS, getString(R.string.PrimmColorsNames)).setChecked(PrimmGramSettings.coloredNames()));
        items.add(UItem.asSwitchNoIcon(BADGES, getString(R.string.PrimmLabelsShow)).setChecked(PrimmGramSettings.chatBadges()));
        items.add(UItem.asShadow(getString(R.string.PrimmLabelsHint)));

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
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case MATERIAL:
                DesignEngine.setMaterialEnabled(!DesignEngine.isMaterial());
                break;
            case TITLE:
                PrimmGramSettings.setBrandTitleEnabled(!PrimmGramSettings.isBrandTitleEnabled());
                break;
            case FONT_PICKER:
                fontsExpanded = !fontsExpanded;
                break;
            case FONT: case FONT + 1: case FONT + 2: case FONT + 3:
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
            case COLORS:
                PrimmGramSettings.setColoredNames(!PrimmGramSettings.coloredNames());
                break;
            case BADGES:
                PrimmGramSettings.setChatBadges(!PrimmGramSettings.chatBadges());
                break;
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

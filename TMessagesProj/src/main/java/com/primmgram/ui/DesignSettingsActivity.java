/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import com.primmgram.design.DesignEngine;
import com.primmgram.design.DesignSettings;
import com.primmgram.design.DesignSystem;

import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;
import org.telegram.ui.ThemeActivity;

import java.util.ArrayList;

/**
 * Settings, Appearance: light, dark or system theme, and where the Material colours come from.
 * Every option applies at once and is kept on this device only.
 */
public class DesignSettingsActivity extends UniversalFragment implements NotificationCenter.NotificationCenterDelegate {

    private static final int ID_MATERIAL = 30, ID_GLASS = 31, ID_CLASSIC = 32, ID_GLASS_LEVEL = 33;
    private static final int ID_LIGHT = 1, ID_DARK = 2, ID_SYSTEM = 3, ID_SCHEDULED = 4;
    private static final int ID_DYNAMIC = 10, ID_PRIMMGRAM = 11, ID_CUSTOM = 12, ID_THEME = 13, ID_SWATCHES = 14;
    private static final int ID_CHAT_THEMES = 20;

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
        items.add(UItem.asHeader(getString(R.string.PrimmDesignSystem)));
        items.add(UItem.asRadio(ID_MATERIAL, getString(R.string.PrimmMaterial)).setChecked(DesignEngine.system() == DesignSystem.MATERIAL3_EXPRESSIVE));
        items.add(UItem.asRadio(ID_GLASS, getString(R.string.PrimmGlass)).setChecked(DesignEngine.isGlass()));
        items.add(UItem.asRadio(ID_CLASSIC, getString(R.string.PrimmClassic)).setChecked(DesignEngine.system() == DesignSystem.CLASSIC));
        if (DesignEngine.isGlass()) {
            items.add(UItem.asHeader(getString(R.string.PrimmGlassTransparency)));
            items.add(UItem.asSlideView(new String[]{getString(R.string.PrimmGlassLow),
                    getString(R.string.PrimmGlassMedium), getString(R.string.PrimmGlassHigh)},
                    DesignEngine.glassLevel(), DesignEngine::setGlassLevel).setId(ID_GLASS_LEVEL));
        }
        items.add(UItem.asShadow(DesignEngine.isGlass() ? getString(R.string.PrimmGlassInfo) : null));

        final int mode = ThemeMode.current();
        items.add(UItem.asHeader(getString(R.string.PrimmThemeMode)));
        items.add(UItem.asRadio(ID_LIGHT, getString(R.string.PrimmThemeLight)).setChecked(mode == ThemeMode.LIGHT));
        items.add(UItem.asRadio(ID_DARK, getString(R.string.PrimmThemeDark)).setChecked(mode == ThemeMode.DARK));
        if (ThemeMode.isSystemSupported()) {
            items.add(UItem.asRadio(ID_SYSTEM, getString(R.string.PrimmThemeSystem)).setChecked(mode == ThemeMode.SYSTEM));
        }
        if (mode == ThemeMode.SCHEDULED) {
            // Telegram's scheduled or brightness-based night mode is on: shown, and editable in its own screen
            items.add(UItem.asRadio(ID_SCHEDULED, getString(R.string.PrimmThemeScheduled)).setChecked(true));
        }
        items.add(UItem.asShadow(null));

        if (DesignEngine.isMaterial()) addMaterialColors(items);
        if (!DesignEngine.isGlass()) {
            items.add(UItem.asButton(ID_CHAT_THEMES, R.drawable.msg_palette, getString(R.string.PrimmChatThemes)));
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

    private void addMaterialColors(ArrayList<UItem> items) {
        final DesignSettings.ColorSource source = DesignSettings.colorSource();
        items.add(UItem.asHeader(getString(R.string.PrimmColors)));
        if (DesignSettings.isDynamicColorSupported()) {
            items.add(UItem.asRadio(ID_DYNAMIC, getString(R.string.PrimmColorDynamic)).setChecked(source == DesignSettings.ColorSource.DYNAMIC));
        }
        items.add(UItem.asRadio(ID_PRIMMGRAM, getString(R.string.PrimmColorPrimmGram)).setChecked(source == DesignSettings.ColorSource.PRIMMGRAM));
        items.add(UItem.asRadio(ID_CUSTOM, getString(R.string.PrimmColorCustom)).setChecked(source == DesignSettings.ColorSource.CUSTOM));
        if (swatches == null) {
            swatches = new ColorSwatchesView(getContext(), seed -> DesignEngine.setColorSource(DesignSettings.ColorSource.CUSTOM, seed));
        }
        swatches.setSelectedSeed(source == DesignSettings.ColorSource.CUSTOM ? DesignSettings.customSeed() : 0, true);
        items.add(UItem.asCustom(swatches, 64).setId(ID_SWATCHES));
        items.add(UItem.asRadio(ID_THEME, getString(R.string.PrimmColorTheme)).setChecked(source == DesignSettings.ColorSource.THEME));
        items.add(UItem.asShadow(getString(R.string.PrimmColorsInfo)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_CLASSIC:
                DesignEngine.setDesignSystem(DesignSystem.CLASSIC);
                break;
            case ID_MATERIAL:
                DesignEngine.setDesignSystem(DesignSystem.MATERIAL3_EXPRESSIVE);
                break;
            case ID_GLASS:
                DesignEngine.setDesignSystem(DesignSystem.LIQUID_GLASS);
                break;
            case ID_LIGHT:
                ThemeMode.set(ThemeMode.LIGHT);
                break;
            case ID_DARK:
                ThemeMode.set(ThemeMode.DARK);
                break;
            case ID_SYSTEM:
                ThemeMode.set(ThemeMode.SYSTEM);
                break;
            case ID_SCHEDULED:
                presentFragment(new ThemeActivity(ThemeActivity.THEME_TYPE_NIGHT));
                return;
            case ID_DYNAMIC:
                DesignEngine.setColorSource(DesignSettings.ColorSource.DYNAMIC, DesignSettings.customSeed());
                break;
            case ID_PRIMMGRAM:
                DesignEngine.setColorSource(DesignSettings.ColorSource.PRIMMGRAM, DesignSettings.customSeed());
                break;
            case ID_CUSTOM:
                DesignEngine.setColorSource(DesignSettings.ColorSource.CUSTOM, DesignSettings.customSeed());
                break;
            case ID_THEME:
                DesignEngine.setColorSource(DesignSettings.ColorSource.THEME, DesignSettings.customSeed());
                break;
            case ID_CHAT_THEMES:
                presentFragment(new ThemeActivity(ThemeActivity.THEME_TYPE_BASIC));
                return;
            default:
                return;
        }
        if (listView != null) {
            listView.adapter.update(true);
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}

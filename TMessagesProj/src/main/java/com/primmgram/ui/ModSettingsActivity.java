/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.os.Build;
import android.view.View;

import com.primmgram.PrimmGramSettings;
import com.primmgram.design.DesignEngine;
import com.primmgram.streak.Streaks;

import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/** PrimmGram controls shared by accounts on this device. */
public class ModSettingsActivity extends UniversalFragment {
    private static final int MATERIAL = 1, APPEARANCE = 2, TITLE = 3, BLUR = 4;
    private static final int STREAKS = 5, COUNTERS = 6, NEWS = 7;

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.PrimmModTitle);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(getString(R.string.PrimmDesignTitle)));
        items.add(UItem.asSwitchNoIcon(MATERIAL, getString(R.string.PrimmMaterial)).setChecked(DesignEngine.isMaterial()));
        if (DesignEngine.isMaterial()) {
            items.add(UItem.asButton(APPEARANCE, R.drawable.msg_palette, getString(R.string.PrimmModPalette)));
        }
        items.add(UItem.asShadow(getString(R.string.PrimmModScope)));

        items.add(UItem.asHeader(getString(R.string.PrimmModList)));
        items.add(UItem.asSwitchNoIcon(TITLE, getString(R.string.PrimmModBrand)).setChecked(PrimmGramSettings.isBrandTitleEnabled()));
        items.add(UItem.asSwitchNoIcon(BLUR, getString(R.string.PrimmModBlur)).setChecked(PrimmGramSettings.isScrollBlurEnabled()));
        int hint = R.string.PrimmModBlurInfo;
        if (Build.VERSION.SDK_INT < 31) {
            hint = R.string.PrimmModBlurLegacy;
        } else if (!SharedConfig.chatBlurEnabled() || !MotionPolicy.ambientMotionEnabled()) {
            hint = R.string.PrimmModBlurPaused;
        }
        items.add(UItem.asShadow(getString(hint)));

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
            case APPEARANCE:
                if (DesignEngine.isMaterial()) presentFragment(new DesignSettingsActivity());
                return;
            case TITLE:
                PrimmGramSettings.setBrandTitleEnabled(!PrimmGramSettings.isBrandTitleEnabled());
                break;
            case BLUR:
                PrimmGramSettings.setScrollBlurEnabled(!PrimmGramSettings.isScrollBlurEnabled());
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

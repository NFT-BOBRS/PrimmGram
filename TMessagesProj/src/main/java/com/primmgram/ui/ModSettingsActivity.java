/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import com.primmgram.KeepAlive;
import com.primmgram.LocalDiagnostics;
import com.primmgram.banner.BannerActivity;
import com.primmgram.hidden.HiddenChatsActivity;
import com.primmgram.pet.PetActivity;
import com.primmgram.pet.Pets;
import com.primmgram.plugins.Plugins.Plugin;
import com.primmgram.plugins.Plugins;
import com.primmgram.plugins.PluginsActivity;

import org.telegram.messenger.R;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;

/** The mod's front page: its features as tiles, and everything else in a few sections. */
public class ModSettingsActivity extends PrimmSettingsFragment {
    private static final int STYLE = 1, FONT = 2, EFFECTS = 3, LIST = 4, CAMERA = 5, STREAKS = 6, BACKGROUND = 7, CRASHES = 8, MESSAGES = 9, FILTER = 10, HIDDEN = 11, CLEAN = 12;
    private Luxe.Card card;
    private FeatureGrid grid;
    private FeatureGrid.Tile pet, banner, plugins;

    @Override protected CharSequence getTitle() { return getString(R.string.PrimmModTitle); }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (card == null || card.getContext() != getContext()) build();
        card.setLabel(StylePicker.currentName());
        pet.setSubtitle(Pets.shown() ? formatString(R.string.PgPetTitle, Pets.name(), Pets.life().level()) : getString(R.string.PgFeaturePet));
        int on = 0;
        for (Plugin plugin : Plugins.all()) if (plugin.enabled()) on++;
        plugins.setSubtitle(formatString(R.string.PgFeaturePluginsInfo, on));
        items.add(UItem.asCustomShadow(card, 164).setId(20));
        items.add(UItem.asCustomShadow(grid, FeatureGrid.height()).setId(21));

        items.add(UItem.asHeader(getString(R.string.PgLook)));
        items.add(row(STYLE, R.drawable.primm_settings_design, getString(R.string.PrimmDesignTitle), getString(R.string.PgTheme)));
        items.add(row(FONT, R.drawable.primm_font, getString(R.string.PgFontIcon), getString(R.string.PgFontIconInfo)));
        items.add(row(EFFECTS, R.drawable.primm_sparkle, getString(R.string.PgEffectsPage), getString(R.string.PgEffectsPageInfo)));
        items.add(row(LIST, R.drawable.primm_list, getString(R.string.PgListPage), getString(R.string.PgListPageInfo)));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.PgTalk)));
        items.add(row(MESSAGES, R.drawable.primm_repeat, getString(R.string.PgMessagesPage), getString(R.string.PgMessagesPageInfo)));
        items.add(row(FILTER, R.drawable.primm_filter, getString(R.string.PgFilterPage), getString(R.string.PgFilterPageInfo)));
        items.add(row(CAMERA, R.drawable.primm_record, getString(R.string.PgCameraPage), getString(R.string.PgCameraPageInfo)));
        items.add(row(STREAKS, R.drawable.primm_flame, getString(R.string.PrimmModStreaks), getString(R.string.PgStreaksPageInfo)));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.PgPrivacy)));
        items.add(row(HIDDEN, R.drawable.primm_lock, getString(R.string.PgHidden), getString(R.string.PgHiddenTile)));
        items.add(row(CLEAN, R.drawable.primm_clean, getString(R.string.PgCleanPage), getString(R.string.PgCleanPageInfo)));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.PgApp)));
        if (!KeepAlive.hasPush()) {
            items.add(row(BACKGROUND, R.drawable.primm_link, getString(R.string.PgBackgroundPage), getString(R.string.PgBattery) + ": "
                    + getString(KeepAlive.batteryUnrestricted(getContext()) ? R.string.PgBatteryFree : R.string.PgBatteryLimited).toLowerCase()));
        }
        items.add(row(CRASHES, R.drawable.primm_health, getString(R.string.PgCrashLog), getString(R.string.PgCrashInfo)));
        items.add(UItem.asShadow(getString(R.string.PrimmModScope)));
    }

    private void build() {
        card = new Luxe.Card(getContext(), "PrimmGram", StylePicker.currentName(), org.telegram.messenger.BuildVars.BUILD_VERSION_STRING);
        card.setOnClickListener(v -> presentFragment(new DesignSettingsActivity()));
        grid = new FeatureGrid(getContext());
        pet = grid.add(FeatureGrid.Art.PET, R.drawable.primm_paw, getString(R.string.PgPet), "", () -> presentFragment(new PetActivity()));
        banner = grid.add(FeatureGrid.Art.BANNER, R.drawable.msg_photos, getString(R.string.PgBanner), getString(R.string.PgFeatureBanner),
                () -> presentFragment(new BannerActivity()));
        grid.add(FeatureGrid.Art.SIGN, R.drawable.primm_tricks, getString(R.string.PgTricks), getString(R.string.PgFeatureTricksInfo),
                () -> presentFragment(new TricksActivity(currentAccount)));
        grid.add(FeatureGrid.Art.SIGN, R.drawable.primm_studio, getString(R.string.PgFeatureStudio), getString(R.string.PgFeatureStudioInfo),
                () -> presentFragment(new StudioActivity()));
        grid.add(FeatureGrid.Art.SIGN, R.drawable.primm_ghost, getString(R.string.PgFeatureGhost), getString(R.string.PgFeatureGhostInfo),
                () -> presentFragment(new GhostSettingsActivity(currentAccount)));
        plugins = grid.add(FeatureGrid.Art.SIGN, R.drawable.primm_widget, getString(R.string.PgPlugins), "", () -> presentFragment(new PluginsActivity()));
        grid.add(FeatureGrid.Art.SIGN, R.drawable.primm_wrapped, getString(R.string.PgFeatureWrapped), getString(R.string.PgFeatureWrappedInfo),
                () -> presentFragment(new WrappedActivity()));
        refreshPictures();
    }

    private void refreshPictures() {
        final long me = getUserConfig().getClientUserId();
        pet.refresh(me);
        banner.refresh(me);
    }

    @Override protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case STYLE: presentFragment(new DesignSettingsActivity()); break;
            case FONT: open(ModPageActivity.Page.FONT); break;
            case EFFECTS: open(ModPageActivity.Page.EFFECTS); break;
            case LIST: open(ModPageActivity.Page.LIST); break;
            case CAMERA: open(ModPageActivity.Page.CAMERA); break;
            case STREAKS: open(ModPageActivity.Page.STREAKS); break;
            case BACKGROUND: open(ModPageActivity.Page.BACKGROUND); break;
            case MESSAGES: open(ModPageActivity.Page.MESSAGES); break;
            case FILTER: open(ModPageActivity.Page.FILTER); break;
            case CLEAN: open(ModPageActivity.Page.CLEAN); break;
            case HIDDEN: presentFragment(new HiddenChatsActivity(currentAccount)); break;
            case CRASHES: LocalDiagnostics.show(this); break;
        }
    }

    private void open(ModPageActivity.Page page) {
        presentFragment(new ModPageActivity(page));
    }

    @Override public void onResume() {
        super.onResume();
        if (listView == null) return;
        if (pet != null) refreshPictures();
        listView.adapter.update(false);
    }

    @Override protected boolean onLongClick(UItem item, View view, int position, float x, float y) { return false; }
}

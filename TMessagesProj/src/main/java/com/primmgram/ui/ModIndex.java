/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.os.Build;

import com.primmgram.KeepAlive;
import com.primmgram.awards.AwardsActivity;
import com.primmgram.banner.BannerActivity;
import com.primmgram.design.DesignEngine;
import com.primmgram.hidden.HiddenChatsActivity;
import com.primmgram.pet.PetActivity;
import com.primmgram.plugins.PluginsActivity;
import com.primmgram.ui.ModPageActivity.Page;
import com.primmgram.year.YearActivity;

import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.RoundVideoSettingsActivity;
import org.telegram.ui.UserInfoActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Every setting of the mod with the screen it is on, for the search. */
final class ModIndex {
    static final class Entry {
        final String title, place;
        final int icon;
        final Utilities.CallbackReturn<Integer, BaseFragment> screen;
        private final String text;

        Entry(int icon, int title, int place, Utilities.CallbackReturn<Integer, BaseFragment> screen, int... words) {
            this.icon = icon;
            this.title = getString(title);
            this.place = place == 0 ? null : getString(place);
            this.screen = screen;
            final StringBuilder all = new StringBuilder(this.title);
            if (place != 0) all.append(' ').append(this.place);
            for (int word : words) all.append(' ').append(getString(word));
            text = clean(all.toString());
        }
    }

    private final List<Entry> entries = new ArrayList<>();

    private void add(int icon, int title, int place, Utilities.CallbackReturn<Integer, BaseFragment> screen, int... words) {
        entries.add(new Entry(icon, title, place, screen, words));
    }

    private void page(Page page, int icon, int title, int... words) {
        add(icon, title, page.title, account -> new ModPageActivity(page), words);
    }

    ModIndex() {
        final Utilities.CallbackReturn<Integer, BaseFragment> design = account -> new DesignSettingsActivity(), studio = account -> new StudioActivity(),
                ghost = GhostSettingsActivity::new, tricks = TricksActivity::new, hidden = HiddenChatsActivity::new, pet = account -> new PetActivity();
        add(R.drawable.primm_settings_design, R.string.PrimmDesignSystem, R.string.PrimmDesignTitle, design, R.string.PrimmMaterial, R.string.PrimmGlass, R.string.PgPixel, R.string.PrimmClassic, R.string.PgNothingInfo, R.string.PgWater, R.string.PgWaterInfo);
        add(R.drawable.primm_settings_design, R.string.PrimmThemeMode, R.string.PrimmDesignTitle, design, R.string.PrimmThemeLight, R.string.PrimmThemeDark);
        if (DesignEngine.isMaterial()) add(R.drawable.primm_settings_design, R.string.PrimmColors, R.string.PrimmDesignTitle, design, R.string.PgColorSignature, R.string.PgColorViolet);
        if (DesignEngine.isWater()) add(R.drawable.primm_settings_design, R.string.PgWaves, R.string.PrimmDesignTitle, design, R.string.PgWavesList, R.string.PgWavesInfo);
        if (DesignEngine.isGlass()) add(R.drawable.primm_settings_design, R.string.PrimmGlassTransparency, R.string.PrimmDesignTitle, design);
        add(R.drawable.primm_studio, R.string.PgFeatureStudio, 0, studio, R.string.PgFeatureStudioInfo, R.string.PgStudioForms, R.string.PgStudioScene, R.string.PgStudioGestures);
        add(R.drawable.primm_studio, R.string.PgFormTitle, R.string.PgFeatureStudio, account -> new AvatarFormsActivity(), R.string.PgAvatars, R.string.PgFormNames, R.string.PgSquareness);
        add(R.drawable.primm_tricks, R.string.PgSetup, 0, account -> new FirstRunActivity(), R.string.PgSetupInfo);
        page(Page.FONT, R.drawable.primm_font, R.string.PrimmFont);
        page(Page.FONT, R.drawable.primm_font, R.string.PrimmModIcons);
        add(R.drawable.primm_signature, R.string.PrimmLabels, R.string.PgFontIcon, account -> new UserInfoActivity(), R.string.PrimmLabelsHint);
        page(Page.EFFECTS, R.drawable.primm_sparkle, R.string.PgWeather, R.string.PrimmSnow, R.string.PgWeatherOn);
        page(Page.EFFECTS, R.drawable.primm_sparkle, R.string.PrimmModScroll, R.string.PrimmModScrollInfo);
        if (Build.VERSION.SDK_INT >= 31) page(Page.EFFECTS, R.drawable.primm_sparkle, R.string.PrimmTrail, R.string.PrimmTrailInfo);
        page(Page.LIST, R.drawable.primm_list, R.string.PrimmModBrand);
        page(Page.LIST, R.drawable.primm_list, R.string.PrimmModNews, R.string.PrimmModTabs);
        page(Page.MESSAGES, R.drawable.primm_repeat, R.string.PgRepeat, R.string.PgMenuHeader);
        page(Page.MESSAGES, R.drawable.primm_plain, R.string.PgPlainForward, R.string.PgMenuHeader);
        page(Page.MESSAGES, R.drawable.primm_repeat, R.string.PgDetails, R.string.PgMenuHeader, R.string.PgDetailsId, R.string.PgDetailsSize);
        page(Page.MESSAGES, R.drawable.primm_shield, R.string.PgGuardHeader, R.string.PgGuardCall, R.string.PgGuardVoice, R.string.PgGuardSticker, R.string.PgGuardNote);
        page(Page.FILTER, R.drawable.primm_filter, R.string.PgFilterAds, R.string.PgFilterAdsInfo);
        page(Page.FILTER, R.drawable.primm_filter, R.string.PgFilterWords, R.string.PgFilterAdd, R.string.PgFilterPageInfo);
        page(Page.CAMERA, R.drawable.primm_record, R.string.PgCamera, R.string.PgCameraShort);
        add(R.drawable.primm_record, R.string.PgRoundQuality, R.string.PgCameraPage, account -> new RoundVideoSettingsActivity());
        add(R.drawable.primm_record, R.string.PgRoundShapes, R.string.PgRoundQuality, account -> new RoundVideoSettingsActivity(), R.string.PgRoundTwoCameras);
        add(R.drawable.primm_timer, R.string.PgVideoMedia, R.string.PgCameraPage, account -> new CameraEffectsActivity());
        page(Page.STREAKS, R.drawable.primm_flame, R.string.PrimmModCounters, R.string.PgStreakShort);
        page(Page.STREAKS, R.drawable.primm_widget, R.string.PgWidget, R.string.PgWidgetHint);
        add(R.drawable.primm_ghost, R.string.PgGhostOnline, R.string.PgGhost, ghost, R.string.PgGhostOnlineShort);
        add(R.drawable.primm_ghost, R.string.PgGhostRead, R.string.PgGhost, ghost, R.string.PgGhostReadShort);
        add(R.drawable.primm_ghost, R.string.PgGhostKeep, R.string.PgGhost, ghost, R.string.PgGhostKeepShort);
        add(R.drawable.primm_lock, R.string.PgHidden, R.string.PgPrivacy, hidden, R.string.PgHiddenNote, R.string.PgHiddenFinger, R.string.PgHiddenChange, R.string.PgHideChat);
        page(Page.CLEAN, R.drawable.primm_clean, R.string.PgCleanStories);
        page(Page.CLEAN, R.drawable.primm_clean, R.string.PgCleanPhone);
        add(R.drawable.primm_tricks, R.string.PgLive, R.string.PgTricks, tricks);
        add(R.drawable.primm_tricks, R.string.PgCipher, R.string.PgTricks, tricks);
        add(R.drawable.primm_tricks, R.string.PgVoice, R.string.PgTricks, tricks);
        add(R.drawable.primm_paw, R.string.PgPet, 0, pet, R.string.PgPetShown, R.string.PgPetName, R.string.PgPetSize);
        add(R.drawable.primm_paw, R.string.PgWearHats, R.string.PgPet, pet, R.string.PgWearCap, R.string.PgWearCrown, R.string.PgWearCylinder);
        add(R.drawable.primm_paw, R.string.PgWearGlasses, R.string.PgPet, pet, R.string.PgWearEyes);
        add(R.drawable.msg_photos, R.string.PgBanner, 0, account -> new BannerActivity(), R.string.PgFeatureBanner);
        add(R.drawable.primm_medal, R.string.PgAwards, 0, AwardsActivity::new);
        add(R.drawable.primm_year, R.string.PgYear, 0, account -> new YearActivity(), R.string.PgYearTile);
        add(R.drawable.primm_wrapped, R.string.PgWrapped, 0, account -> new WrappedActivity());
        add(R.drawable.primm_widget, R.string.PgPlugins, 0, account -> new PluginsActivity());
        if (!KeepAlive.hasPush()) {
            page(Page.BACKGROUND, R.drawable.primm_link, R.string.PgBackground);
            page(Page.BACKGROUND, R.drawable.settings_power, R.string.PgBattery);
        }
    }

    static String clean(String text) {
        return text.toLowerCase(Locale.ROOT).replace('ё', 'е').trim();
    }

    /** Every word asked for has to be the beginning of some word. Matches in the title come first. */
    List<Entry> find(String query) {
        final String[] words = clean(query).split("\\s+");
        final List<Entry> titles = new ArrayList<>(), rest = new ArrayList<>();
        for (Entry entry : entries) {
            if (matches(clean(entry.title), words)) titles.add(entry);
            else if (matches(entry.text, words)) rest.add(entry);
        }
        titles.addAll(rest);
        return titles;
    }

    static boolean matches(String text, String[] words) {
        for (String word : words) {
            boolean found = false;
            for (int at = text.indexOf(word); at >= 0 && !found; at = text.indexOf(word, at + 1)) {
                found = at == 0 || !Character.isLetterOrDigit(text.charAt(at - 1));
            }
            if (!found) return false;
        }
        return true;
    }
}

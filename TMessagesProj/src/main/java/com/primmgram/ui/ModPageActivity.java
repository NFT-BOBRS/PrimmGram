/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.ui;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Build;
import android.text.InputFilter;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import com.primmgram.FilterWords;
import com.primmgram.Guard;
import com.primmgram.KeepAlive;
import com.primmgram.MessageFilter;
import com.primmgram.PrimmGramSettings;
import com.primmgram.PrimmGramSettings.MessageItem;
import com.primmgram.design.DesignEngine;
import com.primmgram.design.Studio;
import com.primmgram.streak.Streaks;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.camera.CaptureSettings;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.AppIconsSelectorCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.RoundVideoSettingsActivity;
import org.telegram.ui.UserInfoActivity;

import java.util.ArrayList;
import java.util.List;

/** One section of the mod's settings. */
public final class ModPageActivity extends PrimmSettingsFragment {
    public enum Page {
        FONT(R.string.PgFontIcon), EFFECTS(R.string.PgEffectsPage), LIST(R.string.PgListPage),
        CAMERA(R.string.PgCameraPage), STREAKS(R.string.PrimmModStreaks), BACKGROUND(R.string.PgBackgroundPage),
        MESSAGES(R.string.PgMessagesPage), FILTER(R.string.PgFilterPage), CLEAN(R.string.PgCleanPage);

        final int title;

        Page(int title) {
            this.title = title;
        }
    }

    private static final int NAME = 1, SNOW = 2, SNOW_LEVEL = 3, SCROLL = 4, TRAIL = 5, BRAND = 6, NEWS = 7, SPEED = 8, ROUND = 9, MEDIA = 10;
    private static final int STREAKS = 11, COUNTERS = 12, WIDGET = 13, KEEP = 14, BATTERY = 15, FONTS = 16;
    private static final int ADS = 17, ADD_WORD = 18, STORIES = 19, PHONE = 20, MENU = 30, GUARD = 40, WORD = 100;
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
            case MESSAGES: fillMessages(items); break;
            case FILTER: fillFilter(items); break;
            case CLEAN: fillClean(items); break;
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

    private void fillMessages(ArrayList<UItem> items) {
        final int[] names = {R.string.PgRepeat, R.string.PgPlainForward, R.string.PgDetails};
        items.add(UItem.asHeader(getString(R.string.PgMenuHeader)));
        for (MessageItem line : MessageItem.values()) {
            items.add(UItem.asSwitchNoIcon(MENU + line.ordinal(), getString(names[line.ordinal()])).setChecked(line.on()));
        }
        items.add(UItem.asShadow(getString(R.string.PgMenuNote)));
        items.add(UItem.asHeader(getString(R.string.PgGuardHeader)));
        for (Guard guard : Guard.values()) {
            items.add(UItem.asSwitchNoIcon(GUARD + guard.ordinal(), getString(guard.title)).setChecked(guard.on()));
        }
        items.add(UItem.asShadow(getString(R.string.PgGuardNote)));
    }

    private void fillFilter(ArrayList<UItem> items) {
        items.add(intro(R.drawable.primm_filter, R.string.PgFilterNote));
        items.add(SwitchRow.Factory.of(ADS, R.drawable.primm_shield, getString(R.string.PgFilterAds), getString(R.string.PgFilterAdsInfo)).setChecked(MessageFilter.ads()));
        items.add(UItem.asShadow(null));
        items.add(UItem.asHeader(getString(R.string.PgFilterWords)));
        final List<String> words = MessageFilter.words();
        for (int i = 0; i < words.size(); i++) items.add(row(WORD + i, R.drawable.msg_text_outlined, words.get(i), null));
        items.add(row(ADD_WORD, R.drawable.msg_add, getString(R.string.PgFilterAdd), null));
        items.add(note(R.string.PgFilterAddInfo, R.string.PgFilterPage, R.string.PgFilterInfo));
    }

    private void fillClean(ArrayList<UItem> items) {
        items.add(UItem.asSwitchNoIcon(STORIES, getString(R.string.PgCleanStories)).setChecked(PrimmGramSettings.storiesHidden()));
        items.add(UItem.asShadow(getString(R.string.PgCleanStoriesNote)));
        items.add(UItem.asSwitchNoIcon(PHONE, getString(R.string.PgCleanPhone)).setChecked(PrimmGramSettings.phoneHidden()));
        items.add(UItem.asShadow(getString(R.string.PgCleanPhoneNote)));
    }

    private void addWord() {
        if (MessageFilter.words().size() >= FilterWords.MAX_WORDS) {
            BulletinFactory.of(this).createErrorBulletin(formatString(R.string.PgFilterFull, FilterWords.MAX_WORDS)).show();
            return;
        }
        final EditTextBoldCursor field = new EditTextBoldCursor(getContext());
        field.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17);
        field.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        field.setCursorColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
        field.setBackground(Theme.createEditTextDrawable(getContext(), true));
        field.setSingleLine(true);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(FilterWords.MAX_LENGTH)});
        final FrameLayout box = new FrameLayout(getContext());
        box.addView(field, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 44, Gravity.TOP, 24, 0, 24, 0));
        final AlertDialog dialog = new AlertDialog.Builder(getContext()).setTitle(getString(R.string.PgFilterAdd)).setView(box)
                .setNegativeButton(getString(R.string.Cancel), null)
                .setPositiveButton(getString(R.string.Add), (d, which) -> {
                    final ArrayList<String> words = new ArrayList<>(MessageFilter.words());
                    words.add(field.getText().toString());
                    MessageFilter.setWords(words);
                    listView.adapter.update(true);
                }).create();
        dialog.setOnShowListener(d -> {
            field.requestFocus();
            AndroidUtilities.showKeyboard(field);
        });
        showDialog(dialog);
    }

    private void removeWord(int index) {
        final ArrayList<String> words = new ArrayList<>(MessageFilter.words());
        if (index >= words.size()) return;
        showDialog(new AlertDialog.Builder(getContext()).setTitle(getString(R.string.PgFilterPage))
                .setMessage(formatString(R.string.PgFilterRemove, words.get(index)))
                .setNegativeButton(getString(R.string.Cancel), null)
                .setPositiveButton(getString(R.string.Remove), (d, which) -> {
                    words.remove(index);
                    MessageFilter.setWords(words);
                    listView.adapter.update(true);
                }).create());
    }

    private static void appearanceChanged() {
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.primmAppearanceChanged);
    }

    @Override protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id >= WORD && page == Page.FILTER) {
            removeWord(item.id - WORD);
            return;
        }
        if (page == Page.MESSAGES && item.id >= MENU) {
            if (item.id >= GUARD) {
                final Guard guard = Guard.values()[item.id - GUARD];
                guard.set(!guard.on());
            } else {
                final MessageItem line = MessageItem.values()[item.id - MENU];
                line.set(!line.on());
            }
            listView.adapter.update(true);
            return;
        }
        switch (item.id) {
            case ADD_WORD: addWord(); return;
            case ADS: MessageFilter.setAds(!MessageFilter.ads()); break;
            case STORIES: PrimmGramSettings.setStoriesHidden(!PrimmGramSettings.storiesHidden()); break;
            case PHONE: PrimmGramSettings.setPhoneHidden(!PrimmGramSettings.phoneHidden()); break;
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

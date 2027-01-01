/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import static org.telegram.messenger.LocaleController.getString;
import static com.primmgram.design.Studio.Option.*;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.Toast;
import com.primmgram.PrimmGramSettings;
import com.primmgram.design.AvatarShape;
import com.primmgram.design.DesignEngine;
import com.primmgram.design.Studio;
import com.primmgram.design.Studio.Option;
import com.primmgram.design.ThemeCode;
import java.util.ArrayList;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.SwipeGestureSettingsView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.LanguageSelectActivity;

public class StudioActivity extends PrimmSettingsFragment {
    private static final int STYLE=1, EXPORT=2, IMPORT=3, TRANSLATE=4, LANG=5, ENABLE=6, GLASS=7, AVATARS=8, SWITCHES=9, FORMS=10, TABS=50;
    private static final int AVATAR_STEP=5;
    private static final int OPTIONS=100;
    private static final Option[] choices = {CORNER, SPEED, BLUR, WALL, SHAPE, FILL, EFFECT, ORDER, ICON, HIDE, DOUBLE, MUSIC};
    private static final int[] titles = {R.string.PgCorner,R.string.PgSpeed,R.string.PgBlur,R.string.PgWall,
            R.string.PgShape,R.string.PgFinish,R.string.PgWeather,R.string.PgOrder,R.string.PgIcons,
            R.string.PgHide,R.string.PgDouble,R.string.PgMusic};
    private static final int[] lists = {R.string.PgCorners,R.string.PgSpeeds,R.string.PgCorners,R.string.PgWallList,
            R.string.PgShapes,R.string.PgFinishes,R.string.PgEffects,0,R.string.PgIconList,0,R.string.PgShortcuts,0};
    private int tab;
    private StudioArt.Preview preview;
    private SwipeGestureSettingsView swipe;
    private AvatarPreview avatars;
    private TogglePicker toggles;

    @Override protected CharSequence getTitle() { return getString(R.string.PgStudio); }

    private SharedPreferences pins() {
        return getContext().getSharedPreferences("primmgram_pins", Context.MODE_PRIVATE);
    }

    private void row(ArrayList<UItem> items, int index) {
        Option option = choices[index] == WALL ? Studio.wallpaper() : choices[index];
        String title = getString(titles[index]);
        if (lists[index] == 0) {
            items.add(UItem.asSwitchNoIcon(OPTIONS+index, title).setChecked(option.get() == 1));
        } else {
            UItem item = slider(OPTIONS+index,title,wallNames(option, getString(lists[index]).split(",")),option.get(),value -> change(option,value));
            item.view.setOnLongClickListener(v -> pin(index));
            items.add(item);
        }
    }

    /** The last backdrop is drawn in the manner of the style: peaks, or dots with Nothing. */
    private static String[] wallNames(Option option, String[] names) {
        if (option == DOT_WALL) names[names.length - 1] = getString(R.string.PgWallDots);
        if (option == WATER_WALL) names[names.length - 1] = getString(R.string.PgWallWater);
        return names;
    }

    private void group(ArrayList<UItem> items, int start, int end) {
        for (int i=start; i<end; i++) if (!pins().getBoolean(choices[i].name(),false)) row(items,i);
    }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (preview == null || preview.getContext()!=getContext()) {
            preview = new StudioArt.Preview(getContext());
            preview.setContentDescription(getString(R.string.PgPreview));
            preview.setOnClickListener(v -> change(Studio.wallpaper(), (Studio.wallpaper().get() + 1) % 5));
            avatars = new AvatarPreview(getContext(), currentAccount);
            toggles = new TogglePicker(getContext(), value -> { if (SWITCH.get() != value) change(SWITCH, value); });
            swipe = new SwipeGestureSettingsView(getContext(),currentAccount);
        }
        preview.invalidate();
        items.add(UItem.asCustomShadow(preview, 132));
        items.add(UItem.asShadow(getString(R.string.PgPreview)));
        boolean pinned = false;
        for (int i=0; i<choices.length; i++) if (pins().getBoolean(choices[i].name(),false)) {
            if (!pinned) items.add(UItem.asHeader(getString(R.string.PgFav)));
            pinned = true;
            row(items,i);
        }
        if (pinned) items.add(UItem.asShadow(null));
        items.add(segments(TABS, new String[]{getString(R.string.PgStudioForms),getString(R.string.PgStudioScene),
                getString(R.string.PgStudioGestures),getString(R.string.PgStudioRest)}, tab, value -> { tab = value; update(); }));
        items.add(UItem.asShadow(null));
        switch (tab) {
            case 1: fillScene(items); break;
            case 2: fillGestures(items); break;
            case 3: fillRest(items); break;
            default: fillForms(items);
        }
        items.add(UItem.asShadow(getString(R.string.PgFavHint)));
    }

    private void fillForms(ArrayList<UItem> items) {
        items.add(UItem.asHeader(getString(R.string.PgAvatars)));
        items.add(UItem.asCustom(avatars, 80).setId(41));
        items.add(row(FORMS, R.drawable.primm_studio, getString(R.string.PgFormTitle), AvatarFormsActivity.currentName()));
        if (FORM.get() == 0) items.add(slider(AVATARS, getString(R.string.PgSquareness), 100/AVATAR_STEP+1, AVATAR.get()/AVATAR_STEP,
                step -> step == 0 ? getString(R.string.PgAvatarRound) : step == 100/AVATAR_STEP ? getString(R.string.PgAvatarSquare) : step*AVATAR_STEP+"%",
                step -> {
                    AvatarShape.preview(step*AVATAR_STEP);
                    avatars.invalidate();
                },
                step -> {
                    AVATAR.set(step*AVATAR_STEP);
                    AvatarShape.preview(-1);
                    avatars.invalidate();
                }));
        items.add(note(R.string.PgAvatarShort, R.string.PgAvatars, R.string.PgAvatarInfo));
        items.add(UItem.asHeader(getString(R.string.PgSwitches)));
        toggles.refresh();
        items.add(UItem.asCustom(toggles, 112).setId(42));
        items.add(slider(SWITCHES, null, getString(R.string.PgSwitchList).split(","), SWITCH.get(), value -> change(SWITCH, value)));
        items.add(UItem.asShadow(getString(R.string.PgSwitchInfo)));
        items.add(UItem.asHeader(getString(R.string.PgPersonal)));
        items.add(row(STYLE, R.drawable.primm_settings_design, getString(R.string.PgTheme), StylePicker.currentName()));
        group(items,0,1);
        group(items,4,6);
    }

    private void fillScene(ArrayList<UItem> items) {
        items.add(UItem.asHeader(getString(R.string.PgWall)));
        group(items,3,4);
        items.add(UItem.asShadow(null));
        items.add(UItem.asHeader(getString(R.string.PrimmGlassTransparency)));
        items.add(slider(GLASS, null, new String[]{getString(R.string.PrimmGlassLow),getString(R.string.PrimmGlassMedium),
                getString(R.string.PrimmGlassHigh)},DesignEngine.glassLevel(),DesignEngine::setGlassLevel));
        group(items,2,3);
        addGlassEdge(items);
        items.add(UItem.asShadow(getString(R.string.PgBlurHint)));
        items.add(UItem.asSwitchNoIcon(ENABLE,getString(R.string.PgWeatherOn)).setChecked(PrimmGramSettings.snowEnabled()));
        group(items,6,7);
        items.add(UItem.asShadow(getString(R.string.PgWeatherInfo)));
    }

    private void fillGestures(ArrayList<UItem> items) {
        items.add(UItem.asHeader(getString(R.string.PgNavigation)));
        group(items,1,2);
        group(items,7,11);
        items.add(UItem.asShadow(null));
        items.add(UItem.asHeader(getString(R.string.PgSwipe)));
        items.add(UItem.asCustom(swipe,102).setId(40));
        items.add(UItem.asShadow(getString(R.string.ChatListSwipeGestureInfo)));
    }

    private void fillRest(ArrayList<UItem> items) {
        items.add(UItem.asSwitchNoIcon(TRANSLATE,getString(R.string.PgTranslate))
                .setChecked(getMessagesController().getTranslateController().isContextTranslateEnabled()));
        items.add(UItem.asButton(LANG,getString(R.string.PgLanguage)));
        items.add(UItem.asShadow(null));
        group(items,11,12);
        items.add(UItem.asShadow(getString(R.string.PgMusicHint)));
        items.add(UItem.asHeader(getString(R.string.PgTransfer)));
        items.add(row(EXPORT, R.drawable.msg_share, getString(R.string.PgExport), null));
        items.add(row(IMPORT, R.drawable.msg_download, getString(R.string.PgImport), null));
    }

    public static String song(int account) {
        if (MUSIC.get()==0) return null;
        MediaController player=MediaController.getInstance();
        MessageObject message=player.getPlayingMessageObject();
        if (message==null || message.currentAccount!=account || !message.isMusic() || player.isMessagePaused()) return null;
        return "♫ " + message.getMusicAuthor() + " · " + message.getMusicTitle();
    }

    public static void chooseWall(BaseFragment owner, int account, long dialog, Runnable done) {
        String[] options=(getString(R.string.PgGlobal)+","+getString(R.string.PgWallList)).split(",");
        int active=Studio.chatWall(account,dialog)+1;
        if(active>=0 && active<options.length) options[active]="✓  "+options[active];
        AlertDialog.Builder b = new AlertDialog.Builder(owner.getContext());
        b.setTitle(getString(R.string.PgLocalWall));
        b.setItems(options,(dlg,i)->{
            if (i<0 || i>=options.length) return;
            Studio.setChatWall(account,dialog,i-1);
            done.run();
        });
        owner.showDialog(b.create());
    }

    private void update() {
        if (listView!=null) listView.adapter.update(true);
    }

    @Override public void onResume() {
        super.onResume();
        update();
    }

    @Override public void onPause() {
        super.onPause();
        AvatarShape.preview(-1);
    }

    @Override protected boolean onLongClick(UItem item,View v,int pos,float x,float y) {
        return pin(item.id-OPTIONS);
    }

    private boolean pin(int i) {
        if(i<0 || i>=choices.length) return false;
        String key=choices[i].name();
        pins().edit().putBoolean(key,!pins().getBoolean(key,false)).apply();
        update();
        return true;
    }

    private void change(Option option,int value) {
        option.set(value);
        if (option==EFFECT) PrimmGramSettings.setSnowEnabled(true);
        update();
    }

    @Override protected void onClick(UItem item,View view,int pos,float x,float y) {
        if (clickGlass(item)) return;
        int i=item.id-OPTIONS;
        if (i>=0 && i<choices.length) {
            if(lists[i]==0) change(choices[i],1-choices[i].get());
            return;
        }
        switch(item.id) {
            case STYLE: presentFragment(new DesignSettingsActivity()); return;
            case FORMS: presentFragment(new AvatarFormsActivity()); return;
            case ENABLE: PrimmGramSettings.setSnowEnabled(!PrimmGramSettings.snowEnabled()); break;
            case LANG: presentFragment(new LanguageSelectActivity()); return;
            case TRANSLATE:
                org.telegram.messenger.TranslateController tr=getMessagesController().getTranslateController();
                tr.setContextTranslateEnabled(!tr.isContextTranslateEnabled());
                break;
            case EXPORT: case IMPORT: transfer(item.id==EXPORT); return;
            default: return;
        }
        update();
    }

    private void transfer(boolean export) {
        ClipboardManager clipboard=(ClipboardManager)getContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if(export) {
            clipboard.setPrimaryClip(ClipData.newPlainText("PrimmGram", Studio.snapshot().encode()));
            Toast.makeText(getContext(),getString(R.string.PgCopied),Toast.LENGTH_SHORT).show();
            return;
        }
        ClipData clip=clipboard.getPrimaryClip();
        CharSequence raw=clip==null || clip.getItemCount()==0 ? null : clip.getItemAt(0).getText();
        ThemeCode theme=raw==null || raw.length()>80 ? null : ThemeCode.parse(raw.toString());
        if(theme==null) {
            Toast.makeText(getContext(),getString(R.string.PgInvalid),Toast.LENGTH_SHORT).show();
            return;
        }
        AlertDialog.Builder b=new AlertDialog.Builder(getContext());
        b.setTitle(getString(R.string.PgImport));
        b.setMessage(getString(R.string.PgPaste));
        b.setPositiveButton(getString(R.string.Apply),(dlg,id)->{
            Studio.apply(theme);
            if(listView!=null) styleSections(listView);
            update();
        });
        b.setNegativeButton(getString(R.string.Cancel),null);
        showDialog(b.create());
    }
}

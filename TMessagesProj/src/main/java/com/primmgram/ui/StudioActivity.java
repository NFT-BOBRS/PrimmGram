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
    private static final int STYLE=1, EXPORT=2, IMPORT=3, TRANSLATE=4, LANG=5, ENABLE=6, GLASS=7;
    private static final int OPTIONS=100;
    private static final Option[] choices = {CORNER, SPEED, BLUR, WALL, SHAPE, FILL, EFFECT, ORDER, ICON, HIDE, DOUBLE, MUSIC};
    private static final int[] titles = {R.string.PgCorner,R.string.PgSpeed,R.string.PgBlur,R.string.PgWall,
            R.string.PgShape,R.string.PgFinish,R.string.PgWeather,R.string.PgOrder,R.string.PgIcons,
            R.string.PgHide,R.string.PgDouble,R.string.PgMusic};
    private static final int[] lists = {R.string.PgCorners,R.string.PgSpeeds,R.string.PgCorners,R.string.PgWallList,
            R.string.PgShapes,R.string.PgFinishes,R.string.PgEffects,0,R.string.PgIconList,0,R.string.PgShortcuts,0};
    private StudioArt.Preview preview;
    private SwipeGestureSettingsView swipe;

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
            items.add(UItem.asButton(OPTIONS+index,title,getString(lists[index]).split(",")[option.get()]));
        }
    }

    private void group(ArrayList<UItem> items, int start, int end) {
        for (int i=start; i<end; i++) if (!pins().getBoolean(choices[i].name(),false)) row(items,i);
    }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (preview == null || preview.getContext()!=getContext()) {
            preview = new StudioArt.Preview(getContext());
            preview.setContentDescription(getString(R.string.PgPreview));
            preview.setOnClickListener(v -> change(Studio.wallpaper(), (Studio.wallpaper().get() + 1) % 5));
            swipe = new SwipeGestureSettingsView(getContext(),currentAccount);
        }
        preview.invalidate();
        items.add(UItem.asCustomShadow(preview, 132));
        items.add(UItem.asButton(STYLE, R.drawable.primm_settings_design, getString(R.string.PgTheme),StylePicker.currentName()));
        items.add(UItem.asShadow(getString(R.string.PgPreview)));
        items.add(UItem.asHeader(getString(R.string.PgFav)));
        for (int i=0; i<choices.length; i++) if (pins().getBoolean(choices[i].name(),false)) row(items,i);
        items.add(UItem.asShadow(getString(R.string.PgFavHint)));
        items.add(UItem.asHeader(getString(R.string.PgPersonal)));
        group(items,0,6);
        items.add(UItem.asHeader(getString(R.string.PrimmGlassTransparency)));
        items.add(segments(GLASS,new String[]{getString(R.string.PrimmGlassLow),getString(R.string.PrimmGlassMedium),
                getString(R.string.PrimmGlassHigh)},DesignEngine.glassLevel(),DesignEngine::setGlassLevel));
        items.add(UItem.asShadow(getString(R.string.PgBlurHint)));
        items.add(UItem.asSwitchNoIcon(ENABLE,getString(R.string.PgWeatherOn)).setChecked(PrimmGramSettings.snowEnabled()));
        group(items,6,7);
        items.add(UItem.asShadow(getString(R.string.PgWeatherInfo)));
        items.add(UItem.asHeader(getString(R.string.PgNavigation)));
        group(items,7,11);
        items.add(UItem.asShadow(null));
        items.add(UItem.asHeader(getString(R.string.PgSwipe)));
        items.add(UItem.asCustom(swipe,102).setId(40));
        items.add(UItem.asShadow(getString(R.string.ChatListSwipeGestureInfo)));
        items.add(UItem.asSwitchNoIcon(TRANSLATE,getString(R.string.PgTranslate))
                .setChecked(getMessagesController().getTranslateController().isContextTranslateEnabled()));
        items.add(UItem.asButton(LANG,getString(R.string.PgLanguage)));
        items.add(UItem.asShadow(null));
        group(items,11,12);
        items.add(UItem.asShadow(getString(R.string.PgMusicHint)));
        items.add(UItem.asHeader(getString(R.string.PgTransfer)));
        items.add(UItem.asButton(EXPORT,getString(R.string.PgExport)));
        items.add(UItem.asButton(IMPORT,getString(R.string.PgImport)));
        items.add(UItem.asShadow(null));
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

    @Override protected boolean onLongClick(UItem item,View v,int pos,float x,float y) {
        int i=item.id-OPTIONS;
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
        int i=item.id-OPTIONS;
        if (i>=0 && i<choices.length) {
            Option option=choices[i] == WALL ? Studio.wallpaper() : choices[i];
            if(lists[i]==0) change(option,1-option.get());
            else {
                String[] labels=getString(lists[i]).split(",");
                labels[option.get()]="✓  "+labels[option.get()];
                AlertDialog.Builder b=new AlertDialog.Builder(getContext());
                b.setTitle(getString(titles[i]));
                b.setItems(labels,(dlg,index)->{
                    if(index>=0 && index<labels.length) change(option,index);
                });
                showDialog(b.create());
            }
            return;
        }
        switch(item.id) {
            case STYLE: presentFragment(new DesignSettingsActivity()); return;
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

package com.primmgram.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;

import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.camera.ProPanel;
import org.telegram.ui.ActionBar.BaseFragment;

import static org.telegram.messenger.camera.ProOptions.tr;

/** Show the tour once, after the main chat list becomes active. */
public final class CameraNews {
    private CameraNews() {}
    public static void show(BaseFragment owner, boolean replay) {
        Activity activity=owner.getParentActivity();
        if (activity==null || activity.isFinishing() || activity.isDestroyed() || owner.isPaused()
                || owner.getVisibleDialog()!=null || SharedConfig.appLocked || SharedConfig.isWaitingForPasscodeEnter) return;
        SharedPreferences p=activity.getSharedPreferences("pg_tours",0);
        if (!replay && p.getBoolean("camera_11",false)) return;
        String[] pages={
            tr("Кнопка PRO открывает настройки прямо в камере. Проверьте частоту предпросмотра, настройте фокус и выберите 4K или HDR, если телефон их поддерживает.",
                    "Tap PRO in the camera for preview FPS, focus, 4K and HDR where supported."),
            tr("В настройках мода можно задать таймер кружков, смягчить края кадра, включить подсветку и шумоподавление.",
                    "Set a video message timer, soften the edges, add light and reduce microphone noise in mod settings."),
            tr("В фоторедакторе появились пресеты. Попробуйте новые анимации отправки и глубину обоев. Оформление чатов и нижняя панель доступны в студии.",
                    "Try photo presets, send animations and wallpaper depth. Open Studio for chat and navigation customization.")
        };
        String[] titles={"PrimmCamera",tr("Кружки","Video messages"),tr("Чаты и фото","Chats and photos")};
        AlertDialog d=new AlertDialog.Builder(activity).setTitle("PrimmGram 1.1")
                .setMessage("1 / 3    "+titles[0]+"\n\n"+pages[0])
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(tr("Дальше","Next"),null)
                .setNeutralButton(tr("Настроить","Customize"),(dlg,which)->ProPanel.settings(activity)).create();
        if (owner.showDialog(d)==null) return;
        p.edit().putBoolean("camera_11",true).apply();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new android.view.View.OnClickListener() {
            int page;
            @Override public void onClick(android.view.View v) {
                if (++page>=pages.length) { d.dismiss(); return; }
                d.setMessage((page+1)+" / 3    "+titles[page]+"\n\n"+pages[page]);
                if (page==pages.length-1) d.getButton(AlertDialog.BUTTON_POSITIVE).setText(android.R.string.ok);
            }
        });
    }
}

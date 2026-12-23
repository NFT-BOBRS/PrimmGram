package com.primmgram;

import android.app.Activity;
import android.app.ActivityManager;
import org.telegram.ui.ActionBar.AlertDialog;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.os.Build;
import android.os.Looper;
import android.util.AtomicFile;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import org.telegram.ui.ActionBar.BaseFragment;
import static org.telegram.messenger.camera.ProOptions.tr;

public final class LocalDiagnostics {
    private LocalDiagnostics() {}
    private static volatile AtomicFile last;
    private static volatile int version;

    public static synchronized void install(Context context) {
        if (context==null || last!=null) return;
        Thread.UncaughtExceptionHandler previous=Thread.getDefaultUncaughtExceptionHandler();
        if (previous==null) return;
        try {
            version=context.getPackageManager().getPackageInfo(context.getPackageName(),0).versionCode;
            AtomicFile file=new AtomicFile(new File(context.getNoBackupFilesDir(),"pg-last-error"));
            Thread.setDefaultUncaughtExceptionHandler((thread,error)->{
                FileOutputStream out=null;
                try {
                    String report=CrashSummary.format(error,thread==Looper.getMainLooper().getThread(),
                            Build.VERSION.SDK_INT,version,System.currentTimeMillis());
                    out=file.startWrite();
                    out.write(report.getBytes(StandardCharsets.UTF_8));
                    file.finishWrite(out);
                } catch (Throwable ignored) {
                    if (out!=null) file.failWrite(out);
                } finally {
                    previous.uncaughtException(thread,error);
                }
            });
            last=file;
        } catch (Exception unavailable) {
            // Diagnostics must not prevent startup.
        }
    }

    @android.annotation.TargetApi(30)
    private static String lastExit(Context context) {
        ActivityManager manager=context.getSystemService(ActivityManager.class);
        if (manager==null) return "";
        for (ApplicationExitInfo exit:manager.getHistoricalProcessExitReasons(context.getPackageName(),0,16)) {
            if (!context.getPackageName().equals(exit.getProcessName())) continue;
            String reason;
            switch (exit.getReason()) {
                case ApplicationExitInfo.REASON_CRASH: reason="Java";break;
                case ApplicationExitInfo.REASON_CRASH_NATIVE: reason="Native";break;
                case ApplicationExitInfo.REASON_ANR: reason=tr("Приложение не отвечало","Not responding");break;
                case ApplicationExitInfo.REASON_LOW_MEMORY: reason=tr("Нехватка памяти","Low memory");break;
                default: continue;
            }
            return "Android · "+reason+" · "+android.text.format.DateFormat.format("dd.MM.yyyy HH:mm",exit.getTimestamp());
        }
        return "";
    }

    public static void show(BaseFragment owner) {
        Activity a=owner.getParentActivity();
        if (a==null || a.isFinishing()) return;
        new Thread(()->{
            String exit="", trace="";
            try {
                if (Build.VERSION.SDK_INT>=30) exit=lastExit(a);
            } catch (RuntimeException unavailable) {}
            try {
                if (last!=null && last.getBaseFile().isFile()) trace=new String(last.readFully(),StandardCharsets.UTF_8);
            } catch (Exception unavailable) {}
            String report=(exit.isEmpty() ? "" : exit+"\n\n")+(trace.isEmpty() ?
                    tr("Локальной записи Java-сбоя нет.","No local Java crash report.") :
                    tr("Последний локальный сбой","Last local crash")+"\n"+trace);
            a.runOnUiThread(()->{
                if (owner.isPaused() || owner.getParentActivity()!=a || a.isFinishing() || a.isDestroyed()) return;
                AlertDialog.Builder ui=new AlertDialog.Builder(a).setTitle(tr("Диагностика сбоев","Crash diagnostics"))
                        .setMessage(report+"\n\n"+tr("Данные остаются на устройстве. Системная история Android хранится отдельно.",
                                "Reports stay on this device. Android keeps its own exit history."))
                        .setPositiveButton(a.getString(android.R.string.ok),null);
                if (last!=null && last.getBaseFile().exists()) {
                    ui.setNegativeButton(tr("Удалить запись","Delete report"),(dialog,which)->last.delete());
                }
                owner.showDialog(ui.create());
            });
        },"PG-diagnostics").start();
    }
}

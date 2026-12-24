/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;

import androidx.core.app.NotificationCompat;

import com.google.firebase.FirebaseOptions;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationsService;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.ui.LaunchActivity;

import static org.telegram.messenger.LocaleController.getString;

/**
 * Notifications for builds that Firebase cannot wake. Telegram already has a keep-alive service and
 * a background connection, but both are off by default and the service is stopped with the app.
 * Without push they are on by default here, and the service runs in the foreground.
 */
public final class KeepAlive {
    private KeepAlive() {}

    private static final String SERVICE = "pushService", CONNECTION = "pushConnection";
    private static final String CHANNEL = "primm_background";
    private static final int ID = -5047;
    private static volatile Boolean push;

    /** Whether this build has its own Firebase project. Telegram's cannot be used by PrimmGram. */
    public static boolean firebaseConfigured() {
        try {
            return FirebaseOptions.fromResource(ApplicationLoader.applicationContext) != null;
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    public static boolean hasPush() {
        Boolean known = push;
        if (known == null) push = known = firebaseConfigured() && ApplicationLoader.getPushProvider().hasServices();
        return known;
    }

    /** The user's own choice is stored separately and always wins over this default. */
    public static boolean byDefault(boolean serverDefault) {
        return serverDefault || !hasPush();
    }

    private static SharedPreferences prefs() {
        return MessagesController.getGlobalNotificationsSettings();
    }

    private static boolean server(String key) {
        return MessagesController.getMainSettings(UserConfig.selectedAccount).getBoolean(key, false);
    }

    public static boolean serviceEnabled() {
        return prefs().contains(SERVICE) ? prefs().getBoolean(SERVICE, true) : byDefault(server("keepAliveService"));
    }

    /** Signed out, there is nothing to receive and no reason for a permanent notification. */
    public static boolean shouldRun() {
        if (!serviceEnabled()) return false;
        if (hasPush()) return true;
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            UserConfig account = UserConfig.getInstance(a);
            account.loadConfig(); // After a reboot this runs before the rest of the app.
            if (account.isClientActivated()) return true;
        }
        return false;
    }

    /** Called when an account signs in or out. */
    public static void accountChanged() {
        AndroidUtilities.runOnUIThread(ApplicationLoader::startPushService);
    }

    public static boolean connectionEnabled() {
        return prefs().contains(CONNECTION) ? prefs().getBoolean(CONNECTION, true) : byDefault(server("backgroundConnection"));
    }

    public static boolean enabled() {
        return serviceEnabled() && connectionEnabled();
    }

    public static void setEnabled(boolean value) {
        prefs().edit().putBoolean(SERVICE, value).putBoolean(CONNECTION, value).apply();
        ApplicationLoader.startPushService();
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (UserConfig.getInstance(a).isClientActivated()) {
                ConnectionsManager.getInstance(a).setPushConnectionEnabled(value);
            }
        }
    }

    public static void start(Context context) {
        Intent intent = new Intent(context, NotificationsService.class);
        try {
            // Allowed while the app is visible. The service promotes itself without a deadline.
            context.startService(intent);
        } catch (IllegalStateException background) {
            if (Build.VERSION.SDK_INT < 26 || hasPush()) return;
            try {
                context.startForegroundService(intent); // For example after a reboot.
            } catch (RuntimeException refused) {
                FileLog.e(refused);
            }
        }
    }

    /** Returns false when the service has no reason to run and must stop itself. */
    public static boolean promote(Service service) {
        if (hasPush()) return true;
        try {
            Notification notification = notification(service);
            if (Build.VERSION.SDK_INT >= 34) {
                service.startForeground(ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                service.startForeground(ID, notification);
            }
        } catch (RuntimeException refused) {
            // Android may refuse after restarting the process itself. Keep running as an ordinary service.
            FileLog.e(refused);
        }
        return shouldRun();
    }

    private static Notification notification(Context context) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, getString(R.string.PgBackground),
                    NotificationManager.IMPORTANCE_MIN);
            channel.setShowBadge(false);
            context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
        Intent open = new Intent(context, LaunchActivity.class).setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return new NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.notification)
                .setContentTitle(getString(R.string.PgBackgroundActive))
                .setContentText(getString(R.string.PgBackgroundWhere))
                .setContentIntent(PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE))
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setVisibility(NotificationCompat.VISIBILITY_SECRET)
                .setShowWhen(false)
                .setOngoing(true)
                .build();
    }

    public static boolean batteryUnrestricted(Context context) {
        PowerManager power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        return power != null && power.isIgnoringBatteryOptimizations(context.getPackageName());
    }

    /** Opens Android's own confirmation, or its list when the exemption is already granted. */
    public static void openBatterySettings(Context context) {
        Intent list = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
        Intent ask = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:" + context.getPackageName()));
        try {
            context.startActivity(batteryUnrestricted(context) ? list : ask);
        } catch (RuntimeException missing) {
            try {
                context.startActivity(list);
            } catch (RuntimeException unavailable) {
                FileLog.e(unavailable);
            }
        }
    }
}

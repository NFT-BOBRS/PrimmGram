/* PrimmGram, GPL v2 or later. */
package com.primmgram.hidden;

import static org.telegram.messenger.LocaleController.getString;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;

/** One notification for all hidden chats. It says that something came, and nothing about what or from whom. */
public final class HiddenNotice {
    private static final String CHANNEL = "primm_private";
    private static final int ID = 7403;

    private HiddenNotice() {}

    /** Takes the messages of hidden chats out of what Telegram is going to announce with a name and a text. */
    public static ArrayList<MessageObject> take(int account, ArrayList<MessageObject> messages) {
        if (messages == null || HiddenChats.all(account).isEmpty()) return messages;
        final ArrayList<MessageObject> rest = new ArrayList<>(messages.size());
        boolean notify = false;
        for (MessageObject message : messages) {
            if (!HiddenChats.isHidden(account, message.getDialogId())) {
                rest.add(message);
                continue;
            }
            notify |= message.messageOwner != null && !message.isOutOwner() && !message.messageOwner.silent
                    && !MessagesController.getInstance(account).isDialogMuted(message.getDialogId(), 0);
        }
        // While the hidden chats are open the message is on the screen or one step away.
        if (notify && !(HiddenChats.isOpen(account) && !ApplicationLoader.mainInterfacePaused)) show();
        return rest;
    }

    private static void show() {
        final Context context = ApplicationLoader.applicationContext;
        final NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                manager.createNotificationChannel(new NotificationChannel(CHANNEL, getString(R.string.PgHiddenChannel), NotificationManager.IMPORTANCE_HIGH));
            }
            final Intent open = new Intent(context, LaunchActivity.class).setAction(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            manager.notify(ID, new NotificationCompat.Builder(context, CHANNEL)
                    .setSmallIcon(R.drawable.notification)
                    .setContentTitle("PrimmGram")
                    .setContentText(getString(R.string.PgHiddenNotice))
                    .setContentIntent(PendingIntent.getActivity(context, ID, open, PendingIntent.FLAG_IMMUTABLE))
                    .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setDefaults(NotificationCompat.DEFAULT_ALL)
                    .setAutoCancel(true)
                    .build());
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    static void clear() {
        try {
            ((NotificationManager) ApplicationLoader.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(ID);
        } catch (Exception e) {
            FileLog.e(e);
        }
    }
}

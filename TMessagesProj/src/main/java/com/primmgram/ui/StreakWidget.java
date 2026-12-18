/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;
import android.widget.Toast;
import com.primmgram.PrimmGramSettings;
import com.primmgram.streak.Streaks;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.LaunchActivity;
import static org.telegram.messenger.LocaleController.getString;

/** A private aggregate. No contact names, message text or peer ids in launcher views. */
public class StreakWidget extends AppWidgetProvider {
    private static final Runnable REFRESH = () -> {
        Context c = ApplicationLoader.applicationContext;
        try {
            AppWidgetManager manager = AppWidgetManager.getInstance(c);
            if (manager != null) update(c,manager,manager.getAppWidgetIds(new ComponentName(c,StreakWidget.class)));
        } catch (RuntimeException e) { FileLog.e(e); }
    };

    public static void refresh() {
        AndroidUtilities.cancelRunOnUIThread(REFRESH);
        AndroidUtilities.runOnUIThread(REFRESH,800);
    }

    public static void pin(BaseFragment owner) {
        Context c = owner.getContext();
        if (Build.VERSION.SDK_INT >= 26) {
            AppWidgetManager manager = AppWidgetManager.getInstance(c);
            if (manager != null && manager.isRequestPinAppWidgetSupported()
                    && manager.requestPinAppWidget(new ComponentName(c,StreakWidget.class),null,null)) return;
        }
        Toast.makeText(c,getString(R.string.PgWidgetHint),Toast.LENGTH_LONG).show();
    }

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        ApplicationLoader.postInitApplication();
        update(context,manager,ids);
    }

    private static void update(Context context, AppWidgetManager manager, int[] ids) {
        if (ids.length == 0) return;
        int account = UserConfig.selectedAccount;
        boolean enabled = UserConfig.getInstance(account).isClientActivated() && PrimmGramSettings.areStreaksEnabled();
        int count = enabled ? Streaks.best(account) : 0;
        RemoteViews views = new RemoteViews(context.getPackageName(),R.layout.primm_streak);
        views.setTextViewText(R.id.pg_widget_title,getString(enabled ? R.string.PgBest : R.string.PgOff));
        views.setTextViewText(R.id.pg_widget_count,enabled ? "🔥 " + count : "—");
        views.setTextColor(R.id.pg_widget_count,StreakFlame.color(count));
        Intent open = new Intent(context,LaunchActivity.class).setAction(Intent.ACTION_MAIN);
        views.setOnClickPendingIntent(R.id.pg_widget_root, PendingIntent.getActivity(context,7845,open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        manager.updateAppWidget(ids,views);
    }
}

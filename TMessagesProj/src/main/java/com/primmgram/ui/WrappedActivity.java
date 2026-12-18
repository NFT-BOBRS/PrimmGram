/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import androidx.core.graphics.ColorUtils;
import java.util.ArrayList;
import java.util.Calendar;
import java.text.SimpleDateFormat;
import java.util.Locale;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/** Month totals only. Never reads the data or replydata columns. */
public final class WrappedActivity extends PrimmSettingsFragment {
    private int period = 1, revision;
    private int[] result;
    private String month;
    private boolean failed;

    @Override protected CharSequence getTitle() { return getString(R.string.PgWrapped); }

    @Override public boolean onFragmentCreate() {
        if (!super.onFragmentCreate()) return false;
        load();
        return true;
    }

    private void load() {
        int request=++revision;
        result=null;
        failed=false;
        Calendar c=Calendar.getInstance();
        c.set(Calendar.DAY_OF_MONTH,1);
        c.set(Calendar.HOUR_OF_DAY,0);
        c.set(Calendar.MINUTE,0);
        c.set(Calendar.SECOND,0);
        c.set(Calendar.MILLISECOND,0);
        c.add(Calendar.MONTH,period-1);
        month=new SimpleDateFormat("LLLL yyyy",Locale.getDefault()).format(c.getTime());
        long start=c.getTimeInMillis()/1000;
        c.add(Calendar.MONTH,1);
        long end=c.getTimeInMillis()/1000;
        long self=UserConfig.getInstance(currentAccount).getClientUserId();
        MessagesStorage storage=MessagesStorage.getInstance(currentAccount);
        storage.getStorageQueue().postRunnable(()->{
            SQLiteCursor cursor=null;
            int[] totals=new int[4];
            boolean ok=false;
            try {
                // DialogObject reserves bits 61 and 62 for folders and encrypted chats.
                cursor=storage.getDatabase().queryFinalized(
                        "SELECT SUM(CASE WHEN out=1 THEN 1 ELSE 0 END), SUM(CASE WHEN out=0 THEN 1 ELSE 0 END), " +
                        "COUNT(DISTINCT uid), COUNT(DISTINCT strftime('%Y-%m-%d',date,'unixepoch','localtime')) " +
                        "FROM messages_v2 WHERE uid>0 AND uid<0x2000000000000000 AND uid!=? " +
                        "AND mid>0 AND send_state=0 AND date>=? AND date<?",
                        self,start,end);
                if(cursor.next()) {
                    for(int i=0;i<4;i++) totals[i]=cursor.intValue(i);
                    ok=true;
                }
            } catch(Exception e) { FileLog.e(e); }
            finally { if(cursor!=null) cursor.dispose(); }
            final boolean success=ok;
            AndroidUtilities.runOnUIThread(()->{
                if(isFinished || revision!=request || UserConfig.getInstance(currentAccount).getClientUserId()!=self) return;
                result=success?totals:null;
                failed=!success;
                if(listView!=null) listView.adapter.update(false);
            });
        });
    }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(segments(80,new String[]{getString(R.string.PgPrevious),getString(R.string.PgThisMonth)},period,v->{
            period=v; load(); listView.adapter.update(false);
        }));
        items.add(UItem.asHeader(month));
        if(result==null) items.add(UItem.asShadow(failed ? getString(R.string.ErrorOccurred) : "…"));
        else {
            items.add(UItem.asCustom(new Summary(getContext(),result),148).setId(81));
            items.add(UItem.asButton(1,getString(R.string.PgSent),String.valueOf(result[0])).setEnabled(false));
            items.add(UItem.asButton(2,getString(R.string.PgReceived),String.valueOf(result[1])).setEnabled(false));
            items.add(UItem.asButton(3,getString(R.string.PgPeers),String.valueOf(result[2])).setEnabled(false));
            items.add(UItem.asButton(4,getString(R.string.PgActive),String.valueOf(result[3])).setEnabled(false));
        }
        items.add(UItem.asShadow(getString(R.string.PgWrappedInfo)));
    }

    @Override protected void onClick(UItem i,View v,int p,float x,float y) {}
    @Override protected boolean onLongClick(UItem i,View v,int p,float x,float y) { return false; }

    private static final class Summary extends View {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final int sent,total;
        Summary(Context context,int[] data) {
            super(context);
            sent=data[0]; total=sent+data[1];
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(AndroidUtilities.bold());
            setContentDescription(getString(R.string.PgWrapped)+" · "+total);
        }

        @Override protected void onDraw(Canvas canvas) {
            float x=getWidth()*.5f,y=getHeight()*.5f,r=dp(59);
            int color=Theme.getColor(Theme.key_windowBackgroundWhiteBlueText);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(11));
            p.setColor(ColorUtils.setAlphaComponent(color,65));
            canvas.drawCircle(x,y,r,p);
            p.setColor(color);
            canvas.drawArc(x-r,y-r,x+r,y+r,-90,360f*sent/Math.max(1,total),false,p);
            p.setStyle(Paint.Style.FILL);
            p.setTextSize(dp(total>99999?19:26));
            canvas.drawText(String.valueOf(total),x,y-(p.ascent()+p.descent())/2,p);
        }
    }
}

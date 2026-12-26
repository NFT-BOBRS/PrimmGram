/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.text.TextPaint;
import android.view.View;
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
    private Summary summary;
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
        if(result==null) items.add(UItem.asShadow(failed ? getString(R.string.ErrorOccurred) : "…"));
        else {
            if(summary==null || summary.getContext()!=getContext() || summary.data!=result) summary=new Summary(getContext(),result,month);
            items.add(UItem.asCustomShadow(summary,Summary.HEIGHT).setId(81));
        }
        items.add(UItem.asShadow(getString(R.string.PgWrappedInfo)));
    }

    @Override protected void onClick(UItem i,View v,int p,float x,float y) {}
    @Override protected boolean onLongClick(UItem i,View v,int p,float x,float y) { return false; }

    /** The month on graphite: everything written, the share of the own messages, and four numbers. */
    private static final class Summary extends View {
        static final int HEIGHT=434, TOP=232, TILE=86, GAP=10;
        private static final int[] NAMES={R.string.PgSent,R.string.PgReceived,R.string.PgPeers,R.string.PgActive};
        final int[] data;
        private final String month;
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint text=new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final Path shape=new Path();
        private final Luxe.Stage stage=new Luxe.Stage();

        Summary(Context context,int[] data,String month) {
            super(context);
            this.data=data;
            this.month=month.substring(0,1).toUpperCase(Locale.getDefault())+month.substring(1);
            final StringBuilder about=new StringBuilder(this.month).append(", ").append(getString(R.string.PgMonthTotal)).append(' ').append(data[0]+data[1]);
            for(int i=0;i<4;i++) about.append(", ").append(getString(NAMES[i])).append(' ').append(data[i]);
            setContentDescription(about);
        }

        private void write(Canvas canvas,String value,float x,float y,float size,float room,int color,boolean bold) {
            text.setTypeface(bold ? PixelArt.heading() : PixelArt.body());
            text.setTextSize(size);
            text.setTextSize(Math.min(size,size*room/Math.max(1,text.measureText(value))));
            text.setTextAlign(Paint.Align.CENTER);
            text.setColor(color);
            canvas.drawText(value,x,y,text);
        }

        @Override protected void onDraw(Canvas canvas) {
            final int w=getWidth(), metal=Luxe.metal(), total=data[0]+data[1];
            final float x=w/2f, y=dp(TOP/2f), r=dp(88);
            stage.draw(canvas,w,dp(TOP),dp(TOP+40));
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(dp(7));
            paint.setColor(0x1fffffff);
            canvas.drawCircle(x,y,r,paint);
            paint.setColor(metal);
            if(total>0 && data[0]>0) canvas.drawArc(x-r,y-r,x+r,y+r,-90,360f*data[0]/total,false,paint);
            paint.setStyle(Paint.Style.FILL);
            write(canvas,month,x,y-dp(34),dp(13),r*1.5f,metal,true);
            write(canvas,String.format(Locale.getDefault(),"%,d",total),x,y+dp(16),dp(44),r*1.6f,0xfff7f5f1,true);
            write(canvas,getString(R.string.PgMonthTotal),x,y+dp(40),dp(13),r*1.5f,0x99f7f5f1,false);
            final float side=(w-dp(24+GAP))/2f;
            for(int i=0;i<4;i++) {
                final float left=dp(12)+i%2*(side+dp(GAP)), top=dp(TOP+4)+i/2*dp(TILE+GAP);
                Luxe.outline(shape,left,top,left+side,top+dp(TILE),Luxe.radius(22));
                paint.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                canvas.drawPath(shape,paint);
                write(canvas,String.format(Locale.getDefault(),"%,d",data[i]),left+side/2,top+dp(42),dp(26),side-dp(24),Luxe.ink(),true);
                write(canvas,getString(NAMES[i]),left+side/2,top+dp(65),dp(13),side-dp(20),Theme.getColor(Theme.key_windowBackgroundWhiteGrayText),false);
            }
        }
    }
}

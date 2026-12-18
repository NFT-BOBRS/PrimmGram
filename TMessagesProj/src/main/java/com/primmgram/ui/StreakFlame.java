/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.View;
import com.primmgram.streak.StreakLedger;

public final class StreakFlame extends View {
    private static final int[] COLORS = {0xffff9764,0xffffca4b,0xff4ee5ba,0xff73c8ff,0xffe990ff};
    public static int color(int days) { return COLORS[StreakLedger.level(days)]; }
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path flame = new Path();
    private final int days;

    public StreakFlame(Context context, int days) {
        super(context);
        this.days = days;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        flame.moveTo(0,38);
        flame.cubicTo(-27,38,-42,10,-23,-16);
        flame.quadTo(-21,-3,-13,0);
        flame.cubicTo(2,-11,-7,-29,-3,-43);
        flame.cubicTo(31,-20,45,31,0,38);
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused) invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        int level=StreakLedger.level(days);
        boolean moving=MotionPolicy.ambientMotionEnabled() && hasWindowFocus();
        float t=moving ? SystemClock.uptimeMillis() / (310f - level*32f) : 0;
        int save=canvas.save();
        canvas.translate(getWidth()/2f,getHeight()/2f);
        float unit=Math.min(getWidth(),getHeight())/128f;
        canvas.scale(unit,unit);
        paint.setColor(color(days));
        for(int i=0;i<=level;i++) {
            double angle=t*.35+i*6.283/(1+level);
            canvas.drawCircle((float)Math.cos(angle)*49,(float)Math.sin(angle)*49,2+i*.3f,paint);
        }
        canvas.scale(1,1+.055f*(float)Math.sin(t),0,38);
        canvas.drawPath(flame,paint);
        canvas.scale(.49f,.53f,0,38);
        paint.setColor(0xfffff1ca);
        canvas.drawPath(flame,paint);
        canvas.restoreToCount(save);
        if(moving) postInvalidateDelayed(32);
    }
}

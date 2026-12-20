/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import androidx.core.graphics.ColorUtils;
import com.primmgram.design.DesignEngine;
import com.primmgram.design.Studio;
import org.telegram.ui.ActionBar.Theme;
import static org.telegram.messenger.AndroidUtilities.dp;
import static com.primmgram.design.Studio.Option.*;

/** Reusable, resolution-independent wallpaper. Also drives the Studio sample. */
public final class StudioArt {
    private final PixelWallpaper landscape = new PixelWallpaper();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wave = new Path();
    private final Matrix matrix = new Matrix();
    private LinearGradient gradient;
    private int lastW, lastH, lastBase, lastAccent, lastMode;

    public void draw(Canvas c, MotionPolicy.AmbientView host, int mode, boolean preview) {
        int w = host.getWidth(), h = host.getHeight();
        if (w == 0 || h == 0 || mode <= 0) return;
        if (mode == 4) {
            landscape.draw(c,0,0,w,h,Theme.isCurrentThemeDark());
            return;
        }
        int base = Theme.getColor(Theme.key_windowBackgroundWhite);
        int tint = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText);
        boolean animate = host.canAnimate();
        long period = (long) (18000 / Studio.scale(SPEED));
        float phase = animate ? (SystemClock.uptimeMillis() % period) * 6.283185f / period : 0;
        if (lastW != w || lastH != h || lastBase != base || lastAccent != tint || lastMode != mode) {
            lastW=w; lastH=h; lastBase=base; lastAccent=tint; lastMode=mode;
            int other = mode == 3 ? 0xff16dabe : mode == 2 ? 0xff498cff : 0xffbf69ff;
            gradient = new LinearGradient(0, 0, w, h,
                    new int[]{ColorUtils.blendARGB(base,tint,.27f),ColorUtils.blendARGB(base,other,.17f),
                            ColorUtils.blendARGB(base,tint,.09f)},null,Shader.TileMode.MIRROR);
        }
        matrix.setTranslate(w*.38f*(float)Math.sin(phase),h*.17f*(float)Math.cos(phase));
        gradient.setLocalMatrix(matrix);
        paint.setShader(gradient);
        paint.setAlpha(255);
        c.drawRect(0,0,w,h,paint);
        paint.setShader(null);
        if (mode >= 2) {
            for (int i=0;i<4;i++) {
                float y = h*(.18f+i*.17f);
                float bend = h*.28f*(float)Math.sin(phase+i);
                wave.rewind();
                wave.moveTo(0,y);
                wave.cubicTo(w*.34f,y+bend,w*.68f,y-bend,w,y+bend*.5f);
                if (mode == 3) {
                    wave.lineTo(w,y+h*.14f);
                    wave.cubicTo(w*.7f,y-bend+h*.19f,w*.3f,y+bend+h*.22f,0,y+h*.05f);
                } else {
                    wave.lineTo(w,h);
                    wave.lineTo(0,h);
                }
                wave.close();
                paint.setColor(mode == 2 ? tint : i%2==0 ? 0xff00d9b9 : 0xff996aff);
                paint.setAlpha(mode==2 ? 17 : 40);
                c.drawPath(wave,paint);
            }
        }
        if (animate) host.postInvalidateDelayed(preview ? 32 : 50);
    }

    public static final class Preview extends MotionPolicy.AmbientView {
        private final StudioArt art = new StudioArt();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clip = new Path();
        private final RectF box = new RectF();
        private LinearGradient finish;
        private int finishWidth, finishColor;
        public Preview(Context context) { super(context); }

        @Override protected void onDraw(Canvas c) {
            int w=getWidth(), h=getHeight();
            float r=dp(20)*Studio.scale(CORNER);
            int save=c.save();
            clip.rewind();
            box.set(dp(10),dp(6),w-dp(10),h-dp(6));
            if (DesignEngine.isPixel()) PixelArt.path(clip,box.left,box.top,box.right,box.bottom,dp(4),true,true);
            else clip.addRoundRect(box,r,r,Path.Direction.CW);
            c.clipPath(clip);
            c.drawColor(Theme.getColor(Theme.key_windowBackgroundGray));
            art.draw(c,this,Studio.wallpaper().get(),true);
            p.setTypeface(DesignEngine.isPixel() ? PixelArt.font(true) : null);
            int tint = DesignEngine.isPrism() ? 0xff916aff : Theme.getColor(Theme.key_windowBackgroundWhiteBlueText);
            if (w > 0 && (finish == null || finishWidth != w || finishColor != tint)) {
                finishWidth = w;
                finishColor = tint;
                finish = new LinearGradient(0, 0, w * .5f, 0, ColorUtils.setAlphaComponent(tint, 55),
                        0x04ffffff, Shader.TileMode.MIRROR);
            }
            for(int i=0;i<2;i++){
                int bg=Theme.getColor(i==0?Theme.key_chat_inBubble:Theme.key_chat_outBubble);
                int fg=Theme.getColor(i==0?Theme.key_chat_messageTextIn:Theme.key_chat_messageTextOut);
                float x=i==0?dp(23):w*.35f, y=dp(19+i*50);
                float width=i==0?w*.47f:w*.56f;
                float radius=SHAPE.get()==1?dp(7):SHAPE.get()==2?dp(21):r;
                p.setColor(bg);
                if (FILL.get()==2) p.setAlpha(210);
                if (DesignEngine.isPixel()) {
                    PixelArt.box(c,p,x,y,x+width,y+dp(42),dp(3));
                    PixelArt.bevel(c,p,x,y,x+width,y+dp(42),220,false);
                } else c.drawRoundRect(x,y,x+width,y+dp(42),radius,radius,p);
                if (!DesignEngine.isPixel() && (FILL.get()!=0 || DesignEngine.isPrism())) {
                    p.setShader(finish);
                    p.setAlpha(255);
                    c.drawRoundRect(x,y,x+width,y+dp(42),radius,radius,p);
                    p.setShader(null);
                    if (FILL.get()==2) {
                        p.setColor(0x55ffffff);
                        p.setStyle(Paint.Style.STROKE);
                        c.drawRoundRect(x,y,x+width,y+dp(42),radius,radius,p);
                        p.setStyle(Paint.Style.FILL);
                    }
                }
                p.setColor(fg); p.setTextSize(dp(14));
                String text = i==0 ? "PrimmGram" : StylePicker.currentName();
                p.setTextSize(Math.max(1,Math.min(dp(14), dp(14)*(width-dp(22))/Math.max(1,p.measureText(text)))));
                c.drawText(text,x+dp(11),y+dp(26),p);
            }
            c.restoreToCount(save);
        }
    }
}

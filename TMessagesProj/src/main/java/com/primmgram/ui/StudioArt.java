/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import androidx.core.graphics.ColorUtils;
import com.primmgram.design.DesignEngine;
import com.primmgram.PrimmGramSettings;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.LocaleController;
import com.primmgram.design.Studio;
import org.telegram.ui.ActionBar.Theme;
import static org.telegram.messenger.AndroidUtilities.dp;
import static com.primmgram.design.Studio.Option.*;

/** Reusable, resolution-independent wallpaper. Also drives the Studio sample. */
public final class StudioArt {
    private final DotArt.Sheet dots = new DotArt.Sheet();
    private final Water.Depths sea = new Water.Depths();
    private final PixelWallpaper landscape = new PixelWallpaper();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wave = new Path();
    private final Matrix matrix = new Matrix();
    private LinearGradient gradient, ribbon;
    private int lastW, lastH, lastBase, lastAccent, lastMode;

    public void draw(Canvas c, MotionPolicy.AmbientView host, int mode, boolean preview) {
        int w = host.getWidth(), h = host.getHeight();
        if (w == 0 || h == 0 || mode <= 0) return;
        boolean depth = org.telegram.messenger.camera.ProOptions.Key.DEPTH.on() && host.canAnimate();
        float drift = depth ? (float) Math.sin((SystemClock.uptimeMillis()%16000) * Math.PI/8000) : 0;
        if (mode == 4 && DesignEngine.isNothing()) {
            dots.draw(c, w, h, Theme.isCurrentThemeDark());
            return;
        }
        if (mode == 4 && DesignEngine.isWater()) {
            sea.draw(c, host, w, h, Theme.isCurrentThemeDark());
            if (host.canAnimate()) Water.next(host);
            return;
        }
        if (mode == 4) {
            if (depth) { c.save(); c.scale(1.055f,1.055f,w*.5f,h*.5f); c.translate(drift*w*.023f,0); }
            landscape.draw(c,0,0,w,h,Theme.isCurrentThemeDark());
            if (depth) { c.restore(); host.postInvalidateDelayed(50); }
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
            ribbon = new LinearGradient(0,0,w,h*.16f,
                    mode == 3 ? new int[]{0x001eccff,0x6844d9d4,0x60b18dff,0x005578f9}
                              : new int[]{ColorUtils.setAlphaComponent(tint,10),ColorUtils.setAlphaComponent(tint,35),0x0953bbd5},
                    null,Shader.TileMode.MIRROR);
            gradient = new LinearGradient(0, 0, w, h,
                    new int[]{ColorUtils.blendARGB(base,tint,.27f),ColorUtils.blendARGB(base,other,.17f),
                            ColorUtils.blendARGB(base,tint,.09f)},null,Shader.TileMode.MIRROR);
        }
        matrix.setTranslate(w*(.38f*(float)Math.sin(phase)-drift*.14f),h*.17f*(float)Math.cos(phase));
        gradient.setLocalMatrix(matrix);
        paint.setShader(gradient);
        paint.setAlpha(255);
        c.drawRect(0,0,w,h,paint);
        paint.setShader(null);
        if (mode >= 2) {
            paint.setShader(ribbon);
            for (int i=0;i<4;i++) {
                float y = h*(.18f+i*.17f + drift*(i-1.5f)*.045f);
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
                matrix.setTranslate(w*(float)Math.sin(phase+i)*.3f, y);
                ribbon.setLocalMatrix(matrix);
                paint.setAlpha(i%2==0 ? 205 : 145);
                c.drawPath(wave,paint);
            }
            paint.setShader(null);
        }
        if (animate) host.postInvalidateDelayed(preview ? 32 : 50);
    }

    public static final class Preview extends MotionPolicy.AmbientView {
        private final StudioArt art = new StudioArt();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clip = new Path();
        private final RectF box = new RectF();
        private final BubbleSkin bubbles = new BubbleSkin();
        private com.primmgram.design.DesignSystem previewStyle;
        private String styleName;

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
            if (previewStyle != DesignEngine.system()) {
                previewStyle = DesignEngine.system();
                int font = PrimmGramSettings.chatFont();
                p.setTypeface(PrimmGramSettings.typeface(font,false));
                styleName = StylePicker.currentName();
            }
            boolean rtl = LocaleController.isRTL;
            int tint = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText);
            float margin = dp(26);
            for (int i = 0; i < 2; i++) {
                boolean outgoing = i == 1;
                String text = outgoing ? styleName : "PrimmGram";
                p.setTextSize(dp(14));
                float line = p.measureText(text);
                float width = Math.min(w - 2*margin, line + dp(34));
                if (width <= dp(26)) continue;
                if (line > width - dp(26)) p.setTextSize(dp(14)*(width-dp(26))/line);
                float x = outgoing != rtl ? w - margin - width : margin;
                float y = dp(19+i*50);
                p.setColor(Theme.getColor(outgoing ? Theme.key_chat_outBubble : Theme.key_chat_inBubble));
                bubbles.preview(c,p,DesignEngine.system(),SHAPE.get(),FILL.get(),tint,
                        x,y,x+width,y+dp(42),org.telegram.messenger.AndroidUtilities.density,
                        dp(SharedConfig.bubbleRadius),outgoing != rtl);
                p.setColor(Theme.getColor(outgoing ? Theme.key_chat_messageTextOut : Theme.key_chat_messageTextIn));
                p.setTextAlign(rtl ? Paint.Align.RIGHT : Paint.Align.LEFT);
                c.drawText(text,rtl ? x+width-dp(13) : x+dp(13),y+dp(21)-(p.ascent()+p.descent())/2,p);
            }
            c.restoreToCount(save);
        }
    }
}

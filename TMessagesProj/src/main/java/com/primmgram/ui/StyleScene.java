/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import androidx.core.graphics.ColorUtils;
import com.primmgram.design.DesignSystem;

/** Artwork for appearance settings. Composed at a fixed height, with extra scenery on wide cards. */
final class StyleScene {
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final BubbleSkin bubbles = new BubbleSkin();
    private PixelWallpaper mountains;
    private LinearGradient sky;
    private int start, end;

    private Water.Depths sea;
    private Water.Fill waves;

    void draw(Canvas c, android.view.View host, DesignSystem style, int w, int h, int base, int accent, boolean dark, boolean chat) {
        if (w <= 0 || h <= 0) return;
        int save = c.save();
        c.clipRect(0,0,w,h);
        if (style == DesignSystem.PIXEL) {
            if (mountains == null) mountains = new PixelWallpaper();
            mountains.draw(c,0,0,w,h,dark);
        } else if (style == DesignSystem.WATER) {
            if (sea == null) {
                sea = new Water.Depths();
                waves = new Water.Fill(false);
            }
            sea.draw(c, host, w, h, dark);
            waves.draw(c, 0, 0, w, h, .3f, h / 26f, Water.seconds(), .4f, 0x5c2fb9da, 0x4d7fe3f7);
            Water.next(host);
        } else if (style == DesignSystem.NOTHING) {
            c.drawColor(dark ? 0xff000000 : 0xffe9e9e9);
            DotArt.halftone(c, w, h, h / 13f, dark ? 0x8cffffff : 0x73000000, brush);
        } else {
            int a, b;
            switch (style) {
                case PRISM: a=0xff5943c9; b=0xffe98ab4; break;
                case LIQUID_GLASS: a=0xff266798; b=0xff82e4de; break;
                case CLASSIC: a=0xffb4d7c6; b=0xffe3e5b7; break;
                default:
                    a=ColorUtils.blendARGB(base,accent,.54f);
                    b=ColorUtils.blendARGB(base,accent,.14f);
            }
            if (dark && style != DesignSystem.MATERIAL3_EXPRESSIVE) {
                a=ColorUtils.blendARGB(a,base,.46f);
                b=ColorUtils.blendARGB(b,base,.52f);
            }
            if (sky == null || start != a || end != b) {
                start=a; end=b;
                sky = new LinearGradient(0,0,135,86,a,b,Shader.TileMode.MIRROR);
            }
            c.scale(h/86f,h/86f);
            float width = w*86f/h;
            brush.setColor(0xffffffff);
            brush.setShader(sky);
            c.drawRect(0,0,width,86,brush);
            brush.setShader(null);
            c.translate(width-160,0);
            switch (style) {
                case PRISM: crystal(c); break;
                case LIQUID_GLASS: tide(c); break;
                case CLASSIC: pattern(c,dark); break;
                default: petals(c,accent);
            }
        }
        c.restoreToCount(save);
        if (chat) {
            save = c.save();
            if (org.telegram.messenger.LocaleController.isRTL) c.scale(-1,1,w*.5f,h*.5f);
            conversation(c,style,w,h,accent,dark);
            c.restoreToCount(save);
        }
    }

    private void petals(Canvas c, int accent) {
        brush.setColor(ColorUtils.setAlphaComponent(accent,64));
        for (int i=0;i<10;i++) {
            double angle = i*Math.PI/5;
            c.drawCircle(122+30*(float)Math.cos(angle),11+30*(float)Math.sin(angle),14,brush);
        }
        c.drawCircle(122,11,26,brush);
        brush.setColor(0x5cffffff);
        c.drawCircle(122,11,15,brush);
        brush.setStyle(Paint.Style.STROKE);
        brush.setStrokeWidth(10);
        c.drawCircle(14,86,27,brush);
        brush.setStyle(Paint.Style.FILL);
    }

    private void tide(Canvas c) {
        for (int i=0;i<3;i++) {
            path.rewind();
            path.moveTo(-50,25+i*18);
            path.cubicTo(32,107+i*4,88,10+i*20,168,12+i*14);
            path.lineTo(168,90);
            path.lineTo(-50,90);
            path.close();
            brush.setColor(i==0 ? 0x665af5eb : i==1 ? 0x55395fd5 : 0x55352486);
            c.drawPath(path,brush);
        }
        lens(c,114,10,24);
        lens(c,26,72,10);
        lens(c,47,62,4);
    }

    private void lens(Canvas c,float x,float y,float r) {
        brush.setColor(0x26ffffff);
        c.drawCircle(x,y,r,brush);
        brush.setStyle(Paint.Style.STROKE);
        brush.setStrokeWidth(1);
        brush.setColor(0x8cffffff);
        c.drawCircle(x,y,r,brush);
        brush.setStyle(Paint.Style.FILL);
        brush.setColor(0xbeffffff);
        c.drawCircle(x-r*.48f,y-r*.56f,r*.13f,brush);
    }

    private void crystal(Canvas c) {
        triangle(c,0x81674af8,55,0,154,0,88,58);
        triangle(c,0x933ce3ef,154,0,88,58,139,39);
        triangle(c,0x62ffffff,154,0,139,39,168,12);
        triangle(c,0x80ffc2cb,55,0,88,58,13,31);
        triangle(c,0x878378fa,13,31,88,58,26,86);
        triangle(c,0x67423b9d,26,86,88,58,116,86);
        triangle(c,0x75efbcff,139,39,88,58,116,86);
    }

    private void triangle(Canvas c,int color,float x,float y,float u,float v,float l,float t) {
        path.rewind();
        path.moveTo(x,y); path.lineTo(u,v); path.lineTo(l,t); path.close();
        brush.setColor(color);
        c.drawPath(path,brush);
    }

    private void pattern(Canvas c,boolean dark) {
        brush.setStyle(Paint.Style.STROKE);
        brush.setStrokeJoin(Paint.Join.ROUND);
        brush.setStrokeWidth(1.3f);
        brush.setColor(dark ? 0x48ffffff : 0x45406b52);
        for (int i=0;i<5;i++) {
            for (int j=0;j<3;j++) {
                float x=8+i*34+j%2*12, y=12+j*32;
                path.rewind();
                if ((i+j)%2==0) {
                    path.moveTo(x-9,y); path.lineTo(x+8,y-7); path.lineTo(x+4,y+7);
                    path.lineTo(x-2,y+2); path.close();
                    path.moveTo(x-2,y+2); path.lineTo(x+3,y-2);
                } else {
                    path.moveTo(x,y-8); path.quadTo(x,y,x+8,y); path.quadTo(x,y,x,y+8);
                    path.quadTo(x,y,x-8,y); path.quadTo(x,y,x,y-8);
                }
                c.drawPath(path,brush);
            }
        }
        brush.setStyle(Paint.Style.FILL);
    }

    private void conversation(Canvas c,DesignSystem style,int w,int h,int accent,boolean dark) {
        float u=Math.min(w/133f,h/86f);
        boolean pixel=style==DesignSystem.PIXEL;
        int incoming=dark ? 0xff282835 : 0xfffdfdff;
        int outgoing=accent;
        switch (style) {
            case PRISM: outgoing=dark ? 0xff342866 : 0xff6653bc; break;
            case LIQUID_GLASS: outgoing=dark ? 0xff094357 : 0xff17527f; break;
            case CLASSIC: outgoing=dark ? 0xff295750 : 0xffdbf8c5; break;
            case PIXEL: outgoing=0xff493880; break;
            case WATER: outgoing=dark ? 0xff0f6b86 : 0xff00809f; incoming=dark ? 0xff0d2c3b : 0xfff7fdff; break;
            case NOTHING: outgoing=dark ? 0xffffffff : 0xff0d0d0d; incoming=dark ? 0xff333333 : 0xffffffff; break;
            default: break;
        }
        for (int i=0;i<2;i++) {
            boolean sent=i==1;
            float l=sent ? w*.5f-12*u : w*.5f-59*u;
            float t=(sent ? 46 : 12)*u+(h-86*u)/2;
            float r=l+(sent ? 71 : 75)*u;
            int color=sent ? outgoing : incoming;
            brush.setColor(color);
            bubbles.preview(c,brush,style,0,0,accent,l,t,r,t+28*u,u,13*u,sent);
            int ink=ColorUtils.calculateLuminance(color)>.38 ? 0xff142032 : 0xffffffff;
            float line=pixel ? 0 : 1.5f*u;
            for (int k=0;k<2;k++) {
                float y=t+(9+7*k)*u;
                brush.setColor(ColorUtils.setAlphaComponent(ink,k==0 ? 149 : 88));
                c.drawRoundRect(l+10*u,y,r-(k==0 ? 15 : 33)*u,y+3*u,line,line,brush);
            }
            if (sent) {
                brush.setColor(style==DesignSystem.NOTHING ? com.primmgram.design.ColorScheme.SIGNAL : ColorUtils.setAlphaComponent(ink,201));
                brush.setStrokeWidth(1.5f*u);
                brush.setStrokeCap(pixel ? Paint.Cap.SQUARE : Paint.Cap.ROUND);
                for (int k=0;k<2;k++) {
                    float x=r-(16-4*k)*u,y=t+19*u;
                    if (pixel) {
                        for (int j=-1;j<3;j++) {
                            float top=y-2*Math.abs(j)*u;
                            c.drawRect(x+2*j*u,top,x+2*(j+1)*u,top+2*u,brush);
                        }
                    } else {
                        c.drawLine(x-2*u,y-2*u,x,y,brush);
                        c.drawLine(x,y,x+4*u,y-5*u,brush);
                    }
                }
            }
        }
    }
}

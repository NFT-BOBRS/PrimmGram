/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import com.primmgram.design.DesignEngine;
import org.telegram.messenger.AndroidUtilities;
import static org.telegram.messenger.AndroidUtilities.dp;

/** Pixel geometry is drawn at the final scale. Photos, emoji and touch targets are untouched. */
public final class PixelArt {
    private PixelArt() {}

    public static Typeface font(boolean bold) {
        Typeface face = AndroidUtilities.getTypeface(bold ? "fonts/pggrid-bold.ttf" : "fonts/pggrid-regular.ttf");
        return face != null ? face : Typeface.MONOSPACE;
    }

    public static Typeface heading() {
        return DesignEngine.isPixel() ? font(true) : DesignEngine.isNothing() ? DotArt.font() : AndroidUtilities.bold();
    }

    /** Plain text in the face of the current style. */
    public static Typeface body() {
        return DesignEngine.isPixel() ? font(false) : Typeface.DEFAULT;
    }

    public static void path(Path path,float l,float t,float r,float b,float unit,boolean top,boolean bottom) {
        float s = Math.max(0,Math.min(unit,Math.min(r-l,b-t)/5));
        float a = top ? s : 0, z = bottom ? s : 0;
        path.moveTo(l+2*a,t);
        path.lineTo(r-2*a,t); path.rLineTo(0,a); path.rLineTo(a,0); path.rLineTo(0,a); path.rLineTo(a,0);
        path.lineTo(r,b-2*z); path.rLineTo(-z,0); path.rLineTo(0,z); path.rLineTo(-z,0); path.rLineTo(0,z);
        path.lineTo(l+2*z,b); path.rLineTo(0,-z); path.rLineTo(-z,0); path.rLineTo(0,-z); path.rLineTo(-z,0);
        path.lineTo(l,t+2*a); path.rLineTo(a,0); path.rLineTo(0,-a); path.rLineTo(a,0); path.close();
    }

    /** Non-overlapping scanlines preserve the original paint, including tint and alpha. */
    public static void box(Canvas c,Paint p,float l,float t,float r,float b,float unit) {
        l=Math.round(l); t=Math.round(t); r=Math.round(r); b=Math.round(b);
        float s=Math.min(Math.round(unit),(int)(Math.min(r-l,b-t)/5));
        if (s<=0) { c.drawRect(l,t,r,b,p); return; }
        c.drawRect(l+2*s,t,r-2*s,t+s,p);
        c.drawRect(l+s,t+s,r-s,t+2*s,p);
        c.drawRect(l,t+2*s,r,b-2*s,p);
        c.drawRect(l+s,b-2*s,r-s,b-s,p);
        c.drawRect(l+2*s,b-s,r-2*s,b,p);
    }

    public static void bevel(Canvas c,Paint p,float l,float t,float r,float b,int alpha,boolean down) {
        if (r-l<dp(14) || b-t<dp(12)) return;
        int old=p.getColor();
        int s=dp(2);
        p.setColor((down?0x00121037:0x00ffffff) | (alpha/3 << 24));
        c.drawRect(l+3*s,t,r-3*s,t+s,p);
        c.drawRect(l,t+3*s,l+s,b-3*s,p);
        p.setColor((down?0x00ffffff:0x00121037) | (alpha/3 << 24));
        c.drawRect(l+3*s,b-s,r-3*s,b,p);
        c.drawRect(r-s,t+3*s,r,b-3*s,p);
        p.setColor(old);
    }

    public static void mark(Canvas c,Paint p,float x,float y,float size,int left,int right,int base) {
        float u=size/16;
        int old=p.getColor();
        for (int row=0; row<7; row++) {
            float top=y+(1+row*2)*u;
            p.setColor(left);
            c.drawRect(x+(7-row)*u,top,x+8*u,top+2*u,p);
            p.setColor(right);
            c.drawRect(x+8*u,top,x+(9+row)*u,top+2*u,p);
            if (row>=3) {
                p.setColor(base);
                c.drawRect(x+(10-row)*u,top,x+(6+row)*u,top+2*u,p);
            }
        }
        p.setColor(old);
    }

    // One bit per cell in a 12 x 12 tile, most significant bit on the left.
    private static final int[] CHAT = {0,0x3fc,0x402,0x801,0x801,0x999,0x801,0x402,0x37c,0x180,0x100,0};
    private static final int[] PERSON = {0x0f0,0x108,0x204,0x204,0x108,0x0f0,0,0x3fc,0x402,0x801,0x801,0x7fe};
    private static final int[] COG = {0x0f0,0x6f6,0x7fe,0x39c,0x30c,0xf0f,0xf0f,0x30c,0x39c,0x7fe,0x6f6,0x0f0};
    private static final int[] FEED = {0,0xffc,0x804,0xba7,0xba5,0x805,0xbf5,0x805,0xbf5,0x805,0xffe,0};
    private static final int[] PHONE = {0,0x380,0x440,0x840,0x880,0x480,0x240,0x13c,0x082,0x042,0x03c,0};

    // Filled silhouettes keep the negative space of the small details.
    private static final int[] CHAT_ON = {0,0x3fc,0x7fe,0xfff,0xfff,0x999,0xfff,0x7fe,0x3fc,0x1c0,0x180,0};
    private static final int[] PERSON_ON = {0x0f0,0x1f8,0x3fc,0x3fc,0x1f8,0x0f0,0,0x3fc,0x7fe,0xfff,0xfff,0x7fe};
    private static final int[] COG_ON = {0x0f0,0x6f6,0x7fe,0x3fc,0x79e,0xf0f,0xf0f,0x79e,0x3fc,0x7fe,0x6f6,0x0f0};
    private static final int[] FEED_ON = {0,0xffc,0xffc,0xc5f,0xc5d,0xffd,0xc0d,0xffd,0xc0d,0xffd,0xffe,0};
    private static final int[] PHONE_ON = {0,0x380,0x7c0,0xfc0,0xf80,0x780,0x3c0,0x1fc,0x0fe,0x07e,0x03c,0};

    private static int[] tabRows(PrimmGlyphs.Glyph glyph, boolean selected) {
        switch (glyph) {
            case SETTINGS: return selected ? COG_ON : COG;
            case CONTACTS: return selected ? PERSON_ON : PERSON;
            case NEWS: return selected ? FEED_ON : FEED;
            case CALLS: return selected ? PHONE_ON : PHONE;
            default: return selected ? CHAT_ON : CHAT;
        }
    }

    /** The same signs in dots; the dots inside grow with the selection. */
    static void dots(Canvas c, Paint p, PrimmGlyphs.Glyph glyph, float cx, float cy, float size, float selection) {
        final int[] off = tabRows(glyph, false), on = tabRows(glyph, true);
        final float unit = size / 12, left = cx - 6 * unit, top = cy - 6 * unit;
        for (int row = 0; row < 12; row++) {
            for (int i = 0; i < 12; i++) {
                final int bit = 0x800 >> i;
                final float full = (off[row] & bit) != 0 ? 1 - selection : 0, r = full + ((on[row] & bit) != 0 ? selection : 0);
                if (r > .02f) c.drawCircle(left + (i + .5f) * unit, top + (row + .5f) * unit, unit * .47f * r, p);
            }
        }
    }

    static void tab(Canvas c, Paint p, PrimmGlyphs.Glyph glyph,float cx,float cy,float size,boolean selected) {
        int[] rows = tabRows(glyph, selected);
        int unit=Math.max(1,Math.round(size/12));
        int left=Math.round(cx)-6*unit, top=Math.round(cy)-6*unit;
        for (int row=0; row<12; row++) {
            int bits=rows[row];
            for (int i=0; i<12; i++) {
                if ((bits & (0x800>>i))==0) continue;
                int x=left+i*unit, y=top+row*unit;
                c.drawRect(x,y,x+unit,y+unit,p);
            }
        }
    }
}

/* PrimmGram, GPL v2 or later. */
package com.primmgram.design;

import java.util.Arrays;

/** Small, deterministic, opaque sprite. Render once, scale without interpolation. */
public final class PixelLandscape {
    private PixelLandscape() {}

    private static final int[] NIGHT = {
            0xff161630,0xff29204e,0xff493377,0xff8151a2,0xffd379ac,0xffffcb9c,
            0xff554685,0xff393766,0xff232348,0xff151831,0xff64e5da,0xff97a0fc};
    private static final int[] DAY = {
            0xff8aceed,0xffa4def7,0xffc7eafa,0xffffe0b5,0xffffc4a4,0xfffff8ce,
            0xffb5a0cf,0xff8488bc,0xff425887,0xff25345e,0xff72cfcb,0xffe1f7fc};

    public static int[] render(int w, int h, boolean dark) {
        int[] p = dark ? NIGHT : DAY;
        int[] pixels = new int[w * h];
        int water = h * 7 / 10;
        int r = Math.max(2, Math.min(w, h) / 9);
        int sx = w * 7 / 10, sy = h * 34 / 100;
        for (int y = 0; y < h; y++) {
            int k = y * 100 / h;
            int sky = k < 17 ? 0 : k < 28 ? 1 : k < 36 ? 2 : k < 43 ? 3 : 4;
            int sea = dark ? (k < 80 ? 2 : k < 90 ? 1 : 0) : (k < 85 ? 1 : 0);
            Arrays.fill(pixels, y*w, (y+1)*w, p[y < water ? sky : sea]);
        }
        for (int i = 0; i < w / 3; i++) {
            int x = ((11 + 977 * i) % 1597) * w / 1597, y = (i*i*17 + 3*i + 5) % Math.max(1,h*4/10);
            if (dark) {
                rect(pixels,w,h,x,y,1,1,p[11]);
                if (i%7 == 0) {
                    rect(pixels,w,h,x-1,y,3,1,p[5]);
                    rect(pixels,w,h,x,y-1,1,3,p[5]);
                }
            } else if (i%6 == 0) {
                rect(pixels,w,h,x-5,y,13,2,p[11]);
                rect(pixels,w,h,x-2,y-2,6,2,p[11]);
            }
        }
        for (int y = -r; y <= r; y++) {
            int width = (int)Math.sqrt(r*r - y*y);
            if (y < 1 || y%4 != 0) rect(pixels,w,h,sx-width,sy+y,2*width+1,1,p[5]);
        }
        for (int layer = 0; layer < 3; layer++) {
            for (int x = 0; x < w; x++) {
                double t = (double)x / w;
                double ridge = Math.abs(Math.sin(t * (6+layer) + layer*3.5))
                        + .31*Math.abs(Math.sin(t*21+layer)) + .07*Math.sin(t*57);
                int y = (int)(h * (.59 + layer*.06 - .153*ridge));
                rect(pixels,w,h,x,y,1,water-y,p[6+layer]);
                if (layer==0 && y < h*.422) rect(pixels,w,h,x,y,1,1+(x/3)%2,p[11]);
            }
        }
        for (int y = water; y < h; y += 2) {
            int drift = (y*13%9)-4;
            rect(pixels,w,h,sx-r/2+drift,y,r+drift,1,p[(y%3==0)?5:3]);
            rect(pixels,w,h,(y*37)%w,y,2+y%9,1,p[dark?7:11]);
        }
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < w/3; j++) {
                int x = i==0 ? j : w-1-j;
                int y = water + j*h/w + (int)(Math.sin(j*.5)*2) + i*h/13;
                rect(pixels,w,h,x,y,1,h-y,p[9]);
                if (j % 7 == 1) {
                    int size = 3 + (w/3-j)*Math.min(w,h)/w/2;
                    for (int k = 0; k < size; k++) {
                        int half = (k + (k%4))/4;
                        rect(pixels,w,h,x-half,y-size+k,half*2+1,1,p[9]);
                    }
                    rect(pixels,w,h,x-1,y,3,1,p[10]);
                }
            }
        }
        return pixels;
    }

    private static void rect(int[] pixels,int w,int h,int x,int y,int width,int height,int color) {
        int left=Math.max(0,x), right=Math.min(w,x+width);
        if (right<=left) return;
        for (int row=Math.max(0,y); row<Math.min(h,y+height); row++) {
            Arrays.fill(pixels,row*w+left,row*w+right,color);
        }
    }
}

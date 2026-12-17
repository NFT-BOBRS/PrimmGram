/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

import static org.junit.Assert.*;
import org.junit.Test;

public class NamePaletteTest {
    @Test public void readableInBothModes() {
        for (int seed : new int[]{0xff7c3aed,0xff3390ec,0xff0ea5e9,0xff10b981,0xfff59e0b,0xffef4444,0xffec4899,0xff6b7280}) {
            for (boolean dark : new boolean[]{false,true}) {
                ColorScheme s = ColorScheme.fromSeed(seed, dark);
                for (int i=1; i<=6; i++) {
                    int c = NamePalette.color(0, i, dark);
                    for (ColorRole role : new ColorRole[]{ColorRole.SURFACE, ColorRole.SURFACE_CONTAINER, ColorRole.SURFACE_CONTAINER_LOWEST}) {
                        int base = s.get(role);
                        for (MaterialLayout.Row row : MaterialLayout.Row.values()) {
                            int tint = s.get(row == MaterialLayout.Row.PLAIN ? ColorRole.ON_SURFACE : ColorRole.PRIMARY);
                            int bg = blend(base,tint,row.alpha);
                            double ratio = ColorMath.contrast(c,bg);
                            assertTrue(i+" "+role+" "+row+" "+dark+" "+ratio,ratio>=4.5);
                        }
                        assertTrue(ColorMath.contrast(c,blend(base,c,31)) >= 4.5);
                    }
                }
            }
        }
    }
    private static int blend(int bg,int fg, int opacity) {
        int rgb=0xff000000;
        for(int k=0; k<=16;k+=8) {
            rgb |= (((bg>>k&255)*(255-opacity)+(fg>>k&255)*opacity+127)/255)<<k;
        }
        return rgb;
    }
    @Test public void stableChoiceAndFallback() {
        for(long id:new long[]{Long.MIN_VALUE,-34343434341L,42,Long.MAX_VALUE}) {
            assertEquals(NamePalette.color(id,0,true), NamePalette.color(id,99,true));
            assertEquals(NamePalette.color(id,0,false), NamePalette.color(id,-2,false));
            assertEquals(NamePalette.color(1,3,true), NamePalette.color(id,3,true));
        }
    }
    @Test public void safeLabels() {
        assertEquals("",NamePalette.clean(null));
        assertEquals("Друг",NamePalette.clean(" Д\nр\u202Eуг "));
        assertEquals("12345678901⭐",NamePalette.clean("12345678901⭐!"));
        assertEquals("12345678901🔥",NamePalette.clean("12345678901🔥!"));
    }
}

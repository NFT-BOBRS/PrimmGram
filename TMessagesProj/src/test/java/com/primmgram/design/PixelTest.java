/* PrimmGram, GPL v2 or later. */
package com.primmgram.design;

import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public class PixelTest {
    @Test public void pixelStyleRoundTripsWithItsWallpaper() {
        assertSame(DesignSystem.PIXEL, DesignSystem.fromId("pixel"));
        assertTrue(DesignSystem.PIXEL.usesMaterialLayout());
        String code = "PG1:pixel:primmgram:ff7c3aed:11114000";
        ThemeCode decoded = ThemeCode.parse(code);
        assertNotNull(decoded);
        assertEquals(4, decoded.values[4]);
        assertEquals(code, decoded.encode());
        assertNull(ThemeCode.parse(code.replace("14000","15000")));
        assertNull(ThemeCode.parse(code.replace("pixel","notpixel")));
    }

    @Test public void pixelWallpaperIsOpaqueAndStableAcrossAspectRatios() {
        for (int[] size : new int[][]{{32,32}, {124,52}, {108,234}, {256,45}, {256,384}}) {
            int w=size[0], h=size[1];
            int[] day=PixelLandscape.render(w,h,false);
            int[] night=PixelLandscape.render(w,h,true);
            assertEquals(w*h,day.length);
            assertArrayEquals(night,PixelLandscape.render(w,h,true));
            assertFalse(Arrays.equals(day,night));
            for (int c : day) assertEquals(255,c>>>24);
            for (int c : night) assertEquals(255,c>>>24);
        }
    }
}

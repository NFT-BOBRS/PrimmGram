/* PrimmGram, GPL v2 or later. */
package com.primmgram.design;

import java.util.HashSet;
import org.junit.Test;
import static org.junit.Assert.*;
import static com.primmgram.design.DesignSystem.*;

public class StyleGeometryTest {
    @Test public void cacheChangesWithStyleShapeAndRadius() {
        HashSet<Integer> keys = new HashSet<>();
        for (DesignSystem style : values()) {
            for (int shape=0;shape<3;shape++) {
                for (int radius=0;radius<=100;radius++) {
                    assertTrue(keys.add(StyleGeometry.cacheKey(style,shape,radius)));
                }
            }
        }
    }

    @Test public void sidesMirrorAndAllPairsStayInsideBubble() {
        float[] left = new float[8], right = new float[8];
        for (DesignSystem s : values()) {
            for (int rad=0;rad<24;rad++) {
                for (int mask=0;mask<32;mask++) {
                    boolean above=(mask&1)>0, below=(mask&2)>0, buttons=(mask&4)>0;
                    boolean top=(mask&8)>0, bottom=(mask&16)>0;
                    StyleGeometry.bubble(left,s,rad,6,1,false,above,below,buttons,top,bottom);
                    StyleGeometry.bubble(right,s,rad,6,1,true,above,below,buttons,top,bottom);
                    for (int i=0;i<8;i++) {
                        assertEquals(left[i],right[i^2],0);
                        assertEquals(left[i],left[i^1],0);
                        assertTrue(left[i]>=0 && left[i]<=rad);
                        if (!(i<4 ? top : bottom)) assertEquals(0,left[i],0);
                    }
                    if (above && top) assertEquals(Math.min(6,rad),left[0],0);
                    if (buttons && bottom) assertEquals(left[4],left[6],0);
                }
            }
        }
    }

    @Test public void designsKeepTheirSilhouettes() {
        float[] r = new float[8];
        StyleGeometry.bubble(r,PRISM,18,6,1,true,false,false,false,true,true);
        assertEquals(r[0],r[4],0);
        assertTrue(r[0]<r[2]);
        StyleGeometry.bubble(r,LIQUID_GLASS,18,6,1,true,false,false,false,true,true);
        for (float v : r) assertEquals(18,v,0);
        StyleGeometry.bubble(r,MATERIAL3_EXPRESSIVE,18,6,1,true,false,false,false,true,true);
        assertEquals(8,r[4],0);
        assertEquals(18,r[6],0);
        assertTrue(StyleGeometry.step(2,17,1)>StyleGeometry.step(1,17,1));
    }

    @Test public void controlRadiusFitsShortButtons() {
        for (DesignSystem style : values()) {
            assertTrue(StyleGeometry.control(style,20,25)<=10);
        }
        assertEquals(0,StyleGeometry.control(PIXEL,40,18),0);
        assertTrue(StyleGeometry.control(CLASSIC,40,18)<StyleGeometry.control(PRISM,40,18));
    }
}

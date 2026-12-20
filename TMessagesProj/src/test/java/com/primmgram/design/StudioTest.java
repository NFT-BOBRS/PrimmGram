package com.primmgram.design;

import com.primmgram.streak.StreakLedger;
import org.junit.Test;
import static org.junit.Assert.*;

public class StudioTest {
    @Test public void roundTripAllAvailableStyles() {
        for (DesignSystem style : DesignSystem.values()) {
            if (!style.isAvailable()) continue;
            ThemeCode theme = new ThemeCode(style,"custom",0xff125ab4,new int[]{2,2,2,2,3,2,2,4});
            ThemeCode parsed = ThemeCode.parse(theme.encode());
            assertSame(style,parsed.style);
            assertEquals(theme.color,parsed.color);
            assertArrayEquals(theme.values,parsed.values);
            assertEquals(theme.encode(),parsed.encode());
        }
        assertTrue(DesignSystem.PRISM.usesMaterialLayout());
    }

    @Test public void invalidCodesAreRejected() {
        String valid="PG1:glass:dynamic:ff0123ff:00000000";
        assertNotNull(ThemeCode.parse(valid));
        for(String s:new String[]{null,"",valid+"1",valid+":extra",valid.replace("glass","matte"),
                valid.replace("dynamic","unknown"),valid.replace("00000000","00005000"),
                valid.replace("ff0123ff","ffffff"),valid.replace("PG1","PG2")}) assertNull(ThemeCode.parse(s));
    }

    @Test public void streakMilestones() {
        int[] levels={7,30,100,365};
        for(int i=0;i<levels.length;i++) {
            assertEquals(i,StreakLedger.level(levels[i]-1));
            assertEquals(i+1,StreakLedger.level(levels[i]));
        }
    }
}

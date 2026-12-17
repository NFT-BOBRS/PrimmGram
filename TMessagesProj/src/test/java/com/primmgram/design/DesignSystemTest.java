package com.primmgram.design;

import org.junit.Test;

import static org.junit.Assert.assertSame;

public class DesignSystemTest {
    @Test
    public void restoresBothStyles() {
        assertSame(DesignSystem.MATERIAL3_EXPRESSIVE, DesignSystem.fromId("m3e"));
        assertSame(DesignSystem.LIQUID_GLASS, DesignSystem.fromId("glass"));
    }

    @Test
    public void missingUnknownAndUnavailableStylesUseMaterial() {
        for (String id : new String[]{null, "", "unknown", "matte"}) {
            assertSame(DesignSystem.MATERIAL3_EXPRESSIVE, DesignSystem.fromId(id));
        }
    }
}

package com.primmgram.design;

import org.junit.Test;

import static org.junit.Assert.assertSame;

public class DesignSystemTest {
    @Test
    public void glassKeepsPrimmGramLayoutAndClassicRemainsSelectable() {
        org.junit.Assert.assertTrue(DesignSystem.fromId("glass").usesMaterialLayout());
        org.junit.Assert.assertTrue(DesignSystem.fromId("m3e").usesMaterialLayout());
        assertSame(DesignSystem.CLASSIC, DesignSystem.fromId("classic"));
        org.junit.Assert.assertFalse(DesignSystem.CLASSIC.usesMaterialLayout());
    }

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

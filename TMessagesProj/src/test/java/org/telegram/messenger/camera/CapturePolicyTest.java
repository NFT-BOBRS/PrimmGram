package org.telegram.messenger.camera;

import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;
import static org.telegram.messenger.camera.CapturePolicy.*;

public class CapturePolicyTest {
    @Test public void powerAndDualOverrideThePreference() {
        assertEquals(SMOOTH, effective(SMOOTH, false, false));
        assertEquals(QUALITY, effective(QUALITY, false, false));
        assertEquals(COMPATIBLE, effective(SMOOTH, true, false));
        assertEquals(COMPATIBLE, effective(SMOOTH, false, true));
        assertEquals(COMPATIBLE, effective(123, false, false));
    }

    @Test public void sixtyIsNeverTheDefault() {
        assertEquals(QUALITY, defaultMode(36, false));
        assertEquals(QUALITY, defaultMode(31, false));
        assertEquals(COMPATIBLE, defaultMode(36, true));
        assertEquals(COMPATIBLE, defaultMode(30, false));
    }

    @Test public void rejectedCameraFallsBackToCamera1InEveryMode() {
        assertTrue(usesCamera2(28, QUALITY, false));
        assertTrue(usesCamera2(36, SMOOTH, false));
        assertFalse(usesCamera2(27, SMOOTH, false));
        assertFalse(usesCamera2(36, COMPATIBLE, false));
        // The fallback reopens in QUALITY, which used to select Camera2 again and never ended.
        assertFalse(usesCamera2(36, QUALITY, true));
        assertFalse(usesCamera2(36, SMOOTH, true));
    }

    @Test public void acceptsRoundedSixtyButNotSlowOrUnknownSensors() {
        assertTrue(canDeliver(16_666_667L, 60));
        assertTrue(canDeliver(16_683_350L, 60));
        assertFalse(canDeliver(20_000_000L, 60));
        assertFalse(canDeliver(33_333_333L, 60));
        assertFalse(canDeliver(0, 60));
        assertFalse(canDeliver(-1, 60));
        assertFalse(canDeliver(1, 0));
    }

    @Test public void avoidsHighSpeedOnlyAndMalformedRanges() {
        int[] variable = {30000, 60000}, fixed = {60000, 60000}, standard = {15000, 30000};
        assertSame(fixed, legacyRange(Arrays.asList(variable, fixed, standard), 60));
        assertSame(variable, legacyRange(Arrays.asList(standard, variable), 60));
        assertSame(standard, legacyRange(Arrays.asList(variable, standard), 30));
        assertNull(legacyRange(Arrays.asList(null, new int[]{}, new int[]{0, 60000},
                new int[]{30000, 120000}, new int[]{60001, 60000}), 60));
        assertNull(legacyRange(null, 60));
    }

    @Test public void choosesLargestCompatiblePreviewWithoutStretching() {
        Size hd = new Size(1280,720), fhd = new Size(1920,1080), tablet = new Size(1440,1080);
        assertEquals(fhd, preview(Arrays.asList(hd, new Size(3840,2160), fhd, tablet), 1920,1080));
        assertEquals(hd, preview(Arrays.asList(tablet, hd), 1920,1080));
        assertEquals(tablet, preview(Arrays.asList(tablet, hd), 1440,1080));
        assertNull(preview(Arrays.asList(tablet, new Size(320,180)), 1920,1080));
    }

    @Test public void bitrateScalesWithPixelsAndFrameRate() {
        assertEquals(14_000_000, bitrate(1080,1920,60,true));
        assertEquals(9_000_000, bitrate(1920,1080,30,true));
        assertEquals(8_000_000, bitrate(1280,720,60,true));
        assertEquals(3_500_000, bitrate(1280,720,30,false));
    }

    @Test public void duplicateFramesAndLensSwitchDoNotBreakTiming() {
        Clock clock = new Clock();
        assertEquals(-1, clock.advance(0,0,1));
        assertEquals(0, clock.advance(0,1_000_000_000L,1000));
        assertEquals(-1, clock.advance(0,1_000_000_000L,2000));
        assertEquals(-1, clock.advance(0,999_000_000L,3000));
        assertEquals(16_666_667L, clock.advance(0,1_016_666_667L,16_667_667L));
        assertEquals(30_000_000L, clock.advance(1,5,46_667_667L));
        assertEquals(33_333_333L, clock.advance(1,33_333_338L,80_001_000L));
    }
}

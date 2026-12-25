package org.telegram.messenger.camera;

import org.junit.Test;
import static org.junit.Assert.*;

public class ProPolicyTest {
    @Test public void actualCadenceIsIndependentOfRequestedRate() {
        for (int fps : new int[]{24,30,60}) {
            ProPolicy.Meter m = new ProPolicy.Meter();
            for (int i=0;i<=fps;i++) {
                long time = 1 + i * 1_000_000_000L / fps;
                m.add(time,time);
                m.add(time,time+1);
            }
            assertEquals(fps,m.fps(1_000_000_001L),.01f);
        }
    }
    @Test public void staleFramesAndNewTimeBasesResetReadout() {
        ProPolicy.Meter m = new ProPolicy.Meter();
        m.add(1,1);
        m.add(900_000_001,900_000_001);
        assertTrue(m.fps(910_000_000)>0);
        assertEquals(0,m.fps(3_000_000_000L),0);
        m.add(100,3_100_000_000L);
        assertEquals(0,m.fps(3_100_000_000L),0);
    }
    @Test public void sensorAndFramePeriodBoundShutter() {
        assertEquals(16_666_666L,ProPolicy.exposure(33_333_333,60,10,40_000_000));
        assertEquals(12_000_000L,ProPolicy.exposure(33_333_333,30,10,12_000_000));
        assertEquals(200L,ProPolicy.exposure(5,30,200,30_000_000));
    }
    @Test public void zoomRespectsPhysicalLimits() {
        assertEquals(1,ProPolicy.zoom(-1,4),0);
        assertEquals(2,ProPolicy.zoom(.5f,4),.01f);
        assertEquals(4,ProPolicy.zoom(2,4),0);
        assertEquals(1,ProPolicy.zoom(.5f,0),0);
    }
    /** TDLib, Telegram's own library, takes a round video as valid only up to 640 x 640. */
    @Test public void roundVideosStayWithinTelegramsLimit() {
        for (org.telegram.utils.recorder.round.RoundVideoSession.OutputResolution size :
                org.telegram.utils.recorder.round.RoundVideoSession.OutputResolution.values()) {
            assertTrue(size.name(), size.getSize() <= 640);
        }
    }
}

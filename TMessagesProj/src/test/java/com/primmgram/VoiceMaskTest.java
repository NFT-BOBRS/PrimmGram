/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class VoiceMaskTest {
    private static final int RATE = 48000;

    private static short[] tone(double hertz, double level) {
        final short[] samples = new short[RATE];
        for (int i = 0; i < samples.length; i++) samples[i] = (short) (32767 * level * Math.sin(2 * Math.PI * hertz * i / RATE));
        return samples;
    }

    private static short[] run(VoiceMask.Voice voice, short[] in, int chunk) {
        final VoiceMask mask = new VoiceMask(voice, RATE);
        final short[] out = new short[in.length];
        final ByteBuffer buffer = ByteBuffer.allocateDirect(chunk * 2).order(ByteOrder.nativeOrder());
        for (int from = 0; from < in.length; from += chunk) {
            final int n = Math.min(chunk, in.length - from);
            buffer.clear();
            buffer.asShortBuffer().put(in, from, n);
            buffer.limit(n * 2);
            mask.apply(buffer, n * 2);
            assertEquals(0, buffer.position());
            assertEquals(n * 2, buffer.limit());
            buffer.asShortBuffer().get(out, from, n);
        }
        return out;
    }

    /** How strong one frequency is, over the second half of the clip. */
    private static double power(short[] samples, double hertz) {
        double re = 0, im = 0;
        for (int i = samples.length / 2; i < samples.length; i++) {
            re += samples[i] * Math.cos(2 * Math.PI * hertz * i / RATE);
            im += samples[i] * Math.sin(2 * Math.PI * hertz * i / RATE);
        }
        return Math.hypot(re, im);
    }

    private static double strongest(short[] samples) {
        double best = 0, at = 0;
        for (double hertz = 80; hertz < 900; hertz += 2) {
            final double power = power(samples, hertz);
            if (power > best) { best = power; at = hertz; }
        }
        return at;
    }

    @Test
    public void pitchMovesTheRightWay() {
        final short[] voice = tone(300, .5);
        assertEquals(300 * .74, strongest(run(VoiceMask.Voice.DEEP, voice, 960)), 30);
        assertEquals(300 * 1.55, strongest(run(VoiceMask.Voice.CHIPMUNK, voice, 960)), 30);
    }

    @Test
    public void ownVoiceStaysUntouched() {
        final short[] voice = tone(300, .9);
        assertArrayEquals(voice, run(VoiceMask.Voice.NORMAL, voice, 960));
    }

    @Test
    public void chunkSizeDoesNotMatter() {
        final short[] voice = tone(220, .6);
        for (VoiceMask.Voice kind : VoiceMask.Voice.values()) {
            assertArrayEquals(kind.name(), run(kind, voice, 960), run(kind, voice, 1777));
        }
    }

    @Test
    public void everyVoiceIsHeardAndSilenceStaysSilent() {
        for (VoiceMask.Voice kind : VoiceMask.Voice.values()) {
            double sum = 0;
            int clipped = 0;
            for (short sample : run(kind, tone(300, .4), 960)) {
                sum += (double) sample * sample;
                if (Math.abs((int) sample) >= 32767) clipped++;
            }
            assertTrue(kind.name(), Math.sqrt(sum / RATE) > 1500);
            assertEquals(kind.name(), 0, clipped);
            for (short sample : run(kind, new short[RATE], 960)) assertEquals(kind.name(), 0, sample);
        }
    }
}

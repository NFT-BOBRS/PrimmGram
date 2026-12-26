/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;

/** Changes a voice while it is recorded. 16-bit mono, sample for sample, so the length never changes. */
public final class VoiceMask {
    /** Stored by name. */
    public enum Voice { NORMAL, DEEP, CHIPMUNK, ROBOT, ALIEN, RADIO, ECHO }

    private final Voice voice;
    private final int rate;
    /** The last 0.68 s at 48 kHz, enough for every voice. */
    private final float[] past = new float[1 << 15];
    private int at;
    private double shift, ring;
    private float low, high, last;

    public VoiceMask(Voice voice, int rate) {
        this.voice = voice;
        this.rate = rate;
    }

    /** Changes the first {@code bytes} of the buffer. Its position and limit stay as they are. */
    public void apply(ByteBuffer pcm, int bytes) {
        if (voice == Voice.NORMAL) return;
        final ByteBuffer view = pcm.duplicate();
        view.clear();
        final ShortBuffer samples = view.order(ByteOrder.nativeOrder()).asShortBuffer();
        for (int i = 0, n = Math.min(bytes / 2, samples.capacity()); i < n; i++) {
            final float out = next(samples.get(i) / 32768f);
            samples.put(i, (short) Math.round(32767 * limit(out)));
        }
    }

    /** Loud parts are rounded off instead of cut. */
    private static float limit(float out) {
        final float loud = Math.abs(out);
        return loud <= .7f ? out : Math.signum(out) * (.7f + .29f * (float) Math.tanh((loud - .7f) / .29f));
    }

    private float next(float in) {
        switch (voice) {
            case DEEP: return keep(in, pitch(.74f));
            case CHIPMUNK: return keep(in, pitch(1.55f));
            case ALIEN: return keep(in, pitch(1.22f) * (.45f + .75f * ring(85)));
            case ROBOT: {
                // A short feedback comb gives one metallic tone whatever the pitch of the voice is.
                final float comb = in * .55f + back(rate / 110) * .62f;
                return keep(comb, comb * (.62f + .5f * ring(55)));
            }
            case RADIO: {
                low += (in - low) * .33f;      // cuts above about 3 kHz
                high += (low - high) * .055f;  // cuts below about 400 Hz
                final float band = (low - high) * 4.5f;
                return band / (1 + Math.abs(band)) * .85f;
            }
            case ECHO: {
                final float out = in * .8f + back(rate * 24 / 100) * .42f;
                return keep(out, out);
            }
            default: return in;
        }
    }

    private float keep(float stored, float out) {
        past[at] = stored;
        at = (at + 1) & (past.length - 1);
        return out;
    }

    private float back(int samples) {
        return past[(at - samples) & (past.length - 1)];
    }

    /** Two moving taps, each silent at the moment it jumps back. */
    private float pitch(float ratio) {
        final int window = rate / 22;
        shift += (1 - ratio) / window;
        shift -= Math.floor(shift);
        final double other = shift < .5 ? shift + .5 : shift - .5;
        return tap(shift, window) + tap(other, window);
    }

    private float tap(double phase, int window) {
        final double delay = 1 + phase * window;
        final int whole = (int) delay;
        final float part = (float) (delay - whole);
        final float sample = back(whole) * (1 - part) + back(whole + 1) * part;
        final double gain = Math.sin(Math.PI * phase);
        return (float) (sample * gain * gain);
    }

    private float ring(float hertz) {
        ring += hertz / rate;
        ring -= Math.floor(ring);
        return (float) Math.sin(2 * Math.PI * ring);
    }

    /** The chosen voice for a new recording, or null for one's own. Says so, as it is easy to forget. */
    public static VoiceMask begin(int rate) {
        final Voice chosen = PrimmGramSettings.voice();
        if (chosen == Voice.NORMAL) return null;
        org.telegram.messenger.AndroidUtilities.runOnUIThread(() -> android.widget.Toast.makeText(
                org.telegram.messenger.ApplicationLoader.applicationContext,
                org.telegram.messenger.LocaleController.formatString(org.telegram.messenger.R.string.PgVoiceOn, title(chosen)),
                android.widget.Toast.LENGTH_SHORT).show());
        return new VoiceMask(chosen, rate);
    }

    public static String title(Voice voice) {
        final int[] names = {org.telegram.messenger.R.string.PgVoiceNormal, org.telegram.messenger.R.string.PgVoiceDeep,
                org.telegram.messenger.R.string.PgVoiceChipmunk, org.telegram.messenger.R.string.PgVoiceRobot,
                org.telegram.messenger.R.string.PgVoiceAlien, org.telegram.messenger.R.string.PgVoiceRadio,
                org.telegram.messenger.R.string.PgVoiceEcho};
        return org.telegram.messenger.LocaleController.getString(names[voice.ordinal()]);
    }
}

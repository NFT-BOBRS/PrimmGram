/* PrimmGram, GPL v2 or later. */
package org.telegram.messenger.camera;

import java.util.List;

/** Capture choices use advertised sizes and normal-speed streams, never slow-motion profiles. */
public final class CapturePolicy {
    private CapturePolicy() {}

    public static final int COMPATIBLE = 0, QUALITY = 1, SMOOTH = 2;

    public static int effective(int preference, boolean powerLimited, boolean dual) {
        if (preference < QUALITY || preference > SMOOTH || powerLimited || dual) return COMPATIBLE;
        return preference;
    }

    /** 60 fps is opt-in: it costs light, heat and battery, and support varies between phones. */
    static int defaultMode(int sdk, boolean lowPerformance) {
        return sdk >= 31 && !lowPerformance ? QUALITY : COMPATIBLE;
    }

    /** A session or lens that already failed on Camera2 must reach Camera1 instead of retrying Camera2. */
    static boolean usesCamera2(int sdk, int mode, boolean rejected) {
        return sdk >= 28 && mode != COMPATIBLE && !rejected;
    }

    /** Drivers report 16,666,667 ns and 59.94 Hz as well as exactly 60 Hz. */
    public static boolean canDeliver(long periodNs, int fps) {
        return fps > 0 && periodNs > 0 && periodNs <= 1_003_000_000L / fps;
    }

    // Prefer a fixed recording clock. Avoid ranges extending into high speed capture.
    public static int rangeScore(int min, int max, int target) {
        if (min <= 0 || min > max || max != target) return -1;
        return min;
    }

    static int[] legacyRange(List<int[]> ranges, int target) {
        if (ranges == null) return null;
        int best = -1;
        int[] selected = null;
        for (int[] range : ranges) {
            if (range == null || range.length != 2) continue;
            int score = rangeScore(range[0],range[1],target * 1000);
            if (score > best) {
                best = score;
                selected = range;
            }
        }
        return selected;
    }

    /** Keep native landscape buffers. A missing exact match must not select a thumbnail. */
    static Size preview(List<Size> sizes, int width, int height) {
        Size best = null;
        for (Size s : sizes) {
            int w = s.getWidth(), h = s.getHeight();
            if (w < 640 || h < 360 || w > width || h > height) continue;
            if (Math.abs(w * height - h * width) > width * height / 100) continue;
            if (best == null || w*h > best.getWidth()*best.getHeight()) best = s;
        }
        return best;
    }

    static int bitrate(int width, int height, int fps, boolean enhanced) {
        if (!enhanced) return Math.min(width,height) >= 720 ? 3_500_000 : 1_800_000;
        int pixels = width * height;
        if (pixels >= 1_800_000) return fps >= 50 ? 14_000_000 : 9_000_000;
        if (pixels >= 900_000) return fps >= 50 ? 8_000_000 : 5_000_000;
        return fps >= 50 ? 4_000_000 : 2_500_000;
    }

    /** Camera timestamps are nanoseconds. AudioRecord and the muxer use microseconds. */
    static final class Clock {
        private int source = -1;
        private long sensorNs, arrivalNs;
        long advance(int id, long timestampNs, long nowNs) {
            if (timestampNs <= 0) return -1;
            long delta = 0;
            if (sensorNs != 0) {
                if (id == source) {
                    delta = timestampNs - sensorNs;
                    if (delta <= 0) return -1;
                } else {
                    delta = Math.max(1000L, nowNs - arrivalNs);
                }
            }
            source = id;
            sensorNs = timestampNs;
            arrivalNs = nowNs;
            return delta;
        }
    }
}

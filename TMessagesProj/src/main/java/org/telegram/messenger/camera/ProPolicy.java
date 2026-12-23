package org.telegram.messenger.camera;

/** Values shared by the camera controls and the device requests. */
public final class ProPolicy {
    private ProPolicy() {}
    public static long exposure(long requested, int fps, long min, long max) {
        return Math.max(min, Math.min(requested, Math.min(max, 1_000_000_000L / fps)));
    }
    public static float zoom(float progress, float max) {
        return (float) Math.pow(Math.max(1f, max), Math.max(0, Math.min(1, progress)));
    }
    public static int resolution(int requested, int available) {
        for (int size : new int[]{1080,720,480,360}) if (size <= requested && size <= available) return size;
        return 360;
    }
    public static final class Meter {
        private long first, previous;
        private int intervals;
        private volatile long lastArrival;
        private volatile float rate;
        public void add(long timestamp, long arrival) {
            if (timestamp <= 0 || timestamp == previous) return;
            if (timestamp < previous || timestamp - previous > 1_500_000_000L || first == 0) {
                first = timestamp;
                intervals = 0;
                rate = 0;
            } else {
                intervals++;
                if (timestamp - first >= 800_000_000L) {
                    rate = intervals * 1_000_000_000f / (timestamp - first);
                    intervals = 0;
                    first = timestamp;
                }
            }
            previous = timestamp;
            lastArrival = arrival;
        }
        public float fps(long now) { return now - lastArrival > 1_500_000_000L ? 0 : rate; }
    }
}

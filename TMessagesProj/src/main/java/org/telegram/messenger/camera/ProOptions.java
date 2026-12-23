package org.telegram.messenger.camera;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.PowerManager;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import java.util.Locale;
import org.telegram.messenger.ApplicationLoader;

public final class ProOptions {
    private ProOptions() {}
    public enum Key {
        UHD, HDR, STABILIZE, NIGHT, PORTRAIT, DIAGNOSTICS, ROUND_BLUR, ROUND_LIGHT,
        ROUND_NOISE, TIMER, ORIGINAL, DEPTH, SEND;
        private volatile int cached = -1;
        public int get() {
            if (cached < 0) cached = prefs().getInt(name(), 0);
            return cached;
        }
        public boolean on() { return get() > 0; }
        public void set(int value) {
            cached = value;
            prefs().edit().putInt(name(), value).apply();
        }
    }
    static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("pg_camera_pro", Context.MODE_PRIVATE);
    }
    public static String tr(String ru, String en) {
        return "ru".equals(ApplicationLoader.applicationContext.getResources().getConfiguration().locale.getLanguage()) ? ru : en;
    }
    static String thermal() {
        if (Build.VERSION.SDK_INT < 29) return "—";
        try {
            int level = ApplicationLoader.applicationContext.getSystemService(PowerManager.class).getCurrentThermalStatus();
            return level >= 3 ? tr("Высокий","High") : level >= 2 ? tr("Умеренный","Moderate") : tr("Норма","Normal");
        } catch (RuntimeException e) { return "—"; }
    }
    public static boolean encoder(int w,int h,int fps,boolean hdr) {
        try {
            String type = hdr ? "video/hevc" : "video/avc";
            for (MediaCodecInfo c : new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos()) {
                if (!c.isEncoder() || Build.VERSION.SDK_INT >= 29 && !c.isHardwareAccelerated()) continue;
                try {
                    MediaCodecInfo.CodecCapabilities caps = c.getCapabilitiesForType(type);
                    if (!caps.getVideoCapabilities().areSizeAndRateSupported(w,h,fps)) continue;
                    boolean surface = false;
                    for (int f : caps.colorFormats) if (f == MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface) surface = true;
                    if (!surface) continue;
                    if (!hdr) return true;
                    for (MediaCodecInfo.CodecProfileLevel p : caps.profileLevels)
                        if (p.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10) return true;
                } catch (IllegalArgumentException ignored) {}
            }
        } catch (RuntimeException ignored) {}
        return false;
    }
    public static String rate(float value) {
        return value <= 0 ? "—" : String.format(Locale.US,"%.1f",value);
    }
}

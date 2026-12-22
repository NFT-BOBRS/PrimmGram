/* PrimmGram, GPL v2 or later. */
package org.telegram.messenger.camera;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.media.MediaFormat;
import android.os.Build;
import android.os.PowerManager;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.SharedConfig;

/** Device-local only. Probe each active camera and codec separately. */
public final class CaptureSettings {
    private CaptureSettings() {}

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("camera", Context.MODE_PRIVATE);
    }

    public static int requested() {
        int fallback = Build.VERSION.SDK_INT >= 31 &&
                SharedConfig.getDevicePerformanceClass() != SharedConfig.PERFORMANCE_CLASS_LOW
                ? CapturePolicy.SMOOTH : CapturePolicy.COMPATIBLE;
        return prefs().getInt("primm_capture", fallback);
    }

    public static void set(int mode) {
        prefs().edit().putInt("primm_capture", mode).apply();
    }

    public static int mode(boolean dual) {
        return CapturePolicy.effective(requested(), powerLimited(), dual);
    }

    public static boolean powerLimited() {
        try {
            PowerManager power = (PowerManager) ApplicationLoader.applicationContext.getSystemService(Context.POWER_SERVICE);
            return power.isPowerSaveMode() || Build.VERSION.SDK_INT >= 29
                    && power.getCurrentThermalStatus() >= PowerManager.THERMAL_STATUS_MODERATE;
        } catch (RuntimeException unavailable) {
            return true;
        }
    }

    public static boolean hasFastEncoder(int w, int h) {
        try {
            MediaFormat f = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC,w,h);
            f.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
            f.setInteger(MediaFormat.KEY_FRAME_RATE,60);
            f.setInteger(MediaFormat.KEY_BIT_RATE,CapturePolicy.bitrate(w,h,60,true));
            MediaCodecList codecs = new MediaCodecList(MediaCodecList.REGULAR_CODECS);
            String name = codecs.findEncoderForFormat(f);
            if (name == null) return false;
            for (MediaCodecInfo codec : codecs.getCodecInfos()) {
                if (!name.equals(codec.getName()) || !codec.isEncoder()) continue;
                if (Build.VERSION.SDK_INT >= 29 && !codec.isHardwareAccelerated()) return false;
                return codec.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC)
                        .getVideoCapabilities().areSizeAndRateSupported(w,h,60);
            }
        } catch (RuntimeException ignored) {
            // Missing or malformed capability tables on vendor builds.
        }
        return false;
    }
}

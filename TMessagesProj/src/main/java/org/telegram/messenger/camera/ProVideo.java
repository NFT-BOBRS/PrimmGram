package org.telegram.messenger.camera;

import android.hardware.camera2.*;
import android.hardware.camera2.params.*;
import android.media.MediaCodecInfo.CodecProfileLevel;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Handler;
import android.util.Size;
import android.view.Surface;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import org.telegram.messenger.FileLog;

/** Direct sensor-to-encoder output. HDR samples must never cross the 8-bit GL compositor. */
final class ProVideo {
    final int width, height, fps;
    final boolean hdr;
    private MediaRecorder recorder;
    Surface target;
    boolean started;

    static boolean supports(CameraCharacteristics c, int width, int height, int fps, boolean hdr) {
        try {
            if (hdr && (Build.VERSION.SDK_INT < 33 || !hlg(c))) return false;
            StreamConfigurationMap map=c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            Size size=new Size(width,height);
            return map!=null && Arrays.asList(map.getOutputSizes(MediaRecorder.class)).contains(size)
                    && CapturePolicy.canDeliver(map.getOutputMinFrameDuration(MediaRecorder.class,size),fps)
                    && ProOptions.encoder(width,height,fps,hdr);
        } catch (RuntimeException badMetadata) { return false; }
    }

    @android.annotation.TargetApi(33)
    private static boolean hlg(CameraCharacteristics c) {
        DynamicRangeProfiles profiles=c.get(CameraCharacteristics.REQUEST_AVAILABLE_DYNAMIC_RANGE_PROFILES);
        if (profiles==null || !profiles.getSupportedProfiles().contains(DynamicRangeProfiles.HLG10)) return false;
        java.util.Set<Long> allowed=profiles.getProfileCaptureRequestConstraints(DynamicRangeProfiles.HLG10);
        return allowed.isEmpty() || allowed.contains(DynamicRangeProfiles.STANDARD);
    }

    ProVideo(int w,int h,int rate,boolean tenBit) {
        width=w; height=h; fps=rate; hdr=tenBit;
    }

    void prepare(File path,int orientation) throws IOException {
        recorder=new MediaRecorder();
        recorder.setAudioSource(MediaRecorder.AudioSource.CAMCORDER);
        recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        recorder.setVideoEncoder(hdr ? MediaRecorder.VideoEncoder.HEVC : MediaRecorder.VideoEncoder.H264);
        if (hdr) recorder.setVideoEncodingProfileLevel(CodecProfileLevel.HEVCProfileMain10,CodecProfileLevel.HEVCMainTierLevel51);
        recorder.setVideoSize(width,height);
        recorder.setVideoFrameRate(fps);
        recorder.setVideoEncodingBitRate(width>=3840 ? (fps==60 ? 60_000_000 : 40_000_000) : 14_000_000);
        recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
        recorder.setAudioSamplingRate(48000);
        recorder.setAudioEncodingBitRate(128000);
        recorder.setOrientationHint(orientation);
        recorder.setOutputFile(path.getAbsolutePath());
        recorder.prepare();
        target=recorder.getSurface();
    }

    void connect(CameraDevice device, Surface preview, Handler handler, CameraCaptureSession.StateCallback cb)
            throws CameraAccessException {
        OutputConfiguration output=new OutputConfiguration(target);
        if (hdr && Build.VERSION.SDK_INT>=33) output.setDynamicRangeProfile(DynamicRangeProfiles.HLG10);
        SessionConfiguration config=new SessionConfiguration(SessionConfiguration.SESSION_REGULAR,
                Arrays.asList(new OutputConfiguration(preview),output),handler::post,cb);
        device.createCaptureSession(config);
    }

    void start() {
        recorder.start();
        started=true;
    }

    boolean release() {
        boolean ok=started;
        if (recorder!=null) {
            try { if (started) recorder.stop(); }
            catch (RuntimeException e) { FileLog.e(e); ok=false; }
            finally {
                recorder.release();
                recorder=null;
                started=false;
            }
        }
        if (target!=null) target.release();
        target=null;
        return ok;
    }
}

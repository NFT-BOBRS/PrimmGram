package org.telegram.messenger.camera;

import android.graphics.Rect;
import android.hardware.camera2.*;
import android.os.Build;
import android.util.Range;
import static org.telegram.messenger.camera.ProOptions.Key.*;

/** Lens-specific controls. Manual values are never carried to a different camera. */
final class ProControls {
    final CameraCharacteristics info;
    final float minZoom,maxZoom,diopters;
    final boolean videoStabilization, optical, night, manual;
    final Range<Integer> isoRange;
    final Range<Long> timeRange;
    final int[] whiteModes;
    volatile float ratio=1, focus=-1;
    volatile int iso, white=CaptureRequest.CONTROL_AWB_MODE_AUTO;
    volatile long exposure;
    volatile boolean stabilized;
    volatile String physical="";
    volatile boolean tuningRejected;
    ProControls(CameraCharacteristics info) {
        this.info=info;
        Range<Float> range=Build.VERSION.SDK_INT>=30 ? info.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE) : null;
        Float max=info.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM);
        minZoom=range==null ? 1 : range.getLower();
        maxZoom=range==null ? (max==null ? 1 : max) : range.getUpper();
        Float near=info.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE);
        diopters=near==null || !has(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES,0) ? 0 : near;
        isoRange=info.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE);
        timeRange=info.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE);
        manual=isoRange!=null && timeRange!=null && has(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES,
                CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR);
        whiteModes=info.get(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES);
        videoStabilization=has(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES,1);
        optical=has(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION,1);
        night=has(CameraCharacteristics.CONTROL_AVAILABLE_SCENE_MODES,CaptureRequest.CONTROL_SCENE_MODE_NIGHT);
    }
    private boolean has(CameraCharacteristics.Key<int[]> key,int n) {
        int[] values=info.get(key);
        if (values!=null) for (int v:values) if (v==n) return true;
        return false;
    }
    void reset() {
        iso=0; exposure=0; focus=-1; white=1; tuningRejected=false;
    }
    void apply(CaptureRequest.Builder b,boolean video,boolean still,boolean high) {
        if (tuningRejected) return;
        if (Build.VERSION.SDK_INT>=30 && info.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE)!=null) {
            b.set(CaptureRequest.CONTROL_ZOOM_RATIO,Math.max(minZoom, Math.min(maxZoom,ratio)));
        } else if (ratio>1) {
            Rect r=info.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
            if (r!=null) {
                Rect crop=new Rect(r);
                crop.inset((int)(r.width()*(1-1/ratio)*.5f),(int)(r.height()*(1-1/ratio)*.5f));
                b.set(CaptureRequest.SCALER_CROP_REGION,crop);
            }
        }
        if (STABILIZE.on()) {
            if (videoStabilization && !still) {
                b.set(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,1);
                if (optical) b.set(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,0);
            } else if (optical) b.set(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,1);
        }
        if (manual && (iso>0 || exposure>0)) {
            b.set(CaptureRequest.CONTROL_AE_MODE,0);
            b.set(CaptureRequest.SENSOR_SENSITIVITY,isoRange.clamp(iso>0 ? iso : 400));
            b.set(CaptureRequest.SENSOR_EXPOSURE_TIME,ProPolicy.exposure(exposure>0 ? exposure : 10_000_000L,
                    high ? 60 : 30,timeRange.getLower(),timeRange.getUpper()));
            b.set(CaptureRequest.SENSOR_FRAME_DURATION,high ? 16_666_667L : 33_333_333L);
        } else if (NIGHT.on() && night && !video) {
            b.set(CaptureRequest.CONTROL_MODE,CaptureRequest.CONTROL_MODE_USE_SCENE_MODE);
            b.set(CaptureRequest.CONTROL_SCENE_MODE,CaptureRequest.CONTROL_SCENE_MODE_NIGHT);
        }
        if (white!=1 && has(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES,white)) b.set(CaptureRequest.CONTROL_AWB_MODE,white);
        if (focus>=0 && diopters>0) {
            b.set(CaptureRequest.CONTROL_AF_MODE,0);
            b.set(CaptureRequest.LENS_FOCUS_DISTANCE,Math.min(diopters,focus));
        }
    }
    void observe(TotalCaptureResult result) {
        stabilized=Integer.valueOf(1).equals(result.get(CaptureResult.CONTROL_VIDEO_STABILIZATION_MODE))
                || Integer.valueOf(1).equals(result.get(CaptureResult.LENS_OPTICAL_STABILIZATION_MODE));
        if (Build.VERSION.SDK_INT>=29) {
            String id=result.get(CaptureResult.LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID);
            if (id!=null) physical=id;
        }
    }
}

/* PrimmGram, GPL v2 or later. */
package org.telegram.messenger.camera;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.ImageFormat;
import android.graphics.Rect;
import android.graphics.SurfaceTexture;
import android.hardware.Camera;
import android.hardware.camera2.*;
import android.hardware.camera2.params.MeteringRectangle;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Range;
import android.view.Surface;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Single-lens Camera2 source for the existing GL compositor. No constrained high-speed
 * session: both the texture and still capture must work at normal playback speed.
 * All device, request and image operations are serialized on one camera looper.
 */
final class FastCamera {
    private static class Worker {
        static final Handler handler;
        static {
            HandlerThread thread = new HandlerThread("PrimmGram-Camera2");
            thread.start();
            handler = new Handler(thread.getLooper());
        }
    }

    private final CameraSession owner;
    private final Handler handler = Worker.handler;
    private final CameraCharacteristics info;
    final ProControls controls;
    final boolean uhd, hdr;
    private volatile ProVideo direct;
    private Runnable onFinish, onReject;
    private final Runnable directTimeout = this::rejectDirect;
    private final Range<Integer> normal, fast;
    private final Runnable ready, fallback;
    private final SurfaceTexture texture;
    private CameraDevice device;
    private CameraCaptureSession session;
    private ImageReader stills;
    private Surface surface;
    private boolean closed, started, paused, reduced;
    private Rect focus;
    private Camera.PictureCallback picture;
    private final CountDownLatch released = new CountDownLatch(1);
    private final Runnable timeout = () -> reject(new IllegalStateException("Camera2 preview timeout"));
    private final Runnable photoTimeout = () -> finishPicture(null);
    private final Runnable resetFocus = () -> {
        focus = null;
        refresh();
    };

    private static Range<Integer> range(Range<Integer>[] ranges, int target) {
        Range<Integer> best = null;
        if (ranges != null) {
            for (Range<Integer> r : ranges) {
                if (CapturePolicy.rangeScore(r.getLower(),r.getUpper(),target) < 0) continue;
                if (best == null || r.getLower() > best.getLower()) best = r;
            }
        }
        return best;
    }

    static boolean tryOpen(CameraSession owner, SurfaceTexture texture, Runnable ready, Runnable fallback) {
        final String id = String.valueOf(owner.cameraInfo.cameraId);
        if (owner.destroyed || !CapturePolicy.usesCamera2(Build.VERSION.SDK_INT, owner.captureMode,
                owner.camera2Rejected || CaptureSettings.camera2Rejected(id))) return false;
        try {
            CameraManager manager = (CameraManager) ApplicationLoader.applicationContext.getSystemService(Context.CAMERA_SERVICE);
            CameraCharacteristics info = manager.getCameraCharacteristics(id);
            Integer facing = info.get(CameraCharacteristics.LENS_FACING);
            Integer level = info.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL);
            if (level == null || level == CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY ||
                    facing == null || facing != (owner.cameraInfo.isFrontface() ?
                    CameraCharacteristics.LENS_FACING_FRONT : CameraCharacteristics.LENS_FACING_BACK)) return false;
            Range<Integer>[] rates = info.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES);
            Range<Integer> fast = range(rates,60), normal = range(rates,30);
            if (normal == null) return false;
            StreamConfigurationMap map = info.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            android.util.Size size = new android.util.Size(owner.previewSize.getWidth(),owner.previewSize.getHeight());
            android.util.Size photo = new android.util.Size(owner.pictureSize.getWidth(),owner.pictureSize.getHeight());
            if (map == null || !Arrays.asList(map.getOutputSizes(SurfaceTexture.class)).contains(size)
                    || !Arrays.asList(map.getOutputSizes(ImageFormat.JPEG)).contains(photo)) return false;
            if (fast != null && (!CapturePolicy.canDeliver(map.getOutputMinFrameDuration(SurfaceTexture.class,size),60)
                    || !CaptureSettings.hasFastEncoder(size.getHeight(),size.getWidth()))) fast=null;
            FastCamera camera = new FastCamera(owner,info,texture,normal,fast,ready,fallback);
            owner.fastCamera = camera;
            camera.handler.post(() -> camera.open(manager,id));
            return true;
        } catch (CameraAccessException | RuntimeException e) {
            FileLog.e(e);
            return false;
        }
    }

    private FastCamera(CameraSession owner, CameraCharacteristics info, SurfaceTexture texture,
                       Range<Integer> normal, Range<Integer> fast, Runnable ready, Runnable fallback) {
        this.owner = owner;
        this.info = info;
        controls = new ProControls(info);
        uhd = ProVideo.supports(info,3840,2160,30,false);
        hdr = ProVideo.supports(info,1920,1080,30,true);
        this.texture = texture;
        this.normal = normal;
        this.fast = fast;
        this.ready = ready;
        this.fallback = fallback;
    }

    @SuppressLint("MissingPermission") // The existing attachment/story screen owns the permission request.
    private void open(CameraManager manager, String id) {
        if (closed || owner.destroyed) {
            release();
            return;
        }
        handler.postDelayed(timeout,3500);
        try {
            manager.openCamera(id,new CameraDevice.StateCallback() {
                @Override public void onOpened(CameraDevice camera) {
                    if (closed || owner.destroyed) {
                        camera.close();
                        return;
                    }
                    device = camera;
                    configure();
                }

                @Override public void onDisconnected(CameraDevice camera) {
                    camera.close();
                    fail(new IllegalStateException("Camera2 disconnected"));
                }

                @Override public void onError(CameraDevice camera,int error) {
                    camera.close();
                    fail(new IllegalStateException("Camera2 error " + error));
                }
            },handler);
        } catch (CameraAccessException | RuntimeException e) {
            fail(e);
        }
    }

    private void configure() {
        try {
            owner.configurePhotoCamera();
            surface = new Surface(texture);
            stills = ImageReader.newInstance(owner.pictureSize.getWidth(),owner.pictureSize.getHeight(),ImageFormat.JPEG,2);
            stills.setOnImageAvailableListener(reader -> {
                if (closed) return;
                byte[] jpeg = null;
                try (Image image = reader.acquireLatestImage()) {
                    if (image == null || picture == null) return;
                    ByteBuffer data = image.getPlanes()[0].getBuffer();
                    jpeg = new byte[data.remaining()];
                    data.get(jpeg);
                } catch (RuntimeException e) {
                    FileLog.e(e);
                }
                finishPicture(jpeg);
            },handler);
            restorePreview();
        } catch (RuntimeException e) {
            fail(e);
        }
    }

    private void restorePreview() {
        if (closed || owner.destroyed) return;
        try {
            device.createCaptureSession(Arrays.asList(surface,stills.getSurface()),new CameraCaptureSession.StateCallback() {
                @Override public void onConfigured(CameraCaptureSession current) {
                    if (closed || owner.destroyed || direct != null) {
                        current.close();
                        return;
                    }
                    session = current;
                    owner.availableFlashModes.clear();
                    if (Boolean.TRUE.equals(info.get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
                        owner.availableFlashModes.add(Camera.Parameters.FLASH_MODE_OFF);
                        owner.availableFlashModes.add(Camera.Parameters.FLASH_MODE_ON);
                        if (supports(CameraCharacteristics.CONTROL_AE_AVAILABLE_MODES,CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH)) {
                            owner.availableFlashModes.add(Camera.Parameters.FLASH_MODE_AUTO);
                        }
                    }
                    refresh();
                }
                @Override public void onConfigureFailed(CameraCaptureSession current) {
                    current.close();
                    reject(new IllegalStateException("Camera2 stream combination rejected"));
                }
            },handler);
        } catch (CameraAccessException | RuntimeException e) {
            fail(e);
        }
    }

    private boolean supports(CameraCharacteristics.Key<int[]> key, int mode) {
        int[] values = info.get(key);
        if (values != null) for (int value : values) if (value == mode) return true;
        return false;
    }

    private CaptureRequest.Builder request(boolean still, boolean high) throws CameraAccessException {
        boolean video = owner.isVideo && !still;
        CaptureRequest.Builder b = device.createCaptureRequest(still ? CameraDevice.TEMPLATE_STILL_CAPTURE :
                video ? CameraDevice.TEMPLATE_RECORD : CameraDevice.TEMPLATE_PREVIEW);
        b.addTarget(still ? stills.getSurface() : surface);
        if (!still && direct != null && session != null) b.addTarget(direct.target);
        if (!still) b.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, high ? fast : normal);
        int af = focus != null ? CaptureRequest.CONTROL_AF_MODE_AUTO :
                video ? CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO : CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE;
        if (supports(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES,af)) b.set(CaptureRequest.CONTROL_AF_MODE,af);
        Rect sensor = info.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
        if (sensor != null) {
            Rect crop = new Rect(sensor);
            if (focus != null) {
                int x = crop.left + (focus.centerX()+1000)*crop.width()/2000;
                int y = crop.top + (focus.centerY()+1000)*crop.height()/2000;
                int radius = Math.max(1,Math.min(crop.width(),crop.height())/12);
                Rect area = new Rect(x-radius,y-radius,x+radius,y+radius);
                if (area.intersect(crop)) {
                    MeteringRectangle[] regions = {new MeteringRectangle(area,900)};
                    Integer afCount = info.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF);
                    Integer aeCount = info.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AE);
                    if (afCount != null && afCount > 0) b.set(CaptureRequest.CONTROL_AF_REGIONS,regions);
                    if (aeCount != null && aeCount > 0) b.set(CaptureRequest.CONTROL_AE_REGIONS,regions);
                }
            }
        }
        if (Boolean.TRUE.equals(info.get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
            String flash = owner.getCurrentFlashMode();
            boolean on = Camera.Parameters.FLASH_MODE_ON.equals(flash);
            if ((video && on) || Camera.Parameters.FLASH_MODE_TORCH.equals(flash)) {
                b.set(CaptureRequest.FLASH_MODE,CaptureRequest.FLASH_MODE_TORCH);
            } else if (still && on) {
                if (supports(CameraCharacteristics.CONTROL_AE_AVAILABLE_MODES, CaptureRequest.CONTROL_AE_MODE_ON_ALWAYS_FLASH)) {
                    b.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON_ALWAYS_FLASH);
                } else {
                    b.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_SINGLE);
                }
            } else if (still && Camera.Parameters.FLASH_MODE_AUTO.equals(flash)) {
                b.set(CaptureRequest.CONTROL_AE_MODE,CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH);
            }
        }
        controls.apply(b,video,still,high);
        if (still) {
            b.set(CaptureRequest.JPEG_ORIENTATION,owner.jpegRotation());
            b.set(CaptureRequest.JPEG_QUALITY,(byte)96);
        }
        return b;
    }

    private final CameraCaptureSession.CaptureCallback frames = new CameraCaptureSession.CaptureCallback() {
        private int failures, powerCheck;
        @Override public void onCaptureCompleted(CameraCaptureSession s,CaptureRequest r,TotalCaptureResult result) {
            if (closed || owner.destroyed) return;
            if (s != session) return;
            controls.observe(result);
            failures = 0;
            if (++powerCheck >= 120) {
                powerCheck = 0;
                if (direct != null && owner.recordingFps == 60 && CaptureSettings.powerLimited()) owner.limitTo30();
                if (fast != null && !owner.isVideo && !reduced && owner.smoothPreview
                        && fast.equals(r.get(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE))
                        && CaptureSettings.powerLimited()) {
                    owner.smoothPreview = false;
                    refresh();
                }
            }
            if (!started) {
                started = true;
                handler.removeCallbacks(timeout);
                ready.run();
            }
        }

        @Override public void onCaptureFailed(CameraCaptureSession s,CaptureRequest r,CaptureFailure failure) {
            if (closed || paused || s != session || failure.getReason() == CaptureFailure.REASON_FLUSHED || ++failures < 3) return;
            failures = 0;
            if (fast != null && !reduced && fast.equals(r.get(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE))) {
                reduced = true;
                owner.recordingFps = 30;
                refresh();
            } else if (!controls.tuningRejected) {
                controls.tuningRejected = true;
                refresh();
            } else fail(new IllegalStateException("Camera2 repeatedly dropped frames"));
        }
    };

    boolean supportsFast() {
        return fast != null && !reduced && !ProOptions.Key.NIGHT.on();
    }

    private boolean wantsFastStream() {
        return supportsFast() && owner.singleLens && (owner.isVideo ? owner.recordingFps == 60
                : owner.smoothPreview && owner.captureMode == CapturePolicy.SMOOTH && !CaptureSettings.powerLimited());
    }

    private void refresh() {
        if (closed || owner.destroyed || session == null || paused) return;
        boolean high = wantsFastStream();
        try {
            session.setRepeatingRequest(request(false,high).build(),frames,handler);
        } catch (CameraAccessException | RuntimeException e) {
            if (high) {
                reduced = true;
                owner.recordingFps = 30;
                refresh();
            } else if (!controls.tuningRejected) {
                controls.tuningRejected = true;
                refresh();
            } else fail(e);
        }
    }

    void recordDirect(java.io.File path, Runnable finish, Runnable reject) {
        handler.post(() -> {
            if (closed || paused || owner.destroyed || device == null || session == null || direct != null) {
                AndroidUtilities.runOnUIThread(reject);
                return;
            }
            boolean large = uhd && ProOptions.Key.UHD.on();
            boolean hlg = hdr && ProOptions.Key.HDR.on();
            int w = large ? 3840 : 1920, h = large ? 2160 : 1080;
            if (hlg && large && !ProVideo.supports(info,w,h,30,true)) hlg = false;
            if ((!large && !hlg) || CaptureSettings.powerLimited()) {
                AndroidUtilities.runOnUIThread(reject);
                return;
            }
            int rate = owner.recordingFps == 60 && ProVideo.supports(info,w,h,60,hlg) ? 60 : 30;
            owner.recordingFps = rate;
            onFinish = finish;
            onReject = reject;
            final ProVideo video = direct = new ProVideo(w,h,rate,hlg);
            try {
                video.prepare(path,owner.jpegRotation());
                session.close();
                session = null;
                handler.postDelayed(directTimeout,4000);
                video.connect(device,surface,handler,new CameraCaptureSession.StateCallback() {
                    @Override public void onConfigured(CameraCaptureSession current) {
                        if (closed || direct != video || owner.destroyed) {
                            current.close();
                            return;
                        }
                        handler.removeCallbacks(directTimeout);
                        session = current;
                        try {
                            current.setRepeatingRequest(request(false,wantsFastStream()).build(),frames,handler);
                            video.start();
                            owner.output = w+"×"+h+(video.hdr ? " · HEVC HLG10" : " · AVC");
                        } catch (CameraAccessException | RuntimeException e) {
                            FileLog.e(e);
                            rejectDirect();
                        }
                    }
                    @Override public void onConfigureFailed(CameraCaptureSession current) {
                        current.close();
                        if (direct == video) rejectDirect();
                    }
                });
            } catch (Exception e) {
                FileLog.e(e);
                rejectDirect();
            }
        });
    }

    void stopDirect() { handler.post(this::endDirect); }

    private void rejectDirect() {
        if (direct == null || direct.started) return;
        Runnable reject = onReject;
        clearDirect();
        AndroidUtilities.runOnUIThread(reject);
    }

    private void clearDirect() {
        handler.removeCallbacks(directTimeout);
        if (session != null) session.close();
        session = null;
        ProVideo video = direct;
        direct = null;
        onReject = onFinish = null;
        video.release();
        restorePreview();
    }

    private void endDirect() {
        if (direct == null) return;
        Runnable finish = onFinish;
        clearDirect();
        AndroidUtilities.runOnUIThread(finish);
    }

    void update() {
        handler.post(this::refresh);
    }

    void focus(Rect rect) {
        handler.post(() -> {
            if (closed || owner.destroyed || session == null || paused) return;
            controls.focus = -1;
            focus = rect;
            refresh();
            try {
                if (closed || !supports(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES,CaptureRequest.CONTROL_AF_MODE_AUTO)) return;
                CaptureRequest.Builder b = request(false, wantsFastStream());
                b.set(CaptureRequest.CONTROL_AF_TRIGGER,CaptureRequest.CONTROL_AF_TRIGGER_START);
                session.capture(b.build(),null,handler);
            } catch (CameraAccessException | RuntimeException e) {
                FileLog.e(e);
            } finally {
                handler.removeCallbacks(resetFocus);
                handler.postDelayed(resetFocus,2500);
            }
        });
    }

    void pause(boolean value) {
        handler.post(() -> {
            if (closed) return;
            paused = value;
            handler.removeCallbacks(timeout);
            if (!value) {
                if (!started) handler.postDelayed(timeout,3500);
                refresh();
            } else if (session != null) {
                try {
                    session.stopRepeating();
                } catch (CameraAccessException | RuntimeException e) {
                    FileLog.e(e);
                }
            }
        });
    }

    void take(Camera.PictureCallback callback) {
        handler.post(() -> {
            if (closed || owner.destroyed || session == null || picture != null || paused || direct != null) {
                AndroidUtilities.runOnUIThread(() -> callback.onPictureTaken(null,null));
                return;
            }
            picture = callback;
            handler.postDelayed(photoTimeout,4500);
            try {
                session.capture(request(true,false).build(),new CameraCaptureSession.CaptureCallback() {
                    @Override public void onCaptureFailed(CameraCaptureSession s,CaptureRequest r,CaptureFailure failure) {
                        if (picture == callback) finishPicture(null);
                    }
                },handler);
            } catch (CameraAccessException | RuntimeException e) {
                FileLog.e(e);
                finishPicture(null);
            }
        });
    }

    private void finishPicture(byte[] jpeg) {
        Camera.PictureCallback callback = picture;
        if (callback == null) return;
        picture = null;
        handler.removeCallbacks(photoTimeout);
        AndroidUtilities.runOnUIThread(() -> callback.onPictureTaken(jpeg,null));
    }

    /** The driver cannot run this preview, unlike a camera that is only busy in another app. */
    private void reject(Exception e) {
        if (!closed && !started) CaptureSettings.rejectCamera2(String.valueOf(owner.cameraInfo.cameraId));
        fail(e);
    }

    private void fail(Exception e) {
        if (closed) return;
        FileLog.e(e);
        release();
        if (!owner.destroyed) fallback.run();
    }

    void close() {
        handler.post(this::release);
    }

    /** Camera1 and other lenses must not be opened while this device is still held. Not for the camera looper. */
    void awaitClosed() {
        try {
            if (!released.await(2500, TimeUnit.MILLISECONDS)) FileLog.e("Camera2 is still closing");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    private void release() {
        if (closed) return;
        closed = true;
        try {
            if (direct != null) endDirect();
            handler.removeCallbacks(timeout);
            handler.removeCallbacks(resetFocus);
            finishPicture(null);
            if (session != null) session.close();
        } catch (RuntimeException e) {
            FileLog.e(e);
        } finally {
            if (device != null) device.close();
            if (stills != null) stills.close();
            if (surface != null) surface.release();
            owner.fastCamera = null;
            released.countDown();
        }
    }
}

// Modified for PrimmGram (unofficial client), 2026-12-22 to 2026-12-23: round video frame rate and bitrate defaults follow the camera mode.
package org.telegram.utils.settings;

import org.telegram.messenger.camera.CapturePolicy;
import org.telegram.messenger.camera.CaptureSettings;
import org.telegram.messenger.BuildConfig;
import org.telegram.ui.ActionBar.SimpleActionBarDoneButton;
import org.telegram.utils.recorder.round.RoundVideoSession;
import org.telegram.utils.recorder.audio.AudioRecordingSession;

public final class SharedSettings {

    public static final BooleanSetting audioRecorderV2Enabled =
        BooleanSetting.of("audio_recorder_v2_enabled", BuildConfig.DEBUG_VERSION);

    public static final EnumSetting<AudioRecordingSession.NoiseSuppression> audioRecorderNoiseSuppression =
        EnumSetting.of("audio_recorder_noise_suppression", AudioRecordingSession.NoiseSuppression.DISABLED);

    public static final EnumSetting<RoundVideoSession.OutputResolution> roundVideoOutputResolution =
        EnumSetting.of("round_video_output_resolution", RoundVideoSession.OutputResolution.P480);

    public static final EnumSetting<RoundVideoSession.CameraResolution> roundVideoCameraResolution =
        EnumSetting.of("round_video_camera_resolution", RoundVideoSession.CameraResolution.HIGH);

    public static final EnumSetting<RoundVideoSession.FrameRate> roundVideoFrameRate =
        EnumSetting.of("round_video_frame_rate", RoundVideoSession.FrameRate.FPS_30);

    public static final IntSetting roundVideoVideoBitrate =
        IntSetting.of("round_video_video_bitrate", 1_200_000);

    public static final BooleanSetting roundVideoComposition =
        BooleanSetting.of("round_video_composition", true);

    public static final EnumSetting<RoundVideoSession.CameraFacing> roundVideoLastCamera =
        EnumSetting.of("round_video_last_camera", RoundVideoSession.CameraFacing.FRONT);

    public static final EnumSetting<SimpleActionBarDoneButton.Style> headerDoneButtonStyle =
        EnumSetting.of("header_done_button_style", SimpleActionBarDoneButton.Style.GLASS);

    public static final EnumSetting<SimpleActionBarDoneButton.Shape> headerDoneButtonShape =
        EnumSetting.of("header_done_button_shape", SimpleActionBarDoneButton.Shape.TEXT);

    public static RoundVideoSession.FrameRate preferredRoundVideoFrameRate() {
        if (SettingsPreferences.get().contains("round_video_frame_rate")) return roundVideoFrameRate.get();
        return CaptureSettings.requested() == CapturePolicy.SMOOTH
                ? RoundVideoSession.FrameRate.FPS_60 : RoundVideoSession.FrameRate.FPS_30;
    }

    public static int preferredRoundVideoBitrate() {
        if (!SettingsPreferences.get().contains("round_video_video_bitrate")) {
            int side = roundVideoOutputResolution.get().getSize();
            if (side >= 1080) return 8_000_000;
            if (side >= 720) return 4_000_000;
            if (preferredRoundVideoFrameRate() == RoundVideoSession.FrameRate.FPS_60) return 2_000_000;
        }
        return roundVideoVideoBitrate.get();
    }

    private SharedSettings() {
    }
}

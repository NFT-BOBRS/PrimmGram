// Modified for PrimmGram (unofficial client), 2026-12-22 to 2026-12-23: rebuilt on PrimmGram settings components with 720p, 1080p and 60 fps choices.
package org.telegram.ui;

import android.view.View;

import com.primmgram.ui.PrimmSettingsFragment;

import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.R;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.utils.recorder.round.RoundVideoSession.CameraResolution;
import org.telegram.utils.recorder.round.RoundVideoSession.FrameRate;
import org.telegram.utils.recorder.round.RoundVideoSession.OutputResolution;
import org.telegram.utils.settings.SharedSettings;

import java.util.ArrayList;
import java.util.Arrays;

import static org.telegram.messenger.LocaleController.getString;

/** Recording quality uses the same controls as camera effects and Studio. */
public class RoundVideoSettingsActivity extends PrimmSettingsFragment {
    private static final int OUTPUT = 1, SOURCE = 2, FPS = 3, BITRATE = 4, COMPOSITION = 5, RATE = 10;
    private static final OutputResolution[] OUTPUTS = {
            OutputResolution.P360, OutputResolution.P480, OutputResolution.P720, OutputResolution.P1080
    };
    private static final int[] BITRATES = {750_000, 1_000_000, 1_200_000, 2_000_000, 4_000_000, 8_000_000};
    private boolean bitrateExpanded;

    @Override protected CharSequence getTitle() {
        return getString(R.string.PgRoundQuality);
    }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(getString(R.string.PgQualityOutput)));
        items.add(segments(OUTPUT, new String[]{"360p", "480p", "720p", "1080p"},
                Arrays.asList(OUTPUTS).indexOf(SharedSettings.roundVideoOutputResolution.get()), index -> {
                    SharedSettings.roundVideoOutputResolution.set(OUTPUTS[index]);
                    // An unset bitrate follows both resolution and frame rate.
                    listView.adapter.update(true);
                }));
        items.add(UItem.asHeader(getString(R.string.PgSource)));
        items.add(segments(SOURCE, new String[]{getString(R.string.PgSourceHigh),
                getString(R.string.PgSourceMed), getString(R.string.PgSourceLow)},
                SharedSettings.roundVideoCameraResolution.get().ordinal(),
                index -> SharedSettings.roundVideoCameraResolution.set(CameraResolution.values()[index])));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.PgRate)));
        items.add(segments(FPS, new String[]{"30 FPS", "60 FPS"},
                SharedSettings.preferredRoundVideoFrameRate() == FrameRate.FPS_60 ? 1 : 0, index -> {
                    SharedSettings.roundVideoFrameRate.set(index == 0 ? FrameRate.FPS_30 : FrameRate.FPS_60);
                    listView.adapter.update(true);
                }));
        items.add(UItem.asShadow(getString(R.string.PgRateHint)));

        int bitrate = SharedSettings.preferredRoundVideoBitrate();
        items.add(UItem.asButton(BITRATE, getString(R.string.PgBitrate), formatBitrate(bitrate)));
        if (bitrateExpanded) {
            for (int i = 0; i < BITRATES.length; i++) {
                items.add(UItem.asRadio(RATE + i, formatBitrate(BITRATES[i])).setChecked(bitrate == BITRATES[i]));
            }
        }
        items.add(UItem.asShadow(null));
        if (BuildConfig.DEBUG_PRIVATE_VERSION) {
            items.add(UItem.asHeader(getString(R.string.RoundVideoComposition)));
            items.add(UItem.asSwitchNoIcon(COMPOSITION, getString(R.string.RoundVideoCompositionEnabled))
                    .setChecked(SharedSettings.roundVideoComposition.get()));
            items.add(UItem.asShadow(getString(R.string.RoundVideoCompositionInfo)));
        }
    }

    @Override protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == BITRATE) {
            bitrateExpanded = !bitrateExpanded;
        } else if (item.id >= RATE && item.id < RATE + BITRATES.length) {
            SharedSettings.roundVideoVideoBitrate.set(BITRATES[item.id - RATE]);
            bitrateExpanded = false;
        } else if (item.id == COMPOSITION && BuildConfig.DEBUG_PRIVATE_VERSION) {
            SharedSettings.roundVideoComposition.set(!SharedSettings.roundVideoComposition.get());
        } else {
            return;
        }
        listView.adapter.update(true);
    }

    private static String formatBitrate(int bitrate) {
        if (bitrate % 1_000_000 == 0) return (bitrate / 1_000_000) + " Mbps";
        if (bitrate > 1_000_000) return String.format(java.util.Locale.US, "%.1f Mbps", bitrate / 1_000_000f);
        return (bitrate / 1_000) + " kbps";
    }

    @Override protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}

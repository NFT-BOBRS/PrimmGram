// Modified for PrimmGram (unofficial client), 2026-12-22 to 2027-01-01: rebuilt on PrimmGram settings components with 640p and 60 fps choices, and a switch for round video shapes.
package org.telegram.ui;

import android.view.View;

import com.primmgram.PrimmGramSettings;
import com.primmgram.ui.PrimmSettingsFragment;

import java.util.Locale;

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
    private static final int OUTPUT = 1, SOURCE = 2, FPS = 3, BITRATE = 4, COMPOSITION = 5, SHAPES = 6;
    private static final OutputResolution[] OUTPUTS = {
            OutputResolution.P360, OutputResolution.P480, OutputResolution.P640
    };
    private static final int[] BITRATES = {750_000, 1_000_000, 1_200_000, 2_000_000};

    @Override protected CharSequence getTitle() {
        return getString(R.string.PgRoundQuality);
    }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asSwitchNoIcon(SHAPES, getString(R.string.PgRoundShapes)).setChecked(PrimmGramSettings.roundShapes()));
        items.add(UItem.asShadow(getString(R.string.PgRoundShapesHint)));
        items.add(UItem.asHeader(getString(R.string.PgQualityOutput)));
        items.add(slider(OUTPUT, null, new String[]{"360p", "480p", "640p"},
                Arrays.asList(OUTPUTS).indexOf(SharedSettings.roundVideoOutputResolution.get()), index -> {
                    SharedSettings.roundVideoOutputResolution.set(OUTPUTS[index]);
                    // An unset bitrate follows both resolution and frame rate.
                    listView.adapter.update(true);
                }));
        items.add(UItem.asShadow(getString(R.string.PgRoundLimit)));
        items.add(UItem.asHeader(getString(R.string.PgSource)));
        items.add(slider(SOURCE, null, new String[]{getString(R.string.PgSourceHigh),
                getString(R.string.PgSourceMed), getString(R.string.PgSourceLow)},
                SharedSettings.roundVideoCameraResolution.get().ordinal(),
                index -> SharedSettings.roundVideoCameraResolution.set(CameraResolution.values()[index])));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.PgRate)));
        items.add(slider(FPS, null, new String[]{"30 FPS", "60 FPS"},
                SharedSettings.preferredRoundVideoFrameRate() == FrameRate.FPS_60 ? 1 : 0, index -> {
                    SharedSettings.roundVideoFrameRate.set(index == 0 ? FrameRate.FPS_30 : FrameRate.FPS_60);
                    listView.adapter.update(true);
                }));
        items.add(UItem.asShadow(getString(R.string.PgRateHint)));

        int bitrate = SharedSettings.preferredRoundVideoBitrate();
        int nearest = 0;
        for (int i = 1; i < BITRATES.length; i++) {
            if (Math.abs(BITRATES[i] - bitrate) < Math.abs(BITRATES[nearest] - bitrate)) nearest = i;
        }
        items.add(slider(BITRATE, getString(R.string.PgBitrate), BITRATES.length, nearest,
                index -> formatBitrate(BITRATES[index]), null,
                index -> SharedSettings.roundVideoVideoBitrate.set(BITRATES[index])));
        items.add(UItem.asShadow(null));
        if (BuildConfig.DEBUG_PRIVATE_VERSION) {
            items.add(UItem.asHeader(getString(R.string.RoundVideoComposition)));
            items.add(UItem.asSwitchNoIcon(COMPOSITION, getString(R.string.RoundVideoCompositionEnabled))
                    .setChecked(SharedSettings.roundVideoComposition.get()));
            items.add(UItem.asShadow(getString(R.string.RoundVideoCompositionInfo)));
        }
    }

    @Override protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == SHAPES) {
            PrimmGramSettings.setRoundShapes(!PrimmGramSettings.roundShapes());
        } else if (item.id == COMPOSITION && BuildConfig.DEBUG_PRIVATE_VERSION) {
            SharedSettings.roundVideoComposition.set(!SharedSettings.roundVideoComposition.get());
        } else {
            return;
        }
        listView.adapter.update(true);
    }

    private static String formatBitrate(int bitrate) {
        if (bitrate % 1_000_000 == 0) {
            return (bitrate / 1_000_000) + " Mbps";
        }
        if (bitrate > 1_000_000) {
            return String.format(Locale.US, "%.1f Mbps", bitrate / 1_000_000f);
        }
        return (bitrate / 1_000) + " kbps";
    }

    @Override protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}

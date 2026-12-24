/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import android.view.View;

import org.telegram.messenger.R;
import org.telegram.messenger.camera.ProOptions.Key;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;

import static org.telegram.messenger.LocaleController.getString;
import static org.telegram.messenger.camera.ProOptions.Key.*;

/** Uses the same themed sections and persistent camera preferences as the rest of the mod. */
public final class CameraEffectsActivity extends PrimmSettingsFragment {
    private static final int TIMER_ID = 1, BLUR_ID = 2, LIGHT_ID = 3, NOISE_ID = 4;
    private static final int ORIGINAL_ID = 5, DEPTH_ID = 6, SEND_ID = 7;

    @Override protected CharSequence getTitle() {
        return getString(R.string.PgVideoMedia);
    }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        String off = getString(R.string.PgCameraOff);
        String[] levels = {off, "1", "2", "3"};
        items.add(UItem.asHeader(getString(R.string.PgTimer)));
        items.add(slider(TIMER_ID, null, new String[]{off, getString(R.string.PgDelay3),
                getString(R.string.PgDelay5), getString(R.string.PgDelay10)}, TIMER.get(), TIMER::set));
        items.add(UItem.asShadow(getString(R.string.PgTimerHint)));

        items.add(UItem.asHeader(getString(R.string.PgBlurEdges)));
        items.add(slider(BLUR_ID, null, levels, ROUND_BLUR.get(), ROUND_BLUR::set));
        items.add(UItem.asHeader(getString(R.string.PgFaceLight)));
        items.add(slider(LIGHT_ID, null, levels, ROUND_LIGHT.get(), ROUND_LIGHT::set));
        items.add(UItem.asSwitchNoIcon(NOISE_ID, getString(R.string.PgNoise)).setChecked(ROUND_NOISE.on()));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.PgSending)));
        items.add(slider(SEND_ID, null, new String[]{getString(R.string.PgNormal), getString(R.string.PgFlight),
                getString(R.string.PgSpring)}, SEND.get(), SEND::set));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.PgChatMedia)));
        items.add(UItem.asSwitchNoIcon(DEPTH_ID, getString(R.string.PgDepth)).setChecked(DEPTH.on()));
        items.add(UItem.asSwitchNoIcon(ORIGINAL_ID, getString(R.string.PgOriginal)).setChecked(ORIGINAL.on()));
        items.add(UItem.asShadow(getString(R.string.PgOriginalHint)));
    }

    @Override protected void onClick(UItem item, View view, int position, float x, float y) {
        final Key option;
        switch (item.id) {
            case NOISE_ID: option = ROUND_NOISE; break;
            case ORIGINAL_ID: option = ORIGINAL; break;
            case DEPTH_ID: option = DEPTH; break;
            default: return;
        }
        option.set(option.on() ? 0 : 1);
        listView.adapter.update(true);
    }

    @Override protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}

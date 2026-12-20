/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.util.SparseArray;
import android.view.View;

import com.primmgram.design.DesignEngine;

import org.telegram.messenger.Utilities;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalFragment;
import org.telegram.ui.Components.UniversalRecyclerView;

/** Only PrimmGram's settings opt into these surfaces. */
public abstract class PrimmSettingsFragment extends UniversalFragment {
    private final SparseArray<SegmentedChoice> controls = new SparseArray<>();

    public static void styleSections(UniversalRecyclerView list) {
        list.adapter.setApplyBackground(false);
        // Clear the entire viewport first, even when an animating card only covers part of its row.
        list.setSectionsDrawingMode(RecyclerListView.SectionsDrawingMode.FULL_BACKGROUND);
        list.setSections(dp(12), dp(DesignEngine.isPixel() ? 6 : DesignEngine.isGlass() ? 26 : DesignEngine.isMaterial() ? 22 : 16), false);
        list.setSectionsDrawBackground(true);
    }

    @Override
    public View createView(Context context) {
        controls.clear();
        View root = super.createView(context);
        styleSections(listView);
        return root;
    }

    protected UItem segments(int id, String[] labels, int value, Utilities.Callback<Integer> commit) {
        SegmentedChoice control = controls.get(id);
        if (control == null || control.getContext() != getContext()) {
            control = new SegmentedChoice(getContext(), labels, value, commit);
            controls.put(id, control);
        }
        control.refresh(value);
        return UItem.asCustom(control, 64).setId(id);
    }
}

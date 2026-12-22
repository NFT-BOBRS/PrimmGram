/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.SparseArray;
import android.view.View;

import com.primmgram.design.DesignEngine;

import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;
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
        float radius = DesignEngine.isPixel() ? 6 : DesignEngine.isPrism() ? 17
                : DesignEngine.isGlass() ? 26 : DesignEngine.isMaterial() ? 22 : 13;
        list.setSections(dp(12), dp(radius), false);
        list.setSectionsDrawBackground(true);
        if (!DesignEngine.hasCustomButtons()) return;

        // Follow the list's animated bounds and open joins, including partially visible groups.
        final Path path = new Path();
        final float[] corners = new float[8];
        final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        final StyleFinish finish = new StyleFinish();
        list.setSectionsBackgroundDrawer((canvas, box, top, bottom, alpha) -> {
            if (box.isEmpty() || alpha <= 0) return;
            path.rewind();
            if (DesignEngine.isPixel()) {
                PixelArt.path(path,box.left,box.top,box.right,box.bottom,dp(4),top>0,bottom>0);
            } else {
                for (int i=0;i<8;i++) corners[i] = i<4 ? top : bottom;
                path.addRoundRect(box,corners,Path.Direction.CW);
            }
            fill.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhite),alpha));
            canvas.drawPath(path,fill);
            if (top > 0 && bottom > 0) {
                finish.draw(canvas,path,box.left,box.top,box.right,box.bottom,DesignEngine.system(),Math.round(78*alpha));
            }
        });
    }

    @Override
    public View createView(Context context) {
        controls.clear();
        View root = super.createView(context);
        styleSections(listView);
        return root;
    }

    @Override public void onResume() {
        super.onResume();
        if (listView != null) styleSections(listView);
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

/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.SparseArray;
import android.view.View;

import com.primmgram.design.DesignEngine;
import com.primmgram.design.GlassPower;

import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalFragment;
import org.telegram.ui.Components.UniversalRecyclerView;

/** Only PrimmGram's settings opt into these surfaces. */
public abstract class PrimmSettingsFragment extends UniversalFragment {
    private final SparseArray<SegmentedChoice> controls = new SparseArray<>();
    private final SparseArray<PrimmSlider> sliders = new SparseArray<>();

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
        sliders.clear();
        View root = super.createView(context);
        styleSections(listView);
        return root;
    }

    @Override public void onResume() {
        super.onResume();
        if (listView != null) styleSections(listView);
    }

    /** Named steps. Without a title the names stand under the track. */
    protected UItem slider(int id, CharSequence title, String[] labels, int value, Utilities.Callback<Integer> commit) {
        PrimmSlider control = sliders.get(id);
        if (control == null || control.getContext() != getContext()) {
            control = new PrimmSlider(getContext(), title, labels, commit);
            sliders.put(id, control);
        }
        control.bind(value, labels, commit);
        return UItem.asCustom(control, PrimmSlider.height(title != null)).setId(id);
    }

    /** Steps 0 to {@code count - 1} with a value written by {@code format}. */
    protected UItem slider(int id, CharSequence title, int count, int value, Utilities.CallbackReturn<Integer, String> format,
                           Utilities.Callback<Integer> preview, Utilities.Callback<Integer> commit) {
        PrimmSlider control = sliders.get(id);
        if (control == null || control.getContext() != getContext()) {
            control = new PrimmSlider(getContext(), title, count, commit).format(format).preview(preview);
            sliders.put(id, control);
        }
        control.bind(value, null, commit);
        return UItem.asCustom(control, PrimmSlider.height(title != null)).setId(id);
    }

    private static final int GLASS_STEP = 5, GLASS_BEND = 210, GLASS_RAINBOW = 211, GLASS_LIGHT = 212;

    /** The edge of Liquid Glass, for the screens that show the glass settings. */
    protected void addGlassEdge(java.util.ArrayList<UItem> items) {
        if (!GlassPower.available()) return;
        items.add(UItem.asSwitchNoIcon(GLASS_LIGHT, org.telegram.messenger.LocaleController.getString(R.string.PgGlassLight)).setChecked(GlassPower.isOn()));
        if (!GlassPower.isOn()) return;
        addGlassEdge(items, GLASS_BEND, R.string.PgGlassBend, com.primmgram.design.Studio.Option.BEND);
        addGlassEdge(items, GLASS_RAINBOW, R.string.PgGlassRainbow, com.primmgram.design.Studio.Option.RAINBOW);
    }

    protected boolean clickGlass(UItem item) {
        if (item.id != GLASS_LIGHT) return false;
        GlassPower.set(!GlassPower.isOn());
        DesignEngine.invalidate();
        listView.adapter.update(true);
        return true;
    }

    private void addGlassEdge(java.util.ArrayList<UItem> items, int id, int title, com.primmgram.design.Studio.Option option) {
        items.add(slider(id, org.telegram.messenger.LocaleController.getString(title), 100 / GLASS_STEP + 1, option.get() / GLASS_STEP,
                step -> step * GLASS_STEP + "%", step -> {}, step -> option.set(step * GLASS_STEP)));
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

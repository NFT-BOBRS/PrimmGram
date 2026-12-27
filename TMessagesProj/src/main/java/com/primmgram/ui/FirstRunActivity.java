/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;

import com.primmgram.pet.Pets;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;

/** Three choices right after the installation: the style, the colours and the pet. Each one applies at once. */
public final class FirstRunActivity extends DesignSettingsActivity {
    private static final int STEPS = 3, PETS = 50, SKIP = 1;
    private static final int[] SIGNS = {R.drawable.primm_studio, R.drawable.primm_sparkle, R.drawable.primm_paw};
    private static final int[] TITLES = {R.string.PgSetupStyle, R.string.PgSetupColors, R.string.PgSetupPet};
    private int step;
    private ExpressiveButton next;
    private Bitmap[] pictures;
    private final RectF place = new RectF();

    /** Once, and only for somebody who has just installed the app: an update changes nothing for the others. */
    public static void offer() {
        final SharedPreferences prefs = ApplicationLoader.applicationContext.getSharedPreferences("primmgram", Context.MODE_PRIVATE);
        if (prefs.contains("first_run")) return;
        try {
            final PackageInfo info = ApplicationLoader.applicationContext.getPackageManager().getPackageInfo(ApplicationLoader.applicationContext.getPackageName(), 0);
            if (info.firstInstallTime != info.lastUpdateTime) {
                prefs.edit().putBoolean("first_run", true).apply();
                return;
            }
        } catch (Exception e) {
            FileLog.e(e);
            return;
        }
        AndroidUtilities.runOnUIThread(() -> {
            final BaseFragment last = LaunchActivity.getSafeLastFragment();
            // Another question may be on the screen; then it is offered the next time.
            if (last == null || last.isPaused() || last.getVisibleDialog() != null || last instanceof FirstRunActivity || prefs.contains("first_run")) return;
            prefs.edit().putBoolean("first_run", true).apply();
            last.presentFragment(new FirstRunActivity());
        }, 700);
    }

    @Override protected CharSequence getTitle() { return getString(R.string.PgSetup); }

    @Override public View createView(Context context) {
        final View root = super.createView(context);
        actionBar.createMenu().addItem(SKIP, getString(R.string.PgSetupSkip));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) {
                if (id == -1) back();
                else if (id == SKIP) finishFragment();
            }
        });
        next = new ExpressiveButton(context, ExpressiveButton.Style.FILLED);
        next.setOnClickListener(v -> {
            if (step == STEPS - 1) finishFragment();
            else go(step + 1);
        });
        contentView.addView(next, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 52, Gravity.BOTTOM, 20, 0, 20, 16));
        listView.setPadding(0, dp(6), 0, dp(84));
        label();
        return root;
    }

    private void label() {
        next.setText(getString(step == STEPS - 1 ? R.string.Done : R.string.PgNext));
        next.updateColors();
    }

    private void go(int to) {
        step = to;
        label();
        listView.adapter.update(false);
        listView.scrollToPosition(0);
    }

    private void back() {
        if (step > 0) go(step - 1);
        else finishFragment();
    }

    @Override public boolean onBackPressed(boolean invoked) {
        if (step == 0) return super.onBackPressed(invoked);
        if (invoked) back();
        return false;
    }

    @Override public void didReceivedNotification(int id, int account, Object... args) {
        super.didReceivedNotification(id, account, args);
        if (next != null) next.updateColors();
    }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asShadow(formatString(R.string.PgSetupStep, step + 1, STEPS)));
        items.add(introOf(step));
        if (step == 0) {
            addStyles(items);
        } else if (step == 1) {
            addMode(items);
            addColors(items);
        } else {
            addPets(items);
        }
    }

    private final Luxe.Intro[] intros = new Luxe.Intro[STEPS];

    private UItem introOf(int step) {
        if (intros[step] == null || intros[step].getContext() != getContext()) intros[step] = new Luxe.Intro(getContext(), SIGNS[step], getString(TITLES[step]));
        intros[step].updateColors();
        return UItem.asCustomShadow(intros[step], LayoutHelper.WRAP_CONTENT).setId(60 + step);
    }

    private void addPets(ArrayList<UItem> items) {
        final ArrayList<Pets.Kind> kinds = new ArrayList<>();
        for (Pets.Kind kind : Pets.Kind.values()) if (kind != Pets.Kind.OWN) kinds.add(kind);
        final String[] names = new String[kinds.size() + 1];
        for (int i = 0; i < kinds.size(); i++) names[i] = getString(kinds.get(i).title);
        names[kinds.size()] = getString(R.string.PgSetupNoPet);
        if (pictures == null) {
            pictures = new Bitmap[kinds.size()];
            Utilities.globalQueue.postRunnable(() -> {
                final Bitmap[] ready = new Bitmap[pictures.length];
                for (int i = 0; i < ready.length; i++) ready[i] = Pets.picture(kinds.get(i));
                AndroidUtilities.runOnUIThread(() -> {
                    System.arraycopy(ready, 0, pictures, 0, ready.length);
                    if (!isFinished && listView != null) listView.adapter.update(false);
                });
            });
        }
        items.add(UItem.asHeader(getString(R.string.PgPetChoose)));
        items.add(choice(PETS, 2, names, Pets.shown() ? Math.min(kinds.size() - 1, kinds.indexOf(Pets.kind())) : kinds.size(), (canvas, room, index, color, paint) -> {
            if (index == kinds.size()) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dpf2(2));
                paint.setColor(color);
                canvas.drawCircle(room.centerX(), room.centerY(), dp(13), paint);
                canvas.drawLine(room.centerX() - dp(9), room.centerY() + dp(9), room.centerX() + dp(9), room.centerY() - dp(9), paint);
                paint.setStyle(Paint.Style.FILL);
            } else {
                picture(canvas, pictures[index], room, paint);
            }
        }, index -> {
            if (index == kinds.size()) Pets.show(false);
            else Pets.choose(kinds.get(index));
        }));
        items.add(UItem.asShadow(getString(R.string.PgSetupPetInfo)));
    }

    private void picture(Canvas canvas, Bitmap picture, RectF room, Paint paint) {
        if (picture == null) return;
        final float scale = Math.min(room.width() / picture.getWidth(), (room.height() + dp(6)) / picture.getHeight());
        final float width = picture.getWidth() * scale, height = picture.getHeight() * scale;
        place.set(room.centerX() - width / 2, room.bottom - height, room.centerX() + width / 2, room.bottom);
        paint.setColor(0xffffffff);
        paint.setFilterBitmap(true);
        canvas.drawBitmap(picture, null, place, paint);
    }
}

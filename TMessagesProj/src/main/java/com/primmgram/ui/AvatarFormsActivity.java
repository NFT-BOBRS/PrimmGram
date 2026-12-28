/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Path;
import android.view.View;

import com.primmgram.design.AvatarForms;
import com.primmgram.design.AvatarShape;
import com.primmgram.design.SoftSpring;
import com.primmgram.design.Studio;

import org.telegram.messenger.R;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;

/** All outlines of avatars, tried on the person's own photo. */
public final class AvatarFormsActivity extends PrimmSettingsFragment {
    private static final int FORMS = 1, SQUARE = 2, STAGE = 3, STEP = 5;
    private AvatarPreview stage;
    private final Path shape = new Path();
    private ValueAnimator change;
    private int chosen = Studio.Option.FORM.get();

    static String nameOf(int form) {
        return getString(R.string.PgFormNames).split(",")[form];
    }

    static String currentName() {
        final int form = Studio.Option.FORM.get();
        return form > 0 ? nameOf(form) : Studio.Option.AVATAR.get() == 0 ? nameOf(0) : getString(R.string.PgFormRounded);
    }

    @Override protected CharSequence getTitle() { return getString(R.string.PgFormTitle); }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (stage == null || stage.getContext() != getContext()) stage = new AvatarPreview(getContext(), currentAccount, true);
        items.add(UItem.asCustomShadow(stage, AvatarPreview.STAGE).setId(STAGE));
        if (chosen == 0) {
            items.add(slider(SQUARE, getString(R.string.PgSquareness), 100 / STEP + 1, Studio.Option.AVATAR.get() / STEP,
                    step -> step == 0 ? getString(R.string.PgAvatarRound) : step == 100 / STEP ? getString(R.string.PgAvatarSquare) : step * STEP + "%",
                    step -> {
                        AvatarShape.preview(step * STEP);
                        stage.invalidate();
                    },
                    step -> {
                        Studio.Option.AVATAR.set(step * STEP);
                        AvatarShape.preview(-1);
                        stage.invalidate();
                    }));
            items.add(UItem.asShadow(null));
        }
        items.add(choice(FORMS, 4, getString(R.string.PgFormNames).split(","), chosen, (canvas, place, index, color, paint) -> {
            final float half = place.height() / 2;
            AvatarShape.path(shape, index, place.centerX() - half, place.top, place.centerX() + half, place.bottom);
            paint.setColor(color);
            canvas.drawPath(shape, paint);
        }, this::choose));
        items.add(note(R.string.PgAvatarShort, R.string.PgAvatars, R.string.PgAvatarInfo));
    }

    /** One outline flows into the other on the card; the rest of the app follows when it has arrived. */
    private void choose(int form) {
        final int before = chosen;
        finishChange();
        chosen = form;
        if (!MotionPolicy.animationsEnabled()) {
            finishChange();
        } else {
            AvatarShape.previewForm(before, form, 0);
            change = ValueAnimator.ofFloat(0, 1);
            change.setDuration(560);
            change.setInterpolator(SoftSpring.bouncy(.6f));
            change.addUpdateListener(a -> {
                AvatarShape.previewForm(before, form, (float) a.getAnimatedValue());
                stage.invalidate();
            });
            change.addListener(new AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(Animator animation) {
                    if (change == animation) finishChange();
                }
            });
            change.start();
        }
        if ((before == 0) != (form == 0)) listView.adapter.update(true);
    }

    private void finishChange() {
        final ValueAnimator running = change;
        change = null;
        if (running != null) running.cancel();
        Studio.Option.FORM.set(chosen);
        AvatarShape.previewForm(0, -1, 1);
        if (stage != null) stage.invalidate();
    }

    @Override public void onPause() {
        super.onPause();
        finishChange();
        AvatarShape.preview(-1);
    }

    @Override protected void onClick(UItem item, View view, int position, float x, float y) {}

    @Override protected boolean onLongClick(UItem item, View view, int position, float x, float y) { return false; }
}

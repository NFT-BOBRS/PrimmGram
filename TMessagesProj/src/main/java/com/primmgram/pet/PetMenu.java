/* PrimmGram, GPL v2 or later. */
package com.primmgram.pet;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.primmgram.ui.PixelArt;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.LaunchActivity;

/** Opens on a long press: how the pet feels and what it can be offered. */
final class PetMenu {
    private PetMenu() {}

    static void show(Context context, PetLayer layer) {
        final BaseFragment fragment = LaunchActivity.getSafeLastFragment();
        if (fragment == null || fragment.getParentActivity() == null) return;
        final PetLife life = Pets.life();
        final LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        final AlertDialog[] dialog = new AlertDialog[1];
        box.addView(new Needs(context, life), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 108, 24, 4, 24, 8));
        row(box, dialog, R.drawable.primm_bowl, R.string.PgPetFeed, layer::feed);
        row(box, dialog, R.drawable.primm_ball, R.string.PgPetPlay, layer::play);
        row(box, dialog, layer.sleeping() ? R.drawable.primm_sparkle : R.drawable.primm_moon, layer.sleeping() ? R.string.PgPetWake : R.string.PgPetBed, layer::sleepOrWake);
        row(box, dialog, R.drawable.primm_paw, R.string.PgPetSettings, () -> fragment.presentFragment(new PetActivity()));
        row(box, dialog, R.drawable.primm_unseen, R.string.PgPetHide, () -> Pets.show(false));
        dialog[0] = new AlertDialog.Builder(fragment.getParentActivity(), fragment.getResourceProvider())
                .setTitle(formatString(R.string.PgPetTitle, Pets.name(), life.level())).setView(box).create();
        fragment.showDialog(dialog[0]);
    }

    private static void row(LinearLayout box, AlertDialog[] dialog, int icon, int text, Runnable action) {
        final TextView row = new TextView(box.getContext());
        row.setText(getString(text));
        row.setTypeface(PixelArt.body());
        final Drawable sign = box.getResources().getDrawable(icon).mutate();
        sign.setBounds(0, 0, dp(24), dp(24));
        sign.setColorFilter(new PorterDuffColorFilter(Theme.getColor(Theme.key_dialogTextBlue), PorterDuff.Mode.SRC_IN));
        row.setCompoundDrawablesRelative(sign, null, null, null);
        row.setCompoundDrawablePadding(dp(18));
        row.setTextSize(16);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(24), 0, dp(24), 0);
        row.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        row.setBackground(Theme.createSelectorDrawable(Theme.getColor(Theme.key_dialogButtonSelector), Theme.RIPPLE_MASK_ALL));
        row.setOnClickListener(v -> {
            dialog[0].dismiss();
            AndroidUtilities.runOnUIThread(action, 180);
        });
        box.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));
    }

    /** Three bars: food, joy and energy. */
    static final class Needs extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint ink = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final String[] names = {getString(R.string.PgPetFood), getString(R.string.PgPetJoy), getString(R.string.PgPetEnergy)};
        private final int[] values;

        Needs(Context context, PetLife life) {
            super(context);
            values = new int[]{life.food(), life.joy(), life.energy()};
            ink.setTextSize(dp(14));
            setContentDescription(names[0] + " " + values[0] + "%, " + names[1] + " " + values[1] + "%, " + names[2] + " " + values[2] + "%");
        }

        @Override protected void onDraw(Canvas canvas) {
            final int text = Theme.getColor(Theme.key_dialogTextBlack);
            for (int i = 0; i < 3; i++) {
                final float y = getHeight() * i / 3f;
                ink.setColor(text);
                ink.setTextAlign(Paint.Align.LEFT);
                canvas.drawText(names[i], 0, y + dp(16), ink);
                ink.setTextAlign(Paint.Align.RIGHT);
                canvas.drawText(values[i] + "%", getWidth(), y + dp(16), ink);
                paint.setColor(Theme.multAlpha(text, .12f));
                canvas.drawRoundRect(0, y + dp(22), getWidth(), y + dp(28), dp(3), dp(3), paint);
                paint.setColor(Theme.getColor(Theme.key_dialogTextBlue));
                canvas.drawRoundRect(0, y + dp(22), Math.max(dp(6), getWidth() * values[i] / 100f), y + dp(28), dp(3), dp(3), paint);
            }
        }
    }
}

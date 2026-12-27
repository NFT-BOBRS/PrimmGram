/* PrimmGram, GPL v2 or later. */
package com.primmgram.pet;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.primmgram.ui.PrimmSettingsFragment;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;

/** Choosing a pet, its name and its size. */
public final class PetActivity extends PrimmSettingsFragment {
    private static final int SHOWN = 1, NAME = 2, SIZE = 3, PICTURE = 4, PLACE = 5, EYES = 6, PICK = 7402, HATS = 1001, GLASSES = 1002;
    private Picker picker;
    private PetStage stage;

    @Override protected CharSequence getTitle() { return getString(R.string.PgPet); }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (picker == null || picker.getContext() != getContext()) picker = new Picker(getContext());
        picker.mark();
        if (stage == null || stage.getContext() != getContext()) stage = new PetStage(getContext());
        stage.refresh();
        items.add(UItem.asCustomShadow(stage, 262).setId(20));
        items.add(UItem.asHeader(getString(R.string.PgPetChoose)));
        items.add(UItem.asCustom(picker, 132).setId(21));
        items.add(row(PICTURE, R.drawable.msg_photos, getString(R.string.PgPetPicture), null));
        items.add(UItem.asShadow(getString(R.string.PgPetPictureInfo)));
        addWear(items, true);
        if (PetWear.hasEyes(Pets.kind())) addWear(items, false);
        if (Pets.kind() == Pets.Kind.OWN && Pets.glasses() != PetWear.NO_GLASSES) {
            items.add(slider(EYES, getString(R.string.PgWearEyes), 13, Math.round((Pets.eyes() - .1f) / .05f), step -> 10 + step * 5 + "%", step -> {}, step -> {
                Pets.setEyes(.1f + step * .05f);
                stage.invalidate();
            }));
        }
        items.add(UItem.asShadow(getString(R.string.PgWearInfo)));
        items.add(UItem.asSwitchNoIcon(SHOWN, getString(R.string.PgPetShown)).setChecked(Pets.shown()));
        items.add(UItem.asButton(NAME, getString(R.string.PgPetName), Pets.name()));
        items.add(slider(SIZE, getString(R.string.PgPetSize), Pets.SIZES, Pets.size(), step -> Pets.sizeDp(step) + " dp", step -> {}, Pets::setSize));
        items.add(UItem.asButton(PLACE, getString(R.string.PgPetPlace)));
        items.add(note(R.string.PgPetIntro, R.string.PgPet, R.string.PgPetInfo));
    }

    private void addWear(ArrayList<UItem> items, boolean hats) {
        final ArrayList<PetWear> offered = new ArrayList<>();
        for (PetWear wear : PetWear.values()) if (wear.hat == hats) offered.add(wear);
        final int level = Pets.life().level();
        final String[] names = new String[offered.size()];
        for (int i = 0; i < names.length; i++) {
            final PetWear wear = offered.get(i);
            names[i] = level >= wear.level ? getString(wear.title) : formatString(R.string.PgWearFrom, wear.level);
        }
        items.add(UItem.asHeader(getString(hats ? R.string.PgWearHats : R.string.PgWearGlasses)));
        // Names change when a level opens something, so the row is built for each level.
        items.add(choice((hats ? HATS : GLASSES) + level * 10, hats ? 3 : 2, names, offered.indexOf(hats ? Pets.hat() : Pets.glasses()), (canvas, place, index, color, paint) -> {
            final PetWear wear = offered.get(index);
            if (wear.level > level) {
                paint.setAlpha(255);
                canvas.saveLayerAlpha(place.left - dp(20), place.top - dp(20), place.right + dp(20), place.bottom + dp(20), 70);
                wear.preview(canvas, place);
                canvas.restore();
            } else if (wear.level == 1) {
                paint.setColor(color);
                canvas.drawRoundRect(place.centerX() - dp(9), place.centerY() - dp(1), place.centerX() + dp(9), place.centerY() + dp(1), dp(1), dp(1), paint);
            } else {
                wear.preview(canvas, place);
            }
        }, index -> {
            final PetWear wear = offered.get(index);
            if (wear.level > level) BulletinFactory.of(this).createErrorBulletin(formatString(R.string.PgWearLocked, wear.level)).show();
            else Pets.wear(wear);
            listView.adapter.update(true);
        }));
    }

    @Override protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case SHOWN: Pets.show(!Pets.shown()); break;
            case PLACE: Pets.resetPlace(); return;
            case NAME: rename(); return;
            case PICTURE:
                try {
                    startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), PICK);
                } catch (Exception e) {
                    FileLog.e(e);
                    failed();
                }
                return;
            default: return;
        }
        listView.adapter.update(true);
    }

    @Override public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode != PICK || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        Utilities.globalQueue.postRunnable(() -> {
            final boolean ready = Pets.importPicture(uri);
            AndroidUtilities.runOnUIThread(() -> {
                if (ready) Pets.choose(Pets.Kind.OWN);
                if (isFinished || listView == null) return;
                if (!ready) {
                    failed();
                    return;
                }
                picker = null;
                listView.adapter.update(true);
            });
        });
    }

    private void failed() {
        BulletinFactory.of(this).createErrorBulletin(getString(R.string.PgPetPictureFailed)).show();
    }

    private void rename() {
        final EditTextBoldCursor field = new EditTextBoldCursor(getContext());
        field.setText(Pets.name());
        field.setSelection(field.length());
        field.setTextSize(17);
        field.setSingleLine(true);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(Pets.MAX_NAME)});
        field.setTextColor(getThemedColor(Theme.key_dialogTextBlack));
        field.setCursorColor(getThemedColor(Theme.key_dialogTextBlack));
        field.setBackground(null);
        final LinearLayout box = new LinearLayout(getContext());
        box.addView(field, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 24, 0, 24, 8));
        showDialog(new AlertDialog.Builder(getContext(), getResourceProvider()).setTitle(getString(R.string.PgPetName)).setView(box)
                .setNegativeButton(getString(R.string.Cancel), null)
                .setPositiveButton(getString(R.string.Save), (d, which) -> {
                    Pets.setName(field.getText().toString());
                    listView.adapter.update(true);
                }).create());
    }

    @Override protected boolean onLongClick(UItem item, View view, int position, float x, float y) { return false; }

    private final class Picker extends HorizontalScrollView {
        private final ArrayList<View> cells = new ArrayList<>();
        private final ArrayList<Pets.Kind> kinds = new ArrayList<>();

        Picker(Context context) {
            super(context);
            setHorizontalScrollBarEnabled(false);
            setClipToPadding(false);
            setPadding(dp(10), dp(6), dp(10), dp(8));
            final LinearLayout row = new LinearLayout(context);
            addView(row);
            for (Pets.Kind kind : Pets.Kind.values()) {
                if (kind == Pets.Kind.OWN && !Pets.ownPicture().exists()) continue;
                final LinearLayout cell = new LinearLayout(context);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setPadding(dp(6), dp(8), dp(6), dp(6));
                final ImageView image = new ImageView(context);
                image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                cell.addView(image, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 0, 1f));
                final TextView title = new TextView(context);
                title.setText(getString(kind.title));
                title.setTextSize(12);
                title.setGravity(Gravity.CENTER);
                title.setSingleLine(true);
                title.setEllipsize(TextUtils.TruncateAt.END);
                title.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
                cell.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 20));
                cell.setContentDescription(title.getText());
                cell.setOnClickListener(v -> {
                    Pets.choose(kind);
                    listView.adapter.update(true);
                });
                row.addView(cell, LayoutHelper.createLinear(92, LayoutHelper.MATCH_PARENT, 3, 0, 3, 0));
                cells.add(cell);
                kinds.add(kind);
                Utilities.globalQueue.postRunnable(() -> {
                    final Bitmap picture = Pets.picture(kind);
                    AndroidUtilities.runOnUIThread(() -> image.setImageBitmap(picture));
                });
            }
        }

        void mark() {
            final Pets.Kind chosen = Pets.shown() ? Pets.kind() : null;
            for (int i = 0; i < cells.size(); i++) {
                final boolean on = kinds.get(i) == chosen;
                final int color = getThemedColor(Theme.key_windowBackgroundWhiteBlueText);
                final GradientDrawable back = new GradientDrawable();
                back.setCornerRadius(dp(18));
                back.setColor(Theme.multAlpha(color, on ? .14f : .05f));
                if (on) back.setStroke(dp(2), color);
                cells.get(i).setBackground(back);
                cells.get(i).setSelected(on);
            }
        }
    }
}

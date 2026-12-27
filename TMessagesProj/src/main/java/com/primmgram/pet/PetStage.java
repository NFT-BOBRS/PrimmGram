/* PrimmGram, GPL v2 or later. */
package com.primmgram.pet;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;

import androidx.core.graphics.ColorUtils;

import com.primmgram.ui.Luxe;
import com.primmgram.ui.PixelArt;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;

/** The pet under a lamp: its name, its level and how it is doing. */
final class PetStage extends View {
    private static final int[] NEEDS = {R.string.PgPetFood, R.string.PgPetJoy, R.string.PgPetEnergy};
    private final Luxe.Stage stage = new Luxe.Stage();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF place = new RectF();
    private Pets.Kind kind;
    private Bitmap picture;

    PetStage(Context context) {
        super(context);
    }

    void refresh() {
        final PetLife life = Pets.life();
        final StringBuilder about = new StringBuilder(formatString(R.string.PgPetTitle, Pets.name(), life.level()));
        for (int i = 0; i < NEEDS.length; i++) about.append(", ").append(getString(NEEDS[i])).append(' ').append(value(life, i)).append('%');
        setContentDescription(about);
        final Pets.Kind next = Pets.kind();
        if (next != kind || next == Pets.Kind.OWN) {
            kind = next;
            Utilities.globalQueue.postRunnable(() -> {
                final Bitmap bitmap = Pets.picture(next);
                AndroidUtilities.runOnUIThread(() -> {
                    if (kind != next) return;
                    picture = bitmap;
                    invalidate();
                });
            });
        }
        invalidate();
    }

    private static int value(PetLife life, int need) {
        return need == 0 ? life.food() : need == 1 ? life.joy() : life.energy();
    }

    @Override protected void onDraw(Canvas canvas) {
        final int w = getWidth(), h = getHeight(), metal = Luxe.metal();
        final float center = w / 2f, floor = dp(142);
        stage.draw(canvas, w, h, floor);
        if (picture != null) {
            final float scale = Math.min(dpf2(170) / picture.getWidth(), dpf2(118) / picture.getHeight());
            final float width = picture.getWidth() * scale, height = picture.getHeight() * scale;
            place.set(center - width / 2, floor - height, center + width / 2, floor);
            canvas.drawBitmap(picture, null, place, null);
            PetWear.draw(canvas, kind, place, Pets.life().asleep());
        }
        text.setTypeface(PixelArt.heading());
        text.setTextSize(dp(19));
        text.setTextAlign(Paint.Align.CENTER);
        text.setColor(0xfff7f5f1);
        final String title = formatString(R.string.PgPetTitle, Pets.name(), Pets.life().level());
        canvas.drawText(TextUtils.ellipsize(title, text, w - dp(64), TextUtils.TruncateAt.END).toString(), center, dp(182), text);
        text.setTypeface(PixelArt.body());
        text.setTextSize(dp(12));
        final PetLife life = Pets.life();
        final float gap = dp(14), left = dp(32), side = (w - left * 2 - gap * 2) / 3;
        for (int i = 0; i < 3; i++) {
            final float x = left + i * (side + gap), y = dp(204);
            paint.setColor(0x26ffffff);
            canvas.drawRoundRect(x, y, x + side, y + dp(4), dp(2), dp(2), paint);
            paint.setColor(ColorUtils.blendARGB(metal, 0xffffffff, i * .18f));
            canvas.drawRoundRect(x, y, x + Math.max(dp(4), side * value(life, i) / 100f), y + dp(4), dp(2), dp(2), paint);
            text.setColor(0x99f7f5f1);
            canvas.drawText(TextUtils.ellipsize(getString(NEEDS[i]), text, side, TextUtils.TruncateAt.END).toString(), x + side / 2, y + dp(23), text);
        }
    }
}

/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.graphics.ColorUtils;

import com.primmgram.banner.BannerCrop;
import com.primmgram.banner.Banners;
import com.primmgram.design.DesignEngine;
import com.primmgram.design.StyleGeometry;
import com.primmgram.pet.Pets;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.ScaleStateListAnimator;

/** The mod's main features as tiles: a row of tall ones with pictures, then low ones with signs. */
final class FeatureGrid extends ViewGroup {
    enum Art { SIGN, PET, BANNER }

    private static final int GAP = 10, TALL = 168, LOW = 104;
    private static final int[] ROWS = {2, 3, 3, 2};

    FeatureGrid(Context context) {
        super(context);
    }

    Tile add(Art art, int icon, String title, String subtitle, Runnable open) {
        final Tile tile = new Tile(getContext(), art, icon, title, subtitle);
        tile.setOnClickListener(v -> open.run());
        addView(tile);
        return tile;
    }

    static int height() {
        return TALL + LOW * (ROWS.length - 1) + GAP * (ROWS.length - 1) + 16;
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        final int width = MeasureSpec.getSize(widthSpec);
        int index = 0;
        for (int row = 0; row < ROWS.length; row++) {
            final int side = (width - dp(24) - dp(GAP) * (ROWS[row] - 1)) / ROWS[row];
            for (int i = 0; i < ROWS[row] && index < getChildCount(); i++, index++) {
                getChildAt(index).measure(MeasureSpec.makeMeasureSpec(side, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(dp(row == 0 ? TALL : LOW), MeasureSpec.EXACTLY));
            }
        }
        setMeasuredDimension(width, dp(height()));
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int index = 0, y = dp(6);
        for (int row = 0; row < ROWS.length; row++) {
            int x = dp(12);
            for (int i = 0; i < ROWS[row] && index < getChildCount(); i++, index++) {
                final View child = getChildAt(index);
                final int from = LocaleController.isRTL ? r - l - x - child.getMeasuredWidth() : x;
                child.layout(from, y, from + child.getMeasuredWidth(), y + child.getMeasuredHeight());
                x += child.getMeasuredWidth() + dp(GAP);
            }
            y += dp(row == 0 ? TALL : LOW) + dp(GAP);
        }
    }

    static final class Tile extends View {
        private final Art art;
        private final String title;
        private String subtitle;
        private final Drawable icon;
        private final TextPaint name = new TextPaint(Paint.ANTI_ALIAS_FLAG), note = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Path shape = new Path(), scene = new Path();
        private final RectF place = new RectF();
        private final Rect part = new Rect();
        private StaticLayout noteLayout;
        private Bitmap picture;
        private Shader glow, sky;
        private int glowColor, request;

        Tile(Context context, Art art, int icon, String title, String subtitle) {
            super(context);
            this.art = art;
            this.title = title;
            this.icon = context.getResources().getDrawable(icon).mutate();
            setFocusable(true);
            ScaleStateListAnimator.apply(this, .035f, 1.2f);
            setSubtitle(subtitle);
        }

        @Override public CharSequence getAccessibilityClassName() { return android.widget.Button.class.getName(); }

        void setSubtitle(String value) {
            subtitle = value;
            noteLayout = null;
            setContentDescription(title + ", " + value);
            invalidate();
        }

        /** The pet or banner as it is now. */
        void refresh(long user) {
            final int current = ++request;
            Utilities.globalQueue.postRunnable(() -> {
                final Bitmap bitmap = art == Art.PET ? Pets.picture(Pets.kind()) : art == Art.BANNER ? Banners.own(user) : null;
                AndroidUtilities.runOnUIThread(() -> {
                    if (current != request) return;
                    picture = bitmap;
                    invalidate();
                });
            });
        }

        @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            noteLayout = null;
            glow = sky = null;
        }

        @Override protected void drawableStateChanged() {
            super.drawableStateChanged();
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            final int w = getWidth(), h = getHeight(), pad = dp(art == Art.SIGN ? 12 : 14);
            final int ink = Luxe.ink(), accent = Luxe.accent(), card = Theme.getColor(Theme.key_windowBackgroundWhite);
            final boolean rtl = LocaleController.isRTL;
            Luxe.outline(shape, 0, 0, w, h, Luxe.radius(22));
            paint.setShader(null);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(card);
            canvas.drawPath(shape, paint);
            if (glow == null || glowColor != accent) {
                glowColor = accent;
                glow = new RadialGradient(w / 2f, dp(58), dp(92), ColorUtils.setAlphaComponent(accent, 58), ColorUtils.setAlphaComponent(accent, 0), Shader.TileMode.CLAMP);
                sky = new LinearGradient(0, 0, w, dp(76), new int[]{0xff26242b, 0xff4b3f33, 0xffd9b782}, new float[]{0, .55f, 1}, Shader.TileMode.CLAMP);
            }
            if (art == Art.PET) drawPet(canvas, w);
            else if (art == Art.BANNER) drawBanner(canvas, w, card, accent, ink);
            else drawSign(canvas, rtl ? w - pad - dp(38) : pad, dp(12), accent, ink);

            if (noteLayout == null) {
                name.setTypeface(PixelArt.heading());
                name.setLetterSpacing(DesignEngine.isPixel() ? 0 : -.012f);
                note.setTypeface(PixelArt.body());
                note.setTextSize(dp(art == Art.SIGN ? 12 : 13));
                noteLayout = StaticLayout.Builder.obtain(subtitle, 0, subtitle.length(), note, Math.max(1, w - pad * 2))
                        .setMaxLines(art == Art.SIGN ? 1 : 2).setEllipsize(TextUtils.TruncateAt.END)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL).build();
            }
            name.setTextSize(dp(16));
            name.setTextSize(Math.min(dp(16), dp(16) * (w - pad * 2f) / name.measureText(title)));
            name.setColor(ink);
            name.setTextAlign(rtl ? Paint.Align.RIGHT : Paint.Align.LEFT);
            final float base = art == Art.SIGN ? h - dp(31) : h - dp(42);
            canvas.drawText(title, rtl ? w - pad : pad, base, name);
            note.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            canvas.save();
            canvas.translate(pad, base + dp(5));
            noteLayout.draw(canvas);
            canvas.restore();
            if (isPressed() || isFocused()) {
                paint.setShader(null);
                paint.setColor(ColorUtils.setAlphaComponent(ink, isFocused() ? 40 : 14));
                canvas.drawPath(shape, paint);
            }
        }

        private void drawSign(Canvas canvas, float x, float y, int accent, int ink) {
            final float side = dp(38);
            paint.setColor(ColorUtils.setAlphaComponent(accent, Theme.isCurrentThemeDark() ? 34 : 30));
            final float corner = StyleGeometry.control(DesignEngine.system(), side, side * .36f);
            if (DesignEngine.isPixel()) PixelArt.box(canvas, paint, x, y, x + side, y + side, dp(3));
            else canvas.drawRoundRect(x, y, x + side, y + side, corner, corner, paint);
            tint(accent);
            icon.setBounds((int) x + dp(8), (int) y + dp(8), (int) x + dp(30), (int) y + dp(30));
            icon.draw(canvas);
        }

        private int tint;

        private void tint(int color) {
            if (tint == color) return;
            tint = color;
            icon.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
        }

        private void drawPet(Canvas canvas, int w) {
            canvas.save();
            canvas.clipPath(shape);
            paint.setShader(glow);
            canvas.drawRect(0, 0, w, dp(150), paint);
            paint.setShader(null);
            canvas.restore();
            if (picture == null) return;
            final float scale = Math.min(dpf2(132) / picture.getWidth(), dpf2(74) / picture.getHeight());
            final float width = picture.getWidth() * scale, height = picture.getHeight() * scale;
            place.set((w - width) / 2, dp(102) - height, (w + width) / 2, dp(102));
            paint.setColor(0x1f000000);
            canvas.drawOval(w / 2f - width * .34f, dp(99), w / 2f + width * .34f, dp(106), paint);
            paint.setColor(0xffffffff);
            canvas.drawBitmap(picture, null, place, paint);
            com.primmgram.pet.PetWear.draw(canvas, Pets.kind(), place, false);
        }

        /** A small profile: the banner, or a dusk over hills until there is one, and the photo over it. */
        private void drawBanner(Canvas canvas, int w, int card, int accent, int ink) {
            final float bottom = dp(76);
            canvas.save();
            canvas.clipPath(shape);
            place.set(0, 0, w, bottom);
            if (picture != null) {
                final int[] window = BannerCrop.window(picture.getWidth(), picture.getHeight(), w, (int) bottom, BannerCrop.STEPS / 2);
                part.set(window[0], window[1], window[2], window[3]);
                paint.setColor(0xffffffff);
                canvas.drawBitmap(picture, part, place, paint);
            } else {
                paint.setShader(sky);
                canvas.drawRect(place, paint);
                paint.setShader(null);
                paint.setColor(0xfffbe6bf);
                canvas.drawCircle(w * .74f, bottom * .42f, dp(11), paint);
                hill(canvas, w, bottom, .52f, .30f, 0xff5a4a3a);
                hill(canvas, w, bottom, .74f, .62f, 0xff2b262a);
            }
            canvas.restore();
            paint.setColor(card);
            canvas.drawCircle(w / 2f, bottom, dp(27), paint);
            paint.setColor(ColorUtils.blendARGB(card, accent, .22f));
            canvas.drawCircle(w / 2f, bottom, dp(23.5f), paint);
            tint(accent);
            icon.setBounds(w / 2 - dp(12), (int) bottom - dp(12), w / 2 + dp(12), (int) bottom + dp(12));
            icon.draw(canvas);
        }

        private void hill(Canvas canvas, int w, float h, float height, float peak, int color) {
            scene.rewind();
            scene.moveTo(0, h);
            scene.lineTo(0, h * (height + .12f));
            scene.cubicTo(w * peak * .5f, h * (height - .28f), w * peak, h * (height - .1f), w * (peak + .16f), h * (height + .12f));
            scene.cubicTo(w * (peak + .3f), h * (height + .3f), w * .9f, h * (height - .08f), w, h * height);
            scene.lineTo(w, h);
            scene.close();
            paint.setColor(color);
            canvas.drawPath(scene, paint);
        }
    }
}

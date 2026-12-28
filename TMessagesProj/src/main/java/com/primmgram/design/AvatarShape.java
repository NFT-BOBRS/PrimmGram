/* PrimmGram, GPL v2 or later. */
package com.primmgram.design;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** One setting for the shape of all avatars: 0 is Telegram's circle, 100 is a square. */
public final class AvatarShape {
    private AvatarShape() {}

    private static volatile int preview = -1;

    /** Shows a value while the slider moves, before it is saved. A negative value ends the preview. */
    public static void preview(int level) {
        preview = level;
    }

    private static volatile int previewForm = -1, from;
    private static volatile float blend = 1;

    /** Shows a form before it is saved, on its way from another one. A negative form ends the preview. */
    public static void previewForm(int before, int form, float progress) {
        from = before;
        blend = progress;
        previewForm = form;
    }

    /** The outline all avatars are cut to, 0 for the circle and its squarer versions. */
    public static int form() {
        final int shown = previewForm;
        return shown >= 0 ? shown : Studio.Option.FORM.get();
    }

    /** Whether avatars need an outline instead of round corners. */
    public static boolean formed() {
        return previewForm >= 0 || Studio.Option.FORM.get() > 0;
    }

    /** 1 while an avatar is closed, 0 when it has opened to a whole photo; topic groups count as closed too. */
    public static float open(float radius, float size) {
        if (size <= 0) return 1;
        final float x = Math.max(0, Math.min(1, radius / (size * .3f)));
        return x * x * (3 - 2 * x);
    }

    /** An outline kept for one avatar and made again only when something about it changes. */
    public static final class Cutout {
        private final Path path = new Path();
        private float left, top, right, bottom, open, progress;
        private int form = -1, before;

        public Path get(float l, float t, float r, float b, float open) {
            final boolean moving = previewForm >= 0 && blend != 1;
            final int form = form(), before = moving ? from : form;
            final float progress = moving ? blend : 1;
            if (this.form != form || this.before != before || this.progress != progress || this.open != open
                    || left != l || top != t || right != r || bottom != b) {
                this.form = form;
                this.before = before;
                this.progress = progress;
                this.open = open;
                left = l;
                top = t;
                right = r;
                bottom = b;
                fill(path, before, form, progress, open, l, t, r, b);
            }
            return path;
        }
    }

    private static final ThreadLocal<float[]> points = ThreadLocal.withInitial(() -> new float[AvatarForms.POINTS * 2]);

    private static void fill(Path path, int before, int form, float progress, float open, float l, float t, float r, float b) {
        final float[] xy = points.get();
        AvatarForms.outline(before, form, progress, open, (r - l) / 2, (b - t) / 2, xy);
        final float cx = (l + r) / 2, cy = (t + b) / 2;
        path.rewind();
        path.moveTo(cx + xy[0], cy + xy[1]);
        for (int i = 2; i < xy.length; i += 2) path.lineTo(cx + xy[i], cy + xy[i + 1]);
        path.close();
    }

    /** The given form in a box, for pictures of the forms themselves. */
    public static void path(Path path, int form, float l, float t, float r, float b) {
        fill(path, form, form, 1, 1, l, t, r, b);
    }

    private static final Cutout[] around = {new Cutout(), new Cutout(), new Cutout(), new Cutout()};
    private static int next;

    public static int level() {
        if (formed()) return 0;
        int shown = preview;
        return shown >= 0 ? shown : Studio.Option.AVATAR.get();
    }

    /**
     * Topic groups already have a rounded square: they keep their difference and get squarer too.
     * An avatar that opens to full screen lowers its own radius, so the change stays smooth.
     */
    public static float radius(float original, float size, int level) {
        return Math.min(original, size / 2) * (100 - level) / 100f;
    }

    /** A circle drawn around or behind an avatar. */
    public static void draw(Canvas canvas, float cx, float cy, float radius, Paint paint) {
        int level = level();
        if (formed()) {
            // a few in turn: rows of small avatars ask for the same places again and again
            canvas.drawPath(around[next = (next + 1) % around.length].get(cx - radius, cy - radius, cx + radius, cy + radius, 1), paint);
        } else if (level == 0) {
            canvas.drawCircle(cx, cy, radius, paint);
        } else {
            float corner = radius(radius, 2 * radius, level);
            canvas.drawRoundRect(cx - radius, cy - radius, cx + radius, cy + radius, corner, corner, paint);
        }
    }
}

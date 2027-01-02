/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ComposeShader;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Shader;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;

import androidx.core.graphics.ColorUtils;

import com.primmgram.design.Caustics;
import com.primmgram.design.ColorRole;
import com.primmgram.design.DesignEngine;
import com.primmgram.design.Studio;
import com.primmgram.design.WaterClock;
import com.primmgram.design.WaterSurface;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;

import java.lang.ref.WeakReference;
import java.util.ArrayList;

/** What everything in the Water style shares: its time, its strength, its light and the shape of its surface. */
public final class Water {
    private Water() {}

    private static final WaterClock CLOCK = new WaterClock();
    private static final ArrayList<WeakReference<View>> ASLEEP = new ArrayList<>();
    private static final float[] STRENGTH = {.7f, 1, 1.6f};

    /** How high the waves of the chosen strength are. */
    public static float strength() {
        return STRENGTH[Studio.Option.WAVES.get()];
    }

    /** Whether the water moves by itself, not only when it is touched. */
    public static boolean flows() {
        return Studio.Option.WAVES.get() > 0 && MotionPolicy.ambientMotionEnabled();
    }

    /** The time of the flow in seconds; it stands while the phone is left alone. */
    public static float seconds() {
        return flows() ? CLOCK.advance(SystemClock.uptimeMillis()) : 0;
    }

    static boolean awake() {
        return DesignEngine.isWater() && flows() && CLOCK.rate(SystemClock.uptimeMillis()) > 0;
    }

    /** How much higher the water stands at the right end of something that wide, in pixels: it leans as the phone does. */
    static float lean(float width, float room) {
        if (room <= 0 || !flows()) return 0;
        final float lean = WaterTilt.slope() * width / 2;
        return room * (float) Math.tanh(lean / room);
    }

    /** The same for a drawable, if the view that shows it is known. */
    static void next(android.graphics.drawable.Drawable drawable) {
        if (drawable.getCallback() instanceof View) next((View) drawable.getCallback());
    }

    /** Water in the messages. Each of them is drawn whole for it, so on a modest phone it only moves with the list. */
    public static void nextMessage(View view) {
        if (DesignEngine.isWater() && org.telegram.messenger.SharedConfig.getDevicePerformanceClass() == org.telegram.messenger.SharedConfig.PERFORMANCE_CLASS_HIGH) next(view);
    }

    /** The phone was touched: what had come to rest flows again. */
    public static void wake() {
        CLOCK.wake(SystemClock.uptimeMillis());
        for (int i = ASLEEP.size() - 1; i >= 0; i--) {
            final View view = ASLEEP.get(i).get();
            if (view != null) view.invalidate();
        }
        ASLEEP.clear();
    }

    private static final int FRAME = 33;
    private static final ArrayList<WeakReference<View>> FLOWING = new ArrayList<>();
    private static boolean ticking;

    /**
     * Draws the view again while the water flows, about thirty times a second; otherwise at the next touch. All views
     * share one clock: a view that is also drawn by a scroll does not start a second one.
     */
    public static void next(View view) {
        if (!flows()) return;
        final boolean awake = CLOCK.rate(SystemClock.uptimeMillis()) > 0;
        final ArrayList<WeakReference<View>> queue = awake ? FLOWING : ASLEEP;
        boolean known = false;
        for (int i = queue.size() - 1; i >= 0; i--) {
            final View waiting = queue.get(i).get();
            if (waiting == null) queue.remove(i);
            else if (waiting == view) known = true;
        }
        if (!known) queue.add(new WeakReference<>(view));
        if (awake) WaterTilt.listen();
        if (awake && !ticking) {
            ticking = true;
            AndroidUtilities.runOnUIThread(FLOW, FRAME);
        }
    }

    private static final Runnable FLOW = () -> {
        ticking = false;
        final ArrayList<WeakReference<View>> now = new ArrayList<>(FLOWING);
        FLOWING.clear();
        for (WeakReference<View> flowing : now) {
            final View view = flowing.get();
            if (view != null) view.invalidate();
        }
    };

    /** How far a row that floats is above its place, in whole pixels, so that its text stays sharp. A long wave runs down the list. */
    public static int bob(View row) {
        if (!DesignEngine.isWater() || !flows() || !(row.getParent() instanceof View)) return 0;
        next((View) row.getParent());
        return Math.round(dpf2(1.7f) * strength() * (float) Math.sin(seconds() * 1.25f - row.getTop() / dpf2(118)));
    }

    /** How full a chat is for a number of unread messages. */
    public static float unread(int count) {
        return .22f + .56f * (1 - (float) Math.exp(-Math.max(0, count) / 14f));
    }

    public static int color(ColorRole role, boolean dark) {
        return DesignEngine.scheme(dark).get(role);
    }

    private static int deep, aqua;

    /** The colour of thin water. The accent of a light theme is so dark that a thin layer of it on white is just grey. */
    public static int aqua(boolean dark) {
        final int primary = color(ColorRole.PRIMARY, dark);
        if (dark) return primary;
        if (deep != primary || aqua == 0) {
            final float[] hsl = new float[3];
            ColorUtils.colorToHSL(primary, hsl);
            if (hsl[1] > .08f) hsl[1] = .66f;
            hsl[2] = .5f;
            aqua = ColorUtils.HSLToColor(hsl);
            deep = primary;
        }
        return aqua;
    }

    // the net of light

    private static final int TILE = 256;
    private static volatile Bitmap tile;
    private static boolean asked;

    private static Bitmap tile(Canvas canvas, View view) {
        if (tile != null) return tile;
        if (!canvas.isHardwareAccelerated()) return tile = render();
        if (!asked) {
            asked = true;
            final WeakReference<View> waiting = new WeakReference<>(view);
            Utilities.globalQueue.postRunnable(() -> {
                tile = render();
                final View v = waiting.get();
                if (v != null) v.postInvalidate();
            });
        }
        return null;
    }

    private static Bitmap render() {
        return Bitmap.createBitmap(Caustics.pixels(TILE), TILE, TILE, Bitmap.Config.ARGB_8888);
    }

    /** Light through a moving surface: one net seen through another that drifts the other way. */
    public static final class Light {
        private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Matrix matrix = new Matrix();
        private BitmapShader one, two;
        private ComposeShader both;
        private int tint;

        /** @param scale the size of the net, 1 on a whole screen */
        public void draw(Canvas canvas, View view, float w, float h, int color, float alpha, float scale) {
            final Bitmap bitmap = tile(canvas, view);
            if (bitmap == null || alpha <= 0) return;
            if (one == null) {
                one = new BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
                two = new BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
                // Android draws two pictures in one composed shader only since 9
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) both = new ComposeShader(one, two, PorterDuff.Mode.MULTIPLY);
            }
            if (paint.getColorFilter() == null || tint != color) {
                tint = color;
                paint.setColorFilter(new PorterDuffColorFilter(color | 0xff000000, PorterDuff.Mode.SRC_IN));
            }
            final float t = seconds(), sway = (float) Math.sin(t * .31f);
            place(one, 250 * scale, 12 + 3 * sway, 9 * t, 6 * t + 14 * sway);
            place(two, 337 * scale, -38 - 2 * sway, -7 * t + 20 * sway, 10 * t);
            if (both != null) {
                layer(canvas, both, w, h, alpha);
            } else {
                layer(canvas, one, w, h, alpha * .45f);
                layer(canvas, two, w, h, alpha * .35f);
            }
        }

        private void place(BitmapShader shader, float side, float angle, float dx, float dy) {
            final float s = dpf2(side) / TILE;
            matrix.setScale(s, s);
            matrix.postRotate(angle);
            matrix.postTranslate(dpf2(dx), dpf2(dy));
            shader.setLocalMatrix(matrix);
        }

        private void layer(Canvas canvas, Shader shader, float w, float h, float alpha) {
            paint.setShader(shader);
            paint.setAlpha(Math.round(255 * Math.min(1, alpha)));
            canvas.drawRect(0, 0, w, h, paint);
        }
    }

    /** The open sea behind a screen: depth, the light from above and a few bubbles on their way up. */
    public static final class Depths {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path ray = new Path();
        private final Light light = new Light();
        private LinearGradient depth, beam;
        private int height;
        private boolean dark;

        /** The colour half way down, for glass over this backdrop. */
        public static int ground(boolean dark) {
            return dark ? 0xff04202e : 0xffc3e8f3;
        }

        public void draw(Canvas canvas, View view, int w, int h, boolean dark) {
            if (depth == null || height != h || this.dark != dark) {
                height = h;
                this.dark = dark;
                depth = new LinearGradient(0, 0, 0, h, dark ? new int[]{0xff0b4054, 0xff062838, 0xff03151f, 0xff010b12}
                        : new int[]{0xffe8f8fc, 0xffcdecf6, 0xffaedeec, 0xff97d0e2}, new float[]{0, .35f, .72f, 1}, Shader.TileMode.CLAMP);
                beam = new LinearGradient(0, 0, 0, h * .8f, dark ? 0x2e9fefff : 0x80ffffff, dark ? 0x009fefff : 0x00ffffff, Shader.TileMode.CLAMP);
            }
            paint.setAlpha(255);
            paint.setShader(depth);
            canvas.drawRect(0, 0, w, h, paint);
            final float t = seconds();
            paint.setShader(beam);
            for (int i = 0; i < 4; i++) {
                final float top = w * (.06f + .27f * i + .03f * (float) Math.sin(t * .23f + i * 2.1f)), wide = w * (.07f + .035f * (i * 7 % 3));
                final float lean = w * (.24f + .04f * (float) Math.sin(t * .17f + i));
                ray.rewind();
                ray.moveTo(top, 0);
                ray.lineTo(top + wide, 0);
                ray.lineTo(top + wide * 2.6f - lean, h * .8f);
                ray.lineTo(top - lean, h * .8f);
                ray.close();
                paint.setAlpha(Math.round(150 + 70 * (float) Math.sin(t * .41f + i * 1.7f)));
                canvas.drawPath(ray, paint);
            }
            paint.setShader(null);
            light.draw(canvas, view, w, h, dark ? 0xffa6efff : 0xffffffff, dark ? .34f : .8f, NET);
            bubbles(canvas, paint, w, h, t, dark ? 0xffc8f6ff : 0xffffffff, 11, .75f);
        }
    }

    /** The size of the net on a whole screen; the same everywhere, so that the floor and the light over it fall together. */
    static final float NET = 1.15f;

    /** The floor of a page under its cards: the page's own colour, a deeper middle, the net of light and a few bubbles. */
    public static final class Ground {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Light light = new Light();
        private LinearGradient depth;
        private int height;
        private boolean dark;

        public void draw(Canvas canvas, View view, int w, int h) {
            draw(canvas, view, w, h, 1);
        }

        public void draw(Canvas canvas, View view, int w, int h, float alpha) {
            if (alpha <= 0) return;
            final boolean dark = Theme.isCurrentThemeDark();
            // one floor for the whole window: a bar and the list below it show their own parts of it
            int x = view.getLeft(), y = view.getTop();
            for (android.view.ViewParent p = view.getParent(); p instanceof View; p = p.getParent()) {
                x += ((View) p).getLeft();
                y += ((View) p).getTop();
            }
            canvas.save();
            canvas.clipRect(0, 0, w, h);
            canvas.translate(-x, -y);
            w += x;
            h = Math.max(h + y, view.getRootView().getHeight());
            if (depth == null || height != h || this.dark != dark) {
                height = h;
                this.dark = dark;
                // none at the edges: bars and fades end in the page's own colour there
                final int deep = dark ? 0xff0b5468 : 0xff8fd3e8;
                depth = new LinearGradient(0, 0, 0, h, new int[]{deep & 0xffffff, ColorUtils.setAlphaComponent(deep, dark ? 92 : 84), deep & 0xffffff},
                        new float[]{.04f, .5f, .98f}, Shader.TileMode.CLAMP);
            }
            paint.setShader(depth);
            paint.setAlpha(Math.round(255 * alpha));
            canvas.drawRect(0, 0, w, h, paint);
            light.draw(canvas, view, w, h, dark ? 0xff8feaff : 0xffffffff, (dark ? .2f : .78f) * alpha, NET);
            bubbles(canvas, paint, w, h, seconds(), dark ? 0xffc8f6ff : 0xffffffff, 7, .75f * alpha);
            canvas.restore();
            next(view);
        }
    }

    private static void bubbles(Canvas canvas, Paint paint, int w, int h, float t, int color, int count, float alpha) {
        for (int i = 0; i < count; i++) {
            final float pace = .035f + .006f * (i * 5 % 7);
            final float up = (t * pace + i * .381f) % 1;
            final float r = dpf2(1.3f + (i * 3 % 5) * .75f);
            final float x = w * ((i * 61 + 7) % 100) / 100f + dpf2(7) * (float) Math.sin(t * 1.3f + i * 1.9f);
            bubble(canvas, paint, x, h * (1.04f - up * 1.08f), r, color, alpha);
        }
    }

    /** A bubble of air: a thin rim and a spark. */
    static void bubble(Canvas canvas, Paint paint, float x, float y, float r, int color, float alpha) {
        paint.setShader(null);
        paint.setColor(ColorUtils.setAlphaComponent(color, Math.round(34 * alpha)));
        canvas.drawCircle(x, y, r, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1, r * .16f));
        paint.setColor(ColorUtils.setAlphaComponent(color, Math.round(150 * alpha)));
        canvas.drawCircle(x, y, r, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ColorUtils.setAlphaComponent(color, Math.round(225 * alpha)));
        canvas.drawCircle(x - r * .36f, y - r * .38f, r * .2f, paint);
    }

    /** The height of a surface at a place of a shape, in pixels upwards. */
    public interface Height {
        float at(float x);
    }

    /** Water with its surface around {@code level}, down to the bottom. The path is smooth and uses about one point in 6 dp. */
    public static void body(Path path, float l, float r, float b, float level, Height height) {
        top(path, l, r, level, height);
        path.lineTo(r, b);
        path.lineTo(l, b);
        path.close();
    }

    static void top(Path path, float l, float r, float level, Height height) {
        final int n = Math.max(6, Math.min(72, Math.round((r - l) / dpf2(6))));
        path.rewind();
        float px = l, py = level - height.at(l);
        path.moveTo(px, py);
        for (int i = 1; i <= n; i++) {
            final float x = l + (r - l) * i / n, y = level - height.at(x);
            path.quadTo(px, py, (px + x) / 2, (py + y) / 2);
            px = x;
            py = y;
        }
        path.lineTo(px, py);
    }

    /** A vessel that is not filled to the top, with two layers of waves: buttons, rows, cards and the loader. */
    public static final class Fill {
        private final Path path = new Path();
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final WaterSurface surface;
        private float l, r, amp, length, t, phase, lean;
        private final Height front = x -> amp * WaterSurface.swell((x - l) / length + phase, t) + push(x) + lean(x);
        private final Height back = x -> amp * WaterSurface.swell((x - l) / length * .8f - phase + 2.4f, -t * .8f) - push(x) * .7f + lean(x) * .82f;

        public Fill(boolean splashes) {
            surface = splashes ? new WaterSurface(28) : null;
        }

        void tint(android.graphics.ColorFilter filter) {
            paint.setColorFilter(filter);
        }

        private float lean(float x) {
            return lean * (2 * (x - l) / (r - l) - 1);
        }

        private float push(float x) {
            return surface == null || surface.calm() ? 0 : surface.at((x - l) / (r - l)) * dpf2(7);
        }

        public void splash(float at, float force) {
            if (surface != null && MotionPolicy.animationsEnabled()) surface.splash(at, .22f, force);
        }

        public boolean advance() {
            return surface != null && surface.advance(SystemClock.uptimeMillis());
        }

        /**
         * Draws both layers over {@code l, t, r, b}; the caller clips to the shape.
         * @param level how full it is, 0 to 1
         * @param amp the height of the waves in pixels
         * @param time seconds of flow, 0 for still water
         */
        public void draw(Canvas canvas, float l, float top, float r, float b, float level, float amp, float time, float phase, int front, int back) {
            this.l = l;
            this.r = r;
            this.amp = amp;
            this.t = time;
            this.phase = phase;
            length = Math.max(dpf2(13), Math.min(dpf2(46), (r - l) / 6.5f));
            lean = Water.lean(r - l, Math.min(level, 1 - level) * (b - top) * .8f);
            final float y = b - (b - top) * level;
            if (back != 0) {
                body(path, l, r, b, y - amp * .5f, this.back);
                paint.setColor(back);
                canvas.drawPath(path, paint);
            }
            body(path, l, r, b, y + amp * .4f, this.front);
            paint.setColor(front);
            canvas.drawPath(path, paint);
        }
    }

    /** Shallow water on the floor of a menu, a dialog or a pill, under what is written there. */
    public static final class Shallows {
        private final Fill fill = new Fill(false);

        /**
         * @param shape the outline of the surface, or null if the caller has clipped already
         * @param depth how deep the water is, in pixels
         */
        public void draw(Canvas canvas, Path shape, float l, float t, float r, float b, float depth, int alpha) {
            if (alpha <= 0 || r - l < dpf2(20) || b - t < dpf2(16)) return;
            final boolean dark = Theme.isCurrentThemeDark();
            final int primary = aqua(dark);
            if (shape != null) {
                canvas.save();
                canvas.clipPath(shape);
            }
            final float top = Math.max(t, b - depth * 2.4f);
            fill.draw(canvas, l, top, r, b, Math.min(.72f, depth / (b - top)), Math.min(dpf2(2.4f), depth * .16f) * strength(), seconds(), l * .01f,
                    ColorUtils.setAlphaComponent(primary, (dark ? 40 : 62) * alpha / 255), ColorUtils.setAlphaComponent(primary, (dark ? 26 : 38) * alpha / 255));
            if (shape != null) canvas.restore();
        }
    }

    /** Open water below a line: the avatar of a profile floats in it. It is gone at the lower edge. */
    public static final class Pool {
        private final Path path = new Path();
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Matrix matrix = new Matrix();
        private LinearGradient fade;
        private int color;
        private float l, r, t, lean;
        private int layer;
        private final Height height = x -> dpf2(4.2f - layer) * strength() * WaterSurface.swell(x / dpf2(52 - 9 * layer) + layer * 2.1f, t * (layer == 1 ? -.7f : .8f + .1f * layer))
                + lean * (2 * (x - l) / (r - l) - 1);

        public void draw(Canvas canvas, View view, float l, float level, float r, float b, float alpha) {
            if (alpha <= 0 || b - level < dpf2(12)) return;
            final boolean dark = Theme.isCurrentThemeDark();
            final int primary = aqua(dark);
            if (fade == null || color != primary) {
                color = primary;
                fade = new LinearGradient(0, 0, 0, 1, primary | 0xff000000, primary & 0xffffff, Shader.TileMode.CLAMP);
            }
            this.l = l;
            this.r = r;
            t = seconds();
            lean = Water.lean(r - l, dpf2(13));
            matrix.setScale(1, b - level);
            matrix.postTranslate(0, level);
            fade.setLocalMatrix(matrix);
            paint.setShader(fade);
            for (layer = 0; layer < 3; layer++) {
                body(path, l, r, b, level + dpf2(7) * layer, height);
                paint.setAlpha(Math.round((dark ? 50 : 54) * alpha));
                canvas.drawPath(path, paint);
            }
            next(view);
        }
    }

    /** A spot of light on a counter or a dot, which makes it a drop. */
    public static void spark(Canvas canvas, Paint paint, float l, float t, float r, float b) {
        final float side = Math.min(r - l, b - t);
        final int color = paint.getColor();
        final Shader shader = paint.getShader();
        paint.setShader(null);
        paint.setColor(ColorUtils.setAlphaComponent(0xffffffff, paint.getAlpha() * 120 / 255));
        canvas.drawOval(l + side * .2f, t + side * .1f, l + side * .58f, t + side * .3f, paint);
        paint.setColor(color);
        paint.setShader(shader);
    }
}

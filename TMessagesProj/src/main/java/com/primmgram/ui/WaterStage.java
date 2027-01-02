/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RenderEffect;
import android.graphics.RuntimeShader;
import android.os.Build;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;

import androidx.annotation.RequiresApi;
import androidx.core.graphics.ColorUtils;

import com.primmgram.design.DesignEngine;
import com.primmgram.design.GlassPower;
import com.primmgram.design.Studio;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.Theme;

import java.lang.ref.WeakReference;

/**
 * The surface over a whole window in the Water style. A touch throws a ring that bends the picture under it
 * (Android 13 and a phone that is fast enough; elsewhere the ring is drawn), a quick scroll makes the picture
 * sway, and the main window lies under a faint net of light. Nothing runs between two touches.
 */
public final class WaterStage extends View {
    private static final int DROPS = 4;
    private static final float LIFE = 1.3f;
    private static WeakReference<WaterStage> main;
    private static float touchX = -1, touchY = -1;

    private final ViewGroup host;
    private final boolean lit;
    private final Water.Light light = new Water.Light();
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] x = new float[DROPS], y = new float[DROPS], force = new float[DROPS];
    private final long[] born = new long[DROPS];
    private int slot;
    private Bend bend;
    private boolean bending, ticking, plain;
    private float downX, downY, trailX, trailY;
    private long downAt, ticked;
    private float scrolled, sway, phase;

    private WaterStage(ViewGroup host, boolean lit) {
        super(host.getContext());
        this.host = host;
        this.lit = lit;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        ring.setStyle(Paint.Style.STROKE);
    }

    /** The stage of the app's main window, whose content is the first child of {@code host}. */
    public static void attach(ViewGroup host) {
        WaterStage stage = (WaterStage) host.getTag(R.id.primm_window_water);
        if (stage == null) {
            stage = new WaterStage(host, true);
            host.setTag(R.id.primm_window_water, stage);
        }
        main = new WeakReference<>(stage);
        stage.sync();
    }

    /** The style or its strength changed. */
    public static void refresh() {
        final WaterStage stage = main == null ? null : main.get();
        if (stage != null) stage.sync();
    }

    /** Every touch of a window passes here on its way to the views; nothing is taken from them. */
    public static void touch(View window, MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            touchX = event.getRawX();
            touchY = event.getRawY();
        }
        if (!DesignEngine.isWater() || !(window instanceof ViewGroup)) return;
        WaterStage stage = (WaterStage) window.getTag(R.id.primm_window_water);
        if (stage == null) {
            stage = new WaterStage((ViewGroup) window, false);
            window.setTag(R.id.primm_window_water, stage);
        }
        stage.sync();
        stage.feel(event);
    }

    /** Where the finger last came down on the screen, or -1. */
    public static float lastTouchY() {
        return touchY;
    }

    /** A list of the main window moved. */
    public static void scrolled(View list, int dy) {
        if (dy == 0 || main == null || !DesignEngine.isWater() || Studio.Option.WAVES.get() == 0) return;
        final WaterStage stage = main.get();
        if (stage == null || !stage.canBend() || list.getRootView() != stage.host.getRootView()) return;
        stage.scrolled += Math.abs(dy);
        stage.run();
    }

    /** A new message came into the chat: a ring runs from the place where it lands. */
    public static void land(View message) {
        final WaterStage stage = main == null ? null : main.get();
        if (stage == null || !DesignEngine.isWater() || Studio.Option.WAVES.get() == 0 || !message.isAttachedToWindow()) return;
        final long now = SystemClock.uptimeMillis();
        if (now - landed < 400) return;
        landed = now;
        message.post(() -> {
            if (!message.isAttachedToWindow() || message.getRootView() != stage.host.getRootView()) return;
            final int[] place = new int[2], own = new int[2];
            message.getLocationInWindow(place);
            stage.host.getLocationInWindow(own);
            final org.telegram.ui.ActionBar.MessageDrawable bubble = message instanceof org.telegram.ui.Cells.ChatMessageCell
                    ? ((org.telegram.ui.Cells.ChatMessageCell) message).getCurrentBackgroundDrawable(false) : null;
            final float across = bubble == null ? message.getWidth() / 2f : bubble.getBounds().exactCenterX();
            Water.wake();
            stage.drop(place[0] - own[0] + across, place[1] - own[1] + message.getHeight() / 2f, .5f);
        });
    }

    private static long landed;

    private void sync() {
        final boolean on = DesignEngine.isWater();
        if (on && getParent() == null) {
            host.getOverlay().add(this);
            Water.wake();
        } else if (!on && getParent() != null) {
            host.getOverlay().remove(this);
            still();
        }
        if (on && (getWidth() != host.getWidth() || getHeight() != host.getHeight())) layout(0, 0, host.getWidth(), host.getHeight());
        invalidate();
    }

    private void feel(MotionEvent event) {
        final int action = event.getActionMasked();
        final float ex = event.getX(), ey = event.getY();
        if (action == MotionEvent.ACTION_DOWN) {
            Water.wake();
            downX = trailX = ex;
            downY = trailY = ey;
            downAt = event.getEventTime();
            plain = true;
        } else if (action == MotionEvent.ACTION_POINTER_DOWN) {
            plain = false;
        } else if (action == MotionEvent.ACTION_MOVE) {
            Water.wake();
            if (plain && Math.hypot(ex - downX, ey - downY) > ViewConfiguration.get(getContext()).getScaledTouchSlop() * 1.5f) plain = false;
            // in a storm the finger leaves a wake
            if (Studio.Option.WAVES.get() == 2 && Math.hypot(ex - trailX, ey - trailY) > dpf2(64)) {
                trailX = ex;
                trailY = ey;
                drop(ex, ey, .4f);
            }
        } else if (action == MotionEvent.ACTION_UP && plain && event.getEventTime() - downAt < 700) {
            drop(ex, ey, 1);
        }
    }

    private void drop(float atX, float atY, float how) {
        if (!MotionPolicy.ambientMotionEnabled()) return;
        slot = (slot + 1) % DROPS;
        x[slot] = atX;
        y[slot] = atY;
        force[slot] = how * Math.min(1.3f, Water.strength());
        born[slot] = SystemClock.uptimeMillis();
        run();
    }

    private void run() {
        if (ticking) return;
        ticking = true;
        bending = canBend() && !hasSurface(content());
        ticked = SystemClock.uptimeMillis();
        postOnAnimation(tick);
    }

    private final Runnable tick = this::tick;

    private void tick() {
        final long now = SystemClock.uptimeMillis();
        final float dt = Math.max(.001f, Math.min(.05f, (now - ticked) / 1000f));
        ticked = now;
        // only a quick scroll sways the picture; reading speed leaves it alone
        final float speed = scrolled / dt / dpf2(1);
        scrolled = 0;
        final float want = bending ? Math.max(0, Math.min(1, (speed - 1100) / 4200)) * dpf2(2.5f) * Water.strength() : 0;
        sway += (want - sway) * (1 - (float) Math.exp(-dt / (want > sway ? .11f : .34f)));
        if (want == 0 && sway < .05f) sway = 0;
        phase += dt * 5.2f;
        if (sway == 0) phase %= 62.831853f;
        boolean more = sway > 0;
        for (int i = 0; i < DROPS; i++) more |= force[i] > 0 && now - born[i] < LIFE * 1000;
        if (!more || !isAttached() || !DesignEngine.isWater()) {
            still();
            return;
        }
        if (bending && Build.VERSION.SDK_INT >= 33) {
            if (bend == null) bend = new Bend();
            bend.apply(this, now);
        } else {
            invalidate();
        }
        postOnAnimation(tick);
    }

    private boolean isAttached() {
        return getParent() != null && host.isAttachedToWindow();
    }

    private void still() {
        removeCallbacks(tick);
        ticking = false;
        sway = 0;
        java.util.Arrays.fill(force, 0);
        if (bending && Build.VERSION.SDK_INT >= 31 && content() != null) content().setRenderEffect(null);
        bending = false;
        invalidate();
    }

    private View content() {
        return host.getChildCount() == 0 ? null : host.getChildAt(0);
    }

    private static boolean canBend() {
        return GlassPower.available() && MotionPolicy.ambientMotionEnabled();
    }

    /** A video or a map in a window of its own would go black under an effect. */
    private static boolean hasSurface(View view) {
        if (view == null || view.getVisibility() != VISIBLE) return false;
        if (view instanceof SurfaceView) return true;
        if (view instanceof ViewGroup) {
            final ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) if (hasSurface(group.getChildAt(i))) return true;
        }
        return false;
    }

    /** 0 when a ring is born, 1 when it is gone. */
    private float age(int i, long now) {
        return Math.min(1, (now - born[i]) / (LIFE * 1000));
    }

    private static float radius(float age) {
        return dpf2(620) * (1 - (float) Math.pow(1 - age, 1.5f));
    }

    private static float height(float age) {
        return Math.min(1, age * 9) * (float) Math.pow(1 - age, 1.4f) / (1 + radius(age) / dpf2(420));
    }

    @Override protected void onDraw(Canvas canvas) {
        if (lit && Water.flows() && SharedConfig.getDevicePerformanceClass() >= SharedConfig.PERFORMANCE_CLASS_AVERAGE) {
            final boolean dark = Theme.isCurrentThemeDark();
            light.draw(canvas, this, getWidth(), getHeight(), dark ? 0xffa6efff : 0xff0089ad, dark ? .105f : .07f, Water.NET);
            Water.next(this);
        }
        if (!ticking || bending) return;
        final long now = SystemClock.uptimeMillis();
        for (int i = 0; i < DROPS; i++) {
            final float age = age(i, now);
            if (force[i] <= 0 || age >= 1) continue;
            final float r = radius(age), a = height(age) * force[i];
            for (int k = 0; k < 3; k++) {
                final float at = r - k * dpf2(21);
                if (at <= dpf2(3)) continue;
                final float fade = a * (1 - k * .29f);
                ring.setStrokeWidth(dpf2(6));
                ring.setColor(ColorUtils.setAlphaComponent(0xff02394c, Math.round(44 * fade)));
                canvas.drawCircle(x[i], y[i] + dpf2(1.5f), at - dpf2(4), ring);
                ring.setStrokeWidth(dpf2(2.2f));
                ring.setColor(ColorUtils.setAlphaComponent(0xffe2fbff, Math.round(190 * fade)));
                canvas.drawCircle(x[i], y[i], at, ring);
            }
        }
    }

    @RequiresApi(33)
    private static final class Bend {
        private final RuntimeShader shader = new RuntimeShader(AndroidUtilities.readRes(R.raw.primm_water_shader));
        private static final String[] NAMES = {"drop0", "drop1", "drop2", "drop3"};

        void apply(WaterStage stage, long now) {
            final View content = stage.content();
            if (content == null || content.getWidth() == 0) return;
            shader.setFloatUniform("size", content.getWidth(), content.getHeight());
            shader.setFloatUniform("unit", dpf2(1));
            for (int i = 0; i < DROPS; i++) {
                final float age = stage.age(i, now);
                final float h = stage.force[i] <= 0 || age >= 1 ? 0 : height(age) * stage.force[i] * dpf2(4.6f);
                shader.setFloatUniform(NAMES[i], stage.x[i] - content.getX(), stage.y[i] - content.getY(), radius(age), h);
            }
            shader.setFloatUniform("flow", stage.sway, stage.phase, content.getHeight() / dpf2(170), 1);
            content.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "img"));
        }
    }
}

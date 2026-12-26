/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import com.primmgram.LiveWords;

import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.Components.LayoutHelper;

/** Plays one live word over the chat and removes itself. Touches go through it. */
public final class LiveWordsView extends View {
    private static final float SECONDS = 3.4f;
    private static final int SIGNS = 26, BURSTS = 6, SPARKS = 30;
    private static final int[] COLORS = {0xffffd54f, 0xffff5c8a, 0xff7c9cff, 0xff6ee7b7, 0xffc084fc, 0xffff9f43};

    private final LiveWords.Effect effect;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] x = new float[SIGNS], delay = new float[SIGNS], size = new float[SIGNS], sway = new float[SIGNS];
    private final float[] burstX = new float[BURSTS], burstY = new float[BURSTS];
    private final float[][] angle = new float[BURSTS][SPARKS], force = new float[BURSTS][SPARKS];
    private long started;

    /** False when nothing was played: motion is switched off or another word is still playing. */
    public static boolean play(ViewGroup host, LiveWords.Effect effect) {
        if (host == null || effect == null || !MotionPolicy.ambientMotionEnabled() || host.findViewById(R.id.primm_live_words) != null) return false;
        host.addView(new LiveWordsView(host.getContext(), effect), LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        return true;
    }

    private LiveWordsView(Context context, LiveWords.Effect effect) {
        super(context);
        this.effect = effect;
        setId(R.id.primm_live_words);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        paint.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < SIGNS; i++) {
            x[i] = random(.04f, .96f);
            delay[i] = i * 1.3f / SIGNS;
            size[i] = random(22, 38);
            sway[i] = random(-1, 1);
        }
        for (int b = 0; b < BURSTS; b++) {
            burstX[b] = random(.15f, .85f);
            burstY[b] = random(.14f, .5f);
            for (int s = 0; s < SPARKS; s++) {
                angle[b][s] = random(0, (float) (Math.PI * 2));
                force[b][s] = random(.35f, 1);
            }
        }
    }

    private static float random(float from, float to) {
        return from + (to - from) * Utilities.fastRandom.nextFloat();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final long now = SystemClock.uptimeMillis();
        if (started == 0) started = now;
        final float time = (now - started) / 1000f;
        if (time >= SECONDS || !MotionPolicy.ambientMotionEnabled()) {
            post(this::finish);
            return;
        }
        if (effect.motion == LiveWords.Motion.FIREWORKS) drawFireworks(canvas, time);
        drawSigns(canvas, time);
        postInvalidateOnAnimation();
    }

    private void drawSigns(Canvas canvas, float time) {
        final boolean up = effect.motion == LiveWords.Motion.RISE;
        final int count = effect.motion == LiveWords.Motion.FIREWORKS ? SIGNS / 2 : SIGNS;
        for (int i = 0; i < count; i++) {
            final float way = (time - delay[i]) / (SECONDS - 1.3f);
            if (way <= 0 || way >= 1) continue;
            final float edge = dp(44);
            final float y = -edge + (getHeight() + 2 * edge) * (up ? 1 - way : way);
            paint.setTextSize(dp(size[i]));
            paint.setColor(0xff000000);
            paint.setAlpha(Math.round(255 * Math.min(1, Math.min(way, 1 - way) * 6)));
            canvas.save();
            canvas.translate(x[i] * getWidth() + (float) Math.sin(way * 5 + sway[i] * 3) * dp(16), y);
            canvas.rotate(sway[i] * 26 * (float) Math.sin(way * 6));
            canvas.drawText(effect.signs[i % effect.signs.length], 0, 0, paint);
            canvas.restore();
        }
    }

    private void drawFireworks(Canvas canvas, float time) {
        final float reach = Math.min(getWidth(), getHeight()) * .34f;
        for (int b = 0; b < BURSTS; b++) {
            final float age = (time - b * .38f) / 1.25f;
            if (age <= 0 || age >= 1) continue;
            final float spread = 1 - (1 - age) * (1 - age) * (1 - age);
            for (int s = 0; s < SPARKS; s++) {
                paint.setColor(COLORS[(b + s % 2) % COLORS.length]);
                paint.setAlpha(Math.round(255 * (1 - age * age)));
                canvas.drawCircle(burstX[b] * getWidth() + (float) Math.cos(angle[b][s]) * reach * force[b][s] * spread,
                        burstY[b] * getHeight() + (float) Math.sin(angle[b][s]) * reach * force[b][s] * spread + dp(60) * age * age,
                        dp(2.6f) * (1 - .6f * age), paint);
            }
        }
    }

    private void finish() {
        if (getParent() instanceof ViewGroup) ((ViewGroup) getParent()).removeView(this);
    }
}

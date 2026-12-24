/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.RecordingCanvas;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.RuntimeShader;
import android.os.Build;

import androidx.annotation.RequiresApi;

import com.primmgram.design.Studio;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.utils.glass.GlassEngine;

/** A glass capsule over a picture that its owner draws between {@link #begin} and {@link #end}. */
@RequiresApi(33)
public final class GlassLens {
    /** Every effect keeps its own copy of the uniforms, so one shader serves all lenses of the UI thread. */
    private static RuntimeShader shader;
    private final RenderNode node = new RenderNode("GlassLens");
    private float left, top, right, bottom;
    private int x, y;

    public static RuntimeShader createShader() {
        return new RuntimeShader(AndroidUtilities.readRes(R.raw.primm_glass_shader));
    }

    /** Whether this canvas and the user's settings allow it; the owner draws something simpler otherwise. */
    public static boolean allowed(Canvas canvas) {
        return Build.VERSION.SDK_INT >= 33 && canvas.isHardwareAccelerated()
                && GlassEngine.getCurrentGlassSettings().isLiquidGlassEnabled;
    }

    /** How far the edge bends, in widths of the bent band. */
    public static float bend() {
        return Studio.Option.BEND.get() / 100f * 1.8f;
    }

    public static float dispersion() {
        return Studio.Option.RAINBOW.get() / 100f * .16f;
    }

    /** A canvas in the coordinates of the owner. */
    public Canvas begin(float left, float top, float right, float bottom) {
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
        // whole pixels, or the picture blurs
        x = (int) Math.floor(left) - 1;
        y = (int) Math.floor(top) - 1;
        node.setPosition(0, 0, (int) Math.ceil(right) + 1 - x, (int) Math.ceil(bottom) + 1 - y);
        final RecordingCanvas canvas = node.beginRecording();
        canvas.translate(-x, -y);
        return canvas;
    }

    /** {@code lift}: 0 is plain, 1 is full glass. */
    public void end(Canvas canvas, float lift, int tint) {
        node.endRecording();
        if (shader == null) shader = createShader();
        final float w = right - left, h = bottom - top, r = Math.min(w, h) / 2;
        final float a = Color.alpha(tint) / 255f;
        shader.setFloatUniform("center", (left + right) / 2 - x, (top + bottom) / 2 - y);
        shader.setFloatUniform("size", w / 2, h / 2);
        shader.setFloatUniform("radius", r, r, r, r);
        shader.setFloatUniform("band", Math.max(1, r * .42f));
        shader.setFloatUniform("bend", bend() * lift);
        shader.setFloatUniform("dispersion", dispersion() * lift);
        shader.setFloatUniform("gloss", .16f * lift);
        shader.setFloatUniform("shine", .75f * lift);
        shader.setFloatUniform("line_width", dpf2(1.3f));
        shader.setFloatUniform("cut", 1);
        shader.setFloatUniform("foreground", Color.red(tint) / 255f * a, Color.green(tint) / 255f * a, Color.blue(tint) / 255f * a, a);
        node.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "img"));
        canvas.save();
        canvas.translate(x, y);
        canvas.drawRenderNode(node);
        canvas.restore();
    }
}

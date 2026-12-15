/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

/**
 * Colour-space maths for the design engine, free of Android classes so it can be unit-tested.
 *
 * <p>Material 3 defines a colour's <em>tone</em> as its CIE L* (lightness). PrimmGram builds tonal
 * palettes in CIE LCh(ab): tone = L*, with the palette's hue and chroma, reducing chroma only as far
 * as needed to stay inside sRGB. Material's own HCT space uses CAM16 for hue and chroma; LCh keeps
 * the same tone axis (so the contrast guarantees of the tone pairs hold) without a CAM16 port.
 */
public final class ColorMath {

    private ColorMath() {
    }

    private static final double XN = 0.95047, YN = 1.0, ZN = 1.08883;
    private static final double EPS = 216.0 / 24389.0;
    private static final double KAPPA = 24389.0 / 27.0;

    public static int alpha(int argb) {
        return argb >>> 24;
    }

    public static int withAlpha(int argb, int alpha) {
        return (argb & 0x00ffffff) | (alpha << 24);
    }

    static double linearize(int channel) {
        final double c = channel / 255.0;
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    static int delinearize(double linear) {
        final double c = linear <= 0.0031308 ? linear * 12.92 : 1.055 * Math.pow(linear, 1 / 2.4) - 0.055;
        return (int) Math.round(Math.max(0, Math.min(1, c)) * 255);
    }

    private static double labF(double t) {
        return t > EPS ? Math.cbrt(t) : (KAPPA * t + 16) / 116;
    }

    private static double labFInv(double ft) {
        final double t3 = ft * ft * ft;
        return t3 > EPS ? t3 : (116 * ft - 16) / KAPPA;
    }

    /** Relative luminance Y (0..1) of an sRGB colour. */
    public static double luminance(int argb) {
        return 0.2126729 * linearize((argb >> 16) & 0xff)
            + 0.7151522 * linearize((argb >> 8) & 0xff)
            + 0.0721750 * linearize(argb & 0xff);
    }

    /** Material tone: CIE L* (0 = black, 100 = white). */
    public static double tone(int argb) {
        return 116 * labF(luminance(argb) / YN) - 16;
    }

    /** CIE L*, a*, b* of an sRGB colour. */
    public static double[] toLab(int argb) {
        final double r = linearize((argb >> 16) & 0xff);
        final double g = linearize((argb >> 8) & 0xff);
        final double b = linearize(argb & 0xff);
        final double x = 0.4124564 * r + 0.3575761 * g + 0.1804375 * b;
        final double y = 0.2126729 * r + 0.7151522 * g + 0.0721750 * b;
        final double z = 0.0193339 * r + 0.1191920 * g + 0.9503041 * b;
        final double fx = labF(x / XN), fy = labF(y / YN), fz = labF(z / ZN);
        return new double[]{116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz)};
    }

    /** CIE L*, C*, h (degrees, 0..360) of an sRGB colour. */
    public static double[] toLch(int argb) {
        final double[] lab = toLab(argb);
        final double c = Math.hypot(lab[1], lab[2]);
        double h = Math.toDegrees(Math.atan2(lab[2], lab[1]));
        if (h < 0) {
            h += 360;
        }
        return new double[]{lab[0], c, h};
    }

    public static double chroma(int argb) {
        final double[] lab = toLab(argb);
        return Math.hypot(lab[1], lab[2]);
    }

    public static double hue(int argb) {
        return toLch(argb)[2];
    }

    /** Signed difference of two hues in degrees, in -180..180. */
    public static double hueDifference(double a, double b) {
        double d = (a - b) % 360;
        if (d > 180) {
            d -= 360;
        } else if (d < -180) {
            d += 360;
        }
        return d;
    }

    /** Linear sRGB of an L*a*b* colour; values outside 0..1 mean out of gamut. */
    private static double[] labToLinearRgb(double l, double a, double b) {
        final double fy = (l + 16) / 116;
        final double fx = fy + a / 500;
        final double fz = fy - b / 200;
        final double x = XN * labFInv(fx), y = YN * labFInv(fy), z = ZN * labFInv(fz);
        return new double[]{
            3.2404542 * x - 1.5371385 * y - 0.4985314 * z,
            -0.9692660 * x + 1.8760108 * y + 0.0415560 * z,
            0.0556434 * x - 0.2040259 * y + 1.0572252 * z
        };
    }

    private static boolean inGamut(double[] rgb) {
        final double e = 1e-4;
        return rgb[0] >= -e && rgb[0] <= 1 + e && rgb[1] >= -e && rgb[1] <= 1 + e && rgb[2] >= -e && rgb[2] <= 1 + e;
    }

    private static int argb(double[] rgb) {
        return 0xff000000 | (delinearize(rgb[0]) << 16) | (delinearize(rgb[1]) << 8) | delinearize(rgb[2]);
    }

    /**
     * The opaque sRGB colour with the given tone (L*), hue and at most the given chroma: chroma is
     * reduced only as far as needed to stay in gamut, so the tone is always exact.
     */
    public static int fromToneHueChroma(double tone, double hueDegrees, double chroma) {
        if (tone <= 0.0001) {
            return 0xff000000;
        }
        if (tone >= 99.9999) {
            return 0xffffffff;
        }
        final double h = Math.toRadians(hueDegrees);
        final double cos = Math.cos(h), sin = Math.sin(h);
        double[] rgb = labToLinearRgb(tone, chroma * cos, chroma * sin);
        if (inGamut(rgb)) {
            return argb(rgb);
        }
        double lo = 0, hi = chroma;
        double[] best = labToLinearRgb(tone, 0, 0);
        for (int i = 0; i < 18; i++) {
            final double mid = (lo + hi) / 2;
            rgb = labToLinearRgb(tone, mid * cos, mid * sin);
            if (inGamut(rgb)) {
                lo = mid;
                best = rgb;
            } else {
                hi = mid;
            }
        }
        return argb(best);
    }

    /** WCAG contrast ratio of two opaque colours (1..21). */
    public static double contrast(int a, int b) {
        final double la = luminance(a) + 0.05, lb = luminance(b) + 0.05;
        return la > lb ? la / lb : lb / la;
    }
}

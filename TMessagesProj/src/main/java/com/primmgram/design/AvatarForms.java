/* PrimmGram, GPL v2 or later */
package com.primmgram.design;

/**
 * The outlines an avatar can be cut to. Each is a table of distances from the centre, clockwise from
 * the top, so any two of them blend into each other and into the square of an opened photo.
 */
public final class AvatarForms {
    private AvatarForms() {}

    /** Stored by position: new forms go to the end. */
    public enum Form {
        CIRCLE, SQUIRCLE, HEXAGON, OCTAGON, PENTAGON, DIAMOND, TRIANGLE, SHIELD, HEART, STAR,
        COOKIE, FLOWER, CLOVER, SUN, BURST, GEAR, DROP, LEAF, ARCH, OVAL,
        PEBBLE, PICK, GEM, CLOUD, CAT, BEAR, GHOST, CROWN, PLUS, TICKET, PIXEL
    }

    public static final int POINTS = 180;
    private static final Form[] FORMS = Form.values();
    private static final float[][] tables = new float[FORMS.length][];

    public static int count() {
        return FORMS.length;
    }

    /** Distances for the unit box -1..1, one for every two degrees. The table is shared: do not change it. */
    public static float[] table(int form) {
        final int index = Math.max(0, Math.min(FORMS.length - 1, form));
        float[] table = tables[index];
        if (table == null) tables[index] = table = build(FORMS[index]);
        return table;
    }

    /**
     * The outline as x, y pairs around 0, 0.
     *
     * @param form   where to, {@code from} where from, {@code t} how far between them, 0 to 1
     * @param open   1 for the form itself, 0 for the plain rectangle of an opened photo
     */
    public static void outline(int from, int form, float t, float open, float halfWidth, float halfHeight, float[] out) {
        final float[] a = table(from), b = table(form);
        for (int i = 0; i < POINTS; i++) {
            final double angle = 2 * Math.PI * i / POINTS, sin = Math.sin(angle), cos = Math.cos(angle);
            final double r = a[i] + (b[i] - a[i]) * t;
            final double box = 1 / Math.max(Math.abs(sin), Math.abs(cos));
            final double R = box + (r - box) * open;
            out[2 * i] = (float) (R * sin * halfWidth);
            out[2 * i + 1] = (float) (-R * cos * halfHeight);
        }
    }

    private static float[] build(Form form) {
        switch (form) {
            case SQUIRCLE: return radial(a -> Math.pow(Math.pow(Math.abs(Math.sin(a)), 4) + Math.pow(Math.abs(Math.cos(a)), 4), -.25));
            case HEXAGON: return polygon(regular(6, 1, 1), .3);
            case OCTAGON: return polygon(turned(regular(8, 1, 1), 22.5), .3);
            case PENTAGON: return polygon(regular(5, 1, 1), .34);
            case DIAMOND: return polygon(regular(4, 1, 1), .36);
            case TRIANGLE: return polygon(regular(3, 1, 1), .5);
            case SHIELD: return polygon(new double[]{0, -1, .5, -.84, .9, -.8, .9, .1, .62, .62, 0, 1.08, -.62, .62, -.9, .1, -.9, -.8, -.5, -.84}, .5);
            case HEART: return heart();
            case STAR: return polygon(regular(10, 1, .54), .4);
            case COOKIE: return radial(a -> 1 - .055 * (1 - Math.cos(12 * a)));
            case FLOWER: return petals(6, .6, .42);
            case CLOVER: return petals(4, .5, .5);
            case SUN: return radial(a -> 1 - .1 * (1 - Math.cos(8 * a)));
            case BURST: return polygon(regular(32, 1, .84), .3);
            case GEAR: return radial(a -> .92 + .08 * Math.tanh(4 * Math.cos(10 * a)));
            case DROP: return corners(1, 1, .16, 1);
            case LEAF: return corners(1, .2, 1, .2);
            case ARCH: return corners(1, 1, .3, .3);
            case OVAL: return polygon(scaled(regular(60, 1, 1), .8), 0);
            case PEBBLE: return radial(a -> 1 + .075 * Math.cos(2 * a + .7) + .05 * Math.cos(3 * a - 1.1) + .015 * Math.cos(5 * a));
            case PICK: return polygon(new double[]{-1, -.82, 0, -1.05, 1, -.82, .72, .3, 0, 1.25, -.72, .3}, .85);
            case GEM: return polygon(new double[]{-.58, -.82, .58, -.82, 1, -.28, 0, .92, -1, -.28}, .2);
            case CLOUD: return union(new double[][]{{-.52, .2, .46}, {-.12, -.2, .56}, {.46, -.02, .46}, {.56, .28, .4}, {0, .3, .42}}, null, 0);
            case CAT: return union(new double[][]{{0, .16, .86}}, new double[][]{{-.82, -.1, -.74, -1, -.1, -.62}, {.82, -.1, .74, -1, .1, -.62}}, .12);
            case BEAR: return union(new double[][]{{0, .12, .84}, {-.64, -.6, .33}, {.64, -.6, .33}}, null, 0);
            case GHOST: return ghost();
            case CROWN: return polygon(new double[]{-1, -.72, -.5, -.26, 0, -.96, .5, -.26, 1, -.72, .86, .8, -.86, .8}, .2);
            case PLUS: return polygon(new double[]{-.5, -1, .5, -1, .5, -.5, 1, -.5, 1, .5, .5, .5, .5, 1, -.5, 1, -.5, .5, -1, .5, -1, -.5, -.5, -.5}, .55);
            case TICKET: return ticket();
            case PIXEL: return pixels();
            default: return radial(a -> 1);
        }
    }

    private interface Radius {
        double at(double angle);
    }

    private static float[] radial(Radius radius) {
        final double[] xy = new double[POINTS * 8];
        for (int i = 0; i < xy.length / 2; i++) {
            final double a = 4 * Math.PI * i / xy.length, r = radius.at(a);
            xy[2 * i] = r * Math.sin(a);
            xy[2 * i + 1] = -r * Math.cos(a);
        }
        return polygon(xy, 0);
    }

    /** A regular polygon with a corner at the top; every second corner at {@code inner}. */
    private static double[] regular(int corners, double outer, double inner) {
        final double[] xy = new double[corners * 2];
        for (int i = 0; i < corners; i++) {
            final double a = 2 * Math.PI * i / corners, r = i % 2 == 0 ? outer : inner;
            xy[2 * i] = r * Math.sin(a);
            xy[2 * i + 1] = -r * Math.cos(a);
        }
        return xy;
    }

    private static double[] turned(double[] xy, double degrees) {
        final double sin = Math.sin(Math.toRadians(degrees)), cos = Math.cos(Math.toRadians(degrees));
        for (int i = 0; i < xy.length; i += 2) {
            final double x = xy[i], y = xy[i + 1];
            xy[i] = x * cos - y * sin;
            xy[i + 1] = x * sin + y * cos;
        }
        return xy;
    }

    private static double[] scaled(double[] xy, double width) {
        for (int i = 0; i < xy.length; i += 2) xy[i] *= width;
        return xy;
    }

    private static float[] petals(int count, double far, double size) {
        final double[][] circles = new double[count][];
        for (int i = 0; i < count; i++) {
            final double a = 2 * Math.PI * (i + (count == 4 ? .5 : 0)) / count;
            circles[i] = new double[]{far * Math.sin(a), -far * Math.cos(a), size};
        }
        return union(circles, null, 0);
    }

    /** A square whose corners are rounded one by one: top left, top right, bottom right, bottom left. */
    private static float[] corners(double... radii) {
        final double[] xy = new double[4 * 33 * 2];
        int n = 0;
        for (int i = 0; i < 4; i++) {
            final double r = radii[i], cx = (i == 0 || i == 3 ? -1 : 1) * (1 - r), cy = (i < 2 ? -1 : 1) * (1 - r);
            for (int k = 0; k <= 32; k++) {
                final double a = Math.PI / 2 * (i - 1 + k / 32.0);
                xy[n++] = cx + r * Math.sin(a);
                xy[n++] = cy - r * Math.cos(a);
            }
        }
        return polygon(xy, 0);
    }

    private static float[] heart() {
        // two circles and the triangle of their outer tangents, which meet in the tip
        final double x = .5, y = -.38, r = .52, tip = 1;
        final double far = Math.hypot(x, tip - y), side = Math.sqrt(far * far - r * r);
        final double angle = Math.atan2(x, tip - y) + Math.asin(r / far);
        final double tx = side * Math.sin(angle), ty = tip - side * Math.cos(angle);
        return union(new double[][]{{-x, y, r}, {x, y, r}}, new double[][]{{-tx, ty, tx, ty, 0, tip}}, 0);
    }

    private static float[] ghost() {
        final double[] xy = new double[2 * (33 + 49)];
        int n = 0;
        for (int k = 0; k <= 32; k++) {
            final double a = Math.PI * (k / 32.0 - .5);
            xy[n++] = .86 * Math.sin(a);
            xy[n++] = -.12 - .86 * Math.cos(a);
        }
        for (int k = 0; k <= 48; k++) {
            final double x = 1 - k / 24.0;
            xy[n++] = .86 * x;
            xy[n++] = .84 + .1 * Math.cos(3 * Math.PI * x + Math.PI);
        }
        return polygon(xy, 0);
    }

    private static float[] ticket() {
        final double[] xy = new double[4 * 17 * 2];
        int n = 0;
        for (int i = 0; i < 4; i++) {
            final double cx = i == 0 || i == 3 ? -1 : 1, cy = i < 2 ? -1 : 1;
            for (int k = 0; k <= 16; k++) {
                final double a = Math.PI / 2 * (i + 2 - k / 16.0);
                xy[n++] = cx + .36 * Math.sin(a);
                xy[n++] = cy - .36 * Math.cos(a);
            }
        }
        return polygon(xy, 0);
    }

    /** A circle of large pixels. */
    private static float[] pixels() {
        final double[] step = {.375, 1, .375, .8, .7, .8, .7, .7, .8, .7, .8, .375, 1, .375};
        final double[] xy = new double[4 * step.length];
        int n = 0;
        for (int i = 0; i < 4; i++) {
            for (int k = 0; k < step.length; k += 2) {
                final double x = step[k], y = step[k + 1];
                xy[n++] = i == 0 ? x : i == 1 ? y : i == 2 ? -x : -y;
                xy[n++] = i == 0 ? -y : i == 1 ? x : i == 2 ? y : -x;
                if (n == xy.length) break;
            }
        }
        return polygon(xy, 0);
    }

    private static float[] union(double[][] circles, double[][] triangles, double cut) {
        final double[] xy = new double[1440];
        for (int i = 0; i < 720; i++) {
            final double a = 2 * Math.PI * i / 720, dx = Math.sin(a), dy = -Math.cos(a);
            double r = 0;
            for (double[] c : circles) {
                final double along = c[0] * dx + c[1] * dy, d = c[2] * c[2] - (c[0] * c[0] + c[1] * c[1] - along * along);
                if (d >= 0) r = Math.max(r, along + Math.sqrt(d));
            }
            if (triangles != null) {
                for (double[] t : triangles) r = Math.max(r, reach(soften(t, cut), dx, dy));
            }
            xy[2 * i] = r * dx;
            xy[2 * i + 1] = r * dy;
        }
        return polygon(xy, 0);
    }

    /** Rounds every corner by a share of its shorter side. */
    private static double[] soften(double[] xy, double cut) {
        if (cut <= 0) return xy;
        final int n = xy.length / 2, steps = 10;
        final double[] out = new double[n * (steps + 1) * 2];
        int o = 0;
        for (int i = 0; i < n; i++) {
            final int p = (i + n - 1) % n, q = (i + 1) % n;
            final double x = xy[2 * i], y = xy[2 * i + 1];
            final double ax = xy[2 * p] - x, ay = xy[2 * p + 1] - y, bx = xy[2 * q] - x, by = xy[2 * q + 1] - y;
            final double la = Math.hypot(ax, ay), lb = Math.hypot(bx, by), d = Math.min(la, lb) * cut;
            final double fa = Math.min(.5, d / la), fb = Math.min(.5, d / lb);
            for (int k = 0; k <= steps; k++) {
                final double t = k / (double) steps, u = (1 - t) * (1 - t), v = t * t;
                out[o++] = x + ax * fa * u + bx * fb * v;
                out[o++] = y + ay * fa * u + by * fb * v;
            }
        }
        return out;
    }

    /** How far an outline goes in a direction from 0, 0. */
    private static double reach(double[] xy, double dx, double dy) {
        double far = 0;
        for (int i = 0, n = xy.length; i < n; i += 2) {
            final double x = xy[i], y = xy[i + 1], ex = xy[(i + 2) % n] - x, ey = xy[(i + 3) % n] - y;
            final double det = ex * dy - ey * dx;
            if (Math.abs(det) < 1e-12) continue;
            final double along = (ex * y - ey * x) / det, part = (dx * y - dy * x) / det;
            if (part >= -1e-9 && part <= 1 + 1e-9 && along > far) far = along;
        }
        return far;
    }

    /** Rounds, centres in the box -1..1, and measures an outline. */
    private static float[] polygon(double[] raw, double cut) {
        final double[] xy = soften(raw, cut).clone();
        double l = 9e9, t = 9e9, r = -9e9, b = -9e9;
        for (int i = 0; i < xy.length; i += 2) {
            l = Math.min(l, xy[i]);
            r = Math.max(r, xy[i]);
            t = Math.min(t, xy[i + 1]);
            b = Math.max(b, xy[i + 1]);
        }
        final double scale = 2 / Math.max(r - l, b - t), cx = (l + r) / 2, cy = (t + b) / 2;
        for (int i = 0; i < xy.length; i += 2) {
            xy[i] = (xy[i] - cx) * scale;
            xy[i + 1] = (xy[i + 1] - cy) * scale;
        }
        final float[] table = new float[POINTS];
        for (int i = 0; i < POINTS; i++) {
            final double a = 2 * Math.PI * i / POINTS;
            table[i] = (float) reach(xy, Math.sin(a), -Math.cos(a));
        }
        return table;
    }
}

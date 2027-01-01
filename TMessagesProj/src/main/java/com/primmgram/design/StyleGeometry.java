/* PrimmGram, GPL v2 or later. */
package com.primmgram.design;

/** Geometry shared by the chat renderer and the two settings previews. All distances are pixels. */
public final class StyleGeometry {
    private StyleGeometry() {}

    /** Process-local cache only. Theme export uses stable string IDs, never ordinal values. */
    public static int cacheKey(DesignSystem style, int shape, int radius) {
        return (radius * 8 + style.ordinal()) * 4 + shape;
    }

    public static float step(int shape, float radius, float unit) {
        return Math.max(1, Math.min(radius / 2, unit * (shape == 1 ? 2 : shape == 2 ? 5 : 3)));
    }

    /** Android's clockwise x,y radius pairs, starting at top left. */
    public static void bubble(float[] out, DesignSystem style, float radius, float join, float unit,
                              boolean outgoing, boolean above, boolean below, boolean buttons,
                              boolean top, boolean bottom) {
        float r = Math.max(0, radius);
        float near = Math.max(0, Math.min(join, r));
        float a = above ? near : r;
        float b = Math.min(r, 8 * unit);
        float c = r, d = r;
        switch (style) {
            case LIQUID_GLASS:
                b = r;
                break;
            case PRISM:
                c = b = .42f * r;
                break;
            case CLASSIC:
                b = Math.min(r, 3 * unit);
                break;
            case NOTHING:
                b = Math.min(r, 4 * unit);
                break;
            case WATER:
                // a drop: round everywhere but at its tip
                b = Math.min(r, 2 * unit);
                break;
        }
        if (below || buttons) b = near;
        if (buttons) d = near;
        out[0] = out[1] = top ? (outgoing ? c : a) : 0;
        out[2] = out[3] = top ? (outgoing ? a : c) : 0;
        out[4] = out[5] = bottom ? (outgoing ? b : d) : 0;
        out[6] = out[7] = bottom ? (outgoing ? d : b) : 0;
    }

    public static float control(DesignSystem style, float height, float material) {
        switch (style) {
            case PIXEL: return 0;
            case CLASSIC: return height * .23f;
            case NOTHING:
            case WATER:
            case LIQUID_GLASS: return height * .5f;
            case PRISM: return height * .31f;
            default: return Math.min(height * .5f, material);
        }
    }
}

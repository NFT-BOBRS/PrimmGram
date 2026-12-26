/* PrimmGram, GPL v2 or later */
package com.primmgram.design;

/** Versioned clipboard format. No account, chat, permissions or navigation data. */
public final class ThemeCode {
    private static final int[] MAX = {2, 2, 2, 2, 4, 2, 2, 4};
    private static final String[] SOURCES = {"theme", "custom", "dynamic", "primmgram", "signature"};
    public final DesignSystem style;
    public final String source;
    public final int color;
    public final int[] values;

    public ThemeCode(DesignSystem style, String source, int color, int[] values) {
        this.style = style;
        this.source = source;
        this.color = color;
        this.values = values.clone();
    }

    public String encode() {
        StringBuilder s = new StringBuilder("PG1:").append(style.id).append(':').append(source)
                .append(':').append(Integer.toHexString(color | 0xff000000)).append(':');
        for (int v : values) s.append(v);
        return s.toString();
    }

    public static ThemeCode parse(String raw) {
        if (raw == null || raw.length() > 80) return null;
        String[] parts = raw.trim().split(":", -1);
        if (parts.length != 5 || !parts[0].equals("PG1") || !parts[3].matches("ff[0-9a-f]{6}")
                || parts[4].length() != MAX.length) return null;
        DesignSystem style = DesignSystem.fromId(parts[1]);
        if (!style.id.equals(parts[1])) return null;
        int[] v = new int[MAX.length];
        for (int i = 0; i < v.length; i++) {
            v[i] = parts[4].charAt(i) - '0';
            if (v[i] < 0 || v[i] > MAX[i]) return null;
        }
        for (String source : SOURCES) {
            if (source.equals(parts[2])) return new ThemeCode(style, source, (int) Long.parseLong(parts[3], 16), v);
        }
        return null;
    }
}

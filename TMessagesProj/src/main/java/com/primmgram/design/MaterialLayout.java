/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

/** Geometry and state choices used by Android views. All lengths in a call share one unit. */
public final class MaterialLayout {
    private MaterialLayout() {}

    public enum Row {
        PLAIN(7, 19), UNREAD(18, 22), PINNED(26, 24), SELECTED(31, 16);

        /** Overlay opacity in the range 0..255. */
        public final int alpha;
        public final float cornerDp;

        Row(int alpha, float cornerDp) {
            this.alpha = alpha;
            this.cornerDp = cornerDp;
        }
    }

    public static Row row(boolean selected, boolean pinned, boolean unread) {
        if (selected) return Row.SELECTED;
        if (pinned) return Row.PINNED;
        return unread ? Row.UNREAD : Row.PLAIN;
    }

    /** Clamp drags beyond the track to the edge and keep logical indices stable in RTL. */
    public static int segmentAt(float x, int left, int right, int count, boolean rtl) {
        if (count <= 1 || right <= left) return 0;
        int index = (int) ((x - left) * count / (right - left));
        index = Math.max(0, Math.min(count - 1, index));
        return rtl ? count - 1 - index : index;
    }

    /** Leave room to interact with the list beside a localized extended action. */
    public static boolean fitsLabel(int limit, int side, int endPadding, int textWidth,
                                    int lineHeight, int verticalPadding) {
        return textWidth > 0 && side + textWidth + endPadding <= limit * .68f
                && lineHeight <= side - verticalPadding;
    }
}

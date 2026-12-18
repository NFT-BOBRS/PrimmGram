/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

import static com.primmgram.design.ColorRole.*;
import static com.primmgram.design.MaterialLayout.Row;
import static org.junit.Assert.*;

import org.junit.Test;

public class MaterialLayoutTest {
    @Test public void dragAcrossThreeAndFourChoices() {
        for (int count : new int[]{3, 4}) {
            for (int i = 0; i < count; i++) {
                float center = 12 + (i + .5f) * 301 / count;
                assertEquals(i, MaterialLayout.segmentAt(center, 12, 313, count, false));
                assertEquals(count - 1 - i, MaterialLayout.segmentAt(center, 12, 313, count, true));
            }
            assertEquals(0, MaterialLayout.segmentAt(-100, 12, 313, count, false));
            assertEquals(count - 1, MaterialLayout.segmentAt(420, 12, 313, count, false));
            assertEquals(0, MaterialLayout.segmentAt(313, 12, 313, count, true));
        }
    }

    @Test public void checkedRowsWinOverPinsAndUnread() {
        for (boolean unread : new boolean[]{false, true}) {
            assertSame(Row.SELECTED, MaterialLayout.row(true, true, unread));
            assertSame(Row.SELECTED, MaterialLayout.row(true, false, unread));
            assertSame(Row.PINNED, MaterialLayout.row(false, true, unread));
        }
        assertSame(Row.UNREAD, MaterialLayout.row(false, false, true));
        assertSame(Row.PLAIN, MaterialLayout.row(false, false, false));
    }

    @Test public void extendedActionsNeedRoomForTheWholeLabel() {
        assertTrue(MaterialLayout.fitsLabel(320, 56, 22, 110, 20, 8));
        assertFalse(MaterialLayout.fitsLabel(240, 56, 22, 110, 20, 8));
        assertFalse(MaterialLayout.fitsLabel(320, 56, 22, 0, 20, 8));
        assertFalse(MaterialLayout.fitsLabel(320, 56, 22, 80, 54, 8));
    }

    @Test public void rowOverlaysKeepSmallTextReadable() {
        int[] seeds = {0xff7c3aed, 0xff3390ec, 0xff0ea5e9, 0xff10b981, 0xfff59e0b, 0xffef4444, 0xffec4899, 0xff6b7280};
        for (boolean dark : new boolean[]{false, true}) {
            for (int seed : seeds) {
                ColorScheme colors = ColorScheme.fromSeed(seed, dark);
                for (ColorRole surface : new ColorRole[]{SURFACE_CONTAINER_LOWEST, SURFACE_CONTAINER, SURFACE}) {
                    for (Row row : Row.values()) {
                        int ink = colors.get(row == Row.PLAIN ? ON_SURFACE : PRIMARY);
                        int bg = blend(colors.get(surface), ink, row.alpha);
                        for (ColorRole text : new ColorRole[]{ON_SURFACE, ON_SURFACE_VARIANT, TERTIARY, PRIMARY}) {
                            double ratio = ColorMath.contrast(colors.get(text), bg);
                            assertTrue(row + " " + text + " on " + surface + " " + ratio, ratio >= 4.5);
                        }
                    }
                }
            }
        }
    }

    private static int blend(int base, int ink, int alpha) {
        int out = 0xff000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int b = base >> shift & 255, f = ink >> shift & 255;
            out |= ((b * (255 - alpha) + f * alpha + 127) / 255) << shift;
        }
        return out;
    }
}

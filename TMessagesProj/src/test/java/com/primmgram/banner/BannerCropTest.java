/* PrimmGram, GPL v2 or later. */
package com.primmgram.banner;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BannerCropTest {
    @Test
    public void tallPictureMovesUpAndDown() {
        assertArrayEquals(new int[]{0, 0, 1000, 500}, BannerCrop.window(1000, 2000, 200, 100, 0));
        assertArrayEquals(new int[]{0, 750, 1000, 1250}, BannerCrop.window(1000, 2000, 200, 100, BannerCrop.STEPS / 2));
        assertArrayEquals(new int[]{0, 1500, 1000, 2000}, BannerCrop.window(1000, 2000, 200, 100, BannerCrop.STEPS - 1));
    }

    @Test
    public void widePictureMovesSideways() {
        assertArrayEquals(new int[]{800, 0, 1000, 100}, BannerCrop.window(1000, 100, 200, 100, 99));
    }

    @Test
    public void windowStaysInsideAnyPicture() {
        for (int w = 1; w < 60; w += 7) for (int h = 1; h < 60; h += 5) for (int s = -1; s <= BannerCrop.STEPS; s++) {
            final int[] part = BannerCrop.window(w, h, BannerCrop.WIDTH, BannerCrop.HEIGHT, s);
            assertTrue(part[0] >= 0 && part[1] >= 0 && part[2] <= w && part[3] <= h && part[0] < part[2] && part[1] < part[3]);
            assertEquals(true, part[2] - part[0] == w || part[3] - part[1] == h);
        }
    }
}

/* PrimmGram, GPL v2 or later */
package com.primmgram.design;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AvatarFormsTest {
    private static float[] outline(int from, int form, float t, float open) {
        final float[] xy = new float[AvatarForms.POINTS * 2];
        AvatarForms.outline(from, form, t, open, 50, 50, xy);
        return xy;
    }

    @Test public void everyFormFillsItsBoxAndStaysInside() {
        for (AvatarForms.Form form : AvatarForms.Form.values()) {
            float l = 0, t = 0, r = 0, b = 0, near = 99;
            final float[] xy = outline(0, form.ordinal(), 1, 1);
            for (int i = 0; i < xy.length; i += 2) {
                l = Math.min(l, xy[i]);
                r = Math.max(r, xy[i]);
                t = Math.min(t, xy[i + 1]);
                b = Math.max(b, xy[i + 1]);
                near = Math.min(near, (float) Math.hypot(xy[i], xy[i + 1]));
            }
            assertTrue(form + " leaves the box", l >= -50.01f && t >= -50.01f && r <= 50.01f && b <= 50.01f);
            assertTrue(form + " is too small", Math.max(r - l, b - t) > 97);
            assertTrue(form + " has no room for a face", near > 13);
        }
    }

    @Test public void circleIsRoundAndAnOpenedPhotoIsARectangle() {
        final float[] circle = outline(0, 0, 1, 1);
        for (int i = 0; i < circle.length; i += 2) assertEquals(50, Math.hypot(circle[i], circle[i + 1]), .05);
        for (int form = 0; form < AvatarForms.count(); form++) {
            final float[] xy = outline(form, form, 1, 0);
            for (int i = 0; i < xy.length; i += 2) assertEquals(50, Math.max(Math.abs(xy[i]), Math.abs(xy[i + 1])), .01);
        }
    }

    @Test public void theOutlineStartsAtTheTopAndGoesClockwise() {
        for (int form = 0; form < AvatarForms.count(); form++) {
            final float[] xy = outline(form, form, 1, 1);
            assertEquals(0, xy[0], .001);
            assertTrue(xy[1] < 0);
            assertTrue(xy[AvatarForms.POINTS / 2] > 0);
        }
    }

    @Test public void oneFormBecomesAnother() {
        final int heart = AvatarForms.Form.HEART.ordinal(), star = AvatarForms.Form.STAR.ordinal();
        final float[] a = outline(heart, star, 0, 1), b = outline(heart, star, 1, 1), half = outline(heart, star, .5f, 1);
        final float[] h = outline(heart, heart, 1, 1), s = outline(star, star, 1, 1);
        for (int i = 0; i < a.length; i++) {
            assertEquals(h[i], a[i], .001);
            assertEquals(s[i], b[i], .001);
            assertEquals((h[i] + s[i]) / 2, half[i], .001);
        }
    }

    @Test public void topicGroupsKeepTheFormAndOpeningIsGradual() {
        assertEquals(1, AvatarShape.open(28, 56), 0);
        assertEquals(1, AvatarShape.open(18, 56), 0);
        assertEquals(0, AvatarShape.open(0, 400), 0);
        final float half = AvatarShape.open(60, 400);
        assertTrue(half > 0 && half < 1);
    }

    @Test public void everyFormHasAName() throws Exception {
        for (String folder : new String[]{"values", "values-ru"}) {
            final String xml = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("src/main/res/" + folder + "/strings_primmgram.xml")), "UTF-8");
            final int at = xml.indexOf("\"PgFormNames\">") + 14;
            assertEquals(AvatarForms.count(), xml.substring(at, xml.indexOf('<', at)).split(",").length);
        }
    }
}

/* PrimmGram, GPL v2 or later. */
package com.primmgram.pet;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import org.telegram.messenger.R;

/** Hats and glasses, earned with levels. Drawn as shapes over the picture, so they stay sharp at any size. */
public enum PetWear {
    NO_HAT(true, 1, R.string.PgWearNone), BOW(true, 2, R.string.PgWearBow), CAP(true, 4, R.string.PgWearCap),
    PARTY(true, 6, R.string.PgWearParty), CYLINDER(true, 8, R.string.PgWearCylinder), CROWN(true, 10, R.string.PgWearCrown),
    NO_GLASSES(false, 1, R.string.PgWearNone), ROUND(false, 3, R.string.PgWearRound), DARK(false, 5, R.string.PgWearDark),
    HEARTS(false, 7, R.string.PgWearHearts);

    public final boolean hat;
    public final int level, title;

    PetWear(boolean hat, int level, int title) {
        this.hat = hat;
        this.level = level;
        this.title = title;
    }

    /** Where things sit on a picture, in shares of its width and height; the last value is the tilt in degrees. */
    private static final float[][] HEAD = {{.36f, .035f, .46f, -2}, {.62f, .2f, .42f, 22}, {.41f, .16f, .36f, -9}, {.565f, .1f, .52f, 0}, {.5f, .06f, .5f, 0}};
    private static final float[][] EYES = {{.325f, .152f, .42f, -3}, {.555f, .375f, .62f, 26}, null, {.53f, .335f, .5f, 0}, {.5f, .32f, .5f, 0}};
    private static final int INK = 0xff17171b, RIM = 0xff85858f, GOLD = 0xffe8c27a, DEEP = 0xffa67a34, RED = 0xffd9485f, WHITE = 0xfff7f5f1, BLUE = 0xff3f6fb5;
    private static final Paint PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Path PATH = new Path();

    /** The boss came with glasses of his own. */
    public static boolean hasEyes(Pets.Kind kind) {
        return EYES[kind.ordinal()] != null;
    }

    /** Draws what the pet wears over its picture in {@code place}. UI thread only. */
    public static void draw(Canvas canvas, Pets.Kind kind, RectF place, boolean asleep) {
        final float[] head = HEAD[kind.ordinal()], eyes = EYES[kind.ordinal()];
        if (eyes != null && !asleep) put(canvas, Pets.glasses(), place, eyes, kind == Pets.Kind.OWN ? Pets.eyes() : eyes[1]);
        if (asleep) put(canvas, null, place, head, head[1]);
        else put(canvas, Pets.hat(), place, head, head[1]);
    }

    private static void put(Canvas canvas, PetWear wear, RectF place, float[] spot, float y) {
        if (wear == NO_HAT || wear == NO_GLASSES) return;
        canvas.save();
        canvas.translate(place.left + place.width() * spot[0], place.top + place.height() * y);
        canvas.rotate(spot[3]);
        final float unit = place.width() * spot[2] / 100;
        canvas.scale(unit, unit);
        PAINT.setStyle(Paint.Style.FILL);
        PAINT.setStrokeJoin(Paint.Join.ROUND);
        PAINT.setStrokeCap(Paint.Cap.ROUND);
        if (wear == null) nightcap(canvas);
        else wear.shape(canvas);
        canvas.restore();
    }

    /** The same for a button: everything fits into {@code place}. */
    public void preview(Canvas canvas, RectF place) {
        if (this == NO_HAT || this == NO_GLASSES) return;
        final float unit = Math.min(place.width() / 104, place.height() / (hat ? 92 : 44));
        canvas.save();
        canvas.translate(place.centerX(), hat ? place.centerY() + 38 * unit : place.centerY());
        canvas.scale(unit, unit);
        // The bow is worn on one side and is flat.
        if (this == BOW) canvas.translate(-26, -24);
        PAINT.setStyle(Paint.Style.FILL);
        shape(canvas);
        canvas.restore();
    }

    private static void fill(Canvas canvas, int color) {
        PAINT.setStyle(Paint.Style.FILL);
        PAINT.setColor(color);
        canvas.drawPath(PATH, PAINT);
        PATH.rewind();
    }

    private static void line(Canvas canvas, int color, float width) {
        PAINT.setStyle(Paint.Style.STROKE);
        PAINT.setStrokeWidth(width);
        PAINT.setColor(color);
        canvas.drawPath(PATH, PAINT);
        PATH.rewind();
        PAINT.setStyle(Paint.Style.FILL);
    }

    private static void dot(Canvas canvas, float x, float y, float radius, int color) {
        PAINT.setColor(color);
        canvas.drawCircle(x, y, radius, PAINT);
    }

    private static void box(Canvas canvas, float l, float t, float r, float b, float radius, int color) {
        PAINT.setColor(color);
        canvas.drawRoundRect(l, t, r, b, radius, radius, PAINT);
    }

    /** A hat stands on y = 0 and is about 100 wide; glasses are 100 wide around the bridge. */
    private void shape(Canvas canvas) {
        PATH.rewind();
        switch (this) {
            case BOW:
                for (int side = -1; side <= 1; side += 2) {
                    PATH.moveTo(26, -8);
                    PATH.cubicTo(26 + side * 10, -30, 26 + side * 34, -32, 26 + side * 33, -10);
                    PATH.cubicTo(26 + side * 34, 12, 26 + side * 12, 12, 26, -8);
                    fill(canvas, RED);
                    PATH.moveTo(26 + side * 8, -10);
                    PATH.quadTo(26 + side * 18, -16, 26 + side * 25, -14);
                    line(canvas, 0x59000000, 2);
                }
                dot(canvas, 26, -9, 8, 0xffb9334a);
                dot(canvas, 24, -12, 2.4f, 0x80ffffff);
                break;
            case CAP:
                PATH.moveTo(-40, 2);
                PATH.cubicTo(-42, -52, 38, -52, 36, 2);
                PATH.close();
                fill(canvas, BLUE);
                PATH.moveTo(-2, -39);
                PATH.cubicTo(-10, -26, -12, -12, -11, 0);
                line(canvas, 0x40000000, 2);
                PATH.moveTo(-42, -2);
                PATH.cubicTo(-10, -12, 30, -10, 66, 6);
                PATH.cubicTo(68, 12, 62, 13, 56, 11);
                PATH.cubicTo(24, 2, -8, 2, -40, 7);
                PATH.close();
                fill(canvas, 0xff2c5190);
                dot(canvas, -2, -39, 4, WHITE);
                break;
            case PARTY:
                PATH.moveTo(-30, 2);
                PATH.lineTo(0, -76);
                PATH.lineTo(30, 2);
                PATH.quadTo(0, 12, -30, 2);
                fill(canvas, 0xff6c55c9);
                for (int i = 0; i < 3; i++) {
                    PATH.moveTo(-23 + i * 8, -16 - i * 20);
                    PATH.quadTo(0, -8 - i * 20, 23 - i * 8, -16 - i * 20);
                    line(canvas, i == 1 ? WHITE : GOLD, 4.5f);
                }
                dot(canvas, 0, -76, 9, GOLD);
                dot(canvas, -3, -79, 3, 0x99ffffff);
                break;
            case CYLINDER:
                // A light rim keeps black things visible on a dark background.
                box(canvas, -29.5f, -59.5f, 29.5f, 2, 6, RIM);
                box(canvas, -49.5f, -6.5f, 49.5f, 7.5f, 7, RIM);
                box(canvas, -28, -58, 28, 2, 5, INK);
                box(canvas, -28, -18, 28, -6, 0, RED);
                box(canvas, -48, -5, 48, 6, 5.5f, 0xff24242a);
                box(canvas, -21, -52, -16, -22, 2.5f, 0x33ffffff);
                break;
            case CROWN:
                PATH.moveTo(-36, 4);
                PATH.lineTo(-42, -38);
                PATH.lineTo(-20, -18);
                PATH.lineTo(0, -48);
                PATH.lineTo(20, -18);
                PATH.lineTo(42, -38);
                PATH.lineTo(36, 4);
                PATH.close();
                fill(canvas, GOLD);
                box(canvas, -37, -6, 37, 5, 3, DEEP);
                dot(canvas, -42, -39, 5, GOLD);
                dot(canvas, 0, -50, 6, GOLD);
                dot(canvas, 42, -39, 5, GOLD);
                dot(canvas, 0, -18, 5.5f, RED);
                dot(canvas, -21, -11, 3.5f, BLUE);
                dot(canvas, 21, -11, 3.5f, BLUE);
                break;
            case ROUND:
                dot(canvas, -24, 0, 18, 0x33ffffff);
                dot(canvas, 24, 0, 18, 0x33ffffff);
                PATH.addCircle(-24, 0, 18, Path.Direction.CW);
                PATH.addCircle(24, 0, 18, Path.Direction.CW);
                PATH.moveTo(-6, -2);
                PATH.quadTo(0, -8, 6, -2);
                PATH.moveTo(-42, -3);
                PATH.lineTo(-50, -7);
                PATH.moveTo(42, -3);
                PATH.lineTo(50, -7);
                line(canvas, GOLD, 4);
                break;
            case DARK:
                for (int side = -1; side <= 1; side += 2) {
                    PATH.moveTo(side * 5, -11);
                    PATH.lineTo(side * 48, -14);
                    PATH.cubicTo(side * 49, 10, side * 38, 17, side * 26, 17);
                    PATH.cubicTo(side * 13, 17, side * 5, 8, side * 5, -11);
                    line(canvas, RIM, 3);
                    PATH.moveTo(side * 5, -11);
                    PATH.lineTo(side * 48, -14);
                    PATH.cubicTo(side * 49, 10, side * 38, 17, side * 26, 17);
                    PATH.cubicTo(side * 13, 17, side * 5, 8, side * 5, -11);
                    fill(canvas, INK);
                    PATH.moveTo(side * 26 - 9, -4);
                    PATH.lineTo(side * 26 - 1, -5);
                    line(canvas, 0x80ffffff, 3);
                }
                box(canvas, -8, -12, 8, -6, 2, INK);
                break;
            case HEARTS:
                for (int side = -1; side <= 1; side += 2) {
                    PATH.moveTo(side * 26, 20);
                    PATH.cubicTo(side * 26 - 34, -2, side * 26 - 18, -28, side * 26, -11);
                    PATH.cubicTo(side * 26 + 18, -28, side * 26 + 34, -2, side * 26, 20);
                    PATH.close();
                    fill(canvas, 0xf2ff5c8a);
                    dot(canvas, side * 26 - 8, -9, 3.2f, 0xb3ffffff);
                }
                box(canvas, -7, -5, 7, 0, 2.5f, 0xffd93d6b);
                break;
            default:
        }
    }

    /** For the night, whatever is worn by day. */
    private static void nightcap(Canvas canvas) {
        PATH.rewind();
        PATH.moveTo(-36, 2);
        PATH.cubicTo(-34, -46, 14, -66, 44, -36);
        PATH.cubicTo(54, -26, 58, -12, 58, 2);
        PATH.cubicTo(48, -14, 40, -18, 34, -16);
        PATH.lineTo(36, 2);
        PATH.close();
        fill(canvas, 0xff5566a8);
        dot(canvas, -12, -24, 3, GOLD);
        dot(canvas, 8, -36, 2.4f, GOLD);
        dot(canvas, 14, -14, 2.8f, GOLD);
        box(canvas, -40, -6, 40, 7, 6.5f, WHITE);
        dot(canvas, 58, 6, 8, WHITE);
    }
}

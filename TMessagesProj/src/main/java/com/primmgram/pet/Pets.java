/* PrimmGram, GPL v2 or later. */
package com.primmgram.pet;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Shader;
import android.net.Uri;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.ImageLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;

import java.io.File;
import java.io.FileOutputStream;

/** The one pet of this device: which it is, where it sits and how it feels. Main thread only, except the pictures. */
public final class Pets {
    public enum Kind {
        FOLD(R.drawable.primm_pet_fold, R.string.PgPetFold, "🐟"),
        CRAB(R.drawable.primm_pet_crab, R.string.PgPetCrab, "🍪"),
        BOSS(R.drawable.primm_pet_boss, R.string.PgPetBoss, "🍕"),
        GINGER(R.drawable.primm_pet_ginger, R.string.PgPetGinger, "🍗"),
        OWN(0, R.string.PgPetOwn, "🍰");

        public final int picture, title;
        public final String treat;

        Kind(int picture, int title, String treat) {
            this.picture = picture;
            this.title = title;
            this.treat = treat;
        }
    }

    public static final int MAX_NAME = 20, SIZES = 7;
    private static final int PICTURE = 420;
    private static PetLife life;

    private Pets() {}

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("primm_pet", Context.MODE_PRIVATE);
    }

    private static void changed() {
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.primmPetChanged);
    }

    public static boolean shown() {
        return prefs().getBoolean("shown", false);
    }

    public static void show(boolean show) {
        prefs().edit().putBoolean("shown", show).apply();
        changed();
    }

    public static Kind kind() {
        final String name = prefs().getString("kind", "");
        for (Kind kind : Kind.values()) if (kind.name().equals(name) && (kind != Kind.OWN || ownPicture().exists())) return kind;
        return Kind.FOLD;
    }

    public static void choose(Kind kind) {
        prefs().edit().putString("kind", kind.name()).putBoolean("shown", true).apply();
        changed();
    }

    public static String name() {
        final String name = prefs().getString("name", "");
        return name.isEmpty() ? LocaleController.getString(kind().title) : name;
    }

    public static void setName(String name) {
        final String clean = name.replaceAll("\\s+", " ").trim();
        prefs().edit().putString("name", clean.substring(0, Math.min(MAX_NAME, clean.length()))).apply();
        changed();
    }

    /** From 0 to SIZES - 1. */
    public static int size() {
        return Math.max(0, Math.min(SIZES - 1, prefs().getInt("size", 2)));
    }

    public static int sizeDp(int step) {
        return 56 + 14 * step;
    }

    public static void setSize(int step) {
        prefs().edit().putInt("size", step).apply();
        changed();
    }

    /** Shares of the free space, so the place survives a rotation. */
    public static float x() {
        return prefs().getFloat("x", 0);
    }

    public static float y() {
        return prefs().getFloat("y", .6f);
    }

    public static void place(float x, float y) {
        prefs().edit().putFloat("x", x).putFloat("y", y).apply();
    }

    public static void resetPlace() {
        prefs().edit().remove("x").remove("y").apply();
        changed();
    }

    // What it wears

    private static PetWear wear(String key, PetWear none) {
        final String name = prefs().getString(key, "");
        for (PetWear wear : PetWear.values()) if (wear.hat == none.hat && wear.name().equals(name) && life().level() >= wear.level) return wear;
        return none;
    }

    public static PetWear hat() {
        return wear("hat", PetWear.NO_HAT);
    }

    public static PetWear glasses() {
        return wear("glasses", PetWear.NO_GLASSES);
    }

    public static void wear(PetWear wear) {
        prefs().edit().putString(wear.hat ? "hat" : "glasses", wear.name()).apply();
        changed();
    }

    /** How high the eyes of an own picture are, as a share of its height from the top. */
    public static float eyes() {
        return prefs().getFloat("eyes", .32f);
    }

    public static void setEyes(float eyes) {
        prefs().edit().putFloat("eyes", eyes).apply();
        changed();
    }

    /** From eleven at night to seven in the morning by this phone's clock. */
    public static boolean night() {
        return night(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY));
    }

    static boolean night(int hour) {
        return hour >= 23 || hour < 7;
    }

    /** True once: the pet explains how to handle it. */
    public static boolean firstMeeting() {
        if (prefs().getBoolean("met", false)) return false;
        prefs().edit().putBoolean("met", true).apply();
        return true;
    }

    public static PetLife life() {
        final long now = System.currentTimeMillis();
        if (life == null) life = PetLife.read(prefs().getString("life", ""), now);
        life.live(now);
        return life;
    }

    public static void save() {
        prefs().edit().putString("life", life().write()).apply();
    }

    public static void messageSent() {
        if (!shown()) return;
        life().message();
        save();
    }

    public static File ownPicture() {
        return new File(ApplicationLoader.applicationContext.getFilesDir(), "primm_pet.png");
    }

    public static Bitmap picture(Kind kind) {
        return kind == Kind.OWN ? BitmapFactory.decodeFile(ownPicture().getPath())
                : BitmapFactory.decodeResource(ApplicationLoader.applicationContext.getResources(), kind.picture);
    }

    /** Copies a picture from the gallery without its background, or in a circle when the background is not plain. Not on the main thread. */
    public static boolean importPicture(Uri uri) {
        try {
            Bitmap source = ImageLoader.loadBitmap(null, uri, PICTURE, PICTURE, false);
            if (source == null) return false;
            source = source.copy(Bitmap.Config.ARGB_8888, true);
            final int width = source.getWidth(), height = source.getHeight();
            final int[] pixels = new int[width * height];
            source.getPixels(pixels, 0, width, 0, 0, width, height);
            Bitmap ready;
            if (PetCutout.transparent(pixels) || PetCutout.clear(pixels, width, height)) {
                source.setHasAlpha(true);
                source.setPixels(pixels, 0, width, 0, 0, width, height);
                ready = trim(source, pixels);
            } else {
                ready = circle(source);
            }
            // Written aside first, so a full disk does not damage the old picture.
            final File file = ownPicture(), fresh = new File(file.getPath() + ".tmp");
            try (FileOutputStream out = new FileOutputStream(fresh)) {
                if (!ready.compress(Bitmap.CompressFormat.PNG, 100, out)) return false;
            }
            return fresh.renameTo(file);
        } catch (Throwable e) {
            FileLog.e(e);
            return false;
        }
    }

    private static Bitmap trim(Bitmap bitmap, int[] pixels) {
        final int width = bitmap.getWidth();
        int left = width, top = bitmap.getHeight(), right = -1, bottom = -1;
        for (int i = 0; i < pixels.length; i++) {
            if (pixels[i] >>> 24 < 20) continue;
            left = Math.min(left, i % width);
            right = Math.max(right, i % width);
            top = Math.min(top, i / width);
            bottom = i / width;
        }
        return right < left ? bitmap : Bitmap.createBitmap(bitmap, left, top, right - left + 1, bottom - top + 1);
    }

    private static Bitmap circle(Bitmap bitmap) {
        final int side = Math.min(bitmap.getWidth(), bitmap.getHeight());
        final Bitmap round = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888);
        final Canvas canvas = new Canvas(round);
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        final float dx = (bitmap.getWidth() - side) / 2f, dy = (bitmap.getHeight() - side) / 2f;
        canvas.translate(-dx, -dy);
        canvas.drawCircle(dx + side / 2f, dy + side / 2f, side / 2f, paint);
        return round;
    }
}

/* PrimmGram, GPL v2 or later */
package com.primmgram.design;

import android.content.SharedPreferences;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;

public final class Studio {
    private Studio() {}

    public enum Option {
        CORNER(1,2), SPEED(1,2), BLUR(1,2), WALL(0,4), SHAPE(0,2), FILL(0,2), EFFECT(0,4),
        ORDER(0,1), ICON(0,2), HIDE(0,1), DOUBLE(0,2), MUSIC(0,1), PIXEL_WALL(4,4), DOT_WALL(4,4), WATER_WALL(4,4),
        /** Avatars from round (0) to square (100), and the look of switches: by style, iPhone, Android, previous. */
        AVATAR(0,100), SWITCH(0,3),
        /** The outline of avatars, see {@link AvatarForms.Form}; 0 leaves them to AVATAR. */
        FORM(0, AvatarForms.count() - 1),
        /** Liquid Glass: how much the edge bends the picture and how much of a rainbow it shows, in percent. */
        BEND(60,100), RAINBOW(40,100),
        /** Water: still (it only answers touches), waves, storm. */
        WAVES(1,2);

        private final int initial, max;
        private volatile int cache = -1;
        Option(int initial, int max) { this.initial = initial; this.max = max; }

        public int get() {
            if (cache < 0) {
                SharedPreferences prefs = DesignSettings.prefs();
                if (prefs == null) return initial;
                cache = Math.min(max, Math.max(0, prefs.getInt("studio." + name(), initial)));
            }
            return cache;
        }

        private void write(SharedPreferences.Editor editor, int value) {
            cache = Math.min(max, Math.max(0, value));
            editor.putInt("studio." + name(), cache);
        }

        public void set(int value) {
            if (get() == value) return;
            SharedPreferences.Editor e = DesignSettings.prefs().edit();
            write(e, value);
            e.apply();
            if (this == EFFECT) notifyEffects();
            if (this == CORNER || this == SPEED || this == BLUR || this == SHAPE || this == FILL || this == WALL || this == PIXEL_WALL || this == DOT_WALL || this == WATER_WALL || this == WAVES
                    || this == AVATAR || this == FORM || this == SWITCH || this == BEND || this == RAINBOW) DesignEngine.invalidate();
        }
    }

    private static void notifyEffects() {
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.primmSnowChanged);
    }

    public static float scale(Option option) { return .7f + .3f * option.get(); }

    private static final Option[] VISUAL = {Option.CORNER, Option.SPEED, Option.BLUR, Option.WALL,
            Option.SHAPE, Option.FILL, Option.EFFECT};

    public static Option wallpaper() {
        return wall(DesignEngine.system());
    }

    /** The styles with a backdrop of their own remember it apart from the others. */
    private static Option wall(DesignSystem style) {
        return style == DesignSystem.PIXEL ? Option.PIXEL_WALL : style == DesignSystem.NOTHING ? Option.DOT_WALL
                : style == DesignSystem.WATER ? Option.WATER_WALL : Option.WALL;
    }

    private static Option visual(int index, DesignSystem style) {
        return VISUAL[index] == Option.WALL ? wall(style) : VISUAL[index];
    }

    public static ThemeCode snapshot() {
        int[] values = new int[8];
        values[0] = DesignEngine.glassLevel();
        for (int i = 0; i < VISUAL.length; i++) values[i+1] = visual(i, DesignEngine.system()).get();
        return new ThemeCode(DesignEngine.system(), DesignSettings.colorSource().id, DesignSettings.customSeed(), values);
    }

    public static void apply(ThemeCode theme) {
        SharedPreferences.Editor e = DesignSettings.prefs().edit().putString("system", theme.style.id)
                .putInt("custom_seed", theme.color).putString(DesignSettings.sourceKey(theme.style), theme.source)
                .putInt("glass_level", theme.values[0]);
        for (int i = 0; i < VISUAL.length; i++) visual(i, theme.style).write(e, theme.values[i+1]);
        e.apply();
        DesignEngine.invalidate();
        notifyEffects();
    }

    private static String key(int account, long dialog) {
        return "pg.wall." + UserConfig.getInstance(account).getClientUserId() + "." + dialog;
    }

    public static int chatWall(int account, long dialog) {
        return UserConfig.getInstance(account).getPreferences().getInt(key(account, dialog), -1);
    }

    public static void setChatWall(int account, long dialog, int wall) {
        SharedPreferences.Editor e = UserConfig.getInstance(account).getPreferences().edit();
        if (wall < 0) e.remove(key(account, dialog));
        else e.putInt(key(account, dialog), wall);
        e.apply();
    }
}

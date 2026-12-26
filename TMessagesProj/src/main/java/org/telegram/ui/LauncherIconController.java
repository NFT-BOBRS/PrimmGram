// Modified for PrimmGram (unofficial client), 2026-12-16 to 2026-12-26: PrimmGram launcher icons; the new icon is enabled before the old one is disabled.
package org.telegram.ui;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;

public class LauncherIconController {
    public static void tryFixLauncherIconIfNeeded() {
        for (LauncherIcon icon : LauncherIcon.values()) {
            if (isEnabled(icon)) {
                return;
            }
        }

        setIcon(LauncherIcon.DEFAULT);
    }

    public static boolean isEnabled(LauncherIcon icon) {
        Context ctx = ApplicationLoader.applicationContext;
        int i = ctx.getPackageManager().getComponentEnabledSetting(icon.getComponentName(ctx));
        return i == PackageManager.COMPONENT_ENABLED_STATE_ENABLED || i == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && icon == LauncherIcon.DEFAULT;
    }

    public static void setIcon(LauncherIcon icon) {
        Context ctx = ApplicationLoader.applicationContext;
        PackageManager pm = ctx.getPackageManager();
        // Enable the replacement before disabling the old launcher entry.
        pm.setComponentEnabledSetting(icon.getComponentName(ctx), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
        for (LauncherIcon i : LauncherIcon.values()) {
            if (i != icon && isEnabled(i)) {
                pm.setComponentEnabledSetting(i.getComponentName(ctx), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
            }
        }
    }

    public enum LauncherIcon {
        DEFAULT("DefaultIcon", android.os.Build.VERSION.SDK_INT >= 26 ? R.drawable.primm_icon_background : R.drawable.icon_background_sa,
                android.os.Build.VERSION.SDK_INT >= 26 ? R.drawable.primm_icon_foreground : R.mipmap.icon_foreground_sa, R.string.PrimmColorPrimmGram),
        PRIMM_GRAPHITE("PrimmGraphiteIcon", R.drawable.primm_graphite_bg, R.drawable.primm_graphite_mark, R.string.PgColorSignature),
        PRIMM_MINT("PrimmMintIcon", R.color.primm_mint_bg, R.drawable.primm_mint_mark, R.string.PrimmIconMint),
        PRIMM_SUN("PrimmSunIcon", R.color.primm_sun_bg, R.drawable.primm_sun_mark, R.string.PrimmIconSun),
        PRIMM_LUNA("PrimmLunaIcon", R.color.primm_luna_bg, R.drawable.primm_luna_mark, R.string.PrimmIconLuna),
        PRIMM_FLASH("PrimmFlashIcon", R.color.primm_flash_bg, R.drawable.primm_flash_mark, R.string.PrimmIconFlash),
        VINTAGE("VintageIcon", R.drawable.icon_6_background_sa, R.mipmap.icon_6_foreground_sa, R.string.AppIconVintage),
        AQUA("AquaIcon", R.drawable.icon_4_background_sa, R.mipmap.icon_foreground_sa, R.string.AppIconAqua),
        PREMIUM("PremiumIcon", R.drawable.icon_3_background_sa, R.mipmap.icon_3_foreground_sa, R.string.AppIconPremium, true),
        TURBO("TurboIcon", R.drawable.icon_5_background_sa, R.mipmap.icon_5_foreground_sa, R.string.AppIconTurbo, true),
        NOX("NoxIcon", R.mipmap.icon_2_background_sa, R.mipmap.icon_foreground_sa, R.string.AppIconNox, true);

        public final String key;
        public final int background;
        public final int foreground;
        public final int title;
        public final boolean premium;

        private ComponentName componentName;

        public ComponentName getComponentName(Context ctx) {
            if (componentName == null) {
                componentName = new ComponentName(ctx.getPackageName(), "org.telegram.messenger." + key);
            }
            return componentName;
        }

        LauncherIcon(String key, int background, int foreground, int title) {
            this(key, background, foreground, title, false);
        }

        LauncherIcon(String key, int background, int foreground, int title, boolean premium) {
            this.key = key;
            this.background = background;
            this.foreground = foreground;
            this.title = title;
            this.premium = premium;
        }
    }
}

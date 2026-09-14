package com.kemi.dualwallpaper;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Delivers theme changes directly to the isolated wallpaper renderer process. */
public final class ThemeChangeReceiver extends BroadcastReceiver {
    private static final String ACTION_THEME_CHANGED = "com.kemi.dualwallpaper.THEME_CHANGED";
    private static final String ACTION_DEBUG_CHANGED = "com.kemi.dualwallpaper.DEBUG_CHANGED";
    private static final String EXTRA_THEME = "theme";
    private static final String EXTRA_DEBUG_ENABLED = "debug_enabled";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        if (ACTION_DEBUG_CHANGED.equals(intent.getAction())) {
            boolean enabled = intent.getBooleanExtra(EXTRA_DEBUG_ENABLED, false);
            context.getSharedPreferences("wallpaper", Context.MODE_PRIVATE).edit()
                    .putBoolean("performance_debug_enabled", enabled).commit();
            DualWallpaperService.applyDebug(enabled);
            return;
        }
        if (!ACTION_THEME_CHANGED.equals(intent.getAction())) return;
        int theme = intent.getIntExtra(EXTRA_THEME, 3);
        theme = ThemeCatalog.normalize(theme);
        context.getSharedPreferences("wallpaper", Context.MODE_PRIVATE).edit()
                .putInt("selected_set", theme)
                .putBoolean("product_default_v120_final", true)
                .commit();
        DualWallpaperService.applyTheme(theme);
    }
}

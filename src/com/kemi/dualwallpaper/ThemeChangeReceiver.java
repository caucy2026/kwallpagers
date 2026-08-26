package com.kemi.dualwallpaper;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Delivers theme changes directly to the isolated wallpaper renderer process. */
public final class ThemeChangeReceiver extends BroadcastReceiver {
    private static final String ACTION_THEME_CHANGED = "com.kemi.dualwallpaper.THEME_CHANGED";
    private static final String EXTRA_THEME = "theme";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !ACTION_THEME_CHANGED.equals(intent.getAction())) {
            return;
        }
        int theme = intent.getIntExtra(EXTRA_THEME, 3);
        if (theme < 1 || theme > 11) theme = 3;
        context.getSharedPreferences("wallpaper", Context.MODE_PRIVATE).edit()
                .putInt("selected_set", theme)
                .putBoolean("product_default_v120_final", true)
                .commit();
        DualWallpaperService.applyTheme(theme);
    }
}

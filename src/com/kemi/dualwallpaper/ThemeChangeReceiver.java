package com.kemi.dualwallpaper;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Delivers theme changes directly to the isolated wallpaper renderer process. */
public final class ThemeChangeReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !SettingsActivity.ACTION_THEME_CHANGED.equals(intent.getAction())) {
            return;
        }
        DualWallpaperService.applyTheme(intent.getIntExtra(SettingsActivity.EXTRA_THEME, 3));
    }
}

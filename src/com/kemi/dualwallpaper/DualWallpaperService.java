package com.kemi.dualwallpaper;

import android.content.SharedPreferences;
import android.service.wallpaper.WallpaperService;
import android.view.Display;
import android.view.Surface;
import android.view.SurfaceHolder;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/** D2 is the upper panel, D0 is the lower panel; each renders 1920x1280. */
public final class DualWallpaperService extends WallpaperService {
    private static final Set<DualEngine> ACTIVE_ENGINES = Collections.synchronizedSet(
        Collections.newSetFromMap(new WeakHashMap<DualEngine,Boolean>()));
    static void applyTheme(int theme) {
        synchronized(ACTIVE_ENGINES) {
            for(DualEngine engine:ACTIVE_ENGINES) engine.applyTheme(theme);
        }
    }
    @Override public Engine onCreateEngine() { return new DualEngine(); }
    private final class DualEngine extends Engine implements SharedPreferences.OnSharedPreferenceChangeListener {
        private SharedPreferences preferences;
        private WallpaperRenderer renderer;
        private int theme=ThemeCatalog.DEFAULT_THEME, width, height;
        @Override public void onCreate(SurfaceHolder holder) {
            super.onCreate(holder); setOffsetNotificationsEnabled(false);
            preferences=getSharedPreferences("wallpaper",MODE_PRIVATE);
            preferences.registerOnSharedPreferenceChangeListener(this);
            theme=ThemeCatalog.normalize(preferences.getInt("selected_set",ThemeCatalog.DEFAULT_THEME));
            ACTIVE_ENGINES.add(this);
        }
        @Override public void onSurfaceCreated(SurfaceHolder holder) {
            super.onSurfaceCreated(holder);
            Display display=getDisplayContext().getDisplay();
            renderer=new WallpaperRenderer(getAssets(),holder.getSurface(),display==null?0:display.getDisplayId());
            width=holder.getSurfaceFrame().width(); height=holder.getSurfaceFrame().height(); update();
        }
        @Override public void onSurfaceChanged(SurfaceHolder holder,int format,int width,int height) {
            super.onSurfaceChanged(holder,format,width,height); this.width=width; this.height=height; update();
        }
        @Override public void onSurfaceRedrawNeeded(SurfaceHolder holder) { update(); }
        @Override public void onVisibilityChanged(boolean visible) {
            super.onVisibilityChanged(visible); update(visible);
        }
        @Override public void onSurfaceDestroyed(SurfaceHolder holder) {
            if(renderer!=null) { renderer.destroy(); renderer=null; }
            super.onSurfaceDestroyed(holder);
        }
        @Override public void onDestroy() {
            if(renderer!=null) { renderer.destroy(); renderer=null; }
            preferences.unregisterOnSharedPreferenceChangeListener(this); ACTIVE_ENGINES.remove(this); super.onDestroy();
        }
        private void applyTheme(int value) { theme=ThemeCatalog.normalize(value); update(); }
        @Override public void onSharedPreferenceChanged(SharedPreferences p,String key) {
            if("selected_set".equals(key)) applyTheme(p.getInt(key,ThemeCatalog.DEFAULT_THEME));
        }
        private void update() { update(isVisible()); }
        private void update(boolean visible) {
            Display display=getDisplayContext().getDisplay();
            int rotation=display==null?Surface.ROTATION_90:display.getRotation();
            if(renderer!=null) renderer.configure(theme,width,height,rotation,visible);
        }
    }
}

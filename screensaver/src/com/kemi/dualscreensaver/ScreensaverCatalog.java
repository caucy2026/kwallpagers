package com.kemi.dualscreensaver;
import android.content.res.AssetManager;
import java.io.InputStream;
/** Separate content IDs: never persisted in or sent to the wallpaper catalog. */
public final class ScreensaverCatalog {
    private ScreensaverCatalog() {}
    public static final int COUNT=3;
    public static final String SERVICE_PACKAGE="com.kemi.dualscreensaver.service";
    public static boolean valid(int id) { return id>=1 && id<=COUNT; }
    public static boolean isVideo(int id) { return valid(id); }
    public static String stem(int id) {
        if(!valid(id)) throw new IllegalArgumentException("content");
        return id==1 ? "silver" : id==2 ? "douyin" : "spring";
    }
    public static boolean complete(AssetManager assets) { for(int id=1;id<=COUNT;id++) if(!available(assets,id)) return false; return true; }
    public static boolean available(AssetManager assets,int id) {
        if(!valid(id)) return false;
        try(InputStream in=assets.open("ready_"+id)) { return in.read()==49; }
        catch(Exception e) { return false; }
    }
}

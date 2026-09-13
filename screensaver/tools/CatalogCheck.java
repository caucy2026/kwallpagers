import com.kemi.dualscreensaver.ScreensaverCatalog;
public final class CatalogCheck {
    public static void main(String[] args) {
        if(ScreensaverCatalog.COUNT!=2) throw new AssertionError("Expected two independent contents");
        for(int id:new int[]{1,2}) if(!ScreensaverCatalog.valid(id)||!ScreensaverCatalog.isVideo(id)) throw new AssertionError("Missing video");
        for(int id:new int[]{Integer.MIN_VALUE,-1,0,3,31,32,33,Integer.MAX_VALUE}) {
            if(ScreensaverCatalog.valid(id)) throw new AssertionError("Wallpaper ID accepted");
            try { ScreensaverCatalog.stem(id); throw new AssertionError("Invalid asset accepted"); }
            catch(IllegalArgumentException expected) {}
        }
        System.out.println("PASS: exactly two independent contents; wallpaper IDs rejected");
    }
}

import com.kemi.dualwallpaper.ThemeCatalog;

/** Run with a desktop JDK to catch truncation of newly added theme IDs. */
public final class CatalogCheck {
    public static void main(String[] args) {
        if (ThemeCatalog.THEME_COUNT != 32 || ThemeCatalog.DEFAULT_THEME != 3)
            throw new AssertionError("Unexpected release catalog/default");
        for (int theme = 1; theme <= 32; theme++) {
            if (ThemeCatalog.normalize(theme) != theme)
                throw new AssertionError("Theme rejected: " + theme);
        }
        for (int invalid : new int[] {Integer.MIN_VALUE, -1, 0, 33, Integer.MAX_VALUE}) {
            if (ThemeCatalog.normalize(invalid) != 3)
                throw new AssertionError("Invalid theme accepted: " + invalid);
        }
        if (!ThemeCatalog.isVideo(31) || !ThemeCatalog.isVideo(32)
                || ThemeCatalog.isVideo(30) || ThemeCatalog.isVideo(33))
            throw new AssertionError("Video theme classification failed");
        System.out.println("PASS: all 32 IDs accepted; invalid IDs fall back to 3");
    }
}

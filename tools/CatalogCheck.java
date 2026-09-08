import com.kemi.dualwallpaper.ThemeCatalog;

/** Run with a desktop JDK to catch truncation of newly added theme IDs. */
public final class CatalogCheck {
    public static void main(String[] args) {
        if (ThemeCatalog.THEME_COUNT != 30 || ThemeCatalog.DEFAULT_THEME != 3)
            throw new AssertionError("Unexpected release catalog/default");
        for (int theme = 1; theme <= 30; theme++) {
            if (ThemeCatalog.normalize(theme) != theme)
                throw new AssertionError("Theme rejected: " + theme);
        }
        for (int invalid : new int[] {Integer.MIN_VALUE, -1, 0, 31, Integer.MAX_VALUE}) {
            if (ThemeCatalog.normalize(invalid) != 3)
                throw new AssertionError("Invalid theme accepted: " + invalid);
        }
        System.out.println("PASS: all 30 IDs accepted; invalid IDs fall back to 3");
    }
}

package com.kemi.dualwallpaper;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.WallpaperInfo;
import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public final class SettingsActivity extends Activity {
    static final String ACTION_THEME_CHANGED = "com.kemi.dualwallpaper.THEME_CHANGED";
    static final String ACTION_DEBUG_CHANGED = "com.kemi.dualwallpaper.DEBUG_CHANGED";
    static final String EXTRA_THEME = "theme";
    static final String EXTRA_DEBUG_ENABLED = "debug_enabled";
    private static final String SERVICE_PACKAGE = "com.kemi.dualwallpaper.service";
    private static final String SERVICE_CLASS =
            "com.kemi.dualwallpaper.DualWallpaperService";
    private static final String SERVICE_RECEIVER_CLASS =
            "com.kemi.dualwallpaper.ThemeChangeReceiver";
    private static final int THEME_COUNT = ThemeCatalog.THEME_COUNT;
    private static final int DEFAULT_THEME = ThemeCatalog.DEFAULT_THEME;
    private static final String PRODUCT_DEFAULT_KEY = "product_default_v120_final";
    private static final String DEBUG_ENABLED_KEY = "performance_debug_enabled";
    private String[] titles;

    private final List<Bitmap> previewBitmaps = new ArrayList<>();
    private final LinearLayout[] cards = new LinearLayout[THEME_COUNT];
    private TextView currentTheme;
    private ScrollView page;
    private boolean debugEnabled;
    private int selectedSet = DEFAULT_THEME;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        titles = completeThemeTitles(getResources().getStringArray(resourceId("theme_titles", "array")));
        final SharedPreferences preferences = getSharedPreferences("wallpaper", MODE_PRIVATE);
        if (!preferences.contains("selected_set")) {
            preferences.edit().putInt("selected_set", DEFAULT_THEME)
                    .putBoolean(PRODUCT_DEFAULT_KEY, true).apply();
        }
        selectedSet = preferences.getInt("selected_set", DEFAULT_THEME);
        debugEnabled = preferences.getBoolean(DEBUG_ENABLED_KEY, false);
        if (selectedSet < 1 || selectedSet > THEME_COUNT) selectedSet = DEFAULT_THEME;

        page = new ScrollView(this);
        page.setFillViewport(true);
        page.setVerticalScrollBarEnabled(false);
        page.setOverScrollMode(View.OVER_SCROLL_NEVER);
        page.setBackgroundColor(Color.rgb(245, 245, 247));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(42), dp(26), dp(42), dp(24));
        page.addView(root, new ScrollView.LayoutParams(-1, -2));

        TextView brand = text("KEMI S1", 11, Color.rgb(110, 110, 115), true);
        brand.setLetterSpacing(0.14f);
        LinearLayout topBar = new LinearLayout(this);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout headerLeft = new LinearLayout(this);
        headerLeft.setOrientation(LinearLayout.VERTICAL);
        headerLeft.addView(brand);
        topBar.addView(headerLeft, new LinearLayout.LayoutParams(0, -2, 1));

        Button settings = headerButton(localText("设置", "Settings"));
        settings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { showSettings(preferences); }
        });
        LinearLayout.LayoutParams settingsParams = new LinearLayout.LayoutParams(-2, -2);
        settingsParams.rightMargin = dp(10);
        topBar.addView(settings, settingsParams);
        Button exit = new Button(this);
        exit.setText(localized("exit_button"));
        exit.setAllCaps(false);
        exit.setTextSize(14);
        exit.setTextColor(Color.rgb(0, 113, 227));
        exit.setMinWidth(dp(88));
        exit.setMinimumWidth(dp(88));
        exit.setMinHeight(dp(48));
        exit.setMinimumHeight(dp(48));
        exit.setPadding(dp(18), dp(8), dp(18), dp(8));
        exit.setBackground(new RippleDrawable(ColorStateList.valueOf(0x220071E3),
                roundRect(Color.rgb(232, 243, 255), 14, 1, Color.rgb(204, 224, 245)), null));
        exit.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                // Close only this task; Android continues hosting the separate wallpaper package.
                finishAndRemoveTask();
            }
        });
        topBar.addView(exit, new LinearLayout.LayoutParams(-2, -2));
        root.addView(topBar);
        TextView title = text(localized("page_title"), 34, Color.rgb(29, 29, 31), true);
        title.setPadding(0, dp(8), 0, dp(5));
        root.addView(title);
        root.addView(text(localized("page_subtitle"), 15,
                Color.rgb(110, 110, 115), false));

        LinearLayout sectionHeader = new LinearLayout(this);
        sectionHeader.setOrientation(LinearLayout.VERTICAL);
        sectionHeader.setGravity(Gravity.START);
        sectionHeader.setPadding(0, dp(22), 0, dp(11));
        sectionHeader.addView(text(getString(resourceId("theme_count", "string"), THEME_COUNT), 19, Color.rgb(29, 29, 31), true),
                new LinearLayout.LayoutParams(-1, -2));
        currentTheme = text("", 16, Color.rgb(0, 113, 227), true);
        sectionHeader.addView(currentTheme);
        root.addView(sectionHeader);

        HorizontalScrollView carousel = new HorizontalScrollView(this);
        // Keep theme IDs in the same order while localizing text direction.
        carousel.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        carousel.setHorizontalScrollBarEnabled(false);
        carousel.setClipToPadding(false);
        carousel.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout track = new LinearLayout(this);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setPadding(dp(2), dp(2), dp(18), dp(2));
        carousel.addView(track);
        for (int i = 1; i <= THEME_COUNT; i++) {
            final int theme = i;
            LinearLayout card = buildCard(theme);
            cards[i - 1] = card;
            card.setContentDescription(titles[theme - 1]);
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) { applyThemeImmediately(theme); }
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(204), -2);
            params.setMargins(0, 0, dp(14), 0);
            track.addView(card, params);
        }
        root.addView(carousel, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout divider = new LinearLayout(this);
        divider.setBackgroundColor(Color.rgb(218, 218, 222));
        root.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));
        TextView footer = text(localized("footer"), 12,
                Color.rgb(134, 134, 139), false);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(14), 0, 0);
        root.addView(footer);

        setContentView(page);
        updateSelectionUi(selectedSet);
        final int initialOffset = Math.max(0, selectedSet - 2) * dp(218);
        carousel.post(new Runnable() {
            @Override public void run() { carousel.scrollTo(initialOffset, 0); }
        });
    }

    private Button headerButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTextColor(Color.rgb(0, 113, 227));
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        button.setPadding(dp(18), dp(8), dp(18), dp(8));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x220071E3),
                roundRect(Color.rgb(232, 243, 255), 14, 1, Color.rgb(204, 224, 245)), null));
        return button;
    }

    private void showSettings(final SharedPreferences preferences) {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(8), dp(24), dp(4));
        final Switch toggle = new Switch(this);
        toggle.setText(localText("性能调试", "Performance debug"));
        toggle.setTextSize(17);
        toggle.setChecked(debugEnabled);
        content.addView(toggle, new LinearLayout.LayoutParams(-1, dp(56)));
        TextView note = text(localText(
                "默认关闭。开启后，性能信息显示在桌面壁纸左上角；点击信息卡可展开详情。",
                "Off by default. When enabled, performance data appears at the top-left of the desktop wallpaper. Tap the card for details."),
                13, Color.rgb(110, 110, 115), false);
        content.addView(note);
        toggle.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton button, boolean checked) {
                debugEnabled = checked;
                preferences.edit().putBoolean(DEBUG_ENABLED_KEY, checked).apply();
                sendBroadcast(new Intent(ACTION_DEBUG_CHANGED)
                        .setComponent(new ComponentName(SERVICE_PACKAGE, SERVICE_RECEIVER_CLASS))
                        .putExtra(EXTRA_DEBUG_ENABLED, checked));
            }
        });
        new AlertDialog.Builder(this)
                .setTitle(localText("设置", "Settings"))
                .setView(content)
                .setPositiveButton(localText("完成", "Done"), null)
                .show();
    }

    private String localText(String chinese, String english) {
        String language = getResources().getConfiguration().locale.getLanguage();
        return "zh".equals(language) ? chinese : english;
    }

    private String[] completeThemeTitles(String[] localizedTitles) {
        if (localizedTitles.length >= THEME_COUNT) return localizedTitles;
        String[] complete = new String[THEME_COUNT];
        System.arraycopy(localizedTitles, 0, complete, 0, localizedTitles.length);
        String language = getResources().getConfiguration().locale.getLanguage();
        String country = getResources().getConfiguration().locale.getCountry();
        for (int i = localizedTitles.length; i < THEME_COUNT; i++) {
            if (i == 32 && "zh".equals(language)) {
                complete[i] = ("TW".equals(country) || "HK".equals(country))
                        ? "白衣人像 · 動態壁紙" : "白衣人像 · 动态壁纸";
            } else if (i == 32) {
                complete[i] = "White Portrait · Video";
            } else {
                complete[i] = ThemeCatalog.TITLES[i];
            }
        }
        return complete;
    }

    private LinearLayout buildCard(int theme) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(8), dp(8), dp(8), dp(12));
        card.setBackground(cardBackground(theme == selectedSet));
        ImageView preview = new ImageView(this);
        preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        preview.setClipToOutline(true);
        preview.setBackground(roundRect(Color.rgb(229, 229, 234), 16, 0, Color.TRANSPARENT));
        preview.setImageBitmap(loadPreview(theme));
        card.addView(preview, new LinearLayout.LayoutParams(-1, dp(250)));

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(6), dp(10), dp(6), 0);
        row.addView(text(titles[theme - 1], theme > 11 ? 13 : 15, Color.rgb(29, 29, 31), true),
                new LinearLayout.LayoutParams(0, -2, 1));
        if (theme == DEFAULT_THEME) {
            TextView badge = text(localized("default_badge"), 10, Color.rgb(0, 113, 227), true);
            badge.setPadding(dp(7), dp(3), dp(7), dp(3));
            badge.setBackground(roundRect(Color.rgb(232, 243, 255), 10, 0, Color.TRANSPARENT));
            row.addView(badge);
        }
        card.addView(row);
        return card;
    }

    private void applyThemeImmediately(int theme) {
        selectedSet = theme;
        getSharedPreferences("wallpaper", MODE_PRIVATE).edit()
                .putInt("selected_set", theme).putBoolean(PRODUCT_DEFAULT_KEY, true).commit();
        updateSelectionUi(theme);
        sendBroadcast(new Intent(ACTION_THEME_CHANGED)
                .setComponent(new ComponentName(SERVICE_PACKAGE, SERVICE_RECEIVER_CLASS))
                .putExtra(EXTRA_THEME, theme));

        WallpaperManager manager = WallpaperManager.getInstance(this);
        ComponentName component = new ComponentName(SERVICE_PACKAGE, SERVICE_CLASS);
        WallpaperInfo current = manager.getWallpaperInfo();
        if (current != null && component.equals(current.getComponent())) {
            return;
        }
        try {
            Method method = WallpaperManager.class.getDeclaredMethod(
                    "setWallpaperComponent", ComponentName.class);
            method.setAccessible(true);
            method.invoke(manager, component);
        } catch (Exception error) {
            Intent intent = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
            intent.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component);
            startActivity(intent);
        }
    }

    private void updateSelectionUi(int theme) {
        for (int i = 0; i < cards.length; i++) {
            if (cards[i] != null) cards[i].setBackground(cardBackground(i + 1 == theme));
        }
        currentTheme.setText(titles[theme - 1]);
    }

    private Bitmap loadPreview(int set) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inPreferredConfig = Bitmap.Config.RGB_565;
        options.inDither = true;
        try (InputStream input = getAssets().open("preview_set" + set + ".jpg")) {
            Bitmap preview = BitmapFactory.decodeStream(input, null, options);
            if (preview != null) previewBitmaps.add(preview);
            return preview;
        } catch (IOException ignored) { return null; }
    }

    private TextView text(String value, float size, int color, boolean medium) {
        TextView view = new TextView(this);
        view.setLayoutDirection(View.LAYOUT_DIRECTION_LOCALE);
        view.setTextDirection(View.TEXT_DIRECTION_LOCALE);
        view.setGravity(Gravity.START);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create(medium ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return view;
    }

    private GradientDrawable cardBackground(boolean selected) {
        return roundRect(Color.WHITE, 20, selected ? 3 : 1,
                selected ? Color.rgb(0, 113, 227) : Color.rgb(224, 224, 228));
    }

    private GradientDrawable roundRect(int color, int radiusDp, int strokeDp, int strokeColor) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) drawable.setStroke(dp(strokeDp), strokeColor);
        return drawable;
    }

    @Override protected void onDestroy() {
        for (Bitmap bitmap : previewBitmaps) {
            if (bitmap != null && !bitmap.isRecycled()) bitmap.recycle();
        }
        previewBitmaps.clear();
        super.onDestroy();
    }

    private int resourceId(String name, String type) {
        int id = getResources().getIdentifier(name, type, getPackageName());
        if (id == 0) throw new IllegalStateException("Missing resource: " + name);
        return id;
    }

    private String localized(String name) {
        return getString(resourceId(name, "string"));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}

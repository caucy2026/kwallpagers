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
import android.view.ViewTreeObserver;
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
    static final String EXTRA_THEME = "theme";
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
    private TextView debugSummary;
    private ScrollView page;
    private PerformanceSampler performanceSampler;
    private boolean debugEnabled;
    private boolean debugSamplePosted;
    private ViewTreeObserver.OnDrawListener debugDrawListener;
    private int selectedSet = DEFAULT_THEME;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        titles = getResources().getStringArray(resourceId("theme_titles", "array"));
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
        debugSummary = text("", 12, Color.WHITE, true);
        debugSummary.setPadding(dp(10), dp(6), dp(10), dp(6));
        debugSummary.setBackground(roundRect(Color.rgb(35, 38, 44), 10, 0, Color.TRANSPARENT));
        debugSummary.setVisibility(debugEnabled ? View.VISIBLE : View.GONE);
        debugSummary.setContentDescription(localText("性能详情", "Performance details"));
        debugSummary.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { showPerformanceDetails(); }
        });
        LinearLayout.LayoutParams debugParams = new LinearLayout.LayoutParams(-2, -2);
        debugParams.topMargin = dp(6);
        headerLeft.addView(debugSummary, debugParams);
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
        installDrawIntegratedSampler();
        if (debugEnabled) enableDebugDisplay();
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
                "默认关闭。开启后仅随界面现有绘制采样，不启动定时刷新。",
                "Off by default. Sampling follows existing UI draws without a refresh timer."),
                13, Color.rgb(110, 110, 115), false);
        content.addView(note);
        toggle.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton button, boolean checked) {
                debugEnabled = checked;
                preferences.edit().putBoolean(DEBUG_ENABLED_KEY, checked).apply();
                if (checked) enableDebugDisplay(); else disableDebugDisplay();
            }
        });
        new AlertDialog.Builder(this)
                .setTitle(localText("设置", "Settings"))
                .setView(content)
                .setPositiveButton(localText("完成", "Done"), null)
                .show();
    }

    private void installDrawIntegratedSampler() {
        debugDrawListener = new ViewTreeObserver.OnDrawListener() {
            @Override public void onDraw() {
                if (!debugEnabled || debugSamplePosted) return;
                debugSamplePosted = true;
                debugSummary.post(new Runnable() {
                    @Override public void run() {
                        debugSamplePosted = false;
                        if (!debugEnabled || performanceSampler == null) return;
                        updateDebugSummary(performanceSampler.sampleFromExistingDraw());
                    }
                });
            }
        };
        page.getViewTreeObserver().addOnDrawListener(debugDrawListener);
    }

    private void enableDebugDisplay() {
        if (performanceSampler == null) performanceSampler = new PerformanceSampler(this);
        debugSummary.setText(localText("正在采样…", "Sampling…"));
        debugSummary.setVisibility(View.VISIBLE);
        updateDebugSummary(performanceSampler.sampleNow());
    }

    private void disableDebugDisplay() {
        performanceSampler = null;
        debugSummary.setText("");
        debugSummary.setVisibility(View.GONE);
    }

    private void updateDebugSummary(PerformanceSampler.Sample sample) {
        if (sample == null) return;
        long usedKb = Math.max(0L, sample.totalMemoryKb - sample.availableMemoryKb);
        StringBuilder value = new StringBuilder();
        value.append("CPU ").append(PerformanceSampler.percent(sample.totalCpuPercent))
                .append("   MEM ").append(PerformanceSampler.gib(usedKb))
                .append("/").append(PerformanceSampler.gib(sample.totalMemoryKb)).append('\n');
        for (int i = 0; i < sample.coreCpuPercent.length; i++) {
            if (i == 4) value.append('\n');
            else if (i > 0) value.append("   ");
            value.append(i).append(' ').append(PerformanceSampler.percent(sample.coreCpuPercent[i]));
        }
        String next = value.toString();
        if (!next.contentEquals(debugSummary.getText())) debugSummary.setText(next);
    }

    private void showPerformanceDetails() {
        if (!debugEnabled || performanceSampler == null) return;
        PerformanceSampler.Sample sample = performanceSampler.sampleNow();
        updateDebugSummary(sample);
        long usedKb = Math.max(0L, sample.totalMemoryKb - sample.availableMemoryKb);
        StringBuilder details = new StringBuilder();
        details.append(localText("系统 CPU：", "System CPU: "))
                .append(PerformanceSampler.percent(sample.totalCpuPercent)).append('\n');
        details.append(localText("界面进程 CPU：", "UI process CPU: "))
                .append(PerformanceSampler.percent(sample.appCpuPercent)).append("\n\n");
        for (int i = 0; i < sample.coreCpuPercent.length; i++) {
            details.append("CPU").append(i).append("  ")
                    .append(PerformanceSampler.percent(sample.coreCpuPercent[i]));
            details.append(i % 2 == 0 ? "        " : "\n");
        }
        details.append('\n').append(localText("系统内存：", "System memory: "))
                .append(PerformanceSampler.gib(usedKb)).append(" / ")
                .append(PerformanceSampler.gib(sample.totalMemoryKb)).append('\n');
        details.append(localText("可用内存：", "Available: "))
                .append(PerformanceSampler.gib(sample.availableMemoryKb)).append('\n');
        details.append(localText("应用 PSS：", "App PSS: ")).append(sample.appPssKb).append(" KB\n");
        details.append(localText("应用 RSS：", "App RSS: ")).append(sample.appRssKb).append(" KB\n");
        details.append("Java Heap: ").append(sample.javaHeapKb).append(" KB\n");
        details.append("Native Heap: ").append(sample.nativeHeapKb).append(" KB\n\n");
        details.append(localText("采样间隔：", "Sample interval: "))
                .append(sample.sampleIntervalMs).append(" ms");
        new AlertDialog.Builder(this)
                .setTitle(localText("性能详情", "Performance details"))
                .setMessage(details.toString())
                .setPositiveButton(localText("关闭", "Close"), null)
                .show();
    }

    private String localText(String chinese, String english) {
        String language = getResources().getConfiguration().locale.getLanguage();
        return "zh".equals(language) ? chinese : english;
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
        if (page != null && debugDrawListener != null && page.getViewTreeObserver().isAlive()) {
            page.getViewTreeObserver().removeOnDrawListener(debugDrawListener);
        }
        performanceSampler = null;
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

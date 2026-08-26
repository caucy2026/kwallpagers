package com.kemi.dualwallpaper;

import android.app.Activity;
import android.app.WallpaperInfo;
import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public final class SettingsActivity extends Activity {
    private static final int THEME_COUNT = 11;
    private static final int DEFAULT_THEME = 3;
    private static final String PRODUCT_DEFAULT_KEY = "product_default_v120_final";

    private static final String[] TITLES = {
            "芯片地平线", "神经流动", "两种智慧", "NPU 地球", "云山金阙",
            "城市晨光", "量子脉冲", "黑金星河", "机械核心", "留白秩序", "深海生境"
    };
    private static final String[] STORIES = {
            "从硅基秩序，走向智能远方", "让人与 AI 的灵感彼此抵达",
            "理性与创造，共享同一个世界", "本地智能，连接全球视野",
            "东方意境，在双屏之间舒展", "把城市的光，带进每一次开启",
            "速度、能量与未来感同时发生", "克制的黑，点亮从容的金",
            "精密结构，回应工匠精神", "少即是多，让内容成为主角",
            "科技与自然，在深海重新相遇"
    };

    private final List<Bitmap> previewBitmaps = new ArrayList<>();
    private final LinearLayout[] cards = new LinearLayout[THEME_COUNT];
    private TextView currentTheme;
    private int selectedSet = DEFAULT_THEME;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        SharedPreferences preferences = getSharedPreferences("wallpaper", MODE_PRIVATE);
        if (!preferences.getBoolean(PRODUCT_DEFAULT_KEY, false)) {
            preferences.edit().putInt("selected_set", DEFAULT_THEME)
                    .putBoolean(PRODUCT_DEFAULT_KEY, true).apply();
        }
        selectedSet = preferences.getInt("selected_set", DEFAULT_THEME);
        if (selectedSet < 1 || selectedSet > THEME_COUNT) selectedSet = DEFAULT_THEME;

        ScrollView page = new ScrollView(this);
        page.setFillViewport(true);
        page.setVerticalScrollBarEnabled(false);
        page.setOverScrollMode(View.OVER_SCROLL_NEVER);
        page.setBackgroundColor(Color.rgb(245, 245, 247));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(42), dp(26), dp(42), dp(24));
        page.addView(root, new ScrollView.LayoutParams(-1, -2));

        TextView brand = text("KEMI S1  ·  WALLPAPER", 11, Color.rgb(110, 110, 115), true);
        brand.setLetterSpacing(0.14f);
        root.addView(brand);
        TextView title = text("两块屏幕，两种风景。", 34, Color.rgb(29, 29, 31), true);
        title.setPadding(0, dp(8), 0, dp(5));
        root.addView(title);
        root.addView(text("轻点即刻呈现。每套主题，都为 KEMI S1 双屏独立构图。", 15,
                Color.rgb(110, 110, 115), false));

        LinearLayout sectionHeader = new LinearLayout(this);
        sectionHeader.setGravity(Gravity.CENTER_VERTICAL);
        sectionHeader.setPadding(0, dp(22), 0, dp(11));
        sectionHeader.addView(text("精选主题", 19, Color.rgb(29, 29, 31), true),
                new LinearLayout.LayoutParams(0, -2, 1));
        currentTheme = text("", 16, Color.rgb(0, 113, 227), true);
        sectionHeader.addView(currentTheme);
        root.addView(sectionHeader);

        HorizontalScrollView carousel = new HorizontalScrollView(this);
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
            card.setContentDescription(TITLES[theme - 1]);
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) { applyThemeImmediately(theme); }
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(204), -2);
            params.setMargins(0, 0, dp(14), 0);
            track.addView(card, params);
        }
        root.addView(carousel, new LinearLayout.LayoutParams(-1, -2));

        TextView hint = text("左右滑动浏览 · 轻点主题立即同步到两块屏幕", 13,
                Color.rgb(110, 110, 115), false);
        hint.setPadding(0, dp(12), 0, dp(15));
        root.addView(hint);
        LinearLayout divider = new LinearLayout(this);
        divider.setBackgroundColor(Color.rgb(218, 218, 222));
        root.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));
        TextView footer = text("静态渲染  ·  无广告  ·  无网络权限  ·  低资源占用", 12,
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
        row.addView(text(TITLES[theme - 1], 15, Color.rgb(29, 29, 31), true),
                new LinearLayout.LayoutParams(0, -2, 1));
        if (theme == DEFAULT_THEME) {
            TextView badge = text("默认", 10, Color.rgb(0, 113, 227), true);
            badge.setPadding(dp(7), dp(3), dp(7), dp(3));
            badge.setBackground(roundRect(Color.rgb(232, 243, 255), 10, 0, Color.TRANSPARENT));
            row.addView(badge);
        }
        card.addView(row);
        TextView story = text(STORIES[theme - 1], 12, Color.rgb(110, 110, 115), false);
        story.setPadding(dp(6), dp(4), dp(6), 0);
        story.setMaxLines(1);
        card.addView(story);
        return card;
    }

    private void applyThemeImmediately(int theme) {
        selectedSet = theme;
        getSharedPreferences("wallpaper", MODE_PRIVATE).edit()
                .putInt("selected_set", theme).putBoolean(PRODUCT_DEFAULT_KEY, true).apply();
        updateSelectionUi(theme);

        WallpaperManager manager = WallpaperManager.getInstance(this);
        ComponentName component = new ComponentName(this, DualWallpaperService.class);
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
        currentTheme.setText(TITLES[theme - 1]);
    }

    private Bitmap loadPreview(int set) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 4;
        options.inPreferredConfig = Bitmap.Config.RGB_565;
        options.inDither = true;
        try (InputStream upperInput = getAssets().open("set" + set + "_d2.png");
             InputStream lowerInput = getAssets().open("set" + set + "_d0.png")) {
            Bitmap upper = BitmapFactory.decodeStream(upperInput, null, options);
            Bitmap lower = BitmapFactory.decodeStream(lowerInput, null, options);
            if (upper == null || lower == null) return null;
            Bitmap combined = Bitmap.createBitmap(360, 480, Bitmap.Config.RGB_565);
            Canvas canvas = new Canvas(combined);
            canvas.drawBitmap(upper, new Rect(0, 0, upper.getWidth(), upper.getHeight()),
                    new Rect(0, 0, 360, 240), null);
            canvas.drawBitmap(lower, new Rect(0, 0, lower.getWidth(), lower.getHeight()),
                    new Rect(0, 240, 360, 480), null);
            upper.recycle();
            lower.recycle();
            previewBitmaps.add(combined);
            return combined;
        } catch (IOException ignored) { return null; }
    }

    private TextView text(String value, float size, int color, boolean medium) {
        TextView view = new TextView(this);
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

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}

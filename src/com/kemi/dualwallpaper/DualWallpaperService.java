package com.kemi.dualwallpaper;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.content.SharedPreferences;
import android.service.wallpaper.WallpaperService;
import android.view.Display;
import android.view.Surface;
import android.view.SurfaceHolder;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Draws a different pixel-addressed 1920x1280 asset on each physical display.
 * Display 2 is the upper panel; Display 0 is the lower panel.
 */
public final class DualWallpaperService extends WallpaperService {
    private static final Set<DualEngine> ACTIVE_ENGINES = Collections.synchronizedSet(
            Collections.newSetFromMap(new WeakHashMap<DualEngine, Boolean>()));

    static void applyTheme(int theme) {
        int safeTheme = theme < 1 || theme > 11 ? 3 : theme;
        synchronized (ACTIVE_ENGINES) {
            for (DualEngine engine : ACTIVE_ENGINES) {
                engine.applyTheme(safeTheme);
            }
        }
    }

    @Override
    public Engine onCreateEngine() {
        return new DualEngine();
    }

    private final class DualEngine extends Engine implements SharedPreferences.OnSharedPreferenceChangeListener {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private SharedPreferences preferences;
        private String assetName;

        @Override
        public void onCreate(SurfaceHolder holder) {
            super.onCreate(holder);
            // The artwork is static and centered. Disabling offset callbacks avoids
            // redraws while the launcher scrolls between pages.
            setOffsetNotificationsEnabled(false);
            preferences = getSharedPreferences("wallpaper", MODE_PRIVATE);
            preferences.registerOnSharedPreferenceChangeListener(this);
            updateAssetForDisplay();
            ACTIVE_ENGINES.add(this);
        }

        @Override
        public void onSurfaceCreated(SurfaceHolder holder) {
            super.onSurfaceCreated(holder);
            drawFrame(holder);
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            drawFrame(holder);
        }

        @Override
        public void onSurfaceRedrawNeeded(SurfaceHolder holder) {
            drawFrame(holder);
        }

        @Override
        public void onDestroy() {
            if (preferences != null) {
                preferences.unregisterOnSharedPreferenceChangeListener(this);
            }
            ACTIVE_ENGINES.remove(this);
            super.onDestroy();
        }

        private void updateAssetForDisplay() {
            Display display = getDisplayContext().getDisplay();
            int displayId = display == null ? Display.DEFAULT_DISPLAY : display.getDisplayId();
            if (preferences != null && !preferences.getBoolean("product_default_v120_final", false)) {
                preferences.edit().putInt("selected_set", 3)
                        .putBoolean("product_default_v120_final", true).apply();
            }
            int selectedSet = preferences == null ? 3 : preferences.getInt("selected_set", 3);
            if (selectedSet < 1 || selectedSet > 11) {
                selectedSet = 3;
            }
            assetName = "set" + selectedSet + (displayId == 2 ? "_d2.png" : "_d0.png");
        }

        private void applyTheme(int theme) {
            Display display = getDisplayContext().getDisplay();
            int displayId = display == null ? Display.DEFAULT_DISPLAY : display.getDisplayId();
            assetName = "set" + theme + (displayId == 2 ? "_d2.png" : "_d0.png");
            drawFrame(getSurfaceHolder());
        }

        @Override
        public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
            if ("selected_set".equals(key)) {
                updateAssetForDisplay();
                drawFrame(getSurfaceHolder());
            }
        }

        private void drawFrame(SurfaceHolder holder) {
            if (assetName == null) {
                return;
            }
            Bitmap bitmap = null;
            Canvas canvas = null;
            try (InputStream input = getAssets().open(assetName)) {
                BitmapFactory.Options options = new BitmapFactory.Options();
                // Source PNG preserves fine gradients. RGB_565 halves the temporary
                // decode allocation, and the bitmap is released immediately after
                // its pixels are posted to the static wallpaper surface.
                options.inPreferredConfig = Bitmap.Config.RGB_565;
                options.inDither = true;
                bitmap = BitmapFactory.decodeStream(input, null, options);
                if (bitmap == null) {
                    return;
                }
                canvas = holder.lockCanvas();
                if (canvas == null) {
                    return;
                }
                canvas.drawColor(Color.BLACK);

                drawResponsive(canvas, bitmap);
            } catch (IOException error) {
                throw new IllegalStateException("Unable to load " + assetName, error);
            } finally {
                if (canvas != null) {
                    holder.unlockCanvasAndPost(canvas);
                }
                if (bitmap != null) {
                    bitmap.recycle();
                }
            }
        }

        private void drawResponsive(Canvas canvas, Bitmap bitmap) {
            int canvasWidth = canvas.getWidth();
            int canvasHeight = canvas.getHeight();
            boolean canvasPortrait = canvasHeight > canvasWidth;
            boolean bitmapPortrait = bitmap.getHeight() > bitmap.getWidth();

            if (canvasPortrait != bitmapPortrait) {
                Display display = getDisplayContext().getDisplay();
                int rotation = display == null ? Surface.ROTATION_90 : display.getRotation();
                float degrees = rotation == Surface.ROTATION_270 ? -90f : 90f;
                float scale = Math.min(
                        (float) canvasHeight / bitmap.getWidth(),
                        (float) canvasWidth / bitmap.getHeight());
                float width = bitmap.getWidth() * scale;
                float height = bitmap.getHeight() * scale;

                int saveCount = canvas.save();
                canvas.translate(canvasWidth / 2f, canvasHeight / 2f);
                canvas.rotate(degrees);
                canvas.drawBitmap(bitmap, null,
                        new RectF(-width / 2f, -height / 2f, width / 2f, height / 2f),
                        paint);
                canvas.restoreToCount(saveCount);
                return;
            }

            float scale = Math.min(
                    (float) canvasWidth / bitmap.getWidth(),
                    (float) canvasHeight / bitmap.getHeight());
            float width = bitmap.getWidth() * scale;
            float height = bitmap.getHeight() * scale;
            float left = (canvasWidth - width) / 2f;
            float top = (canvasHeight - height) / 2f;
            canvas.drawBitmap(bitmap, null,
                    new RectF(left, top, left + width, top + height), paint);
        }
    }
}

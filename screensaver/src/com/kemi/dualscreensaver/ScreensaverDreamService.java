package com.kemi.dualscreensaver;
import android.app.Presentation;
import android.content.Context;
import android.hardware.display.DisplayManager;
import android.os.Bundle;
import android.service.dreams.DreamService;
import android.util.Log;
import android.view.Display;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

/** Android hosts this screen saver independently of the selector and wallpaper. */
public final class ScreensaverDreamService extends DreamService
        implements DisplayManager.DisplayListener {
    private static final String TAG="KemiScreensaver";
    private Panel lower,upper;
    private Presentation presentation;
    private DisplayManager displays;
    private boolean running,cleanupStarted;
    private long session;
    private final java.util.concurrent.atomic.AtomicBoolean exitRequested=new java.util.concurrent.atomic.AtomicBoolean();
    static void immersive(Window window) {
        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }
    @Override public void onAttachedToWindow() {
        super.onAttachedToWindow();
        cleanupStarted=false; exitRequested.set(false);
        setInteractive(false); setFullscreen(true); setScreenBright(true);
        if(!ScreensaverCatalog.complete(getAssets())) { Log.e(TAG,"Both playlist videos are required"); finish(); return; }
        session=ScreensaverRenderer.beginSession(getAssets());
        lower=new Panel(this,0); setContentView(lower); immersive(getWindow());
    }
    @Override public void onDreamingStarted() {
        super.onDreamingStarted();
        if(lower==null) { finish(); return; }
        running=true; lower.post(this::startPanels);
    }
    private void startPanels() {
        if(!running || presentation!=null) return;
        displays=(DisplayManager)getSystemService(DISPLAY_SERVICE);
        Display display=displays.getDisplay(2);
        Display main=lower.getDisplay();
        if(display==null || main==null || main.getDisplayId()!=0) {
            Log.e(TAG,"Expected S1 displays D0 and D2 unavailable"); finish(); return;
        }
        running=true;
        displays.registerDisplayListener(this,null);
        presentation=new Presentation(this,display,android.R.style.Theme_Material_NoActionBar_Fullscreen) {
            @Override protected void onCreate(Bundle state) {
                super.onCreate(state); upper=new Panel(getContext(),2); setContentView(upper); immersive(getWindow());
            }
            @Override public boolean dispatchTouchEvent(MotionEvent event) {
                if(event.getActionMasked()==MotionEvent.ACTION_DOWN) requestExit("D2-touch");
                return true;
            }
            @Override public boolean dispatchKeyEvent(KeyEvent event) {
                if(event.getAction()==KeyEvent.ACTION_DOWN) requestExit("D2-key");
                return true;
            }
        };
        try { presentation.show(); lower.refresh(); Log.i(TAG,"Dream started session="+session+" with one shared randomized playlist D2 D0"); }
        catch(WindowManager.InvalidDisplayException | WindowManager.BadTokenException e) {
            Log.e(TAG,"Secondary display unavailable",e); finish();
        }
    }
    @Override public void onDisplayAdded(int id) {}
    @Override public void onDisplayChanged(int id) {
        if(lower!=null) lower.refresh(); if(upper!=null) upper.refresh();
    }
    @Override public void onDisplayRemoved(int id) { if(id==0 || id==2) finish(); }
    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if(event.getActionMasked()==MotionEvent.ACTION_DOWN) requestExit("D0-touch");
        return true;
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if(event.getAction()==KeyEvent.ACTION_DOWN) requestExit("D0-key");
        return true;
    }
    private void requestExit(String source) {
        if(!exitRequested.compareAndSet(false,true)) return;
        Log.i(TAG,"Exit requested session="+session+" source="+source+" targets=D2 D0");
        stopPanels();
        finish();
    }
    private void stopPanels() {
        if(cleanupStarted) return;
        cleanupStarted=true; running=false;
        long start=android.os.SystemClock.elapsedRealtime();
        if(displays!=null) displays.unregisterDisplayListener(this);
        boolean released=ScreensaverRenderer.endSession();
        if(lower!=null) lower.release();
        if(upper!=null) upper.release();
        if(presentation!=null) { presentation.dismiss(); presentation=null; }
        Log.i(TAG,"Cleanup complete session="+session+" targets=D2 D0 decoderReleased="+released
            +" elapsedMs="+(android.os.SystemClock.elapsedRealtime()-start));
    }
    @Override public void onDreamingStopped() { stopPanels(); super.onDreamingStopped(); }
    @Override public void onDetachedFromWindow() { stopPanels(); lower=null; upper=null; super.onDetachedFromWindow(); }
    @Override public void onDestroy() { stopPanels(); super.onDestroy(); }
    private final class Panel extends SurfaceView implements SurfaceHolder.Callback {
        final int displayId;
        ScreensaverRenderer renderer;
        int width,height;
        Panel(Context context,int id) { super(context); displayId=id; getHolder().addCallback(this); }
        @Override public void surfaceCreated(SurfaceHolder holder) {
            if(cleanupStarted) return;
            renderer=new ScreensaverRenderer(getAssets(),holder.getSurface(),displayId);
            width=holder.getSurfaceFrame().width(); height=holder.getSurfaceFrame().height(); refresh();
        }
        @Override public void surfaceChanged(SurfaceHolder holder,int format,int w,int h) { width=w; height=h; refresh(); }
        void refresh() {
            Display display=getDisplay();
            if(renderer!=null && display!=null) renderer.configure(width,height,display.getRotation(),running);
        }
        void release() { if(renderer!=null) { renderer.destroy(); renderer=null; } }
        @Override public void surfaceDestroyed(SurfaceHolder holder) { release(); }
    }
}

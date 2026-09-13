package com.kemi.dualscreensaver;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
public final class ContentReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context,Intent intent) {
        if(!"com.kemi.dualscreensaver.SELECT".equals(intent.getAction())) return;
        int id=intent.getIntExtra("content",0);
        boolean saved=ScreensaverCatalog.available(context.getAssets(),id)
            && context.getSharedPreferences("screensaver",0).edit().putInt("content",id).commit();
        setResultCode(saved ? Activity.RESULT_OK : Activity.RESULT_CANCELED);
    }
}

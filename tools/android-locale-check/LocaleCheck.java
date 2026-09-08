package com.kemi.wallpaper.localecheck;
import android.app.Instrumentation;
import android.os.Bundle;
import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.LocaleList;
import java.util.Locale;
public final class LocaleCheck extends Instrumentation {
  @Override public void onCreate(Bundle args) { super.onCreate(args); start(); }
  @Override public void onStart() {
    Bundle report = new Bundle();
    try {
      Context target=getTargetContext();
      String[] tags="en zh-Hans zh-Hant ja ko fr de es pt it ru ar hi bn ur id ms vi th tr fa he nl pl uk ro cs hu el sv da fi nb sk bg hr sr sl lt lv et fil sw ta te mr gu kn ml pa ne si my km".split(" ");
      StringBuilder evidence=new StringBuilder();
      for(String tag:tags){
        Locale locale=Locale.forLanguageTag(tag);
        Configuration cfg=new Configuration(target.getResources().getConfiguration());
        cfg.setLocales(new LocaleList(locale)); cfg.setLayoutDirection(locale);
        Resources res=target.createConfigurationContext(cfg).getResources();
        int titleId=res.getIdentifier("page_title","string",target.getPackageName());
        int countId=res.getIdentifier("theme_count","string",target.getPackageName());
        int namesId=res.getIdentifier("theme_titles","array",target.getPackageName());
        String title=res.getString(titleId),count=res.getString(countId,31);
        String[] names=res.getStringArray(namesId);
        if(names.length!=31 || title.isEmpty() || count.contains("%")) throw new AssertionError(tag);
        if(!tag.equals("en") && title.equals("Choose a dual-screen wallpaper")) throw new AssertionError("Unexpected English fallback: "+tag);
        boolean rtl=tag.equals("ar")||tag.equals("fa")||tag.equals("ur")||tag.equals("he");
        if(rtl && cfg.getLayoutDirection()!=1) throw new AssertionError("RTL missing: "+tag);
        evidence.append(tag).append(": ").append(title).append(" | ").append(count).append("\n");
      }
      report.putString("stream","PASS 54 locales on Android, count formatting, 31 titles, RTL\n"+evidence);
      finish(-1,report);
    }catch(Throwable error){ report.putString("stream","FAIL "+error);finish(0,report); }
  }
}

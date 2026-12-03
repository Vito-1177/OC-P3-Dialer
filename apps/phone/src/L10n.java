package org.ocp3.callpilot;

import android.content.Context;
import android.content.res.Configuration;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/** Android resource selection; no stored language preference and no device setting changes. */
final class L10n {
    private static Context app;
    private static volatile Context preview;
    private static final ConcurrentHashMap<String,Integer> ids=new ConcurrentHashMap<>();
    static void init(Context c){app=c.getApplicationContext();}
    static void preview(String language){
        preview=null;
        if(language==null||!language.matches("de|en|fr|tr|ru|es"))return;
        Configuration config=new Configuration(app.getResources().getConfiguration());
        config.setLocales(new android.os.LocaleList(Locale.forLanguageTag(language)));
        preview=app.createConfigurationContext(config);
    }
    static String t(String key){
        Context c=preview==null?app:preview;
        return text(c,key);
    }
    static String system(String key){return text(app,key);}
    private static String text(Context c,String key){
        Integer id=ids.get(key);if(id==null){id=c.getResources().getIdentifier(key,"string",c.getPackageName());if(id==0)throw new IllegalArgumentException("Missing translation: "+key);ids.put(key,id);}
        return c.getString(id);
    }
    static Locale locale(){Context c=preview==null?app:preview;return c.getResources().getConfiguration().getLocales().get(0);}
    static String count(String key,int count){Context c=preview==null?app:preview;int id=c.getResources().getIdentifier(key,"plurals",c.getPackageName());return String.format(locale(),c.getResources().getQuantityString(id,count),count);}
    static String format(String key,Object... values){return String.format(locale(),t(key),values);}
}

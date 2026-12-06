package org.ocp3.callpilot;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

/** Opt-in public release lookup. No credentials, phone data or APK downloads. */
final class UpdateChecker {
    private static final String API="https://api.github.com/repos/P3-Callpilot/OC-P3-CallPilot/releases/latest";
    private final Activity activity;
    private final SharedPreferences preferences;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private boolean foreground,closed,busy,pendingManual;
    private Release pending;
    private AlertDialog dialog;
    private volatile HttpURLConnection connection;
    private String current="1.1";
    private String status="";
    private final Runnable changed;
    static final class Release {
        final String version,notes,url;
        Release(String v,String n,String u){version=v;notes=n;url=u;}
        static Release parse(String json)throws Exception{
            JSONObject o=new JSONObject(json);String tag=o.getString("tag_name"),url=o.getString("html_url");
            if(o.getBoolean("draft")||o.getBoolean("prerelease")||UpdatePolicy.version(tag)==null||!UpdatePolicy.releaseUrl(url)||!url.endsWith("/"+tag))throw new IOException("Unusable release");
            boolean apk=false;JSONArray assets=o.getJSONArray("assets");
            for(int i=0;i<assets.length();i++){JSONObject a=assets.getJSONObject(i);String name=a.optString("name");if((name.equals("OC-P3-Dialer-"+tag.replaceFirst("^v","")+".apk")||name.equals("OC-P3-CallPilot-"+tag.replaceFirst("^v","")+".apk"))&&"uploaded".equals(a.optString("state"))&&a.optLong("size")>0)apk=true;}
            if(!apk)throw new IOException("No phone APK");
            String notes=o.optString("body","").replaceAll("[\\p{Cntrl}&&[^\\n\\t]]","").trim();
            if(notes.length()>1800)notes=notes.substring(0,1800)+"\n…";
            return new Release(tag.replaceFirst("^v",""),notes,url);
        }
    }
    UpdateChecker(Activity a,Runnable onChanged){activity=a;changed=onChanged;preferences=a.getSharedPreferences("updates",0);try{current=a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName;}catch(Exception ignored){}}
    String status(){return status.isEmpty()?"":L10n.t(status);}
    private void status(String key){status=key;if(foreground&&!closed)changed.run();}
    boolean automatic(){return preferences.getBoolean("automatic",false);}
    void automatic(boolean on){preferences.edit().putBoolean("automatic",on).apply();if(on)tick();else if(!pendingManual)pending=null;}
    String version(){return current;}
    void resume(){foreground=true;tick();}
    void pause(){foreground=false;dismiss();}
    void close(){closed=true;pause();handler.removeCallbacksAndMessages(null);HttpURLConnection c=connection;if(c!=null)c.disconnect();}
    private boolean idle(){P3Backend b=PhoneService.backend;return b!=null&&UpdatePolicy.idle(b.state.ready,b.callsKnown,b.reportedCallState,PhoneService.calls().isEmpty(),SystemClock.elapsedRealtime(),b.pendingDialUntil);}
    void tick(){
        if(closed||!foreground)return;
        if(!idle()){dismiss();return;}
        if(pending!=null){present();return;}
        if(!busy&&automatic()&&UpdatePolicy.due(System.currentTimeMillis(),preferences.getLong("last_attempt",0)))check(false);
    }
    void manual(){if(!idle()){toast("update_wait_call");return;}check(true);}
    private void check(boolean manual){
        if(closed||busy){if(manual)toast("update_checking");return;}
        busy=true;preferences.edit().putLong("last_attempt",System.currentTimeMillis()).apply();status("update_checking");
        new Thread(()->{
            Release release=null;String error=null;HttpURLConnection c=null;
            try{
                c=(HttpURLConnection)new URL(API).openConnection();connection=c;c.setInstanceFollowRedirects(false);c.setConnectTimeout(8000);c.setReadTimeout(8000);
                c.setRequestProperty("Accept","application/vnd.github+json");c.setRequestProperty("User-Agent","OC-P3 Dialer");
                int status=c.getResponseCode();if(status==404)error="update_unpublished";else if(status!=200)error="update_failed";
                else try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                    byte[] buffer=new byte[4096];int n;while((n=in.read(buffer))!=-1){if(out.size()+n>262144)throw new IOException("Response too large");out.write(buffer,0,n);}release=Release.parse(new String(out.toByteArray(),StandardCharsets.UTF_8));
                }
            }catch(Exception e){error="update_failed";}finally{if(c!=null)c.disconnect();connection=null;}
            final Release result=release;final String failure=error;
            handler.post(()->{if(closed)return;busy=false;
                if(failure!=null){status(failure);return;}
                status("");
                if(UpdatePolicy.compare(result.version,current)<=0){status("update_current");return;}
                if((manual||automatic())&&UpdatePolicy.offer(result.version,current,preferences.getString("skipped",""),System.currentTimeMillis(),preferences.getLong("later",0),manual)){
                    pending=result;pendingManual=manual;if(foreground&&idle()&&(manual||automatic()))present();
                }
            });
        },"PublicReleaseCheck").start();
    }
    private void present(){
        if(dialog!=null||pending==null||!foreground||!idle())return;
        final Release release=pending;String notes=release.notes.isEmpty()?L10n.t("update_no_notes"):release.notes;
        dialog=new AlertDialog.Builder(activity).setTitle(L10n.format("update_available",release.version))
            .setMessage(L10n.t("update_download_hint")+"\n\n"+notes)
            .setPositiveButton(L10n.t("update_download"),(d,w)->{if(!idle())return;try{activity.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(release.url)));pending=null;}catch(ActivityNotFoundException e){toast("update_no_browser");}})
            .setNeutralButton(L10n.t("update_later"),(d,w)->snooze())
            .setNegativeButton(L10n.t("update_skip"),(d,w)->{preferences.edit().putString("skipped",release.version).apply();pending=null;})
            .setOnCancelListener(d->snooze()).create();
        dialog.setOnDismissListener(d->dialog=null);dialog.show();
    }
    private void snooze(){preferences.edit().putLong("later",System.currentTimeMillis()+UpdatePolicy.WEEK).apply();pending=null;}
    private void dismiss(){if(dialog!=null){dialog.dismiss();dialog=null;}}
    private void toast(String key){Toast.makeText(activity,L10n.t(key),Toast.LENGTH_LONG).show();}
}

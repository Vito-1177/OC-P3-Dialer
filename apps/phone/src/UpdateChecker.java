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

/** Opt-in public release lookup; APK download and installation require an explicit tap. */
final class UpdateChecker {
    private static final String API="https://api.github.com/repos/P3-Callpilot/OC-P3-CallPilot/releases/latest";
    private final Activity activity;
    private final SharedPreferences preferences;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private boolean foreground,closed,busy,pendingManual;
    private Release pending;
    private AlertDialog dialog;
    private volatile HttpURLConnection connection;
    private String current="1.2";
    private String status="";
    private final Runnable changed;
    private UpdateDownloader downloader;
    private File readyApk;
    private int downloadPercent=-1;
    static final class Release {
        final String version,notes,url,apkUrl,apkName,apkDigest;
        final long apkSize;
        Release(String v,String n,String u,String a,String name,long size,String digest){version=v;notes=n;url=u;apkUrl=a;apkName=name;apkSize=size;apkDigest=digest;}
        static Release parse(String json)throws Exception{
            JSONObject o=new JSONObject(json);String tag=o.getString("tag_name"),url=o.getString("html_url");
            if(o.getBoolean("draft")||o.getBoolean("prerelease")||UpdatePolicy.version(tag)==null||!UpdatePolicy.releaseUrl(url)||!url.endsWith("/"+tag))throw new IOException("Unusable release");
            JSONObject apk=null;JSONArray assets=o.getJSONArray("assets");
            for(int i=0;i<assets.length();i++){
                JSONObject a=assets.getJSONObject(i);String name=a.optString("name"),v=tag.replaceFirst("^v","");
                boolean preferred=name.equals(UpdateDownloadPolicy.assetName(v,false));
                if((preferred||name.equals(UpdateDownloadPolicy.assetName(v,true)))&&"uploaded".equals(a.optString("state"))&&UpdateDownloadPolicy.size(a.optLong("size"))&&UpdateDownloadPolicy.assetUrl(a.optString("browser_download_url"),tag,name)){
                    String digest=a.optString("digest","");if(!digest.isEmpty()&&!digest.equals("null")&&!digest.matches("sha256:[0-9a-f]{64}"))continue;
                    if(apk==null||preferred)apk=a;
                }
            }
            if(apk==null)throw new IOException("No phone APK");
            String notes=o.optString("body","").replaceAll("[\\p{Cntrl}&&[^\\n\\t]]","").trim();
            if(notes.length()>1800)notes=notes.substring(0,1800)+"\n…";
            String digest=apk.optString("digest","");if("null".equals(digest))digest="";
            return new Release(tag.replaceFirst("^v",""),notes,url,apk.getString("browser_download_url"),apk.getString("name"),apk.getLong("size"),digest);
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
    void close(){closed=true;pause();if(downloader!=null)downloader.cancel();handler.removeCallbacksAndMessages(null);HttpURLConnection c=connection;if(c!=null)c.disconnect();}
    private boolean idle(){P3Backend b=PhoneService.backend;return b!=null&&UpdatePolicy.idle(b.state.ready,b.callsKnown,b.reportedCallState,PhoneService.calls().isEmpty(),SystemClock.elapsedRealtime(),b.pendingDialUntil);}
    void tick(){
        if(closed)return;
        if(!idle()){if(downloader!=null)downloader.cancel();dismiss();return;}
        if(!foreground)return;
        if(downloader!=null){showProgress();return;}
        if(pending!=null){present();return;}
        if(!busy&&automatic()&&UpdatePolicy.due(System.currentTimeMillis(),preferences.getLong("last_attempt",0)))check(false);
    }
    void manual(){if(!idle()){toast("update_wait_call");return;}if(downloader!=null){showProgress();return;}if(readyApk!=null&&pending!=null){present();return;}check(true);}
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
                    pending=result;readyApk=null;pendingManual=manual;if(foreground&&idle()&&(manual||automatic()))present();
                }
            });
        },"PublicReleaseCheck").start();
    }
    private void present(){
        if(dialog!=null||pending==null||!foreground||!idle())return;
        final Release release=pending;String notes=release.notes.isEmpty()?L10n.t("update_no_notes"):release.notes;
        dialog=new AlertDialog.Builder(activity).setTitle(L10n.format("update_available",release.version))
            .setMessage(L10n.t("update_download_hint")+"\n\n"+notes)
            .setPositiveButton(L10n.t(readyApk==null?"update_download":"update_install"),(d,w)->{if(!idle())return;handler.post(()->{if(readyApk==null)download(release);else install();});})
            .setNeutralButton(L10n.t("update_later"),(d,w)->snooze())
            .setNegativeButton(L10n.t("update_skip"),(d,w)->{preferences.edit().putString("skipped",release.version).apply();pending=null;})
            .setOnCancelListener(d->snooze()).create();
        dialog.setOnDismissListener(d->dialog=null);dialog.show();
    }
    private void snooze(){preferences.edit().putLong("later",System.currentTimeMillis()+UpdatePolicy.WEEK).apply();pending=null;}
    private void dismiss(){if(dialog!=null){dialog.dismiss();dialog=null;}}
    private void toast(String key){Toast.makeText(activity,L10n.t(key),Toast.LENGTH_LONG).show();}
    private void download(Release release){
        if(closed||!foreground||!idle()||downloader!=null)return;
        final UpdateDownloader job=new UpdateDownloader();downloader=job;downloadPercent=0;status("update_downloading");showProgress();
        new Thread(()->{
            File result=null;try{result=job.download(activity.getApplicationContext(),release,bytes->{
                final int percent=(int)(bytes*100/release.apkSize);handler.post(()->{if(closed||downloader!=job)return;downloadPercent=percent;if(dialog!=null)dialog.setMessage(L10n.format("update_progress",percent));});
            });}catch(Exception ignored){}
            final File file=result;
            handler.post(()->{
                if(closed)return;downloader=null;dismiss();
                if(file==null||job.isCancelled()){status("update_download_failed");return;}
                readyApk=file;status("update_ready");
                if(foreground&&idle())install();
            });
        },"VerifiedApkDownload").start();
    }
    private void showProgress(){
        if(dialog!=null||!foreground||!idle())return;
        dialog=new AlertDialog.Builder(activity).setTitle(L10n.t("update_downloading"))
            .setMessage(L10n.format("update_progress",Math.max(0,downloadPercent)))
            .setNegativeButton(L10n.t("update_cancel"),(d,w)->{if(downloader!=null)downloader.cancel();})
            .setOnCancelListener(d->{if(downloader!=null)downloader.cancel();}).create();
        dialog.setOnDismissListener(d->dialog=null);dialog.show();
    }
    private void install(){
        if(closed||!foreground||!idle()||readyApk==null||pending==null)return;
        if(!activity.getPackageManager().canRequestPackageInstalls()){
            dialog=new AlertDialog.Builder(activity).setTitle(L10n.t("update_permission_title"))
                .setMessage(L10n.t("update_permission_hint"))
                .setPositiveButton(L10n.t("update_settings"),(d,w)->{
                    if(!idle())return;
                    try{activity.startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+activity.getPackageName())));}catch(ActivityNotFoundException e){toast("update_install_failed");}
                }).setNegativeButton(L10n.t("update_later"),(d,w)->snooze()).setOnCancelListener(d->snooze()).create();
            dialog.setOnDismissListener(d->dialog=null);dialog.show();return;
        }
        try{
            Uri uri=new Uri.Builder().scheme("content").authority(activity.getPackageName()+".updates").appendPath(readyApk.getName()).build();
            Intent intent=new Intent(Intent.ACTION_INSTALL_PACKAGE).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.setClipData(ClipData.newRawUri("APK",uri));
            activity.startActivity(intent);pending=null;readyApk=null;status("");
        }catch(ActivityNotFoundException|SecurityException e){toast("update_install_failed");}
    }
}

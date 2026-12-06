package org.ocp3.callpilot;

import android.content.Context;
import android.content.pm.*;
import java.net.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.function.LongConsumer;

final class UpdateDownloader {
    private volatile boolean cancelled;
    private volatile HttpURLConnection connection;
    boolean isCancelled(){return cancelled;}
    void cancel(){cancelled=true;HttpURLConnection c=connection;if(c!=null)c.disconnect();}
    File download(Context context,UpdateChecker.Release release,LongConsumer progress)throws Exception{
        if(!UpdateDownloadPolicy.assetUrl(release.apkUrl,"v"+release.version,release.apkName)&&!UpdateDownloadPolicy.assetUrl(release.apkUrl,release.version,release.apkName))throw new IOException("Untrusted URL");
        File directory=new File(context.getCacheDir(),"updates");
        if(!directory.isDirectory()&&!directory.mkdirs())throw new IOException("No update directory");
        File temporary=File.createTempFile("download-",".part",directory);
        try{
            String url=release.apkUrl;
            for(int hop=0;;hop++){
                if(cancelled||hop>4)throw new IOException("Download stopped");
                HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();connection=c;
                c.setInstanceFollowRedirects(false);c.setConnectTimeout(10000);c.setReadTimeout(15000);
                c.setRequestProperty("User-Agent","OC-P3-Dialer");c.setRequestProperty("Accept-Encoding","identity");
                int status=c.getResponseCode();
                if(status==301||status==302||status==303||status==307||status==308){
                    String location=c.getHeaderField("Location");c.disconnect();
                    if(location==null)throw new IOException("Missing redirect");
                    url=new URI(url).resolve(location).toString();
                    if(!UpdateDownloadPolicy.redirectUrl(url))throw new IOException("Untrusted redirect");continue;
                }
                if(status!=200)throw new IOException("Download HTTP failure");
                long length=c.getContentLengthLong();if(length!=-1&&length!=release.apkSize)throw new IOException("Size mismatch");
                try(InputStream in=c.getInputStream();OutputStream out=new FileOutputStream(temporary)){
                    UpdateDownloadPolicy.copy(in,out,release.apkSize,()->cancelled,progress);
                }finally{c.disconnect();}
                break;
            }
            if(cancelled)throw new IOException("Cancelled");
            verify(context,temporary,release);
            if(cancelled)throw new IOException("Cancelled");
            String hash=hash(temporary);
            if(!release.apkDigest.isEmpty()&&!release.apkDigest.equals("sha256:"+hash))throw new IOException("Digest mismatch");
            File ready=new File(directory,hash+".apk");
            if(ready.exists()){if(!hash(ready).equals(hash))throw new IOException("Cached file changed");}
            else if(!temporary.renameTo(ready))throw new IOException("Cannot finalize download");
            return ready;
        }finally{temporary.delete();HttpURLConnection c=connection;if(c!=null)c.disconnect();connection=null;}
    }
    static String hash(File f)throws Exception{
        MessageDigest d=MessageDigest.getInstance("SHA-256");try(InputStream in=new FileInputStream(f)){byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1)d.update(b,0,n);}
        StringBuilder s=new StringBuilder();for(byte b:d.digest())s.append(String.format(Locale.ROOT,"%02x",b&255));return s.toString();
    }
    static void verify(Context context,File file,UpdateChecker.Release release)throws Exception{
        PackageManager pm=context.getPackageManager();
        PackageInfo own=pm.getPackageInfo(context.getPackageName(),PackageManager.GET_SIGNING_CERTIFICATES);
        PackageInfo candidate=pm.getPackageArchiveInfo(file.getAbsolutePath(),PackageManager.GET_SIGNING_CERTIFICATES);
        if(candidate==null||!own.packageName.equals(candidate.packageName)||!release.version.equals(candidate.versionName)||candidate.getLongVersionCode()<=own.getLongVersionCode())throw new IOException("Wrong package or version");
        if(candidate.signingInfo==null||own.signingInfo==null)throw new IOException("Missing signer");
        Signature[] a=own.signingInfo.getApkContentsSigners(),b=candidate.signingInfo.getApkContentsSigners();
        if(a==null||b==null||a.length!=1||b.length!=1||!a[0].equals(b[0]))throw new IOException("Different signer");
    }
}

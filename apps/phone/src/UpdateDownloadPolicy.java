package org.ocp3.callpilot;

import java.net.URI;
import java.io.*;
import java.util.function.BooleanSupplier;
import java.util.function.LongConsumer;

/** Limits shared by the downloader and local tests. No Android or network dependency. */
final class UpdateDownloadPolicy {
    static final long MAX_BYTES=64L*1024*1024;
    static boolean size(long bytes){return bytes>0&&bytes<=MAX_BYTES;}
    static String assetName(String version,boolean legacy){return (legacy?"OC-P3-CallPilot-":"OC-P3-Dialer-")+version+".apk";}
    static boolean assetUrl(String value,String tag,String name){
        try{URI u=new URI(value);return secure(u)&&"github.com".equals(u.getHost())&&u.getRawQuery()==null&&u.getRawFragment()==null&&u.getRawPath().equals("/Vito-1177/OC-P3-Dialer/releases/download/"+tag+"/"+name);}
        catch(Exception e){return false;}
    }
    private static boolean secure(URI u){return "https".equals(u.getScheme())&&u.getUserInfo()==null&&u.getPort()==-1;}
    static boolean redirectUrl(String value){
        try{URI u=new URI(value);return secure(u)&&"release-assets.githubusercontent.com".equals(u.getHost())&&u.getRawFragment()==null&&u.getRawPath()!=null&&u.getRawPath().startsWith("/github-production-release-asset/");}
        catch(Exception e){return false;}
    }
    static void copy(InputStream in,OutputStream out,long expected,BooleanSupplier cancelled,LongConsumer progress)throws IOException{
        if(!size(expected))throw new IOException("Invalid size");
        byte[] bytes=new byte[16384];long total=0;int n;
        while((n=in.read(bytes))!=-1){
            if(cancelled.getAsBoolean())throw new InterruptedIOException("Cancelled");
            total+=n;if(total>expected||total>MAX_BYTES)throw new IOException("Too large");
            out.write(bytes,0,n);progress.accept(total);
        }
        if(cancelled.getAsBoolean()||total!=expected)throw new IOException("Incomplete download");
    }
}

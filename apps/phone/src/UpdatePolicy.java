package org.ocp3.callpilot;

import java.net.URI;

/** Pure release rules, independent of networking and Android UI. */
final class UpdatePolicy {
    static final long DAY=24L*60*60*1000, WEEK=7*DAY;
    static final String REPOSITORY="https://github.com/Vito-1177/OC-P3-Dialer";
    static long[] version(String value){
        if(value==null||!value.matches("v?[0-9]{1,6}(\\.[0-9]{1,6}){1,2}"))return null;
        String[] parts=value.replaceFirst("^v","").split("\\.");long[] result={0,0,0};
        for(int i=0;i<parts.length;i++)result[i]=Long.parseLong(parts[i]);return result;
    }
    static int compare(String a,String b){
        long[] x=version(a),y=version(b);if(x==null||y==null)throw new IllegalArgumentException("Invalid version");
        for(int i=0;i<3;i++){int c=Long.compare(x[i],y[i]);if(c!=0)return c;}return 0;
    }
    static boolean due(long now,long last){return last==0||now<last||now-last>=DAY;}
    static boolean idle(boolean ready,boolean known,int state,boolean callsEmpty,long now,long pendingUntil){return ready&&known&&state==7&&callsEmpty&&now>=pendingUntil;}
    static boolean offer(String remote,String local,String skipped,long now,long later,boolean manual){
        return compare(remote,local)>0&&(manual||((version(skipped)==null||compare(remote,skipped)!=0)&&now>=later));
    }
    static boolean releaseUrl(String value){
        try{URI u=new URI(value);String prefix="/Vito-1177/OC-P3-Dialer/releases/tag/";return "https".equals(u.getScheme())&&"github.com".equals(u.getHost())&&u.getPort()==-1&&u.getUserInfo()==null&&u.getRawQuery()==null&&u.getRawFragment()==null&&u.getRawPath()!=null&&u.getRawPath().startsWith(prefix)&&version(u.getRawPath().substring(prefix.length()))!=null;}catch(Exception e){return false;}
    }
}

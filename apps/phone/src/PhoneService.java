package org.ocp3.callpilot;

import android.app.*;
import android.content.*;
import android.os.*;
import java.util.*;
import java.util.concurrent.CopyOnWriteArraySet;

/** Keeps the verified P3 event subscription alive, including when another app is visible. */
public final class PhoneService extends Service {
    static volatile P3Backend backend;
    static final Set<Runnable> observers=new CopyOnWriteArraySet<>();
    private static PhoneService instance;
    private String notificationKey="";
    static synchronized P3Backend connect(Context context){
        if(backend==null){backend=new P3Backend(context.getApplicationContext(),PhoneService::changed);backend.start();}return backend;
    }
    static void ensure(Context c){c.startForegroundService(new Intent(c,PhoneService.class));}
    static List<PhoneCall> calls(){
        ArrayList<PhoneCall> result=new ArrayList<>();P3Backend b=backend;if(b!=null)result.addAll(b.liveCalls);result.addAll(SystemCallService.snapshot());
        result.sort((a,z)->Boolean.compare(z.ringing(),a.ringing()));return result;
    }
    static void changed(){
        if(Looper.myLooper()!=Looper.getMainLooper()){new Handler(Looper.getMainLooper()).post(PhoneService::changed);return;}
        if(instance!=null)instance.updateNotification();for(Runnable listener:observers)listener.run();
    }
    @Override public void onCreate(){super.onCreate();instance=this;
        NotificationManager m=getSystemService(NotificationManager.class);
        NotificationChannel ready=new NotificationChannel("phone_ready",L10n.system("ui_b04e675708"),NotificationManager.IMPORTANCE_LOW);m.createNotificationChannel(ready);
        NotificationChannel incoming=new NotificationChannel("phone_incoming",L10n.system("ui_4efd436b1b"),NotificationManager.IMPORTANCE_HIGH);incoming.setSound(null,null);incoming.enableVibration(false);m.createNotificationChannel(incoming);
        startForeground(40,notification(false,L10n.system("ui_58bb5fc779")));connect(this);updateNotification();
    }
    private PendingIntent open(){return PendingIntent.getActivity(this,40,new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("showCall",true),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
    private Notification notification(boolean incoming,String status){
        Notification.Builder n=new Notification.Builder(this,incoming?"phone_incoming":"phone_ready")
            .setSmallIcon(android.R.drawable.sym_action_call).setContentTitle(L10n.system("app_name")).setContentText(status).setContentIntent(open()).setOngoing(true).setOnlyAlertOnce(true)
            .setCategory(incoming?Notification.CATEGORY_CALL:Notification.CATEGORY_SERVICE).setVisibility(Notification.VISIBILITY_PRIVATE);
        if(incoming)n.setFullScreenIntent(open(),true);return n.build();
    }
    private void updateNotification(){
        List<PhoneCall> calls=calls();boolean incoming=!calls.isEmpty()&&calls.get(0).ringing();
        String status=calls.isEmpty()?L10n.system("ui_58bb5fc779"):incoming?L10n.system("ui_ee2f3db3e0"):L10n.system("ui_cd8becfa5b");
        String key=incoming+"/"+status;if(key.equals(notificationKey))return;notificationKey=key;
        getSystemService(NotificationManager.class).notify(40,notification(incoming,status));
    }
    @Override protected void dump(java.io.FileDescriptor fd,java.io.PrintWriter writer,String[] args){
        P3Backend b=backend;
        writer.println("P3_PHONE_STATUS ready="+(b!=null&&b.state.ready)+" connected="+(b==null?0:b.state.connected.size())+" calls_known="+(b!=null&&b.callsKnown)+" vendor_calls="+(b==null?0:b.liveCalls.size())+" reported_state="+(b==null?-1:b.reportedCallState)+" android_calls="+SystemCallService.snapshot().size());
    }
    @Override public int onStartCommand(Intent intent,int flags,int id){return START_STICKY;}
    @Override public void onConfigurationChanged(android.content.res.Configuration config){super.onConfigurationChanged(config);NotificationManager m=getSystemService(NotificationManager.class);NotificationChannel ready=m.getNotificationChannel("phone_ready"),incoming=m.getNotificationChannel("phone_incoming");if(ready!=null){ready.setName(L10n.system("ui_b04e675708"));m.createNotificationChannel(ready);}if(incoming!=null){incoming.setName(L10n.system("ui_4efd436b1b"));m.createNotificationChannel(incoming);}notificationKey="";updateNotification();}
    @Override public IBinder onBind(Intent intent){return null;}
    @Override public void onDestroy(){instance=null;P3Backend b=backend;backend=null;if(b!=null)b.close();changed();super.onDestroy();}
}

package org.ocp3.callpilot;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.*;
import android.widget.TextView;
import android.widget.Toast;

/** Signed companion entry. Only emits the observed OPEN MENU event, never CALL/ENDCALL. */
public final class PhoneKeyTestActivity extends Activity {
    private final Handler timer=new Handler(Looper.getMainLooper());
    private long deadline;
    private final Runnable check=this::checkReady;
    @Override public void onCreate(Bundle saved){super.onCreate(saved);
        TextView status=new TextView(this);status.setPadding(32,24,32,24);status.setText(L10n.system("ui_a7f20790ec"));setContentView(status);
        deadline=SystemClock.elapsedRealtime()+5000;PhoneService.ensure(this);PhoneService.connect(this);timer.post(check);
    }
    private void checkReady(){
        P3Backend b=PhoneService.backend;
        if(!PhoneService.calls().isEmpty()){stop();return;}
        if(b!=null&&b.state.ready&&b.callsKnown&&b.reportedCallState==7&&b.pendingDialNumber.isEmpty()){
            Context app=getApplicationContext();finish();
            // Return to the launcher before the original and our own receivers open their screens.
            timer.postDelayed(()->emitMenuKey(app),200);return;
        }
        if(SystemClock.elapsedRealtime()>=deadline){stop();return;}
        timer.postDelayed(check,250);
    }
    private void stop(){Toast.makeText(this,L10n.system("ui_ff6a6fcb08"),Toast.LENGTH_LONG).show();finish();}
    private static void emitMenuKey(Context app){
        P3Backend b=PhoneService.backend;
        if(b==null||!b.state.ready||!b.callsKnown||b.reportedCallState!=7||!b.pendingDialNumber.isEmpty()||!PhoneService.calls().isEmpty())return;
        app.sendBroadcast(new Intent("com.szchoiceway.zxwauto.ACTION_KEYEVENTNOTIFY").putExtra("down",1).putExtra("keycode",59).putExtra("longpress",0).putExtra("metastate",0));
        android.util.Log.i("OttocastPhoneKeyTest","SIMULATED_PHONE_MENU keycode=59; phone_commands=0");
    }
    @Override public void onDestroy(){timer.removeCallbacks(check);super.onDestroy();}
}

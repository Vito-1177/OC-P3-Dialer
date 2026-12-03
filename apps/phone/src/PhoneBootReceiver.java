package org.ocp3.callpilot;
import android.content.*;
public final class PhoneBootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context,Intent intent){
        if(intent==null)return;String action=intent.getAction();if(!Intent.ACTION_BOOT_COMPLETED.equals(action)&&!Intent.ACTION_MY_PACKAGE_REPLACED.equals(action))return;
        if(context.getSharedPreferences("phone",Context.MODE_PRIVATE).getBoolean("enabled",false))PhoneService.ensure(context);
    }
}

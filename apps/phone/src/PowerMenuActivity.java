package org.ocp3.callpilot;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;

/** Launcher entry for the P3 system power menu, independent of the phone screen. */
public final class PowerMenuActivity extends Activity {
    @Override public void onCreate(Bundle saved){super.onCreate(saved);
        if(CallOverlayService.available()){
            // Open after the launcher has resumed; finishing this entry otherwise closes the dialog.
            android.content.Context app=getApplicationContext();finish();
            long deadline=android.os.SystemClock.elapsedRealtime()+5000;
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->openWhenReady(app,deadline),400);
            return;
        }
        boolean available=CallOverlayService.available();
        new AlertDialog.Builder(this).setTitle(L10n.system("ui_699793ea1b"))
            .setMessage(available?L10n.system("ui_eee0336efa"):L10n.system("ui_8fa55abdf6"))
            .setPositiveButton(L10n.system("ui_44424b1870"),(d,w)->finish())
            .setOnCancelListener(d->finish())
            .setNeutralButton(available?L10n.system("ui_3234b7ec67"):L10n.system("ui_3e5af3d1b0"),(d,w)->{if(available){if(!CallOverlayService.powerMenu())android.widget.Toast.makeText(this,L10n.system("ui_18a9234e5d"),android.widget.Toast.LENGTH_LONG).show();}else try{startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}catch(RuntimeException ignored){}finish();}).show();
    }
    private static void openWhenReady(android.content.Context app,long deadline){
        if(PhoneService.calls().isEmpty()&&CallOverlayService.powerMenu()){android.util.Log.i("OttocastPowerMenu","POWER_MENU_OPEN; shutdown_commands=0");return;}
        if(!PhoneService.calls().isEmpty()||android.os.SystemClock.elapsedRealtime()>=deadline){android.widget.Toast.makeText(app,L10n.system("ui_da91bfa7f8"),android.widget.Toast.LENGTH_LONG).show();return;}
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->openWhenReady(app,deadline),400);
    }
}

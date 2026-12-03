package org.ocp3.callpilot.power;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;

/** One launcher entry only: no ambiguity with the phone application's launcher. */
public final class MainActivity extends Activity {
    @Override public void onCreate(Bundle saved){super.onCreate(saved);
        try{
            startActivity(new Intent().setComponent(new ComponentName("org.ocp3.callpilot","org.ocp3.callpilot.PowerMenuActivity")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            finish();
        }catch(RuntimeException e){
            new AlertDialog.Builder(this).setTitle(text("app_name")).setMessage(text("unavailable"))
                .setPositiveButton(android.R.string.ok,(d,w)->finish()).setOnCancelListener(d->finish()).show();
        }
    }
    private String text(String name){return getString(getResources().getIdentifier(name,"string",getPackageName()));}
}

package org.ocp3.callpilot;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.Gravity;
import android.widget.*;

/** Offline contact QR: the smartphone handles composing and sending. */
final class Feedback {
    static String address(){return L10n.system("feedback_email").trim();}
    static boolean available(){return !address().isEmpty();}
    static void show(Activity activity){
        if(!available())return;
        LinearLayout content=new LinearLayout(activity);content.setOrientation(LinearLayout.HORIZONTAL);content.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout words=new LinearLayout(activity);words.setOrientation(LinearLayout.VERTICAL);
        LinearLayout qrColumn=new LinearLayout(activity);qrColumn.setOrientation(LinearLayout.VERTICAL);qrColumn.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad=Math.round(16*activity.getResources().getDisplayMetrics().density);content.setPadding(pad,0,pad,pad);
        TextView explanation=new TextView(activity);explanation.setText(L10n.t("feedback_explanation"));explanation.setTextSize(16);words.addView(explanation);
        TextView hint=new TextView(activity);hint.setText(L10n.t("feedback_qr_hint"));hint.setTextSize(16);hint.setGravity(Gravity.CENTER);hint.setPadding(0,pad/2,0,pad/2);words.addView(hint);
        ImageView code=new ImageView(activity);code.setContentDescription(L10n.t("feedback_qr"));code.setImageResource(activity.getResources().getIdentifier("feedback_qr","drawable",activity.getPackageName()));
        int size=Math.round(160*activity.getResources().getDisplayMetrics().density);qrColumn.addView(code,new LinearLayout.LayoutParams(size,size));
        TextView email=new TextView(activity);email.setText(address());email.setTextSize(12);email.setGravity(Gravity.CENTER);qrColumn.addView(email,new LinearLayout.LayoutParams(size,-2));
        ScrollView scroll=new ScrollView(activity);scroll.addView(words);
        content.addView(scroll,new LinearLayout.LayoutParams(0,size+pad*2,1));content.addView(qrColumn,new LinearLayout.LayoutParams(size,-2));
        new AlertDialog.Builder(activity).setTitle(L10n.t("feedback_title")).setView(content).setPositiveButton(L10n.t("ui_44424b1870"),null).show();
    }
}

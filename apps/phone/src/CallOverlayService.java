package org.ocp3.callpilot;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.BroadcastReceiver;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.*;

/** Own call controls. Screen content and gestures are never accessed. */
public final class CallOverlayService extends AccessibilityService {
    private static CallOverlayService instance;
    private final Handler timer=new Handler(Looper.getMainLooper());
    private View panel;
    private FrameLayout window;
    private boolean ending;
    private final Runnable finishCall=()->{ending=false;if(PhoneService.calls().isEmpty()){hide();busy=false;}else refresh();};
    private final Runnable dismiss=this::hide;
    private boolean testing,busy;
    private String shown="";
    private TextView duration;
    private final Runnable callChanged=this::refresh;
    private long lastPhoneKey;
    private final BroadcastReceiver phoneKey=new BroadcastReceiver(){@Override public void onReceive(Context context,Intent intent){
        if(!"com.szchoiceway.zxwauto.ACTION_KEYEVENTNOTIFY".equals(intent.getAction())||!redirectEnabled(context))return;
        if(intent.getIntExtra("keycode",-1)!=59||intent.getIntExtra("down",-1)!=1||intent.getIntExtra("longpress",0)!=0)return;
        long now=android.os.SystemClock.elapsedRealtime();if(now-lastPhoneKey<1000)return;lastPhoneKey=now;
        timer.removeCallbacks(openPhone);timer.postDelayed(openPhone,350);
    }};
    private final Runnable openPhone=()->{
        if(instance!=this||!redirectEnabled(this)||!PhoneService.calls().isEmpty())return;
        try{startActivity(new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_TASK_ON_HOME).putExtra("fromCarPhoneKey",true).putExtra("showDialpad",true));android.util.Log.i("OttocastOverlay","PHONE_MENU_REDIRECT requested; phone_commands=0");}catch(RuntimeException e){Toast.makeText(this,L10n.system("ui_052bb07d9c"),Toast.LENGTH_SHORT).show();}
    };
    static boolean redirectEnabled(Context c){return c.getSharedPreferences("call_overlay",0).getBoolean("redirect_phone_key",false);}
    static void redirect(Context c,boolean value){c.getSharedPreferences("call_overlay",0).edit().putBoolean("redirect_phone_key",value).apply();}
    static boolean enabled(Context c){return c.getSharedPreferences("call_overlay",0).getBoolean("enabled",false);}
    static void enable(Context c,boolean value){c.getSharedPreferences("call_overlay",0).edit().putBoolean("enabled",value).apply();if(instance!=null)instance.refresh();}
    static boolean available(){return instance!=null;}
    static boolean powerMenu(){return instance!=null&&instance.idle()&&instance.performGlobalAction(GLOBAL_ACTION_POWER_DIALOG);}
    static boolean preview(){return instance!=null&&instance.showPreview();}
    private boolean idle(){P3Backend b=PhoneService.backend;return b!=null&&b.state.ready&&b.callsKnown&&b.reportedCallState==7&&PhoneService.calls().isEmpty();}
    @Override protected void onServiceConnected(){if(instance!=this)registerReceiver(phoneKey,new IntentFilter("com.szchoiceway.zxwauto.ACTION_KEYEVENTNOTIFY"));instance=this;PhoneService.observers.add(callChanged);PhoneService.ensure(this);refresh();}
    @Override public void onAccessibilityEvent(AccessibilityEvent event){} // No screen content is read.
    @Override public void onInterrupt(){hide();}
    @Override public void onConfigurationChanged(android.content.res.Configuration config){super.onConfigurationChanged(config);shown="";refresh();}
    @Override public void onDestroy(){hide();timer.removeCallbacks(openPhone);try{unregisterReceiver(phoneKey);}catch(IllegalArgumentException ignored){}PhoneService.observers.remove(callChanged);if(instance==this)instance=null;super.onDestroy();}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private boolean showPreview(){
        if(!idle())return false;
        hide();
        testing=true;
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setGravity(Gravity.CENTER);root.setPadding(dp(20),dp(10),dp(20),dp(10));root.setBackgroundColor(Color.rgb(13,20,30));
        TextView heading=new TextView(this);heading.setText(L10n.system("ui_c710206bf2"));heading.setTextColor(Color.rgb(144,218,199));heading.setTextSize(15);root.addView(heading);
        TextView name=new TextView(this);name.setText(L10n.system("ui_5ecfbf75f1"));name.setTextColor(Color.WHITE);name.setTextSize(30);root.addView(name);
        TextView status=new TextView(this);status.setText(L10n.system("ui_5c5409dd98"));status.setTextColor(Color.LTGRAY);status.setTextSize(16);root.addView(status);
        LinearLayout buttons=new LinearLayout(this);root.addView(buttons,new LinearLayout.LayoutParams(-1,dp(64)));
        Button accept=new Button(this);accept.setText(L10n.system("ui_89b8134f16"));accept.setTextColor(Color.BLACK);accept.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(96,210,165)));buttons.addView(accept,new LinearLayout.LayoutParams(0,-1,1));
        accept.setOnClickListener(v->{
            LinearLayout active=new LinearLayout(this);active.setOrientation(LinearLayout.VERTICAL);active.setGravity(Gravity.CENTER);active.setBackgroundColor(Color.rgb(13,20,30));
            active.addView(label(L10n.system("ui_c1a69501cf"),16,0xff90dac7));active.addView(label(L10n.system("ui_a7066a4bb4"),28,Color.WHITE));
            TextView time=label(L10n.system("ui_604ed4d423"),20,Color.WHITE);active.addView(time);
            active.addView(button(L10n.system("ui_440407d1f1"),0xffba454e,this::hide),new LinearLayout.LayoutParams(-1,dp(60)));
            present(active);timer.postDelayed(()->{if(testing&&time.isAttachedToWindow())time.setText(L10n.system("ui_03b21e2fdf"));},4000);
        });
        Button close=new Button(this);close.setText(L10n.system("ui_440407d1f1"));close.setTextColor(Color.WHITE);close.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(190,54,67)));buttons.addView(close,new LinearLayout.LayoutParams(0,-1,1));close.setOnClickListener(v->hide());
        if(present(root)){timer.postDelayed(dismiss,15000);return true;}hide();return false;
    }
    private boolean present(View content){
        if(window==null){
            FrameLayout host=new FrameLayout(this);host.setBackgroundColor(Color.rgb(13,20,30));
            WindowManager.LayoutParams p=new WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.OPAQUE);p.gravity=Gravity.TOP|Gravity.START;p.setFitInsetsTypes(WindowInsets.Type.systemBars());p.setTitle(L10n.system("ui_06ef498ced"));
            try{getSystemService(WindowManager.class).addView(host,p);window=host;panel=host;android.util.Log.i("OttocastOverlay","WINDOW_ATTACHED");}catch(RuntimeException e){Toast.makeText(this,L10n.system("ui_de69ba4e06"),Toast.LENGTH_LONG).show();return false;}
        }
        // Keep the opaque Android window attached across every state and button update.
        window.setEnabled(true);window.addView(content,new FrameLayout.LayoutParams(-1,-1));
        while(window.getChildCount()>1)window.removeViewAt(0);
        return true;
    }
    private void hide(){ending=false;timer.removeCallbacks(finishCall);testing=false;shown="";duration=null;timer.removeCallbacks(dismiss);View old=panel;panel=null;window=null;if(old!=null)try{getSystemService(WindowManager.class).removeView(old);android.util.Log.i("OttocastOverlay","WINDOW_REMOVED");}catch(RuntimeException ignored){}}
    private void disableControls(View v){v.setEnabled(false);if(v instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)v;for(int i=0;i<g.getChildCount();i++)disableControls(g.getChildAt(i));}}
    private TextView label(String value,int size,int color){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER);t.setMaxLines(2);return t;}
    private Button button(String value,int color,Runnable action){Button b=new Button(this);b.setText(value);b.setTextColor(Color.WHITE);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));b.setOnClickListener(v->action.run());return b;}
    private boolean safe(PhoneCall c,java.util.List<PhoneCall> all){P3Backend b=PhoneService.backend;return all.size()==1&&!c.multiParty&&c.state!=5&&(c.system!=null||b!=null&&b.state.ready&&b.callsKnown&&c.address.equals(b.state.active));}
    private void refresh(){
        java.util.List<PhoneCall> all=PhoneService.calls();
        if(testing&&idle())return;
        if(!enabled(this)){hide();return;}
        if(all.isEmpty()){
            if(testing){hide();return;}
            if(panel==null){busy=false;return;}
            // A short empty snapshot may occur while the two phone services change state.
            // Disable stale actions immediately, then allow the original window to close.
            if(!ending){ending=true;shown="";disableControls(panel);if(duration!=null)duration.setText(L10n.system("ui_05ce173f4d"));timer.postDelayed(finishCall,1200);}
            return;
        }
        ending=false;timer.removeCallbacks(finishCall);
        PhoneCall c=all.get(0);
        String signature=c.signature()+"/"+all.size()+"/"+safe(c,all)+"/"+busy;
        if(!signature.equals(shown)||panel==null){
            testing=false;timer.removeCallbacks(dismiss);
            LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setGravity(Gravity.CENTER);root.setPadding(dp(16),dp(8),dp(16),dp(8));root.setBackgroundColor(Color.rgb(13,20,30));
            ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(root);
            root.addView(label(L10n.system("ui_40314f8828"),14,Color.LTGRAY));
            String name="";if(c.system!=null&&c.system.getDetails()!=null&&c.system.getDetails().getCallerDisplayName()!=null)name=c.system.getDetails().getCallerDisplayName().toString();
            root.addView(label(name.isEmpty()?(c.number.isEmpty()?L10n.system("ui_168860b649"):c.number):name,28,Color.WHITE));
            if(!name.isEmpty()&&!c.number.isEmpty())root.addView(label(c.number,18,0xff90dac7));
            root.addView(label(c.ringing()?L10n.system("ui_43df471cf5"):c.state==0?L10n.system("ui_8e38fb5c0b"):c.state==1||c.state==6?L10n.system("ui_132a54b852"):L10n.system("ui_0c4bb2306f"),18,0xff90dac7));
            duration=label("",18,Color.WHITE);root.addView(duration,new LinearLayout.LayoutParams(-1,dp(28)));
            root.addView(label(all.size()>1?L10n.system("ui_3885874855"):safe(c,all)?L10n.system("ui_088a8234eb"):L10n.system("ui_8318f305bf"),12,Color.LTGRAY));
            LinearLayout controls=new LinearLayout(this);root.addView(controls,new LinearLayout.LayoutParams(-1,dp(60)));
            if(c.ringing()){Button a=button(L10n.system("ui_c1c1e0405a"),0xff238b63,()->act(c,113));a.setEnabled(safe(c,all)&&!busy);controls.addView(a,new LinearLayout.LayoutParams(0,-1,1));}
            Button end=button(c.ringing()?L10n.system("ui_6a0ac7965b"):L10n.system("ui_3808f81c00"),0xffba454e,()->act(c,c.ringing()?114:117));end.setEnabled(safe(c,all)&&!busy);controls.addView(end,new LinearLayout.LayoutParams(0,-1,1));
            if(present(scroll))shown=signature;
        }
        if(duration!=null){P3Backend b=PhoneService.backend;String time=b==null?"":b.liveDuration;if(c.system!=null&&c.system.getDetails()!=null){long start=c.system.getDetails().getConnectTimeMillis();if(start>0){long seconds=Math.max(0,(System.currentTimeMillis()-start)/1000);time=String.format(java.util.Locale.ROOT,"%02d:%02d",seconds/60,seconds%60);}}duration.setText(c.state==0?(time.isEmpty()?L10n.system("ui_49f6c56020"):L10n.system("ui_9f9b2b84b1")+time):"");}
    }
    private void act(PhoneCall expected,int action){
        java.util.List<PhoneCall> all=PhoneService.calls();
        if(busy||all.isEmpty()||!safe(expected,all)||!all.get(0).signature().equals(expected.signature())||all.get(0).system!=expected.system)return;
        if(action==113&&!expected.ringing()||action==114&&!expected.ringing()||action==117&&expected.ringing())return;
        busy=true;refresh();
        if(expected.system!=null){try{if(action==113)expected.system.answer(android.telecom.VideoProfile.STATE_AUDIO_ONLY);else if(action==114)expected.system.reject(false,null);else expected.system.disconnect();}catch(RuntimeException e){Toast.makeText(this,L10n.system("ui_e7e0d24e32"),Toast.LENGTH_LONG).show();}}
        else{P3Backend b=PhoneService.backend;if(b!=null)b.callAction(expected,action,(ok,message)->{if(!ok){busy=false;Toast.makeText(this,message,Toast.LENGTH_LONG).show();refresh();}});}
        timer.postDelayed(()->{busy=false;refresh();},4000);
    }
}

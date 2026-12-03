package org.ocp3.callpilot;

import android.content.Intent;
import android.telecom.*;
import java.util.*;

/** Real UI binding for calls managed by Android Telecom, separate from vendor HFP calls. */
public final class SystemCallService extends InCallService {
    private static final Map<Call,Call.Callback> calls=new LinkedHashMap<>();
    static synchronized List<PhoneCall> snapshot(){
        List<PhoneCall> result=new ArrayList<>();for(Call call:calls.keySet()){
            int state=call.getState();if(state==Call.STATE_DISCONNECTED)continue;
            int mapped=state==Call.STATE_RINGING?4:state==Call.STATE_ACTIVE?0:state==Call.STATE_HOLDING?1:state==Call.STATE_DIALING?2:3;
            Call.Details details=call.getDetails();String number=details==null||details.getHandle()==null?"":details.getHandle().getSchemeSpecificPart();
            result.add(new PhoneCall("android",System.identityHashCode(call),mapped,number,false,call));
        }return result;
    }
    @Override public void onCallAdded(Call call){super.onCallAdded(call);
        Call.Callback events=new Call.Callback(){@Override public void onStateChanged(Call c,int state){PhoneService.changed();}@Override public void onDetailsChanged(Call c,Call.Details d){PhoneService.changed();}};
        synchronized(SystemCallService.class){calls.put(call,events);}call.registerCallback(events);PhoneService.ensure(this);PhoneService.changed();
    }
    @Override public void onCallRemoved(Call call){super.onCallRemoved(call);Call.Callback callback;
        synchronized(SystemCallService.class){callback=calls.remove(call);}if(callback!=null)call.unregisterCallback(callback);PhoneService.changed();
    }
    @Override public void onBringToForeground(boolean showDialpad){
        startActivity(new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("showCall",true));
    }
    @Override public void onDestroy(){synchronized(SystemCallService.class){for(Map.Entry<Call,Call.Callback> e:calls.entrySet())e.getKey().unregisterCallback(e.getValue());calls.clear();}PhoneService.changed();super.onDestroy();}
}

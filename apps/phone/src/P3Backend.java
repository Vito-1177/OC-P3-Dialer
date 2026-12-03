package org.ocp3.callpilot;

import android.content.*;
import android.os.*;
import java.util.*;
import java.util.concurrent.*;

/** Independently written adapter for the protocol verified in this P3's service APK.
 * Calling commands are only exposed through explicit UI actions with fresh state checks. */
final class P3Backend {
    static final String DESCRIPTOR="com.goodocom.bttek.bt.aidl.UiCommand";
    interface Listener { void changed(); }
    interface Result { void done(boolean ok,String message); }
    final Context context; final Handler ui=new Handler(Looper.getMainLooper());
    final ExecutorService queue=Executors.newSingleThreadExecutor(); final Listener listener;
    volatile IBinder remote; volatile boolean closed; boolean bound;
    volatile Snapshot state=new Snapshot();
    volatile List<PhoneCall> liveCalls=Collections.emptyList(); volatile boolean callsKnown; volatile int reportedCallState=-1;
    volatile String liveDuration="",pendingDialNumber=""; volatile long pendingDialUntil;
    private boolean registered; private int ticks; private String callReadLog="",actionSignature=""; private long actionPendingUntil; private final java.util.concurrent.atomic.AtomicBoolean polling=new java.util.concurrent.atomic.AtomicBoolean();
    final Binder hfpEvents=new Binder(){
        @Override public boolean onTransact(int code,Parcel data,Parcel reply,int flags)throws RemoteException{
            if(code==INTERFACE_TRANSACTION){if(reply!=null)reply.writeString("com.goodocom.bttek.bt.aidl.UiCallbackHfp");return true;}
            if(code<1||code>13)return super.onTransact(code,data,reply,flags);
            data.enforceInterface("com.goodocom.bttek.bt.aidl.UiCallbackHfp");
            if(code==11){String duration=data.readString();if(duration!=null&&duration.matches("[0-9]{2}:[0-9]{2}:[0-9]{2}")){liveDuration=duration;publish();}}
            else {pollCalls();if(code==1||code==2)refresh();}
            if(reply!=null)reply.writeNoException();return true;
        }
    };
    private final Runnable watcher=new Runnable(){public void run(){if(closed)return;pollCalls();if(++ticks%5==0)refresh();ui.postDelayed(this,2000);}};
    static final class Snapshot {
        boolean ready; Boolean autoConnect,autoAnswer; Integer transferState; String active="",name="",error=L10n.system("ui_e364158602");
        List<String> connected=new ArrayList<>(); Map<String,String> names=new LinkedHashMap<>();
    }
    final ServiceConnection connection=new ServiceConnection(){
        public void onServiceConnected(ComponentName n,IBinder b){remote=b;refresh();queue.execute(()->{try{registered=rpc(95,p->p.writeStrongBinder(hfpEvents),p->p.readInt()!=0);}catch(Exception ignored){}readCalls();publish();});}
        public void onServiceDisconnected(ComponentName n){remote=null;callsKnown=false;state=new Snapshot();state.error=L10n.system("ui_25c415871f");publish();}
        public void onBindingDied(ComponentName n){onServiceDisconnected(n);registered=false;
            if(bound){try{context.unbindService(connection);}catch(RuntimeException ignored){}bound=false;}
            ui.postDelayed(()->{if(!closed)bindVendorService();},2000);
        }
        public void onNullBinding(ComponentName n){onServiceDisconnected(n);}
    };
    P3Backend(Context c,Listener l){context=c;listener=l;}
    void start(){
        ui.post(watcher);bindVendorService();
    }
    private void bindVendorService(){
        if(closed||bound)return;
        try {bound=context.bindService(new Intent("com.goodocom.bttek.bt.START_UI_SERVICE").setComponent(new ComponentName("com.goodocom.bttek","com.goodocom.bttek.bt.demo.service.BtService")),connection,Context.BIND_AUTO_CREATE);
            if(!bound){state.error=L10n.system("ui_e413f248cd");publish();}
        }catch(RuntimeException e){state.error=L10n.system("ui_de62c03d44");publish();}
    }
    interface Writer {void write(Parcel p);}
    interface Reader<T>{T read(Parcel p);}
    private <T>T rpc(int code,Writer writer,Reader<T> reader) throws Exception {
        IBinder b=remote;if(b==null || !DESCRIPTOR.equals(b.getInterfaceDescriptor()))throw new IllegalStateException("Unsupported service");
        Parcel data=Parcel.obtain(),reply=Parcel.obtain();
        try{data.writeInterfaceToken(DESCRIPTOR);if(writer!=null)writer.write(data);
            if(!b.transact(code,data,reply,0))throw new UnsupportedOperationException();reply.readException();return reader.read(reply);
        }finally{data.recycle();reply.recycle();}
    }
    private String string(int code)throws Exception{return rpc(code,null,Parcel::readString);}
    private boolean bool(int code)throws Exception{return rpc(code,null,p->p.readInt()!=0);}
    private boolean transferActive()throws Exception{int state=rpc(258,null,Parcel::readInt);return state==1||state==2;}
    private void publish(){ui.post(()->{if(!closed)listener.changed();});}
    void refresh(){if(!closed)queue.execute(()->{readState();publish();});}
    private void readState(){
        Snapshot s=new Snapshot();
        try{
            s.active=Objects.toString(string(241),"");
            List<String> a=rpc(252,null,p->p.createStringArrayList());
            if(a!=null)for(String addr:a)if(addr!=null&&!addr.isEmpty()&&!s.connected.contains(addr))s.connected.add(addr);
            for(String addr:s.connected){String name=rpc(77,p->p.writeString(addr),Parcel::readString);s.names.put(addr,name==null||name.trim().isEmpty()?L10n.system("ui_db32c2b5c8"):name);}
            s.name=Objects.toString(s.names.get(s.active),"");
            try{s.autoConnect=bool(84);}catch(Exception ignored){}
            try{s.autoAnswer=bool(213);}catch(Exception ignored){}
            try{s.transferState=rpc(258,null,Parcel::readInt);}catch(Exception ignored){}
            s.ready=true;s.error="";
        }catch(Exception e){s.error=L10n.system("ui_00a69f9f2c");}
        state=s;
        android.util.Log.i("OttocastBackend","READ ready="+s.ready+" connected="+s.connected.size()+" auto_connect_read="+(s.autoConnect!=null)+" auto_answer_read="+(s.autoAnswer!=null)+" transfer_status_read="+(s.transferState!=null)+" commands_changed=0");
    }
    private List<PhoneCall> queryCalls()throws Exception{
        LinkedHashMap<String,PhoneCall> unique=new LinkedHashMap<>();
        for(int code:new int[]{104,105})for(PhoneCall c:rpc(code,null,PhoneCall::readList))unique.put(c.key(),c);
        return new ArrayList<>(unique.values());
    }
    private void readCalls(){
        try{int reported=rpc(274,null,Parcel::readInt);if(reported<0||reported>7)throw new IllegalStateException();reportedCallState=reported;List<PhoneCall> calls=queryCalls();liveCalls=Collections.unmodifiableList(calls);callsKnown=true;
            if(!calls.isEmpty()||SystemClock.elapsedRealtime()>pendingDialUntil){pendingDialNumber="";pendingDialUntil=0;}
            if(calls.isEmpty())liveDuration="";
            if(!actionSignature.isEmpty()&&!calls.stream().anyMatch(c->c.signature().equals(actionSignature))){actionPendingUntil=0;actionSignature="";}
            String summary=calls.size()+"/"+registered+"/"+reportedCallState;if(!summary.equals(callReadLog)){callReadLog=summary;android.util.Log.i("OttocastPhoneState","READ calls="+calls.size()+" known=true reported_state="+reportedCallState+" callback="+registered+" telephone_commands=0");}
        }catch(Exception e){callsKnown=false;if(!callReadLog.equals("unavailable")){callReadLog="unavailable";android.util.Log.w("OttocastPhoneState","READ known=false telephone_commands=0");}}
    }
    void pollCalls(){if(closed||!polling.compareAndSet(false,true))return;try{queue.execute(()->{try{readCalls();publish();}finally{polling.set(false);}});}catch(RejectedExecutionException e){polling.set(false);}}
    interface Command{boolean run()throws Exception;}
    private void phoneCommand(Command command,Result result){if(closed)return;queue.execute(()->{
        boolean ok=false;String message=L10n.system("ui_d9578646a3");
        try{ok=command.run();}catch(IllegalStateException e){message=e.getMessage();}catch(Exception ignored){}
        readCalls();final boolean accepted=ok;final String msg=message;ui.post(()->{if(!closed){listener.changed();result.done(accepted,accepted?L10n.system("ui_c9705b7338"):msg);}});
    });}
    void dial(String raw,String expectedPhone,Result result){phoneCommand(()->{
        if(!SystemCallService.snapshot().isEmpty())throw new IllegalStateException(L10n.system("ui_5873032538"));
        String number=PhoneCall.cleanNumber(raw);if(number.isEmpty())throw new IllegalStateException(L10n.system("ui_65f33cec44"));
        if(SystemClock.elapsedRealtime()<pendingDialUntil)throw new IllegalStateException(L10n.system("ui_0348cfac25"));
        List<PhoneCall> calls=queryCalls();int reported=rpc(274,null,Parcel::readInt);if(!calls.isEmpty()||reported!=7)throw new IllegalStateException(L10n.system("ui_0e55eb8da7"));
        String active=string(241);List<String> connected=rpc(252,null,p->p.createStringArrayList());
        if(expectedPhone==null||expectedPhone.isEmpty()||!expectedPhone.equals(active)||connected==null||!connected.contains(active))throw new IllegalStateException(L10n.system("ui_99abb97541"));
        // Never retry a dial transaction: a lost reply must not cause a second call.
        pendingDialUntil=SystemClock.elapsedRealtime()+15000;pendingDialNumber=number;
        return rpc(110,p->p.writeString(number),p->p.readInt()!=0);
    },result);}
    void callAction(PhoneCall expected,int action,Result result){phoneCommand(()->{
        if(SystemClock.elapsedRealtime()<actionPendingUntil)throw new IllegalStateException(L10n.system("ui_80edc282f8"));
        List<PhoneCall> calls=queryCalls();
        if(calls.size()!=1||expected.multiParty||expected.state==5)throw new IllegalStateException(L10n.system("ui_61c744e2b7"));
        PhoneCall current=calls.get(0);
        if(!current.key().equals(expected.key())||!current.number.equals(expected.number)||current.multiParty||!current.address.equals(string(241)))throw new IllegalStateException(L10n.system("ui_8dbb50e240"));
        if(action==113&&!current.ringing()||action==114&&!current.ringing()||action==117&&current.ringing())throw new IllegalStateException(L10n.system("ui_5b0241d691"));
        if(action!=113&&action!=114&&action!=117)throw new IllegalArgumentException();
        actionPendingUntil=SystemClock.elapsedRealtime()+4000;actionSignature=current.signature();
        return rpc(action,p->{p.writeString(current.address);if(action==113)p.writeInt(0);},p->p.readInt()!=0);
    },result);}
    void autoConnect(boolean enabled,Result result){change(()->{
        int period=rpc(92,null,Parcel::readInt);final int duration=period>0?period:500;
        rpc(90,p->{p.writeInt(enabled?1:0);p.writeInt(duration);},p->null);
        if(bool(84)!=enabled)throw new IllegalStateException();
    },result);}
    void autoAnswer(boolean enabled,int delaySeconds,Result result){change(()->{
        if(delaySeconds!=3&&delaySeconds!=5)throw new IllegalArgumentException("Unsupported auto-answer delay");
        if(enabled&&(!SystemCallService.snapshot().isEmpty()||!queryCalls().isEmpty()||rpc(274,null,Parcel::readInt)!=7))throw new IllegalStateException();
        rpc(212,p->{p.writeInt(enabled?1:0);p.writeInt(delaySeconds*1000);},p->null);
        if(bool(213)!=enabled)throw new IllegalStateException();
    },result);}
    void selectPhone(String address,Result result){change(()->{
        List<String> connected=rpc(252,null,p->p.createStringArrayList());
        if(connected==null||!connected.contains(address))throw new IllegalStateException();
        rpc(240,p->p.writeString(address),p->null);
        if(!address.equals(string(241)))throw new IllegalStateException();
    },result);}
    interface Task{void run()throws Exception;}
    private void change(Task task,Result result){if(closed)return;queue.execute(()->{
        boolean ok=false;try{task.run();ok=true;}catch(Exception ignored){}readState();
        final boolean success=ok;ui.post(()->{if(!closed){listener.changed();result.done(success,success?L10n.system("ui_73f0bb1f42"):L10n.system("ui_0724004d56"));}});
    });}
    // Only invoked after an explicit refresh confirmation. The vendor replaces its local cache.
    void sync(int storage,Result result){if(closed)return;queue.execute(()->{
        boolean ok=false;String message=L10n.system("ui_bc5b705d29");
        try{
            String active=string(241);List<String> connected=rpc(252,null,p->p.createStringArrayList());
            if(active==null||connected==null||!connected.contains(active))message=L10n.system("ui_6650214d69");
            else if(transferActive())message=L10n.system("ui_4d223165b1");
            else{ok=rpc(134,p->{p.writeString(active);p.writeInt(storage);p.writeInt(65711);},p->p.readInt()!=0);}
        }catch(Exception ignored){}
        final boolean success=ok;final String msg=message;
        ui.post(()->{if(!closed)result.done(success,success?L10n.system("ui_6f937f3688"):msg);});
    });}
    void downloading(Result result){if(closed)return;queue.execute(()->{
        boolean active=true;String message="";try{active=transferActive();}catch(Exception e){message=L10n.system("ui_39e137bacc");}
        final boolean value=active;final String msg=message;ui.post(()->{if(!closed)result.done(value,msg);});
    });}
    void close(){closed=true;ui.removeCallbacksAndMessages(null);queue.execute(()->{if(registered)try{rpc(96,p->p.writeStrongBinder(hfpEvents),p->p.readInt()!=0);}catch(Exception ignored){}remote=null;});
        if(bound)try{context.unbindService(connection);}catch(RuntimeException ignored){}queue.shutdown();}
}

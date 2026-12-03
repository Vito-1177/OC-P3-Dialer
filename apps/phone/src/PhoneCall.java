package org.ocp3.callpilot;

import android.os.Parcel;
import android.telecom.Call;
import java.util.*;

/** Own data model and strict reader for the wire format observed on this P3. */
final class PhoneCall {
    final String address,number; final int id,state; final boolean multiParty; final Call system;
    PhoneCall(String a,int id,int state,String n,boolean multi){this(a,id,state,n,multi,null);}
    PhoneCall(String a,int id,int state,String n,boolean multi,Call system){address=a==null?"":a;this.id=id;this.state=state;number=n==null?"":n;multiParty=multi;this.system=system;}
    boolean ringing(){return state==4||state==5;}
    String key(){return address+"/"+id;}
    String signature(){return key()+"/"+state+"/"+number+"/"+multiParty;}
    static List<PhoneCall> readList(Parcel p){
        int count=p.readInt();if(count==-1)return new ArrayList<>();if(count<0||count>32)throw new IllegalArgumentException("Unsupported call count");
        List<PhoneCall> result=new ArrayList<>();for(int i=0;i<count;i++){
            int marker=p.readInt();if(marker==0)continue;if(marker!=1)throw new IllegalArgumentException("Bad entry");
            String className=p.readString();String address="";
            if(className!=null){if(!className.equals("com.goodocom.bttek.bt.bean.BluetoothDevice"))throw new IllegalArgumentException("Unknown wire device");address=p.readString();}
            int id=p.readInt(),state=p.readInt();String number=p.readString();int multi=p.readInt(),out=p.readInt();
            if(state<0||state>7||multi<0||multi>1||out<0||out>1)throw new IllegalArgumentException("Unknown call state");
            if(state!=7)result.add(new PhoneCall(address,id,state,number,multi==1));
        }return result;
    }
    static String cleanNumber(String raw){
        if(raw==null)return "";String n=raw.trim();if(!n.matches("[+0-9*# ()/.-]+"))return "";
        n=n.replaceAll("[ ()/.-]","");return n.length()>0&&n.length()<=32&&n.matches("\\+?[0-9*#]+")?n:"";
    }
    static void verifyWireReader(){
        Parcel p=Parcel.obtain();try{
            p.writeInt(1);p.writeInt(1);p.writeString("com.goodocom.bttek.bt.bean.BluetoothDevice");p.writeString("00:00:00:00:00:00");p.writeInt(1);p.writeInt(4);p.writeString("0300000010");p.writeInt(0);p.writeInt(0);p.setDataPosition(0);
            List<PhoneCall> a=readList(p);if(a.size()!=1||!a.get(0).ringing()||!a.get(0).number.equals("0300000010")||p.dataAvail()!=0)throw new IllegalStateException("Wire self-check");
        }finally{p.recycle();}
        p=Parcel.obtain();try{p.writeInt(-1);p.setDataPosition(0);if(!readList(p).isEmpty())throw new IllegalStateException();}finally{p.recycle();}
        if(!cleanNumber("+49 (30) 123").equals("+4930123")||!cleanNumber("12;34").isEmpty()||!cleanNumber("++123").isEmpty())throw new IllegalStateException("Number check");
        android.util.Log.i("OttocastPhoneTest","WIRE_AND_NUMBER_CHECK passed");
    }
}

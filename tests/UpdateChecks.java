package org.ocp3.callpilot;
import org.json.*;
public final class UpdateChecks {
    static int checks;
    static void ok(boolean v){checks++;if(!v)throw new AssertionError("Check "+checks);}
    static JSONObject release()throws Exception{return new JSONObject().put("tag_name","v1.1").put("html_url",UpdatePolicy.REPOSITORY+"/releases/tag/v1.1").put("draft",false).put("prerelease",false).put("body","Fixed contacts\nImproved layout").put("assets",new JSONArray().put(new JSONObject().put("name","OC-P3-CallPilot-1.1.apk").put("state","uploaded").put("size",12345)));}
    static void reject(JSONObject json){boolean rejected=false;try{UpdateChecker.Release.parse(json.toString());}catch(Exception e){rejected=true;}ok(rejected);}
    public static void main(String[] args)throws Exception{
        ok(UpdatePolicy.compare("1.10","1.9")>0);ok(UpdatePolicy.compare("v1.0.1","1.0")>0);ok(UpdatePolicy.compare("1.0.0","v1.0")==0);ok(UpdatePolicy.compare("0.9","1.0")<0);
        for(String invalid:new String[]{"v1.1-beta.1","1","1.0.0.0","1.0?x","-1.0","1.9999999",null})ok(UpdatePolicy.version(invalid)==null);
        ok(SetupDefaults.recommended(null));ok(SetupDefaults.recommended(true));ok(!SetupDefaults.recommended(false));
        ok(SetupDefaults.needsIntroduction(null,null));ok(SetupDefaults.needsIntroduction(false,null));ok(!SetupDefaults.needsIntroduction(false,false));
        long now=20*UpdatePolicy.DAY;
        ok(UpdatePolicy.idle(true,true,7,true,100,0));
        ok(!UpdatePolicy.idle(false,true,7,true,100,0));ok(!UpdatePolicy.idle(true,false,7,true,100,0));
        ok(!UpdatePolicy.idle(true,true,4,true,100,0));ok(!UpdatePolicy.idle(true,true,7,false,100,0));ok(!UpdatePolicy.idle(true,true,7,true,100,101));
        ok(UpdatePolicy.due(now,0));ok(!UpdatePolicy.due(now,now-UpdatePolicy.DAY+1));ok(UpdatePolicy.due(now,now-UpdatePolicy.DAY));ok(UpdatePolicy.due(now,now+1));
        ok(UpdatePolicy.offer("1.1","1.0","",now,0,false));ok(!UpdatePolicy.offer("1.0","1.0","",now,0,true));ok(!UpdatePolicy.offer("0.9","1.0","",now,0,true));
        ok(!UpdatePolicy.offer("1.1","1.0","v1.1.0",now,0,false));ok(UpdatePolicy.offer("1.2","1.0","1.1",now,0,false));
        ok(!UpdatePolicy.offer("1.1","1.0","",now,now+UpdatePolicy.WEEK,false));ok(UpdatePolicy.offer("1.1","1.0","",now,now,false));
        ok(UpdatePolicy.offer("1.1","1.0","1.1",now,now+UpdatePolicy.WEEK,true));
        for(String bad:new String[]{"http://github.com/P3-Callpilot/OC-P3-CallPilot/releases/tag/v1.1","https://github.com.evil.example/P3-Callpilot/OC-P3-CallPilot/releases/tag/v1.1",UpdatePolicy.REPOSITORY+"/releases/tag/../../x",UpdatePolicy.REPOSITORY+"/releases/tag/v1.1?x=1",UpdatePolicy.REPOSITORY+"/releases/tag/%2e%2e", "https://github.com/other/project/releases/tag/v1.1"})ok(!UpdatePolicy.releaseUrl(bad));
        UpdateChecker.Release valid=UpdateChecker.Release.parse(release().toString());ok(valid.version.equals("1.1"));ok(valid.notes.contains("Improved layout"));
        reject(release().put("draft",true));reject(release().put("prerelease",true));reject(release().put("tag_name","v1.1-beta"));reject(release().put("assets",new JSONArray()));reject(release().put("html_url",UpdatePolicy.REPOSITORY+"/releases/tag/v1.2"));reject(release().put("html_url","https://example.com"));
        JSONObject wrong=release();wrong.getJSONArray("assets").getJSONObject(0).put("name","OC-P3-Ausschalten-1.1.apk");reject(wrong);
        wrong=release();wrong.getJSONArray("assets").getJSONObject(0).put("state","new");reject(wrong);
        wrong=release();wrong.getJSONArray("assets").getJSONObject(0).put("name","OC-P3-CallPilot-1.0.apk");reject(wrong);
        ok(UpdateChecker.Release.parse(release().put("body",new String(new char[3000]).replace('\0','a')).toString()).notes.length()<1900);
        JSONObject renamed=release();renamed.getJSONArray("assets").getJSONObject(0).put("name","OC-P3-Dialer-1.1.apk");ok(UpdateChecker.Release.parse(renamed.toString()).version.equals("1.1"));
        System.out.println("PASS: "+checks+" update/setup checks; no device commands or network requests.");
    }
}

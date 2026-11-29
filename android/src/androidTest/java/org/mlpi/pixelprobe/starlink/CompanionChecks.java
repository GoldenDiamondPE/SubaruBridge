package org.mlpi.pixelprobe.starlink;
import android.content.Context;
import android.os.Bundle;
import android.os.SystemClock;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.lang.reflect.Field;
/** Native shared decoder, session expiry and the actual head-unit rendering path. */
final class CompanionChecks {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    static void run(Context context,Bundle result)throws Exception{
        byte[] packet=("{\"schema\":1,\"sequence\":1,\"battery\":86,\"charging\":true,\"route\":{\"destination\":\"Synthetic library\",\"instruction\":\"<turn & left>\",\"distanceMeters\":2500,\"etaSeconds\":360,\"guidance\":true,\"ageSeconds\":2}}").getBytes(StandardCharsets.UTF_8);
        CompanionState state=new CompanionState();check(state.update(packet,1000),"Initial companion frame rejected");
        check(!state.update(packet,2000),"Replayed frame renewed companion state");
        JSONObject copy=state.snapshot(2000);check(copy.getJSONObject("route").getString("destination").equals("Synthetic library"),"Route decode failed");copy.put("battery",1);check(state.snapshot(2000).getInt("battery")==86,"External view changed live state");
        check(state.snapshot(31001)==null,"Expired companion data remained live");check(state.snapshot(999)==null,"Clock reversal kept data live");
        for(byte[] bad:new byte[][]{new byte[513],new byte[]{(byte)255},"{\"schema\":2}".getBytes(StandardCharsets.UTF_8)}){try{state.update(bad,40000);throw new AssertionError("Invalid relay data accepted");}catch(java.io.IOException expected){}}
        state.clear();check(state.snapshot(2000)==null,"Disconnect retained route content");
        AppleMediaClient client=AppleMediaClient.get(context);Field field=AppleMediaClient.class.getDeclaredField("companion");field.setAccessible(true);CompanionState live=(CompanionState)field.get(client);
        PhoneIntegrations phone=PhoneIntegrations.get(context);boolean enabled=phone.enabled("navigation");boolean had=phone.prefs().contains("navigation");
        try{
            phone.prefs().edit().putBoolean("navigation",true).commit();live.update(packet,SystemClock.elapsedRealtime());DashboardApps apps=new DashboardApps(context);String page=apps.page("navigation");
            check(page.contains("&lt;turn &amp; left&gt;")&&page.contains("Synthetic library")&&page.contains("iPhone battery 86%"),"Phone route did not reach escaped head-unit UI");
            check(!page.contains("Prepare favorite destination"),"iPhone guidance offered an unrelated Android destination action");
            check(page.contains("http-equiv=\"refresh\"")&&!apps.actionPage("Synthetic result").contains("http-equiv=\"refresh\""),"Auto refresh could replay an action");
            byte[] preview=new String(packet,StandardCharsets.UTF_8).replace("\"sequence\":1","\"sequence\":2").replace("<turn & left>","Turn left onto Example Street").getBytes(StandardCharsets.UTF_8);
            live.update(preview,SystemClock.elapsedRealtime());java.nio.file.Files.write(new java.io.File(context.getCacheDir(),"companion061-navigation.html").toPath(),apps.page("navigation").getBytes(StandardCharsets.UTF_8));
            phone.prefs().edit().putBoolean("navigation",false).commit();check(!apps.page("navigation").contains("Synthetic library"),"Disabled navigation leaked route text");
        }finally{live.clear();if(had)phone.prefs().edit().putBoolean("navigation",enabled).commit();else phone.prefs().edit().remove("navigation").commit();}
        result.putString("companion","PASS: shared Rust/JNI snapshot, replay/expiry, copy isolation, clear-on-disconnect, escaped iPhone route card, disabled sharing and GET-only auto refresh. Bluetooth/iPhone hardware remains unverified.");
    }
}

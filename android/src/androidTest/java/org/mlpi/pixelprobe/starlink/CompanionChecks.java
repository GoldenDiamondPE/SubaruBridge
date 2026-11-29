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
        check(state.snapshot(6000).getJSONObject("route").getLong("ageSeconds")==7,"Location sample age froze between Bluetooth reads");
        check(state.snapshot(1000).getJSONObject("route").getLong("ageSeconds")==2,"Snapshot reads mutated the received location age");
        CompanionState oldLocation=new CompanionState();oldLocation.update(new String(packet,StandardCharsets.UTF_8).replace("\"ageSeconds\":2","\"ageSeconds\":604799").getBytes(StandardCharsets.UTF_8),1000);
        check(oldLocation.snapshot(6000).getJSONObject("route").getLong("ageSeconds")==604800,"Location age exceeded the unavailable sentinel");
        check(state.snapshot(31001)==null,"Expired companion data remained live");check(state.snapshot(999)==null,"Clock reversal kept data live");
        for(byte[] bad:new byte[][]{new byte[513],new byte[]{(byte)255},"{\"schema\":2}".getBytes(StandardCharsets.UTF_8)}){try{state.update(bad,40000);throw new AssertionError("Invalid relay data accepted");}catch(java.io.IOException expected){}}
        state.clear();check(state.snapshot(2000)==null,"Disconnect retained route content");
        failureIsolation(context,packet);
        disconnectOrdering(context);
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
        result.putString("companion","PASS: shared Rust/JNI snapshot, replay/expiry, advancing location age, copy isolation, optional GATT failure isolation, operation diagnostics, bounded reconnect, disconnect ordering, clear-on-disconnect, escaped route card, disabled sharing and GET-only auto refresh. Bluetooth/iPhone hardware remains unverified.");
    }
    private static Field field(String name)throws Exception{Field f=AppleMediaClient.class.getDeclaredField(name);f.setAccessible(true);return f;}
    private static void disconnectOrdering(Context context)throws Exception{
        java.lang.reflect.Constructor<AppleMediaClient> constructor=AppleMediaClient.class.getDeclaredConstructor(Context.class);constructor.setAccessible(true);
        AppleMediaClient client=constructor.newInstance(context);
        android.content.SharedPreferences preferences=PhoneIntegrations.get(context).prefs();
        boolean had=preferences.contains("iphoneReconnect"),original=preferences.getBoolean("iphoneReconnect",false);
        java.util.concurrent.CompletableFuture<Void> done=new java.util.concurrent.CompletableFuture<>();
        android.os.Handler main=new android.os.Handler(android.os.Looper.getMainLooper());
        try{
            main.post(()->{client.connect(null);client.disconnect();main.post(()->main.post(()->{
                try{check(client.status().startsWith("iPhone is disconnected"),"Queued connect ran after explicit Disconnect");done.complete(null);}
                catch(Throwable error){done.completeExceptionally(error);}
            }));});
            done.get(5,java.util.concurrent.TimeUnit.SECONDS);
        }finally{if(had)preferences.edit().putBoolean("iphoneReconnect",original).commit();else preferences.edit().remove("iphoneReconnect").commit();}
    }
    private static void failureIsolation(Context context,byte[] packet)throws Exception{
        java.util.concurrent.FutureTask<Void> task=new java.util.concurrent.FutureTask<>(()->{
            java.lang.reflect.Constructor<AppleMediaClient> constructor=AppleMediaClient.class.getDeclaredConstructor(Context.class);constructor.setAccessible(true);
            AppleMediaClient client=constructor.newInstance(context);
            CompanionState data=(CompanionState)field("companion").get(client);data.update(packet,SystemClock.elapsedRealtime());
            AppleMediaState music=(AppleMediaState)field("media").get(client);music.begin();music.ready();
            Class<?> type=Class.forName(AppleMediaClient.class.getName()+"$Operation");
            java.lang.reflect.Constructor<?> op=type.getDeclaredConstructor(AppleMediaClient.class,android.bluetooth.BluetoothGattDescriptor.class,byte[].class);op.setAccessible(true);
            java.lang.reflect.Method complete=AppleMediaClient.class.getDeclaredMethod("complete",android.bluetooth.BluetoothGatt.class,Object.class,int.class);complete.setAccessible(true);
            android.bluetooth.BluetoothGattCharacteristic changed=new android.bluetooth.BluetoothGattCharacteristic(java.util.UUID.fromString("00002a05-0000-1000-8000-00805f9b34fb"),32,0);
            android.bluetooth.BluetoothGattDescriptor descriptor=new android.bluetooth.BluetoothGattDescriptor(java.util.UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"),16);changed.addDescriptor(descriptor);
            field("inFlight").set(client,op.newInstance(client,descriptor,new byte[]{2,0}));
            complete.invoke(client,null,descriptor,6);
            check(data.snapshot(SystemClock.elapsedRealtime())!=null&&music.snapshot(0)!=null,"Optional Service Changed rejection cleared independent phone data");
            check(client.diagnostics().get("lastFailedOperation").equals("service-changed-subscribe")&&client.diagnostics().get("lastFailedGattStatus").equals(6),"GATT failure lost its operation or result");
            android.bluetooth.BluetoothGattCharacteristic relay=new android.bluetooth.BluetoothGattCharacteristic(AppleMediaClient.SNAPSHOT,18,0);field("relay").set(client,relay);
            android.bluetooth.BluetoothGattCharacteristic remote=new android.bluetooth.BluetoothGattCharacteristic(AppleMediaClient.REMOTE,24,0);
            android.bluetooth.BluetoothGattDescriptor mediaDescriptor=new android.bluetooth.BluetoothGattDescriptor(descriptor.getUuid(),16);remote.addDescriptor(mediaDescriptor);
            field("inFlight").set(client,op.newInstance(client,mediaDescriptor,new byte[]{1,0}));complete.invoke(client,null,mediaDescriptor,5);
            check(data.snapshot(SystemClock.elapsedRealtime())!=null&&music.snapshot(0)==null,"Denied optional music interrupted directions or retained music");
            android.bluetooth.BluetoothGattDescriptor required=new android.bluetooth.BluetoothGattDescriptor(descriptor.getUuid(),16);relay.addDescriptor(required);
            field("inFlight").set(client,op.newInstance(client,required,new byte[]{1,0}));complete.invoke(client,null,required,5);
            check(data.snapshot(SystemClock.elapsedRealtime())==null,"Failed required companion subscription retained stale directions");
            check(!AppleMediaClient.canReconnect(-1)&&AppleMediaClient.canReconnect(0)&&AppleMediaClient.canReconnect(4)&&!AppleMediaClient.canReconnect(5),"Reconnect attempts are not bounded");
            return null;
        });
        new android.os.Handler(android.os.Looper.getMainLooper()).post(task);task.get(5,java.util.concurrent.TimeUnit.SECONDS);
    }
}

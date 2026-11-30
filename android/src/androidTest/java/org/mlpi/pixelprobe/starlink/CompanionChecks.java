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
        check(state.ageMs(6000)==5000&&state.ageMs(999)==-1,"Inspector received-age measurement was incorrect");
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
        healthAndReadPriority(context);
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
        result.putString("companion","PASS: shared Rust/JNI snapshot, replay/expiry, advancing location age, copy isolation, GATT failure isolation, bounded private inspector, read priority/deduplication/queue cap, reconnect/disconnect ordering, escaped route card and GET-only auto refresh. Bluetooth/iPhone hardware remains unverified.");
    }
    private static Field field(String name)throws Exception{Field f=AppleMediaClient.class.getDeclaredField(name);f.setAccessible(true);return f;}
    @SuppressWarnings("unchecked") private static void healthAndReadPriority(Context context)throws Exception{
        IPhoneLinkHealth health=new IPhoneLinkHealth();health.begin(1000);
        health.event(IPhoneLinkHealth.Stage.EXCHANGING,"companion-read",0,1500);
        for(int n=0;n<IPhoneLinkHealth.LIMIT+5;n++)health.event(IPhoneLinkHealth.Stage.EXCHANGING,"Private track and peer address",6,2000+n);
        java.util.Map<String,Object> report=health.snapshot(true);
        java.util.List<java.util.Map<String,Object>> events=(java.util.List<java.util.Map<String,Object>>)report.get("recentEvents");
        check(events.size()==IPhoneLinkHealth.LIMIT&&(Long)report.get("rotatedEvents")>0,"Connection event history is unbounded");
        check(!new JSONObject(report).toString().contains("Private track"),"Unapproved operation text entered diagnostics");
        events.get(0).put("operation","External mutation");check(!new JSONObject(health.snapshot(true)).toString().contains("External mutation"),"Inspector snapshot changed live event history");
        check(!health.snapshot(false).containsKey("recentEvents"),"Periodic recording summary repeated full event history");
        CompanionState freshness=new CompanionState();check(freshness.ageMs(1000)==-1,"Missing companion showed a receive age");
        java.util.concurrent.FutureTask<Void> task=new java.util.concurrent.FutureTask<>(()->{
            java.lang.reflect.Constructor<AppleMediaClient> constructor=AppleMediaClient.class.getDeclaredConstructor(Context.class);constructor.setAccessible(true);
            AppleMediaClient client=constructor.newInstance(context);
            android.bluetooth.BluetoothGattCharacteristic relay=new android.bluetooth.BluetoothGattCharacteristic(AppleMediaClient.SNAPSHOT,18,0);
            android.bluetooth.BluetoothGattCharacteristic attribute=new android.bluetooth.BluetoothGattCharacteristic(java.util.UUID.fromString("c6b2f38c-23ab-46d8-a6ab-a3a870bbd5d7"),10,0);
            field("relay").set(client,relay);
            Class<?> type=Class.forName(AppleMediaClient.class.getName()+"$Operation");
            java.lang.reflect.Constructor<?> read=type.getDeclaredConstructor(AppleMediaClient.class,android.bluetooth.BluetoothGattCharacteristic.class);read.setAccessible(true);
            Object mediaRead=read.newInstance(client,attribute);field("inFlight").set(client,mediaRead);
            java.util.ArrayDeque<Object> queue=(java.util.ArrayDeque<Object>)field("queue").get(client);queue.add(mediaRead);
            java.lang.reflect.Method enqueue=AppleMediaClient.class.getDeclaredMethod("enqueueCompanionRead");enqueue.setAccessible(true);
            check((Boolean)enqueue.invoke(client),"Optional in-flight music read starved the companion refresh");
            Field characteristic=type.getDeclaredField("characteristic");characteristic.setAccessible(true);
            check(characteristic.get(queue.peekFirst())==relay,"Companion refresh sat behind optional music reads");
            check(!(Boolean)enqueue.invoke(client)&&queue.size()==2,"Repeated invalidations queued duplicate companion reads");
            queue.clear();field("inFlight").set(client,read.newInstance(client,relay));check(!(Boolean)enqueue.invoke(client),"An active companion read was duplicated");
            field("inFlight").set(client,null);for(int n=0;n<16;n++)queue.add(mediaRead);
            check(!(Boolean)enqueue.invoke(client)&&queue.size()==16,"Companion priority exceeded the operation queue cap");
            check(client.inspection().contains("Recent connection events")&&client.healthSnapshot(true).containsKey("companionAgeMs"),"Inspector omitted channel health");
            return null;
        });
        new android.os.Handler(android.os.Looper.getMainLooper()).post(task);task.get(5,java.util.concurrent.TimeUnit.SECONDS);
    }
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
            check(!new JSONObject(client.diagnostics()).toString().contains("Synthetic library"),"Inspector/report diagnostics exposed companion route text");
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

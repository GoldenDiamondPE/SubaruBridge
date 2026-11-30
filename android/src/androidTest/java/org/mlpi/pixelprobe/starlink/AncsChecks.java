package org.mlpi.pixelprobe.starlink;

import android.bluetooth.*;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.*;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

/** Emulator-only synthetic notifications. Never contacts a caller, sender or account. */
final class AncsChecks {
    private static int checks;
    private static void check(boolean okay,String reason){checks++;if(!okay)throw new AssertionError(reason);}
    private static Field field(String name)throws Exception{Field f=AppleMediaClient.class.getDeclaredField(name);f.setAccessible(true);return f;}
    private static Object call(AppleMediaClient client,String name,Class<?>[] types,Object...args)throws Exception{Method m=AppleMediaClient.class.getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(client,args);}
    private static byte[] event(int kind,int category,long uid){return new byte[]{(byte)kind,0,(byte)category,1,(byte)uid,(byte)(uid>>>8),(byte)(uid>>>16),(byte)(uid>>>24)};}
    private static byte[] response(long uid,String...values)throws Exception{
        ByteArrayOutputStream out=new ByteArrayOutputStream();out.write(0);for(int n=0;n<4;n++)out.write((int)(uid>>>(n*8))&255);
        for(int id=0;id<values.length;id++){byte[] bytes=values[id].getBytes(StandardCharsets.UTF_8);out.write(id);out.write(bytes.length&255);out.write(bytes.length>>>8);out.write(bytes);}return out.toByteArray();
    }
    private static void fill(AncsState state,int category,long uid,String title,String text)throws Exception{
        long now=SystemClock.elapsedRealtime();state.source(event(0,category,uid),now,true);AncsState.Fetch fetch=state.next(now);check(state.begin(fetch,now),"Synthetic notification did not start");
        if(!fetch.details){state.data(response(uid,"com.apple.MobileSMS"),now);fetch=state.next(now);check(state.begin(fetch,now),"Message attributes did not start");}
        state.data(response(uid,category==4?"com.apple.MobileSMS":"com.apple.mobilephone",title,"",text,"999"),now);
    }
    private static BluetoothGattCharacteristic characteristic(UUID id,int properties){BluetoothGattCharacteristic c=new BluetoothGattCharacteristic(id,properties,0);c.addDescriptor(new BluetoothGattDescriptor(UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"),BluetoothGattDescriptor.PERMISSION_WRITE));return c;}
    @SuppressWarnings("unchecked") private static void queueAndFailures(Context context)throws Exception{
        Constructor<AppleMediaClient> ctor=AppleMediaClient.class.getDeclaredConstructor(Context.class);ctor.setAccessible(true);AppleMediaClient client=ctor.newInstance(context);
        AncsState state=(AncsState)field("notifications").get(client);ArrayDeque<Object> queue=(ArrayDeque<Object>)field("queue").get(client);
        BluetoothGattCharacteristic source=characteristic(AppleMediaClient.NOTICE_SOURCE,16),data=characteristic(AppleMediaClient.NOTICE_DATA,16),control=characteristic(AppleMediaClient.NOTICE_CONTROL,8);
        field("noticeSource").set(client,source);field("noticeData").set(client,data);field("noticeControl").set(client,control);
        Class<?> operation=Class.forName(AppleMediaClient.class.getName()+"$Operation");Field notice=operation.getDeclaredField("notice"),value=operation.getDeclaredField("value");notice.setAccessible(true);value.setAccessible(true);
        Class<?>[] changeTypes={BluetoothGatt.class,UUID.class,byte[].class},completeTypes={BluetoothGatt.class,Object.class,int.class};
        call(client,"changed",changeTypes,null,AppleMediaClient.NOTICE_SOURCE,event(0,4,42));
        call(client,"enqueueNotificationFetch",new Class<?>[0]);check(queue.isEmpty(),"Attributes started before notification subscriptions completed");
        field("noticeSourceReady").set(client,true);field("noticeDataReady").set(client,true);
        call(client,"enqueueNotificationFetch",new Class<?>[0]);call(client,"enqueueNotificationFetch",new Class<?>[0]);
        check(queue.size()==1,"More than one ANCS attribute transaction was reserved");Object identify=queue.removeFirst();AncsState.Fetch first=(AncsState.Fetch)notice.get(identify);
        check(((byte[])value.get(identify)).length==6&&((byte[])value.get(identify))[0]==0,"Message content fetched before app identification, or an action was written");
        check(state.begin(first,SystemClock.elapsedRealtime()),"Reserved identification did not start");field("inFlight").set(client,identify);
        // A Data Source notification may reach Android before onCharacteristicWrite.
        call(client,"changed",changeTypes,null,AppleMediaClient.NOTICE_DATA,response(42,"com.apple.MobileSMS"));
        call(client,"enqueueNotificationFetch",new Class<?>[0]);Object details=queue.removeFirst();AncsState.Fetch second=(AncsState.Fetch)notice.get(details);
        call(client,"complete",completeTypes,null,control,0);
        check(field("noticeFetch").get(client)==second,"Late write callback canceled the next notification transaction");
        check(second.details&&((byte[])value.get(details)).length<=20,"Detail command exceeded the default ATT payload");
        check(state.begin(second,SystemClock.elapsedRealtime()),"Detail read did not start");field("inFlight").set(client,details);
        byte[] body=response(42,"com.apple.MobileSMS","Synthetic <sender>","","Private body & text","99");
        call(client,"changed",changeTypes,null,AppleMediaClient.NOTICE_DATA,Arrays.copyOfRange(body,0,7));
        call(client,"complete",completeTypes,null,control,0);
        call(client,"changed",changeTypes,null,AppleMediaClient.NOTICE_DATA,Arrays.copyOfRange(body,7,body.length));
        check(client.alerts(false).size()==1&&client.alerts(false).get(0).message.equals("Private body & text"),"Fragmented attributes did not reach the client");
        String metadata=new org.json.JSONObject(client.diagnostics()).toString()+client.inspection();
        check(!metadata.contains("Private body")&&!metadata.contains("Synthetic &lt;")&&!metadata.contains("Synthetic <sender>"),"Notification content leaked to connection diagnostics");
        IPhoneLinkHealth health=new IPhoneLinkHealth();health.event(IPhoneLinkHealth.Stage.EXCHANGING,"notification-attributes-read",0,1);
        check(health.snapshot(false).get("lastOperation").equals("notification-attributes-read"),"ANCS operation was missing from the private inspector");
        AppleMediaState media=(AppleMediaState)field("media").get(client);media.begin();media.ready();
        CompanionState companion=(CompanionState)field("companion").get(client);companion.update("{\"schema\":1,\"sequence\":1,\"battery\":50,\"charging\":false,\"route\":null}".getBytes(StandardCharsets.UTF_8),SystemClock.elapsedRealtime());
        BluetoothGattCharacteristic relay=characteristic(AppleMediaClient.SNAPSHOT,18);field("relay").set(client,relay);
        Constructor<?> descriptorOp=operation.getDeclaredConstructor(AppleMediaClient.class,BluetoothGattDescriptor.class,byte[].class);descriptorOp.setAccessible(true);
        Constructor<?> readOp=operation.getDeclaredConstructor(AppleMediaClient.class,BluetoothGattCharacteristic.class);readOp.setAccessible(true);queue.add(readOp.newInstance(client,relay));
        field("inFlight").set(client,descriptorOp.newInstance(client,source.getDescriptors().get(0),new byte[]{1,0}));
        call(client,"complete",completeTypes,null,source.getDescriptors().get(0),5);
        check(media.snapshot(0)!=null&&companion.snapshot(SystemClock.elapsedRealtime())!=null&&queue.size()==1,"Denied ANCS subscription interrupted music/directions or their queued read");
        check(client.alerts(false).isEmpty()&&field("noticeSource").get(client)==null,"Denied notification access retained stale message content");
        field("noticeSource").set(client,source);field("noticeControl").set(client,control);field("noticeData").set(client,data);
        field("inFlight").set(client,descriptorOp.newInstance(client,data.getDescriptors().get(0),new byte[]{1,0}));call(client,"complete",completeTypes,null,data.getDescriptors().get(0),5);
        field("inFlight").set(client,descriptorOp.newInstance(client,source.getDescriptors().get(0),new byte[]{1,0}));call(client,"complete",completeTypes,null,source.getDescriptors().get(0),0);
        call(client,"changed",changeTypes,null,AppleMediaClient.NOTICE_SOURCE,event(0,1,49));
        check(client.alerts(true).size()==1&&field("noticeControl").get(client)==null,"Denied optional attributes prevented mandatory source-only call alerts");state.clear();
        // An incomplete attribute response must isolate ANCS rather than mixing the next response.
        field("noticeSource").set(client,source);field("noticeControl").set(client,control);field("noticeData").set(client,data);
        state.source(event(0,1,50),SystemClock.elapsedRealtime(),true);AncsState.Fetch stuck=state.next(SystemClock.elapsedRealtime());state.begin(stuck,SystemClock.elapsedRealtime());
        call(client,"notificationTimedOut",new Class<?>[]{BluetoothGatt.class,AncsState.Fetch.class},null,first);
        check(state.awaiting(stuck),"Old timeout canceled a newer notification");
        call(client,"notificationTimedOut",new Class<?>[]{BluetoothGatt.class,AncsState.Fetch.class},null,stuck);
        check(client.alerts(true).isEmpty()&&field("noticeSource").get(client)==null&&companion.snapshot(SystemClock.elapsedRealtime())!=null&&media.snapshot(0)!=null,"Attribute timeout failed to isolate the notification stream");
        call(client,"changed",changeTypes,null,AppleMediaClient.NOTICE_DATA,response(50,"com.apple.mobilephone","Late caller","","","0"));
        check(client.alerts(true).isEmpty(),"Late fragments resurrected a timed-out call");
        field("noticeSource").set(client,source);field("noticeControl").set(client,control);field("noticeData").set(client,data);field("noticeSourceReady").set(client,true);field("noticeDataReady").set(client,true);
        queue.clear();state.source(event(0,1,52),SystemClock.elapsedRealtime(),true);call(client,"enqueueNotificationFetch",new Class<?>[0]);Object missing=queue.removeFirst();AncsState.Fetch absent=(AncsState.Fetch)notice.get(missing);state.begin(absent,SystemClock.elapsedRealtime());field("inFlight").set(client,missing);
        call(client,"complete",completeTypes,null,control,0xa2);
        check(state.alerts(true,SystemClock.elapsedRealtime()).isEmpty()&&field("noticeSource").get(client)==source&&field("noticeFetch").get(client)==null,"Invalid UID error stalled ANCS or retained a vanished call");
        fill(state,1,53,"Surviving caller","");field("relay").set(client,null);field("mediaAvailable").set(client,true);
        BluetoothGattCharacteristic remote=characteristic(AppleMediaClient.REMOTE,24);field("inFlight").set(client,descriptorOp.newInstance(client,remote.getDescriptors().get(0),new byte[]{1,0}));call(client,"complete",completeTypes,null,remote.getDescriptors().get(0),5);
        check(client.alerts(true).size()==1&&media.snapshot(0)==null,"Denied optional music interrupted an independent notification-only link");
        field("relay").set(client,relay);field("inFlight").set(client,descriptorOp.newInstance(client,relay.getDescriptors().get(0),new byte[]{1,0}));call(client,"complete",completeTypes,null,relay.getDescriptors().get(0),5);
        check(client.alerts(true).size()==1&&companion.snapshot(SystemClock.elapsedRealtime())==null,"Denied companion subscription interrupted ANCS or retained directions");
        state.clear();
        queue.clear();fill(state,1,51,"Disconnect caller","");call(client,"close",new Class<?>[]{String.class},"Synthetic disconnect");check(state.alerts(true,SystemClock.elapsedRealtime()).isEmpty(),"Disconnect did not clear notification content");
    }
    static void run(Context context,Bundle result)throws Exception{
        checks=0;PhoneIntegrations phone=PhoneIntegrations.get(context);SharedPreferences prefs=phone.prefs();boolean had=prefs.contains("iphoneAlerts"),previous=phone.enabled("iphoneAlerts");
        check(phone.unlocked(),"Unlock the emulator for the personal-card rendering fixture");
        try{
            prefs.edit().putBoolean("iphoneAlerts",true).commit();
            FutureTask<Void> task=new FutureTask<>(()->{queueAndFailures(context);return null;});new Handler(Looper.getMainLooper()).post(task);task.get(10,TimeUnit.SECONDS);
            AppleMediaClient client=AppleMediaClient.get(context);AncsState live=(AncsState)field("notifications").get(client);live.clear();
            try{
                fill(live,4,81,"Fixture <sender>","Meet at <gate> & bring tea");fill(live,1,82,"Fixture <caller>","");
                DashboardApps apps=new DashboardApps(context);String messages=apps.page("messages"),calls=apps.page("calls");
                check(messages.contains("Fixture &lt;sender&gt;")&&messages.contains("Meet at &lt;gate&gt; &amp; bring tea")&&!messages.contains("<gate>"),"iPhone message markup was not escaped");
                check(calls.contains("Fixture &lt;caller&gt;")&&calls.contains("Incoming call"),"Caller did not reach the Phone card");
                check(!messages.contains("notification-uid")&&!messages.contains("value=\"iphone-reply\"")&&!calls.contains("value=\"iphone-answer\""),"Passive alert offered a notification action");
                check(messages.contains("5;url=/subarubridge-diag/apps/messages")&&calls.contains("5;url=/subarubridge-diag/apps/calls"),"Incoming alert pages do not refresh");
                check(!apps.actionPage("Prepared action").contains("http-equiv=\"refresh\""),"POST result could replay an action");
                check(new CarUi(context).home(null).contains("Incoming iPhone call · open Phone"),"Home did not show a passive incoming-call hint");
                java.nio.file.Files.write(new java.io.File(context.getCacheDir(),"ancs065-messages.html").toPath(),messages.getBytes(StandardCharsets.UTF_8));
                java.nio.file.Files.write(new java.io.File(context.getCacheDir(),"ancs065-calls.html").toPath(),calls.getBytes(StandardCharsets.UTF_8));
                live.source(event(2,1,82),SystemClock.elapsedRealtime(),true);
                check(new CarUi(context).home(null).contains("iPhone: 1 message alert · open Messages"),"Removed call did not reveal the message hint");
                prefs.edit().putBoolean("iphoneAlerts",false).commit();
                check(client.alerts(false).isEmpty()&&!apps.page("messages").contains("Fixture &lt;sender&gt;")&&!new CarUi(context).home(null).contains("message alert"),"Master toggle did not hide personal alerts immediately");
            }finally{live.clear();}
            result.putString("ancs","PASS: "+checks+" checks for shared GATT serialization, subscription ordering, data-before-write completion, fragmented previews, channel failure/timeout isolation, late data, private metadata, escaped iPhone cards, passive Home hints, GET-only refresh, master toggle and disconnect cleanup. Real iOS authorization/notifications require hardware testing.");
        }finally{SharedPreferences.Editor edit=prefs.edit();if(had)edit.putBoolean("iphoneAlerts",previous);else edit.remove("iphoneAlerts");edit.commit();}
    }
}

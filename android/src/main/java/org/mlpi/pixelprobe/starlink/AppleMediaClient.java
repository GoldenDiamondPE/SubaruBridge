package org.mlpi.pixelprobe.starlink;

import android.Manifest;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import java.util.*;

/** Optional GATT client for Apple's public AMS. Pairing/authorization stay with the operating systems. */
final class AppleMediaClient {
    static final UUID SERVICE=UUID.fromString("89d3502b-0f36-433a-8ef4-c502ad55f8dc");
    static final UUID REMOTE=UUID.fromString("9b3c81d8-57b1-4a8a-b8df-0e56f7ca51c2");
    static final UUID UPDATE=UUID.fromString("2f7cabce-808d-411f-9a0c-bb92ba96c102");
    private static final UUID ATTRIBUTE=UUID.fromString("c6b2f38c-23ab-46d8-a6ab-a3a870bbd5d7");
    private final long[] attributeVersions=new long[12];
    private static final UUID GATT_SERVICE=UUID.fromString("00001801-0000-1000-8000-00805f9b34fb");
    private static final UUID CHANGED=UUID.fromString("00002a05-0000-1000-8000-00805f9b34fb");
    private static final UUID CCCD=UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
    static final UUID COMPANION=UUID.fromString("a3d5c1a0-24df-4a38-8c29-893c62137ef0");
    static final UUID SNAPSHOT=UUID.fromString("a3d5c1a1-24df-4a38-8c29-893c62137ef0");
    private static AppleMediaClient instance;
    static synchronized AppleMediaClient get(Context context){if(instance==null)instance=new AppleMediaClient(context.getApplicationContext());return instance;}
    static synchronized void stopIfStarted(){if(instance!=null)instance.handler.post(()->{instance.selected=null;instance.close("iPhone connection paused with the car service");});}
    static void resumeIfConfigured(Context context){PhoneIntegrations phone=PhoneIntegrations.get(context);if(!phone.prefs().getBoolean("iphoneReconnect",false)||!wantsData(phone))return;String address=phone.prefs().getString("iphoneAddress","");if(!BluetoothAdapter.checkBluetoothAddress(address))return;try{BluetoothManager manager=context.getSystemService(BluetoothManager.class);if(manager!=null&&manager.getAdapter()!=null)get(context).connect(manager.getAdapter().getRemoteDevice(address));}catch(SecurityException|IllegalArgumentException ignored){}}
    private static boolean wantsData(PhoneIntegrations phone){return phone.enabled("navigation")||(phone.enabled("music")&&phone.prefs().getString("musicSource","android").equals("iphone"));}
    private final Context context;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Object timeouts=new Object();
    private final AppleMediaState media=new AppleMediaState();
    private final CompanionState companion=new CompanionState();
    private final ArrayDeque<Operation> queue=new ArrayDeque<>();
    private BluetoothGatt gatt;
    private BluetoothGattCharacteristic remote,relay,attributeValue;
    private boolean discoveryComplete;
    private BluetoothDevice selected;
    private int reconnectAttempts;
    private static final int MAX_RECONNECT_ATTEMPTS=5;
    private Operation inFlight;
    private boolean mediaAvailable;
    private String mediaNote="";
    private String serviceNote="";
    private volatile String status="iPhone media is disconnected";
    private volatile long updates,rejected;
    private volatile int lastGattStatus=-1,remoteProperties=-1,entityProperties=-1;
    private volatile int lastFailedGattStatus=-1;
    private volatile String lastOperation="none",lastFailedOperation="none";
    private volatile boolean companionDiscovered,mediaDiscovered;
    private AppleMediaClient(Context context){this.context=context;}
    String status(){return status+" · updates "+updates+", rejected "+rejected;}
    MediaSnapshot snapshot(){return media.snapshot(SystemClock.elapsedRealtime());}
    org.json.JSONObject companion(){return companion.snapshot(SystemClock.elapsedRealtime());}
    Map<String,Object> diagnostics(){
        Map<String,Object> out=new LinkedHashMap<>();out.put("schema",1);out.put("experimental",true);
        out.put("status",status);out.put("ready",snapshot()!=null);out.put("acceptedUpdates",updates);out.put("rejectedUpdates",rejected);
        out.put("lastGattStatus",lastGattStatus);out.put("lastRemoteProperties",remoteProperties);out.put("lastEntityProperties",entityProperties);
        out.put("companionServiceFound",companionDiscovered);out.put("mediaServiceFound",mediaDiscovered);
        out.put("companionReady",companion()!=null);out.put("lastOperation",lastOperation);
        out.put("lastFailedOperation",lastFailedOperation);out.put("lastFailedGattStatus",lastFailedGattStatus);
        return out;
    }
    void disconnect(){handler.post(()->{selected=null;PhoneIntegrations.get(context).prefs().edit().putBoolean("iphoneReconnect",false).apply();close("iPhone is disconnected");});}
    static synchronized void settingsChanged(){if(instance!=null)instance.handler.post(()->{BluetoothDevice device=instance.selected;if(device!=null){instance.reconnectAttempts=0;instance.connectSession(device);}});}
    private void close(String message) {
        handler.removeCallbacksAndMessages(timeouts);queue.clear();inFlight=null;media.clear();companion.clear();remote=null;relay=null;attributeValue=null;Arrays.fill(attributeVersions,0);mediaAvailable=false;mediaNote="";serviceNote="";discoveryComplete=false;
        BluetoothGatt old=gatt;gatt=null;status=message;
        if(old!=null){try{old.disconnect();}catch(SecurityException ignored){}try{old.close();}catch(SecurityException ignored){}}
    }
    void connect(BluetoothDevice device) {
        handler.post(()->{reconnectAttempts=0;connectSession(device);});
    }
    private void connectSession(BluetoothDevice device) {
        // All callers already run on the main handler. Posting again can put
        // this work behind a newer Disconnect and resurrect a canceled session.
            selected=device;close("Preparing iPhone data");updates=0;rejected=0;lastGattStatus=-1;remoteProperties=-1;entityProperties=-1;
            companionDiscovered=false;mediaDiscovered=false;lastOperation="pairing";
            try {
                if(Build.VERSION.SDK_INT>=31 && context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED){close("Allow Nearby devices on the SubaruBridge home screen first");return;}
                if(device==null){close("Choose your iPhone first");return;}
                if(!wantsData(PhoneIntegrations.get(context))){close("iPhone sharing paused · enable navigation or iPhone music to reconnect");return;}
                if(device.getBondState()!=BluetoothDevice.BOND_BONDED){
                    status="Confirm normal Bluetooth pairing on both phones";
                    if(device.getBondState()==BluetoothDevice.BOND_NONE&&!device.createBond()){close("Bluetooth pairing could not start");return;}
                    awaitBond(device,SystemClock.elapsedRealtime()+30000);return;
                }
                if(!StarlinkService.running()){close("Resume the car connection on Home before connecting iPhone media");return;}
                PhoneIntegrations.get(context).prefs().edit().putString("iphoneAddress",device.getAddress()).putBoolean("iphoneReconnect",true).apply();
                media.begin();status="Connecting to the paired iPhone over Bluetooth LE";
                gatt=device.connectGatt(context,false,callback,BluetoothDevice.TRANSPORT_LE);
                if(gatt==null){close("iPhone Bluetooth LE connection could not start");return;}
                BluetoothGatt expected=gatt;
                handler.postDelayed(()->{if(gatt==expected && !discoveryComplete)close("iPhone media setup timed out. Keep the iPhone nearby and start music before reconnecting.");},timeouts,30000);
            }catch(SecurityException denied){close("iPhone media permission was revoked");}
            catch(RuntimeException unavailable){close("iPhone Bluetooth LE is unavailable. Pair normally and try again.");}
    }
    private void awaitBond(BluetoothDevice device,long deadline){
        handler.postDelayed(()->{
            if(selected!=device)return;
            try{if(device.getBondState()==BluetoothDevice.BOND_BONDED){connectSession(device);return;}}
            catch(SecurityException denied){close("Nearby devices permission was revoked");return;}
            if(SystemClock.elapsedRealtime()>=deadline){selected=null;close("Pairing not completed. Confirm it on both phones, then try again.");return;}
            awaitBond(device,deadline);
        },timeouts,500);
    }
    String command(String verb,String target) throws LocalHttp.Error {
        if(!media.permits(verb,target))throw new LocalHttp.Error(409,"iPhone player or supported controls changed. Refresh the music screen.");
        handler.post(()->{
            PhoneIntegrations phone=PhoneIntegrations.get(context);
            if(!phone.unlocked() || !phone.enabled("music") || !phone.prefs().getString("musicSource","android").equals("iphone") || !media.permits(verb,target) || remote==null){status="iPhone control canceled because the source, access or session changed";return;}
            if(queue.size()>=16){status="iPhone control queue is full. Refresh before trying again.";return;}
            queue.add(new Operation(remote,verb,target));pump();
        });
        return "Queued for the paired iPhone. Refresh to confirm the player changed; a queued request does not prove playback.";
    }
    private final class Operation {
        final BluetoothGattCharacteristic characteristic;
        final BluetoothGattDescriptor descriptor;
        final byte[] value;
        final String verb,target;
        boolean read;int lookupKey=-1;long lookupVersion;String lookupTarget;
        Operation(BluetoothGattCharacteristic c){this(c,new byte[0]);read=true;}
        Operation(BluetoothGattCharacteristic c,byte[] v){characteristic=c;descriptor=null;value=v;verb=null;target=null;}
        Operation(BluetoothGattCharacteristic c,String v,String t){characteristic=c;descriptor=null;verb=v;target=t;value=new byte[]{(byte)AppleMediaState.commandId(v)};}
        Operation(BluetoothGattCharacteristic c,int key,long version,String session,boolean reading){this(c,reading?new byte[0]:new byte[]{(byte)(key/4),(byte)(key%4)});read=reading;lookupKey=key;lookupVersion=version;lookupTarget=session;}
        Operation(BluetoothGattDescriptor d,byte[] v){descriptor=d;characteristic=null;value=v;verb=null;target=null;}
        boolean isMedia(){UUID id=(descriptor!=null?descriptor.getCharacteristic():characteristic).getUuid();return REMOTE.equals(id)||UPDATE.equals(id)||ATTRIBUTE.equals(id);}
        boolean isServiceChanged(){return descriptor!=null&&CHANGED.equals(descriptor.getCharacteristic().getUuid());}
        String label(){UUID id=(descriptor!=null?descriptor.getCharacteristic():characteristic).getUuid();String channel=CHANGED.equals(id)?"service-changed":SNAPSHOT.equals(id)?"companion":REMOTE.equals(id)?"media-command":UPDATE.equals(id)?"media-update":"media-attribute";return channel+(descriptor!=null?"-subscribe":read?"-read":verb!=null?"-control":"-register");}
        boolean valid(){if(lookupKey>=0){PhoneIntegrations phone=PhoneIntegrations.get(context);return phone.enabled("music")&&phone.prefs().getString("musicSource","android").equals("iphone")&&lookupVersion==attributeVersions[lookupKey]&&lookupTarget.equals(media.session());}if(verb==null)return true;PhoneIntegrations phone=PhoneIntegrations.get(context);return phone.unlocked() && phone.enabled("music") && phone.prefs().getString("musicSource","android").equals("iphone") && media.permits(verb,target);}
        @SuppressWarnings("deprecation") boolean start() throws SecurityException {
            if(Build.VERSION.SDK_INT>=31&&context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)
                throw new SecurityException("Nearby devices permission revoked");
            if(read)return gatt.readCharacteristic(characteristic);
            if(verb!=null)value[0]=(byte)media.offeredCommand(verb);
            if(descriptor!=null) {
                if(Build.VERSION.SDK_INT>=33)return gatt.writeDescriptor(descriptor,value)==BluetoothStatusCodes.SUCCESS;
                descriptor.setValue(value);return gatt.writeDescriptor(descriptor);
            }
            int writeType=(characteristic.getProperties() & BluetoothGattCharacteristic.PROPERTY_WRITE)!=0?BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT:BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE;
            if(Build.VERSION.SDK_INT>=33)return gatt.writeCharacteristic(characteristic,value,writeType)==BluetoothStatusCodes.SUCCESS;
            characteristic.setWriteType(writeType);characteristic.setValue(value);return gatt.writeCharacteristic(characteristic);
        }
    }
    private void pump() {
        if(gatt==null || inFlight!=null)return;
        if(queue.isEmpty()){if(mediaAvailable)media.ready();status=relay!=null?(companion.snapshot(SystemClock.elapsedRealtime())!=null?"iPhone companion data received":"iPhone connected · waiting for companion data") : mediaAvailable?"iPhone media ready · start Taurus on iPhone":"iPhone connected · waiting for media service; start music";if(!mediaNote.isEmpty())status+=" · "+mediaNote;if(!serviceNote.isEmpty())status+=" · "+serviceNote;return;}
        Operation op=queue.removeFirst();
        if(!op.valid()){status="iPhone control canceled because the source, access or session changed";pump();return;}
        inFlight=op;
        lastOperation=op.label();
        try{if(!op.start()){if(op.isServiceChanged()){complete(gatt,op.descriptor,BluetoothGatt.GATT_FAILURE);return;}close("iPhone "+op.label()+" could not start. Reconnect to try again.");return;}}
        catch(SecurityException denied){close("iPhone media permission was revoked");return;}
        catch(RuntimeException unavailable){close("iPhone media operation failed locally. No control was retried.");return;}
        handler.postDelayed(()->{if(inFlight==op)close("iPhone "+op.label()+" timed out. No control was retried.");},timeouts,10000);
    }
    private boolean subscribe(BluetoothGattCharacteristic c) throws SecurityException {
        if(Build.VERSION.SDK_INT>=31&&context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)
            throw new SecurityException("Nearby devices permission revoked");
        if(c==null)return false;
        int properties=c.getProperties();boolean notify=(properties & BluetoothGattCharacteristic.PROPERTY_NOTIFY)!=0;
        if(!notify && (properties & BluetoothGattCharacteristic.PROPERTY_INDICATE)==0)return false;
        BluetoothGattDescriptor descriptor=c.getDescriptor(CCCD);
        if(descriptor==null || !gatt.setCharacteristicNotification(c,true))return false;
        queue.add(new Operation(descriptor,notify?BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE:BluetoothGattDescriptor.ENABLE_INDICATION_VALUE));return true;
    }
    private void discovered(BluetoothGatt peer,int code) {
        if(peer!=gatt)return;
        lastGattStatus=code;
        if(code!=BluetoothGatt.GATT_SUCCESS){close("iPhone service discovery failed (GATT "+code+")");return;}
        try {
            BluetoothGattService generic=gatt.getService(GATT_SERVICE);
            if(generic!=null)subscribe(generic.getCharacteristic(CHANGED));
            discoveryComplete=true;
            PhoneIntegrations phone=PhoneIntegrations.get(context);
            BluetoothGattService custom=gatt.getService(COMPANION);
            companionDiscovered=custom!=null;
            if(custom!=null&&phone.enabled("navigation")){
                BluetoothGattCharacteristic candidate=custom.getCharacteristic(SNAPSHOT);
                if(candidate!=null&&(candidate.getProperties()&BluetoothGattCharacteristic.PROPERTY_READ)!=0&&subscribe(candidate)){
                    relay=candidate;queue.add(new Operation(relay));scheduleCompanionRead(gatt);
                }
            }
            BluetoothGattService service=gatt.getService(SERVICE);
            mediaDiscovered=service!=null;
            if(service==null||!phone.enabled("music")||!phone.prefs().getString("musicSource","android").equals("iphone")){
                if(relay==null){close("No enabled iPhone data service is exposed. Enable Navigation directions on Pixel and Share with Pixel in the iOS app, or select iPhone music.");return;}
                status="Waiting for iPhone media or companion data";pump();return;
            }
            attributeValue=service.getCharacteristic(ATTRIBUTE);
            if(attributeValue!=null&&(attributeValue.getProperties()&(BluetoothGattCharacteristic.PROPERTY_READ|BluetoothGattCharacteristic.PROPERTY_WRITE))!=(BluetoothGattCharacteristic.PROPERTY_READ|BluetoothGattCharacteristic.PROPERTY_WRITE))attributeValue=null;
            remote=service.getCharacteristic(REMOTE);BluetoothGattCharacteristic update=service.getCharacteristic(UPDATE);
            remoteProperties=remote==null?0:remote.getProperties();entityProperties=update==null?0:update.getProperties();
            boolean remoteEvents=remote!=null && (remote.getProperties() & (BluetoothGattCharacteristic.PROPERTY_WRITE|BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE))!=0 && subscribe(remote);
            if(!remoteEvents)remote=null;
            boolean entityEvents=update!=null && (update.getProperties() & BluetoothGattCharacteristic.PROPERTY_WRITE)!=0 && subscribe(update);
            if(entityEvents) {
                // CCCDs are queued first: Apple requires notification subscription before registration writes.
                queue.add(new Operation(update,new byte[]{0,0,1}));
                queue.add(new Operation(update,new byte[]{2,0,1,2,3}));
            }
            if(!remoteEvents && !entityEvents && relay==null){close("This iPhone exposes no usable media or companion characteristics");return;}
            mediaAvailable=remoteEvents||entityEvents;status="Subscribing to iPhone media";pump();
        }catch(SecurityException denied){close("iPhone media permission was revoked");}
    }
    private void complete(BluetoothGatt peer,Object item,int code) {
        if(peer!=gatt || inFlight==null || inFlight.read || (inFlight.characteristic!=item && inFlight.descriptor!=item))return;
        lastGattStatus=code;
        if(code!=BluetoothGatt.GATT_SUCCESS){lastFailedOperation=inFlight.label();lastFailedGattStatus=code;}
        if(code!=BluetoothGatt.GATT_SUCCESS&&inFlight.isServiceChanged()){
            // Android also supplies onServiceChanged. A rejected optional indication
            // subscription must not clear the independent companion/music channels.
            inFlight=null;rejected++;serviceNote="service-change indications unavailable (GATT "+code+")";pump();return;
        }
        if(code!=BluetoothGatt.GATT_SUCCESS&&inFlight.lookupKey>=0){
            int key=inFlight.lookupKey;inFlight=null;if(!queue.isEmpty()&&queue.peekFirst().lookupKey==key&&queue.peekFirst().read)queue.removeFirst();rejected++;pump();return;
        }
        if(code!=BluetoothGatt.GATT_SUCCESS&&relay!=null&&inFlight.isMedia()){
            // Denied optional music access must not take down working directions.
            mediaAvailable=false;media.clear();remote=null;attributeValue=null;inFlight=null;
            queue.removeIf(Operation::isMedia);rejected++;mediaNote="music unavailable (GATT "+code+"); confirm authorization and reconnect";pump();return;
        }
        if(code!=BluetoothGatt.GATT_SUCCESS){close("iPhone "+inFlight.label()+" failed (GATT "+code+"). Reconnect after checking iPhone sharing and authorization. No control was retried.");return;}
        inFlight=null;pump();
    }
    private void changed(BluetoothGatt peer,UUID id,byte[] data) {
        if(peer!=gatt)return;
        if(CHANGED.equals(id)){rediscover();return;}
        if(SNAPSHOT.equals(id)){readCompanion();return;}
        try {
            PhoneIntegrations phone=PhoneIntegrations.get(context);
            if(!mediaAvailable)return;
            if(!phone.enabled("music")||!phone.prefs().getString("musicSource","android").equals("iphone")){media.clear();return;}
            if(REMOTE.equals(id)){if(data==null || data.length>512){rejected++;return;}media.supported(data);}
            else if(UPDATE.equals(id)){
                media.update(data,SystemClock.elapsedRealtime());updates++;
                int key=(data[0]&255)*4+(data[1]&255);long version=++attributeVersions[key];
                if((data[2]&1)!=0&&attributeValue!=null&&queue.size()<=14){String session=media.session();queue.add(new Operation(attributeValue,key,version,session,false));queue.add(new Operation(attributeValue,key,version,session,true));pump();}
            }
        }catch(Exception malformed){rejected++;}
    }
    private void scheduleCompanionRead(BluetoothGatt expected){handler.postDelayed(()->{if(gatt==expected&&relay!=null){readCompanion();scheduleCompanionRead(expected);}},timeouts,10000);}
    private void readCompanion(){
        if(relay==null||gatt==null||!PhoneIntegrations.get(context).enabled("navigation"))return;
        if(inFlight!=null&&inFlight.read)return;
        for(Operation op:queue)if(op.read)return;
        if(queue.size()<16){queue.add(new Operation(relay));pump();}
    }
    private void readComplete(BluetoothGatt peer,BluetoothGattCharacteristic characteristic,byte[] data,int code){
        if(peer!=gatt||inFlight==null||!inFlight.read||inFlight.characteristic!=characteristic)return;
        lastGattStatus=code;if(code!=BluetoothGatt.GATT_SUCCESS){lastFailedOperation=inFlight.label();lastFailedGattStatus=code;}
        if(inFlight.lookupKey>=0){
            Operation op=inFlight;
            try{if(code==BluetoothGatt.GATT_SUCCESS&&op.valid()){media.update(AppleMediaCodec.extended(op.lookupKey/4,op.lookupKey%4,data),SystemClock.elapsedRealtime());updates++;}else rejected++;}
            catch(Exception invalid){rejected++;}inFlight=null;pump();return;
        }
        if(code!=BluetoothGatt.GATT_SUCCESS){close("iPhone data read failed (GATT "+code+"). Confirm pairing and reconnect.");return;}
        try{if(PhoneIntegrations.get(context).enabled("navigation")){if(companion.update(data,SystemClock.elapsedRealtime()))updates++;else rejected++;}}
        catch(Exception invalid){rejected++;}
        inFlight=null;pump();
    }
    private void rediscover(){
        // Recreate the GATT client so old callbacks/queued controls cannot enter the new session.
        BluetoothDevice device=selected;if(device!=null)connectSession(device);
    }
    static boolean canReconnect(int attempts){return attempts>=0&&attempts<MAX_RECONNECT_ATTEMPTS;}
    private final BluetoothGattCallback callback=new BluetoothGattCallback(){
        @Override public void onConnectionStateChange(BluetoothGatt peer,int code,int state){handler.post(()->{
            if(peer!=gatt)return;
            lastGattStatus=code;
            if(code!=BluetoothGatt.GATT_SUCCESS || state==BluetoothProfile.STATE_DISCONNECTED){
                BluetoothDevice retry=selected;close("iPhone disconnected (GATT "+code+")");
                if(retry!=null&&StarlinkService.running()&&PhoneIntegrations.get(context).prefs().getBoolean("iphoneReconnect",false)&&canReconnect(reconnectAttempts)){
                    long delay=Math.min(30000,1000L<<Math.min(reconnectAttempts++,5));status="iPhone disconnected · reconnecting automatically";
                    handler.postDelayed(()->{if(selected==retry&&StarlinkService.running())connectSession(retry);},timeouts,delay);
                }else if(retry!=null&&!canReconnect(reconnectAttempts)){status="iPhone reconnect limit reached · reconnect from Apps & integrations";
                }return;
            }
            if(state==BluetoothProfile.STATE_CONNECTED)try{status="Discovering iPhone media";if(!peer.discoverServices())close("iPhone service discovery could not start");}catch(SecurityException denied){close("iPhone media permission was revoked");}
        });}
        @Override public void onServicesDiscovered(BluetoothGatt peer,int code){handler.post(()->discovered(peer,code));}
        @Override public void onServiceChanged(BluetoothGatt peer){handler.post(()->{if(peer==gatt)rediscover();});}
        @Override public void onDescriptorWrite(BluetoothGatt peer,BluetoothGattDescriptor descriptor,int code){handler.post(()->complete(peer,descriptor,code));}
        @Override public void onCharacteristicWrite(BluetoothGatt peer,BluetoothGattCharacteristic c,int code){handler.post(()->complete(peer,c,code));}
        @Override public void onCharacteristicRead(BluetoothGatt peer,BluetoothGattCharacteristic c,byte[] value,int code){byte[] copy=value==null?new byte[0]:value.clone();handler.post(()->readComplete(peer,c,copy,code));}
        @SuppressWarnings("deprecation") @Override public void onCharacteristicRead(BluetoothGatt peer,BluetoothGattCharacteristic c,int code){onCharacteristicRead(peer,c,c.getValue(),code);}
        @Override public void onCharacteristicChanged(BluetoothGatt peer,BluetoothGattCharacteristic c,byte[] value){
            if(value==null || value.length>512){handler.post(()->{if(peer==gatt)rejected++;});return;}
            byte[] copy=value.clone();handler.post(()->changed(peer,c.getUuid(),copy));
        }
        @SuppressWarnings("deprecation") @Override public void onCharacteristicChanged(BluetoothGatt peer,BluetoothGattCharacteristic c){byte[] value=c.getValue();onCharacteristicChanged(peer,c,value);}
    };
}

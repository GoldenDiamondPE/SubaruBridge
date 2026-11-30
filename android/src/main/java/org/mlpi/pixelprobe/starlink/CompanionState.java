package org.mlpi.pixelprobe.starlink;
import org.json.JSONObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
/** Session-only companion information. Old, replayed and disconnected routes cannot look live. */
final class CompanionState {
    static {System.loadLibrary("subarubridge_core");}
    private static native byte[] nativeDecode(byte[] data);
    private JSONObject value;private long sequence=-1,received;
    synchronized void clear(){value=null;sequence=-1;received=0;}
    synchronized long ageMs(long now){return value==null||now<received?-1:now-received;}
    synchronized boolean update(byte[] data,long now)throws Exception{
        byte[] normalized=nativeDecode(data);if(normalized==null)throw new IOException("Companion snapshot unavailable");
        JSONObject response=new JSONObject(new String(normalized,StandardCharsets.UTF_8));
        if(!response.optBoolean("ok"))throw new IOException("Invalid companion snapshot");
        JSONObject incoming=response.getJSONObject("snapshot");long next=incoming.getLong("sequence");
        if(next<=sequence)return false;value=incoming;sequence=next;received=now;return true;
    }
    synchronized JSONObject snapshot(long now){
        if(value==null||now<received||now-received>30000)return null;
        try{
            JSONObject copy=new JSONObject(value.toString()),route=copy.optJSONObject("route");
            // Location age is measured on the iPhone at receipt; it keeps advancing
            // while this immutable snapshot waits for the next Bluetooth read.
            if(route!=null)route.put("ageSeconds",Math.min(604800,route.getLong("ageSeconds")+(now-received)/1000));
            return copy;
        }catch(Exception impossible){return null;}
    }
}

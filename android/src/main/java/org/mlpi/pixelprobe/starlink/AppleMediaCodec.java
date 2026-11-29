package org.mlpi.pixelprobe.starlink;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/** The same original Rust decoder can be used by any platform through its C API. */
final class AppleMediaCodec {
    static { System.loadLibrary("subarubridge_core"); }
    static JSONObject decode(byte[] input) throws Exception {
        if(input==null || input.length>512)throw new IOException("AMS input limit");
        byte[] output=nativeDecode(input);
        if(output==null || output.length>8192)throw new IOException("AMS decoder unavailable");
        JSONObject value=new JSONObject(new String(output,StandardCharsets.UTF_8));
        if(!value.optBoolean("ok"))throw new IOException("Invalid AMS update");
        return value;
    }
    static byte[] extended(int entity,int attribute,byte[] value)throws IOException{
        if(entity<0||entity>2||attribute<0||attribute>3||value==null||value.length>512)throw new IOException("AMS attribute limit");
        int length=Math.min(509,value.length);byte[] packet=new byte[length+3];packet[0]=(byte)entity;packet[1]=(byte)attribute;packet[2]=(byte)(value.length>509?1:0);System.arraycopy(value,0,packet,3,length);return packet;
    }
    private static native byte[] nativeDecode(byte[] input);
}

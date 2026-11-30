package org.mlpi.pixelprobe.starlink;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Original decoder for Apple's public ANCS wire format. No notification actions. */
final class AncsCodec {
    private static final int[] IDENTIFY={0},DETAILS={0,1,2,3,4};
    static final int MAX_RESPONSE=1024;
    static final class Event {
        final int kind,flags,category;final long uid;
        Event(int kind,int flags,int category,long uid){this.kind=kind;this.flags=flags;this.category=category;this.uid=uid;}
    }
    private static long uid(byte[] data,int at){long value=0;for(int n=0;n<4;n++)value|=(data[at+n]&255L)<<(8*n);return value;}
    static Event event(byte[] data)throws IOException{
        if(data==null||data.length!=8||(data[0]&255)>2)throw new IOException("Invalid ANCS event");
        return new Event(data[0]&255,data[1]&255,data[2]&255,uid(data,4));
    }
    private static int maximum(int id){switch(id){case 0:return 256;case 1:case 2:return 128;case 3:return 384;case 4:return 10;default:throw new IllegalArgumentException("Unsupported ANCS attribute");}}
    static byte[] request(long uid,boolean details){
        if(uid<0||uid>0xffffffffL)throw new IllegalArgumentException("Invalid notification identifier");
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();bytes.write(0);
        for(int n=0;n<4;n++)bytes.write((int)(uid>>>(8*n))&255);
        for(int id:details?DETAILS:IDENTIFY){bytes.write(id);if(id>=1&&id<=3){int limit=maximum(id);bytes.write(limit&255);bytes.write(limit>>>8);}}
        return bytes.toByteArray();
    }
    static final class Decoder {
        private final long uid;private final int[] attributes;
        private final ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        private boolean done;
        Decoder(long uid,boolean details){this.uid=uid;attributes=details?DETAILS:IDENTIFY;}
        Map<Integer,String> feed(byte[] fragment)throws IOException{
            if(done||fragment==null||fragment.length>512||bytes.size()+fragment.length>MAX_RESPONSE)throw new IOException("Invalid ANCS stream");
            bytes.write(fragment);byte[] data=bytes.toByteArray();if(data.length<5)return null;
            if(data[0]!=0||uid(data,1)!=uid)throw new IOException("Unexpected ANCS response");
            int at=5;Map<Integer,String> fields=new LinkedHashMap<>();
            for(int wanted:attributes){
                if(data.length-at<3)return null;int id=data[at]&255,length=(data[at+1]&255)|((data[at+2]&255)<<8);at+=3;
                if(id!=wanted||length>maximum(wanted))throw new IOException("Unexpected ANCS attribute");
                if(data.length-at<length)return null;
                String value=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(data,at,length)).toString();
                if(id==4&&!value.isEmpty()&&(!value.matches("[0-9]{1,10}")||Long.parseLong(value)>0xffffffffL))throw new IOException("Invalid ANCS message size");
                fields.put(id,value);at+=length;
            }
            if(at!=data.length)throw new IOException("Trailing ANCS data");
            done=true;return Collections.unmodifiableMap(fields);
        }
    }
}

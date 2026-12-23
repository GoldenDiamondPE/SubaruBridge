package org.mlpi.pixelprobe.starlink;

import android.content.Context;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;
import java.net.URLEncoder;

/** Synthetic factory-address exchange through the actual Android JNI boundary. */
final class FactoryLinkChecks {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static int checksum(byte[] data){int sum=0;for(int i=0;i<data.length;i+=2)sum+=((data[i]&255)<<8)|(i+1<data.length?data[i+1]&255:0);while((sum>>>16)!=0)sum=(sum&65535)+(sum>>>16);return (~sum)&65535;}
    private static byte[] packet(int seq,int ack,int flags,byte[] payload){
        return packet(seq,ack,flags,payload,8192);
    }
    private static byte[] packet(int seq,int ack,int flags,byte[] payload,int window){
        byte[] tcp=ByteBuffer.allocate(20+payload.length).order(ByteOrder.BIG_ENDIAN).putShort((short)39400).putShort((short)80).putInt(seq).putInt(ack).put((byte)0x50).put((byte)flags).putShort((short)window).putInt(0).put(payload).array();
        byte[] pseudo=ByteBuffer.allocate(12+tcp.length).put(new byte[]{(byte)192,(byte)168,0,1,(byte)192,(byte)168,1,1,0,6}).putShort((short)tcp.length).put(tcp).array();
        ByteBuffer.wrap(tcp).putShort(16,(short)checksum(pseudo));
        byte[] ip=ByteBuffer.allocate(20+tcp.length).put(new byte[]{0x45,0}).putShort((short)(20+tcp.length)).putInt(0).put((byte)64).put((byte)6).putShort((short)0).put(new byte[]{(byte)192,(byte)168,0,1,(byte)192,(byte)168,1,1}).put(tcp).array();
        ByteBuffer.wrap(ip).putShort(10,(short)checksum(Arrays.copyOf(ip,20)));
        ByteArrayOutputStream wire=new ByteArrayOutputStream();wire.write(0xc0);for(byte b:ip){int value=b&255;if(value==0xc0){wire.write(0xdb);wire.write(0xdc);}else if(value==0xdb){wire.write(0xdb);wire.write(0xdd);}else wire.write(value);}wire.write(0xc0);return wire.toByteArray();
    }
    private static byte[] first(byte[] wire){ByteArrayOutputStream out=new ByteArrayOutputStream();boolean escaped=false;for(byte b:wire){int value=b&255;if(value==0xc0){if(out.size()>0)return out.toByteArray();continue;}if(escaped){out.write(value==0xdc?0xc0:0xdb);escaped=false;}else if(value==0xdb)escaped=true;else out.write(value);}throw new AssertionError("No factory response");}
    private static final class Browser implements AutoCloseable {
        final RustCore core=new RustCore(6401);
        final StarlinkRouter router;
        int client=101,server;long now=2;
        Browser(Context context)throws Exception{
            router=new StarlinkRouter(context);
            byte[] syn=first(core.feed(packet(100,0,2,new byte[0]),0).wire);
            server=ByteBuffer.wrap(syn).getInt(24)+1;core.feed(packet(client,server,16,new byte[0]),1);
        }
        String request(String method,String target,String body,boolean closedWindow)throws Exception{
            byte[] content=body.getBytes(StandardCharsets.UTF_8);
            byte[] raw=(method+" "+target+" HTTP/1.1\r\nHost: 192.168.1.1\r\nContent-Type: application/x-www-form-urlencoded\r\nContent-Length: "+content.length+"\r\n\r\n"+body).getBytes(StandardCharsets.UTF_8);
            RustCore.Batch inbound=core.feed(packet(client,server,24,raw,closedWindow?0:8192),now++);client+=raw.length;
            check(inbound.requests.size()==1,"Factory browser request stalled before Android: "+target);
            RustCore.Request received=inbound.requests.get(0);
            check(Arrays.equals(received.bytes,raw),"Factory HTTP request changed during transport");
            // Same parser/router as the car, explicitly labeled as a synthetic fixture.
            LocalHttp.Response response=router.handle(LocalHttp.parse(received.bytes),"factory-fixture");
            check(response.status==200,"Factory browser route rejected: "+target);
            byte[] wire=core.respond(received.connection,response.wire,response.close,now++).wire;
            if(closedWindow){
                check(wire.length==0,"Ignored the closed browser receive window");
                now+=400;wire=core.tick(now++).wire;
                check(wire.length>0,"Page froze without a window probe");
            }
            ByteArrayOutputStream collected=new ByteArrayOutputStream();int segments=0;
            while(wire.length>0){
                check(++segments<1024,"Factory page did not finish");byte[] p=first(wire);
                check(Arrays.equals(Arrays.copyOfRange(p,16,20),new byte[]{(byte)192,(byte)168,0,1}),"Page bytes addressed to wrong peer");
                int offset=20+((p[32]&255)>>>4)*4,length=p.length-offset;
                check(length>0 && ByteBuffer.wrap(p).getInt(24)==server,"Unexpected or repeated page segment");
                collected.write(p,offset,length);server+=length;
                // Reopening is reported in this ACK; the earlier window update was lost.
                wire=core.feed(packet(client,server,16,new byte[0]),now++).wire;
            }
            check(Arrays.equals(collected.toByteArray(),response.wire),"Factory page was truncated or duplicated");
            String page=new String(collected.toByteArray(),StandardCharsets.UTF_8);
            return page.substring(page.indexOf("\r\n\r\n")+4);
        }
        String get(String target,boolean closed)throws Exception{return request("GET",target,"",closed);}
        String submit(String html)throws Exception{
            Matcher fields=Pattern.compile("<input type=\"hidden\" name=\"([^\"]+)\" value=\"([^\"]*)\">").matcher(html);
            StringBuilder body=new StringBuilder();while(fields.find()){
                if(body.length()>0)body.append('&');body.append(URLEncoder.encode(fields.group(1),"UTF-8")).append('=').append(URLEncoder.encode(fields.group(2),"UTF-8"));
            }
            check(body.length()>0,"No server-issued touch form");
            return request("POST","/subarubridge-diag/basic",body.toString(),true);
        }
        public void close(){core.close();}
    }
    private static void navigationAndRefresh(Context context)throws Exception{
        try(Browser browser=new Browser(context)){
            String home=browser.request("POST",StarlinkRouter.ENTRY,"pvr=synthetic",true);
            check(home.contains("id=\"phone-clock\"")&&home.contains("content=\"10;url=/subarubridge-diag/dashboard\""),"Bootstrap omitted live read-only refresh");
            check(home.contains("id=\"start-basic\" class=\"touch-submit\"") && home.contains("<button id=\"tile-music\""),
                    "Home lost the native touch targets");
            LocalHttp.Request refresh = LocalHttp.parse(("GET /subarubridge-diag/dashboard HTTP/1.1\r\n"
                    + "Host: 192.168.1.1\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
            browser.router.requestTouchCheck();
            check(new String(browser.router.handle(refresh).wire, StandardCharsets.UTF_8).contains("phone-clock"),
                    "Phone preview consumed car touch check");
            String checkPage = new String(browser.router.handle(refresh, "bluetooth").wire, StandardCharsets.UTF_8);
            check(checkPage.contains("type=\"checkbox\"") && checkPage.contains("touch-button")
                    && checkPage.contains("touch-link") && checkPage.contains("60;url=/subarubridge-diag/dashboard"),
                    "Bluetooth touch check missing or no timed return");
            check(new String(browser.router.handle(refresh, "bluetooth").wire, StandardCharsets.UTF_8).contains("phone-clock"),
                    "Touch check repeated after one refresh");
            for (String target : new String[]{"touch-button","touch-link"}) {
                String page = browser.get("/subarubridge-diag/"+target,false);
                check(page.contains("Touches received: 0"), "Check entry counted as a tap");
                check(browser.submit(page).contains("Touches received: 1"), "Touch check failed from "+target);
            }
            String run="factory-input-064",basic="/subarubridge-diag/basic?run="+run+"&screen=";
            browser.get(basic+"1",false);String touch=browser.get(basic+"2",true);
            for(int n=1;n<=3;n++){
                touch=browser.submit(touch);check(touch.contains("Touches received: "+n),"Factory touch response did not advance");
                check(!touch.contains("http-equiv=\"refresh\""),"POST touch result could replay on a timer");
            }
            browser.submit(browser.get(basic+"3",false));browser.submit(browser.get(basic+"4",false));
            org.json.JSONObject status=new org.json.JSONObject(browser.get("/subarubridge-diag/status?run="+run,false));
            check(status.getInt("touches")==3&&status.getInt("dataChecks")==1&&status.getBoolean("summarySaved"),"Factory walkthrough was not acknowledged");
            check(browser.get("/subarubridge-diag/dashboard",true).contains("id=\"phone-clock\""),"Dashboard refresh stalled after touch forms");
            for(String app:new String[]{"music","navigation","calls","messages","notifications"})
                check(browser.get("/subarubridge-diag/apps/"+app,true).contains("class=\"hero\""),"Factory app tile did not load: "+app);
        }
    }
    static void run(Context context)throws Exception{
        try(RustCore core=new RustCore(5901)){
            byte[] syn=first(core.feed(packet(100,0,2,new byte[0]),0).wire);
            check(Arrays.equals(Arrays.copyOfRange(syn,16,20),new byte[]{(byte)192,(byte)168,0,1}),"JNI response used bench IP instead of factory IP");
            check((syn[33]&255)==0x12,"Factory SYN not acknowledged");int server=ByteBuffer.wrap(syn).getInt(24)+1;
            core.feed(packet(101,server,16,new byte[0]),1);
            byte[] request="GET /version HTTP/1.0\r\n\r\n".getBytes(StandardCharsets.US_ASCII);
            RustCore.Batch batch=core.feed(packet(101,server,24,request),2);check(batch.requests.size()==1,"Factory HTTP did not reach Android");
            RustCore.Request received=batch.requests.get(0);LocalHttp.Response response=StarlinkRuntime.get(context).router.handle(received.bytes);
            byte[] reply=first(core.respond(received.connection,response.wire,true,3).wire);
            check(Arrays.equals(Arrays.copyOfRange(reply,16,20),new byte[]{(byte)192,(byte)168,0,1}),"HTTP returned to wrong peer");
            int offset=20+((reply[32]&255)>>>4)*4;check(new String(reply,offset,reply.length-offset,StandardCharsets.UTF_8).startsWith("HTTP/1.1 200"),"Factory HTTP response missing");
        }
        navigationAndRefresh(context);
    }
}

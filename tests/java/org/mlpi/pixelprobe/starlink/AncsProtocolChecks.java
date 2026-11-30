package org.mlpi.pixelprobe.starlink;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Synthetic ANCS bytes only; never reads a phone or sends a notification action. */
public final class AncsProtocolChecks {
    private static int checks;
    private static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    private interface Checked {void run()throws Exception;}
    private static void invalid(Checked action)throws Exception{try{action.run();throw new AssertionError("Malformed ANCS input accepted");}catch(IOException expected){checks++;}}
    private static void uid(ByteArrayOutputStream out,long uid){for(int n=0;n<4;n++)out.write((int)(uid>>>(8*n))&255);}
    private static byte[] event(int kind,int category,long uid){ByteArrayOutputStream out=new ByteArrayOutputStream();out.write(kind);out.write(0);out.write(category);out.write(1);uid(out,uid);return out.toByteArray();}
    private static byte[] response(long uid,String...values)throws Exception{
        ByteArrayOutputStream out=new ByteArrayOutputStream();out.write(0);uid(out,uid);
        for(int id=0;id<values.length;id++){byte[] data=values[id].getBytes(StandardCharsets.UTF_8);out.write(id);out.write(data.length&255);out.write(data.length>>>8);out.write(data);}
        return out.toByteArray();
    }
    private static void complete(AncsState state,AncsState.Fetch fetch,long now,String...fields)throws Exception{
        check(fetch!=null&&state.begin(fetch,now),"Fetch did not start");check(state.data(response(fetch.uid,fields),now),"Response did not complete");
    }
    public static void run()throws Exception{
        checks=0;
        long id=0xffffffffL;byte[] request=AncsCodec.request(id,true);
        check(Arrays.equals(Arrays.copyOf(request,6),new byte[]{0,-1,-1,-1,-1,0}),"UID byte order or command was incorrect");
        check(request.length<=20&&request[6]==1&&request[7]==(byte)128&&request[8]==0,"Title bound encoding was incorrect");
        check(AncsCodec.event(event(0,1,id)).uid==id,"Unsigned notification UID was lost");
        byte[] raw=response(id,"com.apple.MobileSMS","Synthetic sender","","Hello 🌎 <&>","99");
        for(int split=0;split<raw.length;split++){
            AncsCodec.Decoder decoder=new AncsCodec.Decoder(id,true);
            check(decoder.feed(Arrays.copyOfRange(raw,0,split))==null,"Fragment completed early");
            check(decoder.feed(Arrays.copyOfRange(raw,split,raw.length)).get(3).equals("Hello 🌎 <&>"),"Split UTF-8 response changed");
        }
        AncsCodec.Decoder tiny=new AncsCodec.Decoder(id,true);Map<Integer,String> result=null;
        for(byte b:raw)result=tiny.feed(new byte[]{b});check(result.get(1).equals("Synthetic sender"),"Single-byte fragmentation failed");
        invalid(()->AncsCodec.event(new byte[7]));byte[] reserved=event(3,1,1);invalid(()->AncsCodec.event(reserved));
        invalid(()->new AncsCodec.Decoder(1,true).feed(raw));
        byte[] command=raw.clone();command[0]=2;invalid(()->new AncsCodec.Decoder(id,true).feed(command));
        byte[] extra=Arrays.copyOf(raw,raw.length+1);invalid(()->new AncsCodec.Decoder(id,true).feed(extra));
        byte[] tooLong=response(1,"a".repeat(257));invalid(()->new AncsCodec.Decoder(1,false).feed(tooLong));
        byte[] badUtf=response(1,"ab");badUtf[8]=(byte)0xc3;invalid(()->new AncsCodec.Decoder(1,false).feed(badUtf));
        byte[] badSize=response(1,"com.apple.MobileSMS","title","","body","oops");invalid(()->new AncsCodec.Decoder(1,true).feed(badSize));
        invalid(()->new AncsCodec.Decoder(1,true).feed(new byte[513]));
        byte[] wrongOrder=response(1,"app");wrongOrder[5]=1;invalid(()->new AncsCodec.Decoder(1,false).feed(wrongOrder));

        AncsState state=new AncsState();state.source(event(0,4,1),100,true);
        AncsState.Fetch identify=state.next(100);check(!identify.details&&identify.command().length==6,"Message body fetched before identifying the app");
        complete(state,identify,100,"com.apple.MobileSMS");AncsState.Fetch details=state.next(100);check(details.details,"Messages attributes were not queued");
        complete(state,details,100,"com.apple.MobileSMS","Private sender","","Secret preview\u0000","99");
        check(state.alerts(false,100).size()==1&&state.alerts(false,100).get(0).message.equals("Secret preview"),"Text preview or control filtering failed");
        check(state.alerts(false,100).get(0).shortened,"Shortened preview was not identified");
        check(!state.summary(100).toString().contains("Private sender")&&!state.summary(100).toString().contains("Secret preview"),"Content entered diagnostics");
        List<AncsState.Alert> copy=state.alerts(false,100);copy.clear();check(state.alerts(false,100).size()==1,"External list mutation changed the feed");
        state.source(event(2,4,1),101,true);check(state.alerts(false,101).isEmpty(),"Removed text stayed visible");

        state.source(event(0,4,2),102,true);complete(state,state.next(102),102,"com.example.other-social-app");
        check(state.next(102)==null&&state.alerts(false,102).isEmpty(),"Other app content was requested or labeled as a text");
        state.source(event(0,1,3),103,false);check(state.alerts(true,103).size()==1&&state.next(103)==null,"Source-only call alert failed");
        state.source(event(2,1,3),104,false);check(state.alerts(true,104).isEmpty(),"Ended call alert remained visible");
        state.source(event(0,1,8),105,true);AncsState.Fetch vanished=state.next(105);state.begin(vanished,105);state.missing(vanished);
        check(state.alerts(true,105).isEmpty()&&!state.awaiting(vanished),"Invalid-UID error retained a vanished call");
        state.source(event(0,1,9),106,true);AncsState.Fetch older=state.next(106);state.begin(older,106);state.source(event(1,1,9),107,true);state.missing(older);
        check(state.alerts(true,107).size()==1&&state.next(107)!=null,"Old invalid-UID error removed a newer notification revision");state.clear();

        state.source(event(0,1,4),200,true);AncsState.Fetch old=state.next(200);check(state.begin(old,200),"Initial call fetch failed");
        state.source(event(1,1,4),201,true);state.data(response(4,"com.apple.mobilephone","Old caller","","","0"),202);
        check(state.alerts(true,202).get(0).title.isEmpty(),"Stale attributes overwrote a modified call");
        complete(state,state.next(202),202,"com.apple.mobilephone","New caller","","","0");
        check(state.alerts(true,202).get(0).title.equals("New caller"),"Modified call was not updated");
        state.source(event(0,1,5),203,true);AncsState.Fetch removed=state.next(203);check(state.begin(removed,203),"Call fetch failed");
        state.source(event(2,1,5),204,true);state.data(response(5,"com.apple.mobilephone","Late caller","","","0"),205);
        check(state.alerts(true,205).size()==1,"Late attributes resurrected a removed call");
        state.clear();check(state.alerts(true,206).isEmpty()&&state.alerts(false,206).isEmpty(),"Disconnect retained notifications");
        invalid(()->state.data(response(4,"com.apple.mobilephone"),207));

        state.source(event(0,1,6),300,false);
        for(int n=10;n<70;n++)state.source(event(0,4,n),300,true);
        check((Integer)state.summary(300).get("retainedAlerts")<=AncsState.LIMIT,"Feed was unbounded");
        check((Integer)state.summary(300).get("queuedFetches")<=AncsState.LIMIT,"Fetch queue was unbounded");
        check(state.alerts(true,300).size()==1,"Message flood displaced the current call");
        check(state.alerts(true,300+AncsState.CALL_TTL+1).isEmpty(),"Incoming-call fallback never expired");
        check((Integer)state.summary(300+AncsState.TTL+1).get("retainedAlerts")==0,"Old notifications never expired");
        state.source(event(0,1,7),500,false);check(state.alerts(true,499).isEmpty(),"Clock reversal retained a future alert");
    }
    public static void main(String[] args)throws Exception{run();System.out.println("ANCS protocol/state: PASS ("+checks+" checks)");}
}

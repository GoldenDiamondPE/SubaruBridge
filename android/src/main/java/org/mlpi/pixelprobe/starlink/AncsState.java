package org.mlpi.pixelprobe.starlink;

import java.io.IOException;
import java.util.*;

/** Session-only, bounded iPhone call alerts and Messages previews. Never persisted. */
final class AncsState {
    static final int LIMIT=20;
    static final long TTL=30*60*1000L,CALL_TTL=2*60*1000L;
    static final class Alert {
        final int category;final String title,subtitle,message;final boolean shortened,preExisting;
        Alert(Entry e){category=e.category;title=e.title;subtitle=e.subtitle;message=e.message;shortened=e.shortened;preExisting=(e.flags&4)!=0;}
    }
    static final class Fetch {
        final long uid,version;final boolean details;
        Fetch(Entry e,boolean details){uid=e.uid;version=e.version;this.details=details;}
        byte[] command(){return AncsCodec.request(uid,details);}
    }
    private static final class Entry {
        final long uid,version,received;final int category,flags;
        String title="",subtitle="",message="";boolean text,shortened;
        Entry(AncsCodec.Event e,long version,long now){uid=e.uid;this.version=version;received=now;category=e.category;flags=e.flags;}
        boolean call(){return category>=1&&category<=3;}
    }
    private final LinkedHashMap<Long,Entry> entries=new LinkedHashMap<>();
    private final ArrayDeque<Fetch> waiting=new ArrayDeque<>();
    private long revision,events,completed,rejected;
    private Fetch active;private AncsCodec.Decoder decoder;
    synchronized void clear(){entries.clear();waiting.clear();active=null;decoder=null;revision++;}
    private static String clean(String value){return value==null?"":value.replaceAll("[\\p{Cntrl}&&[^\\n\\t]]","");}
    private void queue(Entry entry,boolean details){
        waiting.removeIf(f->f.uid==entry.uid);while(waiting.size()>=LIMIT)waiting.removeLast();
        Fetch fetch=new Fetch(entry,details);if(entry.call())waiting.addFirst(fetch);else waiting.addLast(fetch);
    }
    synchronized void source(byte[] data,long now,boolean attributes)throws IOException{
        AncsCodec.Event event;
        try{event=AncsCodec.event(data);}catch(IOException e){rejected++;throw e;}
        purge(now);events++;
        entries.remove(event.uid);waiting.removeIf(f->f.uid==event.uid);
        if(event.kind==2)return;
        // Other/social categories need identification before any message text is fetched.
        if(event.category>4)return;
        Entry entry=new Entry(event,++revision,now);entries.put(event.uid,entry);
        while(entries.size()>LIMIT){
            Long oldest=entries.entrySet().stream().filter(e->!e.getValue().call()).map(Map.Entry::getKey).findFirst().orElse(entries.keySet().iterator().next());
            entries.remove(oldest);waiting.removeIf(f->f.uid==oldest);
        }
        if(attributes&&entries.containsKey(event.uid))queue(entry,entry.call());
    }
    private void purge(long now){
        entries.values().removeIf(e->now<e.received||now-e.received>(e.category==1?CALL_TTL:TTL));
        waiting.removeIf(f->!current(f));
    }
    synchronized boolean current(Fetch fetch){Entry entry=entries.get(fetch.uid);return entry!=null&&entry.version==fetch.version;}
    synchronized Fetch next(long now){
        purge(now);if(active!=null)return null;
        while(!waiting.isEmpty()){Fetch next=waiting.removeFirst();if(current(next))return next;}
        return null;
    }
    synchronized boolean begin(Fetch fetch,long now){
        purge(now);if(active!=null||!current(fetch))return false;
        active=fetch;decoder=new AncsCodec.Decoder(fetch.uid,fetch.details);return true;
    }
    synchronized boolean awaiting(Fetch fetch){return active==fetch;}
    synchronized boolean data(byte[] fragment,long now)throws IOException{
        if(active==null){rejected++;throw new IOException("Unsolicited ANCS data");}
        Map<Integer,String> fields;
        try{fields=decoder.feed(fragment);}catch(IOException e){rejected++;throw e;}
        if(fields==null)return false;
        Fetch finished=active;active=null;decoder=null;purge(now);
        Entry entry=entries.get(finished.uid);if(entry==null||entry.version!=finished.version)return true;
        String app=fields.getOrDefault(0,"");
        if(!entry.call()&&!"com.apple.MobileSMS".equalsIgnoreCase(app)){entries.remove(entry.uid);return true;}
        entry.text=!entry.call();
        if(!finished.details){queue(entry,true);return true;}
        entry.title=clean(fields.get(1));entry.subtitle=clean(fields.get(2));entry.message=clean(fields.get(3));
        String size=fields.getOrDefault(4,"");
        entry.shortened=!size.isEmpty()&&Long.parseLong(size)>fields.getOrDefault(3,"").getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
        completed++;return true;
    }
    synchronized void failed(Fetch fetch){if(active==fetch){active=null;decoder=null;}rejected++;}
    synchronized void missing(Fetch fetch){if(current(fetch))entries.remove(fetch.uid);waiting.removeIf(f->f.uid==fetch.uid&&f.version==fetch.version);failed(fetch);}
    synchronized List<Alert> alerts(boolean calls,long now){
        purge(now);List<Alert> result=new ArrayList<>();
        for(Entry entry:entries.values())if(calls?entry.call():entry.text)result.add(new Alert(entry));
        Collections.reverse(result);return result;
    }
    synchronized Map<String,Object> summary(long now){
        purge(now);Map<String,Object> value=new LinkedHashMap<>();value.put("events",events);value.put("completedPreviews",completed);value.put("rejected",rejected);
        value.put("retainedAlerts",entries.size());value.put("queuedFetches",waiting.size());value.put("awaitingAttributes",active!=null);return value;
    }
}

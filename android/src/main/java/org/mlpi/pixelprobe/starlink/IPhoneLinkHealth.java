package org.mlpi.pixelprobe.starlink;

import java.util.*;

/** Bounded public-operation metadata only. Never accepts phone content or identities. */
final class IPhoneLinkHealth {
    static final int LIMIT=40;
    enum Stage { PREPARING, PAIRING, CONNECTING, DISCOVERING, EXCHANGING, CONNECTED, RETRYING, DISCONNECTED, PAUSED, FAILED }
    private final ArrayDeque<Map<String,Object>> events=new ArrayDeque<>();
    private Stage stage=Stage.DISCONNECTED;
    private long session,started,dropped;
    private String operation="none";
    private int result=-1;

    synchronized void begin(long now){session++;started=now;}
    private static String operation(String value){
        if("none".equals(value)||"pairing".equals(value)||"service-change".equals(value))return value;
        return value!=null&&value.matches("(?:service-changed|companion|media-command|media-update|media-attribute|notification-source|notification-data|notification-attributes)-(?:subscribe|read|control|register)")?value:"other";
    }
    synchronized void event(Stage next,String action,int code,long now){
        if(session==0&&events.isEmpty())started=now;
        stage=next;operation=operation(action);result=code;
        Map<String,Object> item=new LinkedHashMap<>();item.put("session",session);
        item.put("elapsedMs",Math.max(0,now-started));item.put("stage",next.name().toLowerCase(Locale.ROOT));
        item.put("operation",operation);item.put("gattResult",code);
        if(events.size()==LIMIT){events.removeFirst();dropped++;}events.addLast(item);
    }
    synchronized Map<String,Object> snapshot(boolean includeEvents){
        Map<String,Object> value=new LinkedHashMap<>();value.put("stage",stage.name().toLowerCase(Locale.ROOT));
        value.put("session",session);value.put("lastOperation",operation);value.put("lastGattResult",result);
        value.put("retainedEvents",events.size());value.put("rotatedEvents",dropped);
        if(includeEvents){List<Map<String,Object>> copy=new ArrayList<>();for(Map<String,Object> item:events)copy.add(new LinkedHashMap<>(item));value.put("recentEvents",copy);}
        return value;
    }
    synchronized String timeline(){
        StringBuilder text=new StringBuilder();
        for(Map<String,Object> item:events){
            text.append("\ns").append(item.get("session")).append(" +").append(((Long)item.get("elapsedMs"))/1000).append("s  ")
                .append(item.get("stage")).append(" · ").append(item.get("operation"));
            if((Integer)item.get("gattResult")>=0)text.append(" · GATT ").append(item.get("gattResult"));
        }
        return text.toString();
    }
}

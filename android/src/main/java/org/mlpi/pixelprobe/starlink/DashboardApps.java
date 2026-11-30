package org.mlpi.pixelprobe.starlink;

import android.content.Context;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.os.SystemClock;
import java.io.IOException;
import java.util.*;

/** Script-free app cards backed by explicit Android adapters, never fictitious success. */
final class DashboardApps {
    private static final String BASE="/subarubridge-diag/apps/";
    private final Context context;
    private final PhoneIntegrations phone;
    private final ActionTickets tickets=new ActionTickets();
    DashboardApps(Context context){this.context=context;phone=PhoneIntegrations.get(context);}
    private String form(String action,String subject,String label){
        return "<form class=\"control-form\" method=\"post\" action=\""+BASE+"action\">"+HtmlView.hidden("action",action)+HtmlView.hidden("subject",subject)
            +HtmlView.hidden("ticket",tickets.issue(action,subject,SystemClock.elapsedRealtime()))+"<button class=\"app-control\" type=\"submit\">"+HtmlView.escape(label)+"</button></form>";
    }
    String perform(Map<String,String> fields) throws LocalHttp.Error {
        if(fields.size()!=3 || !fields.keySet().containsAll(Arrays.asList("action","subject","ticket")))throw new LocalHttp.Error(400,"Invalid app action fields");
        String action=fields.get("action"),subject=fields.get("subject");
        if(!tickets.consume(fields.get("ticket"),action,subject,SystemClock.elapsedRealtime()))throw new LocalHttp.Error(409,"Action expired or already used. Refresh before trying again.");
        if(!phone.unlocked())throw new LocalHttp.Error(403,"Unlock your phone before using personal app controls");
        if(action.startsWith("music-"))return phone.mediaCommand(action.substring(6),subject);
        return phone.queue(action,subject);
    }
    String actionPage(String notice) throws IOException { return new CarUi(context).app("Action prepared", "Review the result below.", "<p>"+HtmlView.escape(notice)+"</p>","music"); }
    String page(String app) throws Exception {
        StringBuilder body=new StringBuilder();String title,subtitle;
        switch(app){
            case "music":
                title="Now playing";subtitle="Your selected music source";
                MediaSnapshot music=phone.music();
                if(music==null){body.append("<h2>No accessible music session</h2><p>Choose Android or iPhone media in phone Integrations. Unlock the Pixel and start your selected player. Android reads require notification access; iPhone media requires its separate authorized Bluetooth connection.</p>");}
                else {
                    body.append("<h2>").append(HtmlView.escape(music.title.isEmpty()?"Music session":music.title)).append("</h2><p class=\"muted\">").append(HtmlView.escape(music.artist)).append("</p><p class=\"small\">")
                        .append(HtmlView.escape(music.state)).append(" · ").append(HtmlView.escape(music.source)).append("</p>");
                    if(!music.album.isEmpty())body.append("<p>").append(HtmlView.escape(music.album)).append("</p>");
                    if(music.positionMs>=0)body.append("<p class=\"small\">").append(time(music.positionMs)).append(music.durationMs>=0?" / "+time(music.durationMs):"").append(" · Refresh for current position</p>");
                    if(music.truncated)body.append("<p class=\"small\">Some iPhone text is shortened by Bluetooth.</p>");
                    String[] verbs={"previous","play","pause","next"},labels={"Previous","Play","Pause","Next"};
                    for(int i=0;i<verbs.length;i++)if(music.commands.contains(verbs[i]))body.append(form("music-"+verbs[i],music.target,labels[i]));
                }
                if(!phone.prefs().getString("musicSource","android").equals("iphone"))body.append(form("spotify","","Prepare Spotify on Android"));
                body.append("<p class=\"small\">For Taurus, start playback on the iPhone. Audio uses normal Bluetooth media pairing. Commands are requests; refresh to confirm the music app's state.</p>");break;
            case "navigation":
                title="Directions";subtitle="Directions shared by your phones";
                org.json.JSONObject snapshot=phone.unlocked()&&phone.enabled("navigation")?AppleMediaClient.get(context).companion():null;
                org.json.JSONObject route=snapshot==null?null:snapshot.optJSONObject("route");
                if(route!=null){
                    body.append("<h2>").append(HtmlView.escape(route.getString("instruction"))).append("</h2><p>").append(HtmlView.escape(route.getString("destination"))).append("</p><p>")
                        .append(org.mlpi.pixelprobe.ownership.OwnershipNumbers.displayDistance(route.getLong("distanceMeters")*1000L,!java.util.Locale.getDefault().getCountry().equals("US"))+(java.util.Locale.getDefault().getCountry().equals("US")?" mi":" km")).append(" remaining · ").append((route.getLong("etaSeconds")+59)/60).append(" min estimated</p><p class=\"small\">iPhone · Apple Maps ").append(route.getBoolean("guidance")?"guidance":"route preview").append(" · location sample ").append(route.getLong("ageSeconds")==604800?"unavailable":route.getLong("ageSeconds")+" seconds old").append("</p>");
                }else{
                    PhoneIntegrations.Notice navigation=phone.navigation();
                    if(navigation==null)body.append("<h2>No current directions</h2><p>Share a route from SubaruBridge on iPhone, or start Google Maps on the Pixel with navigation sharing enabled.</p>");
                    else body.append("<h2>").append(HtmlView.escape(navigation.title)).append("</h2><p>").append(HtmlView.escape(navigation.text)).append("</p><p class=\"small\">Android directions · ").append((SystemClock.elapsedRealtime()-navigation.received)/1000).append(" seconds since phone read</p>");
                }
                if(snapshot!=null&&!snapshot.isNull("battery"))body.append("<p class=\"small\">iPhone battery ").append(snapshot.getInt("battery")).append("%</p>");
                if(route==null)body.append(form("navigate","","Prepare favorite destination"));
                body.append("<p class=\"small\">Text instructions and estimates. Live map imagery and other iPhone apps' navigation feeds are not mirrored.</p>");break;
            case "calls":
                title="Phone";subtitle="Your car's normal hands-free calling";
                body.append(iPhoneCards(true));
                body.append("<h2>Call your favorite</h2><p>Set a favorite number in phone Integrations. Prepare it here, then confirm on your phone.</p>").append(form("dial","","Prepare dialer"))
                    .append("<p class=\"small\">Place, answer and end calls using your phone or the Subaru's factory hands-free controls. SubaruBridge does not replace the default dialer or report a call as connected.</p>");break;
            case "messages":
                title="Messages";subtitle="iPhone and Android notification previews";
                body.append(iPhoneCards(false));
                List<PhoneIntegrations.Notice> notices=phone.messages();
                if(notices.isEmpty()&&!phone.enabled("iphoneAlerts"))body.append("<h2>No shared Android messages</h2><p>Enable Share Android messages in phone Integrations and keep the phone unlocked. Android may withhold sensitive notifications.</p>");
                for(PhoneIntegrations.Notice notice:notices){
                    body.append("<article class=\"message-card\"><div class=\"small\">Android message</div><h2>").append(HtmlView.escape(notice.title)).append("</h2><p>").append(HtmlView.escape(notice.text)).append("</p>");
                    if(notice.canReply())body.append(form("reply",notice.id,"Prepare quick reply"));body.append("</article>");
                }
                body.append(form("compose","","Prepare Android SMS")).append("<p class=\"small\">Android replies require confirmation on the Pixel. Read and reply to iPhone messages on the iPhone. Contents are not written to diagnostic reports.</p>");break;
            case "notifications":
                title="Notifications";subtitle="Recent Android app notifications · optional sharing";
                List<PhoneIntegrations.Notice> notifications=phone.notifications();
                if(notifications.isEmpty())body.append("<h2>No shared notifications</h2><p>Enable general notification sharing in phone Integrations and keep the phone unlocked. Android may withhold sensitive content.</p>");
                for(PhoneIntegrations.Notice notice:notifications)body.append("<article class=\"message-card\"><div class=\"small\">").append(HtmlView.escape(notice.source)).append("</div><h2>").append(HtmlView.escape(notice.title)).append("</h2><p>").append(HtmlView.escape(notice.text)).append("</p></article>");
                body.append("<p class=\"small\">Up to 20 notifications, held in memory for at most 30 minutes. Refresh for updates. Contents are excluded from diagnostic exports.</p>");break;
            default:throw new LocalHttp.Error(404,"Unknown dashboard app");
        }
        if(!app.equals("calls")&&AppleMediaClient.get(context).alerts(true).stream().anyMatch(a->a.category==1))body.insert(0,"<p class=\"message-card\"><a href=\""+BASE+"calls\">Incoming iPhone call · open Phone</a></p>");
        String html=new CarUi(context).app(title,subtitle,body.toString(),app);
        // GET-only information cards refresh without replaying a submitted action.
        boolean alerts=phone.enabled("iphoneAlerts");
        if(alerts||app.equals("music")||app.equals("navigation"))html=html.replace("</head>","<meta http-equiv=\"refresh\" content=\""+(alerts&&(app.equals("calls")||app.equals("messages"))?5:10)+";url="+BASE+app+"\"></head>");
        return html;
    }
    private String iPhoneCards(boolean calls){
        if(!phone.enabled("iphoneAlerts"))return "<p class=\"small\">Enable iPhone texts &amp; call alerts in Pixel Integrations to receive iPhone notifications here.</p>";
        if(!phone.unlocked())return "<p>Unlock the Pixel to show iPhone alerts.</p>";
        AppleMediaClient client=AppleMediaClient.get(context);List<AncsState.Alert> alerts=client.alerts(calls);StringBuilder body=new StringBuilder();
        if(alerts.isEmpty())body.append("<h2>").append(calls?"No iPhone call alerts":"No shared iPhone messages").append("</h2><p class=\"small\">").append(HtmlView.escape(client.notificationStatus())).append("</p>");
        for(AncsState.Alert alert:alerts){
            String kind=calls?(alert.category==1?"Incoming call":alert.category==2?"Missed call":"Voicemail"):"Message";
            body.append("<article class=\"message-card iphone-alert\"><div class=\"small\">iPhone · ").append(kind).append(alert.preExisting?" · existing notification":"").append("</div><h2>")
                .append(HtmlView.escape(alert.title.isEmpty()?(calls?"Caller not provided by iOS":"iPhone message"):alert.title)).append("</h2>");
            if(!alert.subtitle.isEmpty())body.append("<p>").append(HtmlView.escape(alert.subtitle)).append("</p>");
            body.append("<p>").append(HtmlView.escape(alert.message.isEmpty()?"Preview not provided by iOS.":alert.message)).append("</p>");
            if(alert.shortened)body.append("<p class=\"small\">Shortened Bluetooth preview · open the iPhone for the full message.</p>");
            body.append("</article>");
        }
        body.append("<p class=\"small\">iOS notification previews, held in memory for up to 30 minutes and cleared on disconnect. Incoming-call alerts expire after two minutes if iOS supplies no removal. ");
        body.append(calls?"Answer on the iPhone or Subaru hands-free controls. Call audio uses normal Bluetooth pairing.":"Allow Share System Notifications for the Pixel on iPhone. iOS Show Previews controls the available text; this is not a full inbox.").append("</p>");return body.toString();
    }
    private static String time(long ms){long seconds=Math.max(0,ms)/1000;return (seconds/60)+":"+String.format(java.util.Locale.ROOT,"%02d",seconds%60);}

}

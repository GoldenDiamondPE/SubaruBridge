package org.mlpi.pixelprobe.starlink;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.bluetooth.*;
import android.os.Handler;
import android.os.Looper;
import android.media.session.MediaController;
import java.util.*;

/** Device-only setup. Message sharing is off until explicitly enabled here. */
public final class IntegrationsActivity extends Activity {
    private PhoneIntegrations integrations;
    private LinearLayout page;
    private TextView access;
    private TextView musicStatus;
    private TextView companionStatus;
    private TextView connectionDetails;
    private Button detailsButton;
    private boolean showDetails;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable refreshMusic=new Runnable(){public void run(){if(companionStatus!=null)companionStatus.setText(AppleMediaClient.get(IntegrationsActivity.this).status());if(connectionDetails!=null&&showDetails)connectionDetails.setText(AppleMediaClient.get(IntegrationsActivity.this).inspection());if(musicStatus!=null){String source=integrations.prefs().getString("musicSource","android");musicStatus.setText(source.equals("iphone")?"iPhone music selected · connection status above":"Android music · "+(integrations.prefs().getString("musicPackage","").isEmpty()?"follow the active player":integrations.prefs().getString("musicPackage","")));}handler.postDelayed(this,1000);}};
    private PhonePalette palette;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable rounded(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private void label(String text,int size){TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(size>=22?palette.text:palette.muted);if(size>=22)v.setTypeface(null,Typeface.BOLD);v.setPadding(0,dp(12),0,dp(8));page.addView(v);}
    private Button button(String text,Runnable action){Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextSize(16);b.setTextColor(palette.accent);b.setBackground(rounded(palette.surface,14));b.setMinHeight(dp(50));b.setPadding(dp(16),dp(12),dp(16),dp(12));b.setOnClickListener(v->action.run());LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(8),0,dp(8));page.addView(b,p);return b;}
    private void toggle(String key,String title,String detail){
        LinearLayout group=new LinearLayout(this);group.setOrientation(LinearLayout.VERTICAL);group.setPadding(dp(16),dp(13),dp(16),dp(14));group.setBackground(rounded(palette.surface,18));
        Switch value=new Switch(this);value.setText(title);value.setTextColor(palette.text);value.setTextSize(16);value.setChecked(integrations.enabled(key));value.setPadding(0,0,0,dp(8));
        if(key.equals("iphoneAlerts"))value.setId(org.mlpi.pixelprobe.R.id.phone_iphone_alerts);
        value.setOnCheckedChangeListener((v,checked)->{integrations.prefs().edit().putBoolean(key,checked).apply();if(key.equals("music")||key.equals("navigation")||key.equals("iphoneAlerts"))AppleMediaClient.settingsChanged();integrations.clearNotifications();BridgeNotificationListener.refresh();});group.addView(value);
        TextView description=new TextView(this);description.setText(detail);description.setTextSize(14);description.setTextColor(palette.muted);group.addView(description);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(12),0,0);page.addView(group,p);
    }
    private EditText field(String key,String hint,int max,int input){
        EditText value=new EditText(this);value.setHint(hint);value.setSingleLine(true);value.setInputType(input);
        value.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(max)});value.setText(integrations.prefs().getString(key,""));value.setTextColor(palette.text);value.setHintTextColor(palette.muted);value.setBackground(rounded(palette.surface,12));value.setPadding(dp(14),dp(13),dp(14),dp(13));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(8),0,0);page.addView(value,p);return value;
    }
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);integrations=PhoneIntegrations.get(this);palette=new PhonePalette(this);
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(palette.background);page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(20),dp(12),dp(20),dp(30));scroll.addView(page);setContentView(scroll);palette.applyWindow(this);
        scroll.setOnApplyWindowInsetsListener((v,insets)->{var bars=insets.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout()|android.view.WindowInsets.Type.ime());scroll.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;});scroll.requestApplyInsets();
        button("‹ SubaruBridge",this::finish);
        label("Apps & integrations",28);label("Choose what appears on your Subaru dashboard.",15);
        button("Find iPhone companion",this::findCompanion);
        companionStatus=new TextView(this);companionStatus.setTextSize(15);companionStatus.setTextColor(palette.muted);companionStatus.setPadding(0,dp(12),0,dp(4));page.addView(companionStatus);
        companionStatus.setId(org.mlpi.pixelprobe.R.id.phone_iphone_status);
        showDetails=saved!=null&&saved.getBoolean("iphoneDetails");
        detailsButton=button(showDetails?"Hide iPhone connection details":"Show iPhone connection details",()->{
            showDetails=!showDetails;detailsButton.setText(showDetails?"Hide iPhone connection details":"Show iPhone connection details");
            connectionDetails.setText(AppleMediaClient.get(this).inspection());connectionDetails.setVisibility(showDetails?View.VISIBLE:View.GONE);
        });detailsButton.setId(org.mlpi.pixelprobe.R.id.phone_iphone_details_toggle);
        connectionDetails=new TextView(this);connectionDetails.setId(org.mlpi.pixelprobe.R.id.phone_iphone_details);connectionDetails.setTextSize(14);connectionDetails.setTextColor(palette.muted);connectionDetails.setTypeface(Typeface.MONOSPACE);connectionDetails.setTextIsSelectable(true);connectionDetails.setVisibility(showDetails?View.VISIBLE:View.GONE);page.addView(connectionDetails);
        button("iPhone + Pixel setup",()->new AlertDialog.Builder(this).setTitle("Use iPhone with your Pixel")
                .setMessage("Keep SubaruBridge ready on the Pixel. On iPhone, open SubaruBridge → Use iPhone with your Pixel and enable Share with Pixel. Return here, choose Find iPhone companion and confirm normal Bluetooth pairing on both phones.\n\nDirections: enable Navigation directions below, then plan a destination and start guidance in the iPhone app.\n\nMusic: enable Music controls, choose iPhone media and start Taurus or another iPhone player.\n\nTexts/call alerts: enable iPhone texts & call alerts, connect your paired iPhone and allow system notifications when iOS asks. In iPhone Settings → Bluetooth → Pixel, enable Share System Notifications if that option appears. iOS Show Previews controls how much text is provided. Open Messages or Phone on the dashboard to read the alerts.\n\nSound and call audio use the iPhone's normal Subaru pairing. Simultaneous iPhone audio and Pixel STARLINK still needs a parked test.")
                .setPositiveButton("Done",null).show());
        access=new TextView(this);access.setTextSize(15);access.setTextColor(palette.muted);page.addView(access);
        button("Manage Android notification access",()->startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        toggle("music","Music controls","Use an Android music app, or the optional iPhone Bluetooth media connection for Taurus and other iPhone players.");
        musicStatus=new TextView(this);musicStatus.setTextSize(15);musicStatus.setTextColor(palette.muted);musicStatus.setPadding(0,dp(12),0,dp(4));page.addView(musicStatus);
        button("Choose music source",()->new AlertDialog.Builder(this).setTitle("Music source").setSingleChoiceItems(new String[]{"Android music apps","iPhone media · experimental"},integrations.prefs().getString("musicSource","android").equals("iphone")?1:0,(dialog,which)->{integrations.prefs().edit().putString("musicSource",which==1?"iphone":"android").apply();AppleMediaClient.settingsChanged();dialog.dismiss();}).setNegativeButton("Cancel",null).show());
        button("Choose Android music app",this::chooseAndroidPlayer);
        button("Connect paired iPhone data",this::chooseIPhone);
        button("Disconnect iPhone data",()->AppleMediaClient.get(this).disconnect());
        label("iPhone media uses Apple's standard Bluetooth service, when the iPhone exposes it. Start Taurus on your iPhone. This carries track information and supported controls; audio continues through normal Bluetooth media pairing. The Subaru's simultaneous iPhone audio and Pixel data connection still needs testing.",14);
        toggle("navigation","Navigation directions","Show shared iPhone guidance, or Google Maps notification directions from this Android phone. Maps stays text-only on the car.");
        toggle("iphoneAlerts","iPhone texts & call alerts","Receive SMS/iMessage notification previews and incoming/missed call alerts through Apple's Bluetooth notification service. Allow system notifications on iPhone. Shown only while the Pixel is unlocked; no reply, answer or audio relay. Off by default; content stays out of reports.");
        button("iPhone notification setup",()->new AlertDialog.Builder(this).setTitle("Receive iPhone texts & calls")
            .setMessage("1. Enable iPhone texts & call alerts here, then choose Connect paired iPhone data. Keep the iPhone nearby with Bluetooth on.\n\n2. On iPhone, allow the Bluetooth request to display system notifications. In Settings → Bluetooth → ⓘ beside the Pixel, enable Share System Notifications if shown. Reconnect from Pixel after changing permission.\n\n3. In iPhone Settings → Notifications → Messages, allow notifications, select Notification Center and choose Show Previews → When Unlocked or Always, according to your privacy preference. Focus, Scheduled Summary and muted conversations can delay or suppress alerts. The message must reach iPhone Notification Center.\n\n4. Keep the Pixel unlocked, then open Messages or Phone on its dashboard. Those cards refresh every five seconds. Test a new text and call with someone you choose.\n\nThis Bluetooth feed needs no new iPhone IPA or Mac connection. It carries previews and call alerts. Answer calls on iPhone or Subaru hands-free; audio still uses normal Bluetooth pairing.")
            .setPositiveButton("Done",null).show());
        toggle("messages","Share Android messages","Show recent Android message notifications while unlocked. Off by default; content stays out of reports.");
        toggle("notifications","Share Android notifications","Show up to 20 recent Android app notifications while unlocked. Android may withhold sensitive content; secret notifications are excluded.");
        toggle("ongoing","Include ongoing notifications","Also show persistent notifications, such as background app activity.");
        toggle("navigationFirst","Navigation first","Place Maps first on your dashboard.");
        button("How your data is used",()->new AlertDialog.Builder(this).setTitle("Your dashboard data").setMessage("Notification content stays in memory for up to 30 minutes and is excluded from reports. Sharing is off by default and only available while this phone is unlocked. Android may withhold sensitive content.\n\nMaps shows direction text rather than an embedded map. Calls and new messages open the phone's normal apps. Existing-message replies require confirmation on this phone. Audio uses normal Bluetooth pairing.").setPositiveButton("Done",null).show());
        label("Phone favorites",22);
        EditText number=field("number","Favorite phone number",32,InputType.TYPE_CLASS_PHONE);
        EditText destination=field("destination","Favorite Google Maps destination",160,InputType.TYPE_CLASS_TEXT);
        EditText reply=field("reply","Quick reply text",160,InputType.TYPE_CLASS_TEXT);
        if(reply.getText().length()==0)reply.setText("I'm on my way.");
        button("Save favorites",()->{
            String n=number.getText().toString().trim(),d=destination.getText().toString().trim(),r=reply.getText().toString().trim();
            if(!n.isEmpty() && !PhoneIntegrations.validNumber(n)){number.setError("Use a standard phone number");return;}
            if(!d.isEmpty() && !PhoneIntegrations.validDestination(d)){destination.setError("Use a destination up to 160 characters");return;}
            if(r.isEmpty()){reply.setError("Enter a quick reply");return;}
            boolean savedOk=integrations.prefs().edit().putString("number",n).putString("destination",d).putString("reply",r).commit();
            Toast.makeText(this,savedOk?"Favorites saved on this phone":"Could not save favorites",Toast.LENGTH_SHORT).show();
        });
        label("Calls open the dialer. New messages open your SMS app. Existing-notification replies require a separate confirmation on this phone before delivery. SubaruBridge does not take over your default phone or SMS app.",14);
        button("Review pending action",()->startActivity(new Intent(this,PhoneActionActivity.class)));
        button("Back to SubaruBridge",this::finish);
    }
    private void chooseAndroidPlayer(){
        List<String> packages=new ArrayList<>();List<String> labels=new ArrayList<>();packages.add("");labels.add("Follow the active Android player");
        for(MediaController player:integrations.musicPlayers())if(!packages.contains(player.getPackageName())){packages.add(player.getPackageName());labels.add(player.getPackageName());}
        int selected=Math.max(0,packages.indexOf(integrations.prefs().getString("musicPackage","")));
        new AlertDialog.Builder(this).setTitle("Android music player").setSingleChoiceItems(labels.toArray(new String[0]),selected,(dialog,which)->{integrations.prefs().edit().putString("musicPackage",packages.get(which)).putString("musicSource","android").apply();AppleMediaClient.settingsChanged();dialog.dismiss();}).setMessage(packages.size()==1?"Start a music app and enable notification access to list its active session.":null).setNegativeButton("Cancel",null).show();
    }
    private void chooseIPhone(){
        try {
            if(!hasIPhoneFeature()){Toast.makeText(this,"Enable directions, iPhone music or iPhone texts & call alerts first",Toast.LENGTH_LONG).show();return;}
            BluetoothManager manager=getSystemService(BluetoothManager.class);BluetoothAdapter adapter=manager==null?null:manager.getAdapter();
            if(adapter==null || !adapter.isEnabled()){Toast.makeText(this,"Enable Bluetooth on the SubaruBridge home screen first",Toast.LENGTH_LONG).show();return;}
            List<BluetoothDevice> devices=new ArrayList<>(adapter.getBondedDevices());
            if(devices.isEmpty()){new AlertDialog.Builder(this).setTitle("Pair your iPhone first").setMessage("Pair the iPhone and Pixel normally in Bluetooth settings. Then return here. This app does not replace either phone's authorization.").setPositiveButton("Bluetooth settings",(d,w)->startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS))).setNegativeButton("Cancel",null).show();return;}
            String[] names=new String[devices.size()];for(int i=0;i<names.length;i++){String name=devices.get(i).getName();names[i]=name==null?"Paired device "+(i+1):name;}
            new AlertDialog.Builder(this).setTitle("Choose your paired iPhone").setItems(names,(dialog,which)->AppleMediaClient.get(this).connect(devices.get(which))).setNegativeButton("Cancel",null).show();
        }catch(SecurityException denied){Toast.makeText(this,"Allow Nearby devices on the SubaruBridge home screen first",Toast.LENGTH_LONG).show();}
    }
    private boolean hasIPhoneFeature(){return integrations.enabled("iphoneAlerts")||integrations.enabled("navigation")||(integrations.enabled("music")&&integrations.prefs().getString("musicSource","android").equals("iphone"));}
    @SuppressWarnings("deprecation") private void findCompanion(){
        if(!hasIPhoneFeature()){Toast.makeText(this,"Enable directions, iPhone music or iPhone texts & call alerts first",Toast.LENGTH_LONG).show();return;}
        if(android.os.Build.VERSION.SDK_INT>=31&&checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT)!=android.content.pm.PackageManager.PERMISSION_GRANTED){Toast.makeText(this,"Allow Nearby devices from Home first",Toast.LENGTH_LONG).show();return;}
        android.companion.CompanionDeviceManager manager=getSystemService(android.companion.CompanionDeviceManager.class);
        if(manager==null){Toast.makeText(this,"System companion pairing is unavailable. Use paired iPhone media below.",Toast.LENGTH_LONG).show();return;}
        android.bluetooth.le.ScanFilter filter=new android.bluetooth.le.ScanFilter.Builder().setServiceUuid(new android.os.ParcelUuid(AppleMediaClient.COMPANION)).build();
        android.companion.BluetoothLeDeviceFilter match=new android.companion.BluetoothLeDeviceFilter.Builder().setScanFilter(filter).build();
        android.companion.AssociationRequest request=new android.companion.AssociationRequest.Builder().addDeviceFilter(match).setSingleDevice(false).build();
        try{manager.associate(request,new android.companion.CompanionDeviceManager.Callback(){
            @Override public void onDeviceFound(IntentSender chooser){if(isFinishing()||isDestroyed())return;try{startIntentSenderForResult(chooser,741,null,0,0,0);}catch(IntentSender.SendIntentException error){Toast.makeText(IntegrationsActivity.this,"Pairing could not open",Toast.LENGTH_LONG).show();}}
            @Override public void onFailure(CharSequence error){if(!isDestroyed())Toast.makeText(IntegrationsActivity.this,"No companion found. Enable Share with Pixel in the iOS app and keep it open.",Toast.LENGTH_LONG).show();}
        },handler);}catch(RuntimeException error){Toast.makeText(this,"Open the iOS app, enable Bluetooth and try companion pairing again.",Toast.LENGTH_LONG).show();}
    }
    @SuppressWarnings("deprecation") @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==741&&result==RESULT_OK&&data!=null){
            Object chosen=data.getParcelableExtra(android.companion.CompanionDeviceManager.EXTRA_DEVICE);
            if(chosen instanceof android.bluetooth.le.ScanResult)AppleMediaClient.get(this).connect(((android.bluetooth.le.ScanResult)chosen).getDevice());
        }
    }
    @Override public void onResume(){super.onResume();BridgeNotificationListener.refresh();if(access!=null)access.setText(integrations.hasAccess()?"Android notification access is enabled":"Android notification access is off. iPhone media has a separate Bluetooth authorization.");handler.post(refreshMusic);}
    @Override public void onPause(){handler.removeCallbacks(refreshMusic);super.onPause();}
    @Override public void onSaveInstanceState(Bundle state){state.putBoolean("iphoneDetails",showDetails);super.onSaveInstanceState(state);}
}

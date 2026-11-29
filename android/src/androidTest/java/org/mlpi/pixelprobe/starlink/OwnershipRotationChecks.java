package org.mlpi.pixelprobe.starlink;

import android.app.*;
import android.content.*;
import android.os.Bundle;
import org.json.JSONObject;
import org.mlpi.pixelprobe.ownership.*;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

/** Recreates a real backup screen while its worker is queued; owner records stay untouched. */
final class OwnershipRotationChecks {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static Object field(Object owner,String name)throws Exception{Field f=GarageDataActivity.class.getDeclaredField(name);f.setAccessible(true);return f.get(owner);}
    private static void until(java.util.function.BooleanSupplier condition,String message)throws Exception{long end=System.currentTimeMillis()+8000;while(!condition.getAsBoolean()&&System.currentTimeMillis()<end)Thread.sleep(20);check(condition.getAsBoolean(),message);}
    static void run(Instrumentation instrumentation,Context context,Bundle result)throws Exception{
        File root=new File(context.getCacheDir(),"rotation-"+java.util.UUID.randomUUID());root.mkdirs();
        OwnershipStore fixture=new OwnershipStore(new File(root,"garage.json"),java.time.Clock.systemDefaultZone());OwnershipStore previous=GarageActivity.testStore;GarageActivity.testStore=fixture;
        fixture.execute(new JSONObject("{\"type\":\"addVehicle\",\"vehicle\":{\"id\":\"car\",\"nickname\":\"Synthetic rotation fixture\",\"make\":\"Subaru\",\"model\":\"Legacy\",\"year\":2017,\"engine\":\"2.5L\",\"transmission\":\"CVT\",\"maintenanceProfile\":\"subaru-us-2017-legacy-25-cvt\"}}"));
        Application app=(Application)context.getApplicationContext();AtomicReference<GarageDataActivity> latest=new AtomicReference<>();
        Application.ActivityLifecycleCallbacks callbacks=new Application.ActivityLifecycleCallbacks(){
            public void onActivityResumed(Activity a){if(a instanceof GarageDataActivity)latest.set((GarageDataActivity)a);}
            public void onActivityCreated(Activity a,Bundle b){}public void onActivityStarted(Activity a){}public void onActivityPaused(Activity a){}public void onActivityStopped(Activity a){}public void onActivitySaveInstanceState(Activity a,Bundle b){}public void onActivityDestroyed(Activity a){}
        };app.registerActivityLifecycleCallbacks(callbacks);CountDownLatch release=new CountDownLatch(1);Activity original=null;
        try{
            original=instrumentation.startActivitySync(new Intent(context,GarageDataActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            GarageDataActivity old=(GarageDataActivity)original;File workspace=(File)field(old,"workspace");
            ExecutorService work=(ExecutorService)field(null,"WORK");CountDownLatch entered=new CountDownLatch(1);
            work.execute(()->{entered.countDown();try{release.await(8,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}});check(entered.await(2,TimeUnit.SECONDS),"Worker fixture did not start");
            Method prepare=GarageDataActivity.class.getDeclaredMethod("prepareExport",char[].class);prepare.setAccessible(true);
            instrumentation.runOnMainSync(()->{try{prepare.invoke(old,new Object[]{null});old.recreate();}catch(Exception e){throw new RuntimeException(e);}});
            until(()->latest.get()!=null&&latest.get()!=old,"Backup screen did not recreate");GarageDataActivity replacement=latest.get();
            check(workspace.equals(field(replacement,"workspace")),"Recreated transfer did not preserve its identity");release.countDown();
            until(()->{try{return !(boolean)field(old,"busy");}catch(Exception e){throw new RuntimeException(e);}},"Old backup worker did not finish");instrumentation.waitForIdleSync();
            check(workspace.isDirectory(),"Old backup worker deleted the recreated screen's transfer folder");
            File backup=(File)field(old,"exportFile");check(backup!=null&&backup.isFile(),"Completed backup was removed during recreation");
            try(OwnershipBackup.Plan plan=OwnershipBackup.read(backup,new File(root,"restore"))){check(plan.garage.getJSONArray("vehicles").length()==1,"Recreated backup lost its garage");}
            File next=new File(workspace,"next-transfer.txt");try(OutputStream out=new FileOutputStream(next)){out.write("ready".getBytes(StandardCharsets.US_ASCII));}check(next.length()==5,"Screen could not prepare its next transfer");
            result.putString("ownershipRotation","PASS: queued backup, real Activity recreation, preserved transfer folder, readable backup and next transfer");
        }finally{
            release.countDown();Activity screen=latest.get()!=null?latest.get():original;if(screen!=null)instrumentation.runOnMainSync(screen::finish);app.unregisterActivityLifecycleCallbacks(callbacks);GarageActivity.testStore=previous;OwnershipFiles.removeTree(root);
        }
    }
}

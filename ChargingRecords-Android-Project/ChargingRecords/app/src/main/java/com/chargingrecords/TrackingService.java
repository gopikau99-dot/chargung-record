package com.chargingrecords;

import android.app.*;
import android.content.*;
import android.os.*;
import android.database.Cursor;
import java.text.SimpleDateFormat;
import java.util.*;

public class TrackingService extends Service {
    static final String CHANNEL="charging_tracking";
    private BroadcastReceiver batteryReceiver;
    private ChargeDb db;
    private long activeId=-1;
    private boolean plugged=false;
    private int maxCurrent=0, maxVoltage=0;
    private int lastPct=-1;
    private String plugName="Unknown", mode="Charging";

    @Override public void onCreate() {
        super.onCreate(); db=new ChargeDb(this); createChannel();
        startForeground(7, notification("Waiting for charging"));
        IntentFilter f=new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent sticky=registerReceiver(null,f);
        if(sticky!=null) onBattery(sticky);
        batteryReceiver=new BroadcastReceiver(){ public void onReceive(Context c,Intent i){ onBattery(i); }};
        registerReceiver(batteryReceiver,f);
    }
    private void onBattery(Intent i) {
        int level=i.getIntExtra(BatteryManager.EXTRA_LEVEL,0);
        int scale=i.getIntExtra(BatteryManager.EXTRA_SCALE,100);
        int pct=scale>0?Math.round(level*100f/scale):level;
        int status=i.getIntExtra(BatteryManager.EXTRA_STATUS,-1);
        int p=i.getIntExtra(BatteryManager.EXTRA_PLUGGED,0);
        boolean nowPlugged=p!=0 && (status==BatteryManager.BATTERY_STATUS_CHARGING || status==BatteryManager.BATTERY_STATUS_FULL);
        plugName=p==BatteryManager.BATTERY_PLUGGED_USB?"USB":p==BatteryManager.BATTERY_PLUGGED_AC?"AC adapter":p==BatteryManager.BATTERY_PLUGGED_WIRELESS?"Wireless":"Unknown";
        int cur=0;
        try { cur=Math.abs(((BatteryManager)getSystemService(BATTERY_SERVICE)).getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)); } catch(Exception ignored){}
        int volt=i.getIntExtra(BatteryManager.EXTRA_VOLTAGE,0);
        int mv=i.getIntExtra(BatteryManager.EXTRA_MAX_CHARGING_CURRENT,0);
        if(mv>maxCurrent) maxCurrent=mv;
        if(volt>maxVoltage) maxVoltage=volt;
        // Public Android APIs do not expose Samsung's exact Super Fast Charging label.
        mode = (volt>=8500 || mv>=2500000 || cur>=2500000) ? "High-power (estimated)" :
               (mv>=1500000 || cur>=1200000) ? "Fast (estimated)" : "Standard / unknown";
        long now=System.currentTimeMillis();
        if(nowPlugged && !plugged) {
            activeId=db.start(now,pct,plugName,mode,maxCurrent,maxVoltage);
            lastPct=pct;
        } else if(nowPlugged && activeId!=-1) {
            db.update(activeId,now,pct,mode,maxCurrent,maxVoltage,status==BatteryManager.BATTERY_STATUS_FULL || pct>=100);
        } else if(!nowPlugged && plugged && activeId!=-1) {
            db.update(activeId,now,pct,mode,maxCurrent,maxVoltage,pct>=100);
            activeId=-1;
        }
        plugged=nowPlugged;
        String state=plugged?(pct>=100?"Fully charged":pct+"% · "+mode):"Not charging";
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        nm.notify(7,notification(state));
        Intent update=new Intent("com.chargingrecords.UPDATE"); update.setPackage(getPackageName()); sendBroadcast(update);
    }
    private void createChannel() {
        if(Build.VERSION.SDK_INT>=26) {
            NotificationChannel c=new NotificationChannel(CHANNEL,"Charging tracking",NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
    }
    private Notification notification(String s) {
        Intent open=new Intent(this,MainActivity.class);
        PendingIntent pi=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,CHANNEL).setContentTitle("Charging Records").setContentText(s)
            .setSmallIcon(android.R.drawable.stat_sys_upload_done).setContentIntent(pi).setOngoing(true).build();
    }
    @Override public int onStartCommand(Intent i,int f,int id){ return START_STICKY; }
    @Override public void onDestroy(){ if(batteryReceiver!=null) unregisterReceiver(batteryReceiver); super.onDestroy(); }
    @Override public android.os.IBinder onBind(Intent i){ return null; }
}

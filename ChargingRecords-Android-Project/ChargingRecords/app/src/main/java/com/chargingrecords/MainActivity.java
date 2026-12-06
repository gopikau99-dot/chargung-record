package com.chargingrecords;

import android.app.*;
import android.os.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    ChargeDb db; LinearLayout root, content; TextView heroPct, heroState, summary; BroadcastReceiver refresh;
    int cyan=Color.rgb(34,211,238), white=Color.WHITE, muted=Color.rgb(151,166,187);
    @Override public void onCreate(Bundle b){super.onCreate(b); db=new ChargeDb(this); getWindow().setStatusBarColor(Color.rgb(8,17,31)); getWindow().setNavigationBarColor(Color.rgb(8,17,31)); build(); askNotification(); }
    void askNotification(){
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},22);
    }
    GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
    TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    void build(){
        root=new LinearLayout(this);root.setOrientation(1);root.setPadding(20,18,20,16);root.setBackgroundColor(Color.rgb(8,17,31));
        ScrollView sc=new ScrollView(this); sc.addView(root); setContentView(sc);
        TextView brand=text("⚡  CHARGING RECORDS",18,white,true);root.addView(brand);
        TextView sub=text("Your battery, understood.",13,muted,false);sub.setPadding(0,4,0,18);root.addView(sub);
        LinearLayout hero=new LinearLayout(this);hero.setOrientation(1);hero.setPadding(22,22,22,22);hero.setBackground(bg(Color.rgb(17,35,56),28));root.addView(hero);
        TextView cap=text("LIVE BATTERY STATUS",11,cyan,true);hero.addView(cap);
        heroPct=text("--%",48,white,true);heroPct.setPadding(0,8,0,0);hero.addView(heroPct);
        heroState=text("Enable tracking to record charging",14,muted,false);hero.addView(heroState);
        Button track=new Button(this);track.setText("START AUTO TRACKING");track.setTextColor(Color.rgb(8,17,31));track.setBackgroundTintList(android.content.res.ColorStateList.valueOf(cyan));
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=18;hero.addView(track,bp);
        track.setOnClickListener(v->{Intent s=new Intent(this,TrackingService.class);if(Build.VERSION.SDK_INT>=26)startForegroundService(s);else startService(s);track.setText("TRACKING SERVICE ACTIVE");});
        TextView h=text("OVERVIEW",12,muted,true);h.setPadding(2,22,0,10);root.addView(h);
        LinearLayout stats=new LinearLayout(this);stats.setOrientation(LinearLayout.HORIZONTAL);root.addView(stats);
        addStat(stats,"SESSIONS",String.valueOf(db.count())); addStat(stats,"AVG. DURATION",averageDuration()); addStat(stats,"LAST CHARGE",lastCharge());
        TextView analytics=text("CHARGING ANALYTICS",12,muted,true);analytics.setPadding(2,24,0,10);root.addView(analytics);
        addAnalytics();
        TextView history=text("CHARGING HISTORY",12,muted,true);history.setPadding(2,24,0,10);root.addView(history);
        Cursor c=db.all(); int shown=0;
        while(c.moveToNext() && shown<30){
            long start=c.getLong(c.getColumnIndexOrThrow("start_ms")), end=c.getLong(c.getColumnIndexOrThrow("end_ms"));
            int from=c.getInt(c.getColumnIndexOrThrow("start_pct")), to=c.getInt(c.getColumnIndexOrThrow("end_pct"));
            String mode=c.getString(c.getColumnIndexOrThrow("mode")); String plug=c.getString(c.getColumnIndexOrThrow("plug"));
            boolean full=c.getInt(c.getColumnIndexOrThrow("complete"))==1;
            LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(15,14,15,14);card.setBackground(bg(Color.rgb(16,29,47),20));
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=9;root.addView(card,cp);
            TextView line=text(from+"%  →  "+to+"%     "+(full?"100% COMPLETE":"UNPLUGGED"),15,white,true);card.addView(line);
            String date=new SimpleDateFormat("EEE, dd MMM · HH:mm",Locale.getDefault()).format(new Date(start));
            long mins=Math.max(0,(end-start)/60000);
            TextView detail=text(date+"   ·   "+duration(mins)+"\n"+mode+"  ·  "+plug,12,muted,false);detail.setPadding(0,6,0,0);card.addView(detail);
            shown++;
        } c.close();
        if(shown==0){TextView empty=text("No charging sessions yet. Start tracking and plug in your phone.",14,muted,false);empty.setPadding(4,8,4,20);root.addView(empty);}
        TextView note=text("Charging mode is estimated from Android battery telemetry. Samsung does not expose a reliable public API for its exact Super Fast Charging badge.",11,muted,false);note.setPadding(2,20,2,10);root.addView(note);
        refresh=new BroadcastReceiver(){public void onReceive(Context c,Intent i){recreate();}};
    }

    void addAnalytics(){
        Cursor c=db.all();
        int n=0; long latestMs=0, previousMs=0; int latestGain=0, previousGain=0;
        while(c.moveToNext() && n<2){
            long st=c.getLong(c.getColumnIndexOrThrow("start_ms"));
            long en=c.getLong(c.getColumnIndexOrThrow("end_ms"));
            int from=c.getInt(c.getColumnIndexOrThrow("start_pct"));
            int to=c.getInt(c.getColumnIndexOrThrow("end_pct"));
            long mins=Math.max(0,(en-st)/60000);
            if(n==0){latestMs=mins;latestGain=Math.max(0,to-from);}
            else {previousMs=mins;previousGain=Math.max(0,to-from);}
            n++;
        }
        c.close();
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(16,15,16,15);
        panel.setBackground(bg(Color.rgb(16,29,47),20));root.addView(panel);
        int rate=latestMs>0?(int)Math.round(latestGain*60.0/latestMs):0;
        panel.addView(text("LATEST CHARGE RATE",10,cyan,true));
        panel.addView(text(rate>0?rate+"% per hour":"Not enough data yet",25,white,true));
        String compare=n<2?"Record another session to compare charging performance.":
            "Latest: "+latestGain+"% in "+duration(latestMs)+"  ·  Previous: "+previousGain+"% in "+duration(previousMs);
        TextView cmp=text(compare,12,muted,false);cmp.setPadding(0,8,0,0);panel.addView(cmp);
        TextView hint=text("Rate is calculated from the recorded start and end percentages and elapsed time. Partial sessions are included.",10,muted,false);
        hint.setPadding(0,7,0,0);panel.addView(hint);
    }
    void addStat(LinearLayout row,String label,String value){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(10,13,8,13);box.setBackground(bg(Color.rgb(16,29,47),16));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(0,0,7,0);row.addView(box,p);
        box.addView(text(label,9,muted,true));TextView v=text(value,16,white,true);v.setPadding(0,7,0,0);box.addView(v);
    }
    String averageDuration(){Cursor c=db.all();long sum=0;int n=0;while(c.moveToNext()){sum+=Math.max(0,c.getLong(2)-c.getLong(1));n++;}c.close();return n==0?"—":duration(sum/n/60000);}
    String lastCharge(){Cursor c=db.latest();String s="—";if(c.moveToFirst())s=new SimpleDateFormat("dd MMM",Locale.getDefault()).format(new Date(c.getLong(1)));c.close();return s;}
    String duration(long m){return m/60+"h "+m%60+"m";}
    void recreate(){build();}
    @Override protected void onResume(){super.onResume();if(refresh!=null){
            if(Build.VERSION.SDK_INT>=33)registerReceiver(refresh,new IntentFilter("com.chargingrecords.UPDATE"),Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(refresh,new IntentFilter("com.chargingrecords.UPDATE"));
        }}
    @Override protected void onPause(){super.onPause();if(refresh!=null)try{unregisterReceiver(refresh);}catch(Exception ignored){}}
}

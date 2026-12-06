package com.chargingrecords;
import android.content.*;
import android.os.Build;
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i) {
        if(Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) {
            // Android may restrict background foreground-service starts after boot.
            // Open the app once and enable tracking if the OS blocks this start.
            Intent s=new Intent(c,TrackingService.class);
            try { if(Build.VERSION.SDK_INT>=26)c.startForegroundService(s); else c.startService(s); } catch(Exception ignored){}
        }
    }
}

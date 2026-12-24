package com.squijello.hush;
import android.content.*;
public class Boot extends BroadcastReceiver {
    public void onReceive(Context c,Intent i) {
        SharedPreferences p=c.getSharedPreferences("settings",0);
        if(Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()) && p.getBoolean("enabled",false)) {
            if(p.getBoolean("boot",true)) Monitor.start(c);
            else {
                Monitor.clearPrevious(c,p);
                p.edit().putBoolean("enabled",false).apply();
            }
        }
    }
}

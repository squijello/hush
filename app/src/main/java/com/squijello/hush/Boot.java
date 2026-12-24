package com.squijello.hush;

import android.content.*;

public class Boot extends BroadcastReceiver {
    public void onReceive(Context c,Intent i) {
        SharedPreferences p=c.getSharedPreferences("settings",0);
        Startup.Decision decision=Startup.decide(
            Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()),
            Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction()),
            p.getBoolean("enabled",false),p.getBoolean("boot",true));
        if(decision==Startup.Decision.RESUME && Monitor.running==null) {
            Monitor.start(c);
        } else if(decision==Startup.Decision.RESET) {
            p.edit().putBoolean("enabled",false).apply();
            if(!c.stopService(new Intent(c,Monitor.class))) Monitor.clearPrevious(c,p);
        }
    }
}

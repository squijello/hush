package com.squijello.hush;

import android.content.*;
import android.os.UserManager;

public class Boot extends BroadcastReceiver {
    public void onReceive(Context c,Intent i) {
        String action=i.getAction();
        boolean locked=Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action);
        boolean boot=Intent.ACTION_BOOT_COMPLETED.equals(action);
        boolean update=Intent.ACTION_MY_PACKAGE_REPLACED.equals(action);
        if(!locked && !boot && !update) return;
        if(locked || !c.getSystemService(UserManager.class).isUserUnlocked()) {
            if(!BootState.armed(c)) return;
            if(Monitor.running==null) Monitor.request(c,"boot");
            return;
        }
        SharedPreferences p=c.getSharedPreferences("settings",0);
        BootState.sync(c,p);
        Startup.Decision decision=Startup.decide(boot,update,
            p.getBoolean("enabled",false),p.getBoolean("boot",true));
        if(decision==Startup.Decision.RESUME && Monitor.running==null) {
            Monitor.request(c,boot?"boot":"update");
        } else if(decision==Startup.Decision.RESET) {
            p.edit().putBoolean("enabled",false).apply();
            BootState.sync(c,p);
            if(!c.stopService(new Intent(c,Monitor.class))) Monitor.clearPrevious(c,p);
        }
    }
}

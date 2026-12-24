package com.squijello.hush;

import android.content.*;
import android.os.SystemClock;
import android.provider.Settings;

/** Direct Boot storage holds one opt-in flag and a bounded local startup report.
 * Never put sensor readings, the DND rule ID, or exception messages here. */
final class BootLog {
    private static SharedPreferences prefs(Context c) {
        return c.createDeviceProtectedStorageContext().getSharedPreferences("startup",0);
    }
    static boolean armed(Context c) { return prefs(c).getBoolean("armed",false); }
    static void sync(Context c, SharedPreferences p) {
        boolean enabled=p.getBoolean("enabled",false) && p.getBoolean("boot",true);
        if(armed(c)!=enabled) prefs(c).edit().putBoolean("armed",enabled).apply();
    }
    private static int boot(Context c) {
        try { return Settings.Global.getInt(c.getContentResolver(),Settings.Global.BOOT_COUNT,-1); }
        catch(SecurityException e) { return -1; }
    }
    static String report(Context c) {
        SharedPreferences s=prefs(c);
        return s.getInt("boot",-2)==boot(c)?s.getString("events",""):"";
    }
    static void record(Context c,String message) {
        String lines=report(c);
        String next=SystemClock.elapsedRealtime()/1000+"s  "+message+"\n";
        while(!lines.isEmpty() && lines.length()+next.length()>1100)
            lines=lines.substring(lines.indexOf('\n')+1);
        prefs(c).edit().putInt("boot",boot(c)).putString("events",lines+next).apply();
    }
}

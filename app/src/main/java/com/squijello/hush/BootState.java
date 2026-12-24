package com.squijello.hush;

import android.content.*;

/** Only the restart flag is needed before the first unlock. */
final class BootState {
    private static SharedPreferences prefs(Context c) {
        SharedPreferences state=c.createDeviceProtectedStorageContext()
            .getSharedPreferences("startup",0);
        // Remove the local diagnostic history left by 0.1.3 on first access.
        if(state.contains("events") || state.contains("boot"))
            state.edit().remove("events").remove("boot").apply();
        return state;
    }
    static boolean armed(Context c) { return prefs(c).getBoolean("armed",false); }
    static void sync(Context c, SharedPreferences p) {
        boolean enabled=p.getBoolean("enabled",false) && p.getBoolean("boot",true);
        if(armed(c)!=enabled) prefs(c).edit().putBoolean("armed",enabled).apply();
    }
}

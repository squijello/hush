package com.squijello.hush;

import android.app.*;
import android.content.*;
import android.hardware.*;
import android.net.Uri;
import android.os.*;
import android.service.notification.Condition;

public class Monitor extends Service implements SensorEventListener {
    static Monitor running;
    static final Uri URI=Uri.parse("condition://com.squijello.hush/flat");
    SharedPreferences p;
    NotificationManager notifications;
    SensorManager sensors;
    Sensor proximity;
    PowerManager.WakeLock settle;
    String id;
    Flip flip=new Flip();
    boolean near,registered,active,confirmedNear;
    long farAt=-1;

    public IBinder onBind(Intent i){return null;}
    static void start(Context c){
        SharedPreferences p=c.getSharedPreferences("settings",0);
        p.edit().putBoolean("enabled",true).remove("error").apply();
        try {c.startForegroundService(new Intent(c,Monitor.class));}
        catch(RuntimeException e){
            p.edit().putBoolean("enabled",false).putString("error","Open Hush and try again. Android blocked startup.").apply();
        }
    }
    public void onCreate(){
        super.onCreate();
        p=getSharedPreferences("settings",0);
        notifications=getSystemService(NotificationManager.class);
        sensors=getSystemService(SensorManager.class);
        settle=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Hush:settle");
        settle.setReferenceCounted(false);
        notifications.createNotificationChannel(new NotificationChannel("flip","Flip detection",NotificationManager.IMPORTANCE_LOW));
    }
    Notification notice(){
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Home.class),PendingIntent.FLAG_IMMUTABLE);
        PendingIntent pause=PendingIntent.getService(this,1,new Intent(this,Monitor.class).setAction("pause"),PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,"flip").setSmallIcon(R.drawable.moon)
            .setContentTitle(active?"Hush · Face down":"Hush · Ready")
            .setContentText(active?"Lift to release Hush.":"Flip your phone to silence interruptions.")
            .setContentIntent(open).setOnlyAlertOnce(true).setOngoing(true)
            .addAction(new Notification.Action.Builder(null,"Pause",pause).build()).build();
    }
    public int onStartCommand(Intent intent,int flags,int startId){
        try{
            startForeground(1,notice());
            if((intent!=null && "pause".equals(intent.getAction())) || !p.getBoolean("enabled",false))
                return stop(null);
            if(registered) return START_STICKY;
            if(!notifications.isNotificationPolicyAccessGranted()) return stop("Allow Do Not Disturb access first.");
            id=p.getString("rule",null);
            AutomaticZenRule rule=id==null?null:notifications.getAutomaticZenRule(id);
            if(rule==null){
                rule=new AutomaticZenRule.Builder("Hush",URI)
                    .setConfigurationActivity(new ComponentName(this,Home.class))
                    .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                    .setEnabled(true).build();
                id=notifications.addAutomaticZenRule(rule);
                if(id==null) return stop("Could not create the Hush mode.");
                p.edit().putString("rule",id).apply();
            }
            if(!rule.isEnabled()) return stop("Enable the Hush mode in Android settings.");
            signal(false);
            Sensor accel=sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER,true);
            if(accel==null) accel=sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if(accel==null || !sensors.registerListener(this,accel,100000))
                return stop("Accelerometer unavailable. Check the Sensors permission.");
            proximity=sensors.getDefaultSensor(Sensor.TYPE_PROXIMITY);
            if(proximity!=null && !sensors.registerListener(this,proximity,SensorManager.SENSOR_DELAY_NORMAL))
                proximity=null;
            registered=true;
            running=this;
            return START_STICKY;
        }catch(RuntimeException e){return stop("Unable to start. Check mode access and Sensors permission.");}
    }
    int stop(String message){
        p.edit().putBoolean("enabled",false).putString("error",message).apply();
        registered=false;
        stopSelf();
        return START_NOT_STICKY;
    }
    static void clearPrevious(Context c,SharedPreferences p){
        String previous=p.getString("rule",null);
        NotificationManager manager=c.getSystemService(NotificationManager.class);
        if(previous==null || !manager.isNotificationPolicyAccessGranted()) return;
        try {
            if(manager.getAutomaticZenRule(previous)!=null)
                manager.setAutomaticZenRuleState(previous,new Condition(URI,"Face down",Condition.STATE_FALSE));
        }catch(RuntimeException e){
            p.edit().putString("error","Check whether Hush is still active in Modes.").apply();
        }
    }
    void signal(boolean value){
        notifications.setAutomaticZenRuleState(id,new Condition(URI,"Face down",
            value?Condition.STATE_TRUE:Condition.STATE_FALSE));
        active=value;
    }
    public void onSensorChanged(SensorEvent e){
        if(!registered) return;
        long now=e.timestamp/1000000;
        int delay=p.getInt("delay",2000);
        if(e.sensor==proximity){
            near=e.values[0]<Math.min(5f,proximity.getMaximumRange());
            if(near) farAt=-1;
            else if(confirmedNear) farAt=now;
            if(near || active) settle.acquire(delay+1500L);
            return;
        }
        boolean guard=proximity!=null && p.getBoolean("guard",true);
        if(active && near) confirmedNear=true;
        long prior=flip.since;
        flip.sample(now,e.values[0],e.values[1],e.values[2],!guard || near,delay);
        if(guard && active && confirmedNear && farAt>=0 && now-farAt>=350) flip=new Flip();
        if(prior<0 && flip.since>=0) settle.acquire(delay+800L);
        if(active==flip.down) return;
        try{
            AutomaticZenRule rule=notifications.getAutomaticZenRule(id);
            if(rule==null || !rule.isEnabled()){stop("Check the Hush mode in Android settings.");return;}
            signal(flip.down);
            confirmedNear=active && near;
            farAt=-1;
            if(settle.isHeld()) settle.release();
            notifications.notify(1,notice());
            int strength=p.getInt("touch",1);
            if(strength!=0) getSystemService(VibratorManager.class).getDefaultVibrator()
                .vibrate(VibrationEffect.createOneShot(active?38:22,strength==1?95:210));
        }catch(RuntimeException ex){stop("Check Do Not Disturb access and the Hush mode.");}
    }
    public void onAccuracyChanged(Sensor s,int a){}
    public void onDestroy(){
        registered=false;
        running=null;
        sensors.unregisterListener(this);
        if(settle.isHeld()) settle.release();
        try {if(active) signal(false);}
        catch(RuntimeException e){p.edit().putString("error","Check whether Hush is still active in Modes.").apply();}
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
}

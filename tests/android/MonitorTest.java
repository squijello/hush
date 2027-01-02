package com.squijello.hush;

import android.app.*;
import android.content.*;
import android.content.pm.ActivityInfo;
import android.hardware.*;
import android.os.*;
import java.time.Duration;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.android.controller.ServiceController;
import org.robolectric.shadows.*;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

/** Exercise framework callbacks with independent sensor timestamps and a paused main looper. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class MonitorTest {
    private ServiceController<Monitor> controller;
    private Monitor monitor;
    private Sensor accel, proximity;

    @Before public void start() {
        Application app=RuntimeEnvironment.getApplication();
        ShadowSensorManager sensors=shadowOf(app.getSystemService(SensorManager.class));
        shadowOf(app.getSystemService(NotificationManager.class)).setNotificationPolicyAccessGranted(true);
        accel=ShadowSensor.newInstance(Sensor.TYPE_ACCELEROMETER);
        proximity=ShadowSensor.newInstance(Sensor.TYPE_PROXIMITY);
        shadowOf(proximity).setMaximumRange(5);
        sensors.addSensor(accel);
        sensors.addSensor(proximity);
        app.getSharedPreferences("settings",0).edit().putBoolean("enabled",true).commit();
        controller=Robolectric.buildService(Monitor.class).create();
        monitor=controller.get();
        assertEquals(Service.START_STICKY,monitor.begin("update"));
        assertTrue(monitor.registered);
        assertSame(proximity,monitor.proximity);
    }

    @After public void stop() { controller.destroy(); }

    private void send(Sensor sensor,long ms,float x,float z) {
        SensorEvent event=ShadowSensorManager.createSensorEvent(3);
        event.sensor=sensor;
        event.timestamp=ms*1000000L;
        event.values[0]=x;
        event.values[2]=z;
        monitor.onSensorChanged(event);
    }
    private void near(int t) { send(proximity,t,0,0); }
    private void far(int t) { send(proximity,t,5,0); }
    private void flat(int from,int to) {
        for(int t=from;t<=to;t+=100) send(accel,t,0,-9.81f);
    }
    private long[] pattern() {
        return shadowOf(monitor.getSystemService(VibratorManager.class).getDefaultVibrator()).getPattern();
    }

    @Test public void rebootWithNotificationsAllowed(){ rebootAndFlip(true); }
    @Test public void rebootWithNotificationsDenied(){ rebootAndFlip(false); }

    private void rebootAndFlip(boolean allowed){
        controller.destroy();
        Application app=RuntimeEnvironment.getApplication();
        String permission=android.Manifest.permission.POST_NOTIFICATIONS;
        if(allowed) shadowOf(app).grantPermissions(permission);
        else shadowOf(app).denyPermissions(permission);
        shadowOf(app.getSystemService(NotificationManager.class)).setNotificationsEnabled(allowed);
        app.getSharedPreferences("settings",0).edit().putBoolean("enabled",true).putBoolean("boot",true).commit();
        new Boot().onReceive(app,new Intent(Intent.ACTION_BOOT_COMPLETED));
        Intent start=shadowOf(app).getNextStartedService();
        assertEquals("boot",start.getAction());
        controller=Robolectric.buildService(Monitor.class,start).create();
        monitor=controller.get();
        assertEquals(Service.START_STICKY,monitor.onStartCommand(start,0,1));
        assertEquals(allowed,monitor.notifications.areNotificationsEnabled());
        assertEquals("flip",shadowOf(monitor).getLastForegroundNotification().getChannelId());
        assertTrue(monitor.registered);
        near(0); flat(0,2000);
        assertTrue(monitor.active);
        far(2100);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(350));
        assertFalse(monitor.active);
        assertTrue(monitor.registered);
    }

    @Test public void queuedMotionBeforeCoverageCannotActivateOrBlock() {
        near(6000);
        flat(0,2500);
        assertFalse(monitor.active);
        for(int t=2600;t<6000;t+=100) send(accel,t,9.81f,0);
        flat(6000,8000);
        assertTrue(monitor.active);
    }

    @Test public void briefUncoverBetweenSamplesDoesNotClearPocket() {
        near(0);
        for(int t=0;t<=200;t+=100) send(accel,t,9.81f,0);
        flat(2000,4100);
        assertFalse(monitor.active);
        far(4110); near(4160);
        flat(4200,6500);
        assertFalse(monitor.active);
        far(6550); near(6950);
        flat(7000,9000);
        assertTrue(monitor.active);
    }

    @Test public void levelPickupWithoutMoreAcceleration() {
        near(0); flat(0,2000);
        assertTrue(monitor.active);
        assertArrayEquals(new long[]{0,38,75,38},pattern());
        far(2010); near(2060);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400));
        assertTrue(monitor.active);
        far(2500);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(349));
        assertTrue(monitor.active);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1));
        assertFalse(monitor.active);
        assertArrayEquals(new long[]{0,22},pattern());
        assertFalse(monitor.settle.isHeld());
        near(2900); flat(2900,4900);
        assertTrue(monitor.active);
    }

    @Test public void batchedPickupAndReplacement() {
        near(0); flat(0,2000);
        far(2100); near(2500);
        assertFalse(monitor.active);
        flat(2500,4400);
        assertFalse(monitor.active);
        flat(4500,4500);
        assertTrue(monitor.active);
    }

    @Test public void absentProximityHardwareUsesAcceleration() {
        controller.destroy();
        shadowOf(monitor.sensors).removeSensor(proximity);
        controller=Robolectric.buildService(Monitor.class).create();
        monitor=controller.get();
        assertEquals(Service.START_STICKY,monitor.begin("update"));
        assertNull(monitor.proximity);
        flat(0,2000);
        assertTrue(monitor.active);
    }

    @Test public void intermittentWalkingDoesNotRenewWakeLock() {
        near(0);
        for(int t=0;t<30000;t+=100) {
            send(accel,t,t%300==0?1.2f:0,-9.81f);
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100));
        }
        flat(30000,33000);
        assertFalse(monitor.active);
        assertEquals(1,shadowOf(monitor.settle).getTimesHeld());
        assertFalse(monitor.settle.isHeld());
    }

    @Test public void missingReadingsAndGuardOverride() {
        flat(0,5000);
        assertFalse(monitor.active);
        monitor.p.edit().putBoolean("guard",false).putInt("touch",0).commit();
        flat(5100,7100);
        assertTrue(monitor.active);
        far(7200); near(7300); far(7400);
        flat(7500,8100);
        assertTrue(monitor.active);
        assertNull(pattern());
    }

    @Test public void portraitAndFirmFeedback() throws Exception {
        ActivityInfo home=monitor.getPackageManager().getActivityInfo(new ComponentName(monitor,Home.class),0);
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,home.screenOrientation);
        monitor.p.edit().putInt("touch",2).commit();
        near(0); flat(0,2000);
        assertArrayEquals(new long[]{0,38,75,38},pattern());
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500));
        flat(2100,3000);
        assertFalse(shadowOf(monitor.getSystemService(VibratorManager.class).getDefaultVibrator()).isVibrating());
        for(int t=3100;t<=3300;t+=100) send(accel,t,9.81f,0);
        assertArrayEquals(new long[]{0,22},pattern());
        assertFalse(monitor.active);
    }
}

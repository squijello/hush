package com.squijello.hush;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.junit.*;
import org.junit.runner.RunWith;
import android.graphics.*;
import android.view.*;
import android.app.*;
import android.content.*;
import java.io.*;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35, qualifiers="w412dp-h916dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class BootTest {
 @Test public void render()throws Exception {
  Application app=RuntimeEnvironment.getApplication();
  NotificationManager nm=app.getSystemService(NotificationManager.class);
  shadowOf(nm).setNotificationPolicyAccessGranted(true);
  SharedPreferences p=app.getSharedPreferences("settings",0);
  p.edit().putBoolean("enabled",true).commit();
  Monitor.running=new Monitor();
  Monitor.running.proximity=org.robolectric.shadows.ShadowSensor.newInstance(android.hardware.Sensor.TYPE_PROXIMITY);
  for(int i=1;i<=2;i++){
    p.edit().putInt("appearance",i).commit();
    try(var c=Robolectric.buildActivity(Home.class).setup()){
      Home a=c.get();assertEquals(i==2,a.night);
      View root=a.findViewById(android.R.id.content);
      root.measure(View.MeasureSpec.makeMeasureSpec(824,1073741824),View.MeasureSpec.makeMeasureSpec(1680,1073741824));
      root.layout(0,0,824,1680);
      System.out.println("status="+a.status.getText()+" h="+a.body.getHeight()+" orbit="+a.orbit.getHeight());
      Bitmap b=Bitmap.createBitmap(824,1680,Bitmap.Config.ARGB_8888);
      root.draw(new Canvas(b));
      try(FileOutputStream out=new FileOutputStream(i==1?"day.png":"night.png")){b.compress(Bitmap.CompressFormat.PNG,100,out);}
    }
  }
  Monitor.running=null;
 }
 @Test public void broadcasts() throws Exception {
   Application app=RuntimeEnvironment.getApplication();
   SharedPreferences p=app.getSharedPreferences("settings",0);
   Monitor.running=null;
   for(String action: new String[]{Intent.ACTION_BOOT_COMPLETED,Intent.ACTION_MY_PACKAGE_REPLACED}){
     Intent broadcast=new Intent(action).setPackage(app.getPackageName());
     assertTrue(app.getPackageManager().queryBroadcastReceivers(broadcast,0).stream().anyMatch(x->Boot.class.getName().equals(x.activityInfo.name)));
     for(boolean enabled:new boolean[]{false,true})for(boolean reboot:new boolean[]{false,true}){
       p.edit().putBoolean("enabled",enabled).putBoolean("boot",reboot).commit();
       new Boot().onReceive(app,broadcast);
       Intent requested=shadowOf(app).getNextStartedService();
       boolean expected=enabled && (reboot || action.equals(Intent.ACTION_MY_PACKAGE_REPLACED));
       assertEquals(expected,p.getBoolean("enabled",false));
       if(expected) assertEquals(Monitor.class.getName(),requested.getComponent().getClassName());
       else assertNull(requested);
     }
   }
 }
 @Test public void systemFollowsDevice() {
   Application app=RuntimeEnvironment.getApplication();
   SharedPreferences p=app.getSharedPreferences("settings",0);
   p.edit().clear().commit();
   for(String mode:new String[]{"+night","+notnight"}) {
      RuntimeEnvironment.setQualifiers(mode);
      try(var c=Robolectric.buildActivity(Home.class).setup()){
        Home a=c.get();
        assertEquals(0,a.appearance);
        assertEquals(mode.equals("+night"),a.night);
        assertEquals("Set up Hush",a.status.getText().toString());
      }
   }
 }
 @Test public void locked() throws Exception {
   Application app=RuntimeEnvironment.getApplication();
   var users=app.getSystemService(android.os.UserManager.class);
   var p=app.getSharedPreferences("settings",0);
   var receiver=new Boot();
   var event=new Intent(Intent.ACTION_LOCKED_BOOT_COMPLETED).setPackage(app.getPackageName());
   assertTrue(app.getPackageManager().queryBroadcastReceivers(event,0).stream().anyMatch(r->r.activityInfo.directBootAware));
   for(boolean enabled:new boolean[]{false,true})for(boolean boot:new boolean[]{false,true}){
      p.edit().putBoolean("enabled",enabled).putBoolean("boot",boot).commit();
      BootState.sync(app,p);
      assertEquals(enabled && boot,BootState.armed(app));
      shadowOf(users).setUserUnlocked(false);
      receiver.onReceive(app,event);
      Intent start=shadowOf(app).getNextStartedService();
      if(!enabled || !boot){assertNull(start);shadowOf(users).setUserUnlocked(true);continue;}
      assertEquals("boot",start.getAction());
      var controller=Robolectric.buildService(Monitor.class,start).create();
      Monitor m=controller.get();
      assertEquals(Service.START_STICKY,m.onStartCommand(start,0,1));
      assertTrue(m.waiting);
      assertNull(m.p);
      assertFalse(m.registered);
      assertNotNull(shadowOf(m).getLastForegroundNotification());
      shadowOf(users).setUserUnlocked(true);
      shadowOf(app.getSystemService(NotificationManager.class)).setNotificationPolicyAccessGranted(true);
      shadowOf(app.getSystemService(android.hardware.SensorManager.class)).addSensor(
            org.robolectric.shadows.ShadowSensor.newInstance(android.hardware.Sensor.TYPE_ACCELEROMETER));
      app.sendBroadcast(new Intent(Intent.ACTION_USER_UNLOCKED));
      shadowOf(android.os.Looper.getMainLooper()).idle();
      assertFalse(m.waiting);
      assertSame(m,Monitor.running);
      assertTrue(m.registered);
      receiver.onReceive(app,new Intent(Intent.ACTION_BOOT_COMPLETED));
      assertNull(shadowOf(app).getNextStartedService());
      controller.destroy();
   }
 }
 @Test public void migrateStartupFlag() {
   Application app=RuntimeEnvironment.getApplication();
   var state=app.createDeviceProtectedStorageContext().getSharedPreferences("startup",0);
   for(boolean armed:new boolean[]{false,true}){
     state.edit().clear().putBoolean("armed",armed).putInt("boot",5).putString("events","old").commit();
     assertEquals(armed,BootState.armed(app));
     assertEquals(java.util.Collections.singletonMap("armed",armed),state.getAll());
   }
 }
}

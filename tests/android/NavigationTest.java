package com.squijello.hush;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.ArrayList;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35, qualifiers="w412dp-h916dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class NavigationTest {
    private Application app;
    private SharedPreferences prefs;

    @Before public void setup(){
        app=RuntimeEnvironment.getApplication();
        prefs=app.getSharedPreferences("settings",0);
        prefs.edit().clear().putBoolean("enabled",true).commit();
        shadowOf(app.getSystemService(NotificationManager.class)).setNotificationPolicyAccessGranted(true);
        Monitor.running=new Monitor();
        Monitor.running.proximity=org.robolectric.shadows.ShadowSensor.newInstance(
            android.hardware.Sensor.TYPE_PROXIMITY);
    }

    @After public void cleanup(){ Monitor.running=null; }

    private View find(View root,String text){
        ArrayList<View> matches=new ArrayList<>();
        root.findViewsWithText(matches,text,View.FIND_VIEWS_WITH_TEXT|View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
        for(View v:matches) {
            if(text.equals(v.getContentDescription()) ||
                    (v instanceof TextView && text.contentEquals(((TextView)v).getText()))) return v;
        }
        throw new AssertionError("Missing "+text);
    }
    private void open(Home a){
        assertTrue(find(a.body,"Settings").performClick());
        assertEquals(View.GONE,a.body.getVisibility());
        assertEquals(View.VISIBLE,a.preferences.getVisibility());
    }
    @Test public void appearanceInSettings(){
        try(var c=Robolectric.buildActivity(Home.class).setup()){
            Home a=c.get();
            ArrayList<View> matches=new ArrayList<>();
            a.body.findViewsWithText(matches,"Theme, ",View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
            assertTrue(matches.isEmpty());
            open(a);
            for(int choice:new int[]{2,1,0}){
                assertTrue(find(a.preferences,"Theme, "+Home.THEMES[a.appearance]).isSelected());
                assertTrue(find(a.preferences,"Theme, "+Home.THEMES[choice]).performClick());
                shadowOf(android.os.Looper.getMainLooper()).idle();
                a=c.get();
                assertEquals(choice,prefs.getInt("appearance",-1));
                assertEquals(choice,a.appearance);
                if(choice!=0) assertEquals(choice==2,a.night);
                assertEquals(View.VISIBLE,a.preferences.getVisibility());
                for(int i=0;i<Home.THEMES.length;i++)
                    assertEquals(i==choice,find(a.preferences,"Theme, "+Home.THEMES[i]).isSelected());
            }
            a.backToHome.onBackInvoked();
            assertEquals(View.VISIBLE,a.body.getVisibility());
            assertTrue(prefs.getBoolean("enabled",false));
            assertNull(shadowOf(app).getNextStartedService());
        }
    }

    @Test public void preferencesAndBack(){
        try(var c=Robolectric.buildActivity(Home.class).setup()){
            Home a=c.get();
            assertEquals("Ready to hush",a.status.getText().toString());
            assertEquals("Ⅱ  Pause Hush",a.action.getText().toString());
            open(a);
            find(a.preferences,"Activation delay, 5 s").performClick();
            find(a.preferences,"Haptics, Firm").performClick();
            for(String key:new String[]{"Pocket guard","Start after reboot"})
                ((View)find(a.preferences,key).getParent().getParent()).performClick();
            assertFalse(BootState.armed(a));
            assertTrue(prefs.getBoolean("enabled",false));
            assertEquals(5000,prefs.getInt("delay",0));
            assertEquals(2,prefs.getInt("touch",0));
            assertFalse(prefs.getBoolean("boot",true));
            assertFalse(prefs.getBoolean("guard",true));
            c.recreate();
            a=c.get();
            assertEquals(View.VISIBLE,a.preferences.getVisibility());
            assertTrue(find(a.preferences,"Haptics, Firm").isSelected());
            assertTrue(find(a.preferences,"Activation delay, 5 s").isSelected());
            assertTrue(find(a.preferences,"Back").performClick());
            assertEquals(View.VISIBLE,a.body.getVisibility());
            assertTrue(a.hint.getText().toString().contains("5 s"));
            open(a);
            a.backToHome.onBackInvoked();
            assertEquals(View.VISIBLE,a.body.getVisibility());
            assertFalse(a.isFinishing());
            assertNull(shadowOf(app).getNextStartedService());
        }
        try(var c=Robolectric.buildActivity(Home.class).setup()){
            Home a=c.get();
            open(a);
            assertTrue(find(a.preferences,"Activation delay, 5 s").isSelected());
            assertTrue(find(a.preferences,"Haptics, Firm").isSelected());
            ((View)find(a.preferences,"Do Not Disturb").getParent().getParent()).performClick();
            assertEquals("android.settings.ZEN_MODE_SETTINGS",shadowOf(a).getNextStartedActivity().getAction());
        }
    }

    @Test public void notificationSettingsAreOptional(){
        prefs.edit().putBoolean("enabled",false).commit();
        shadowOf(app.getSystemService(NotificationManager.class)).setNotificationsEnabled(false);
        try(var c=Robolectric.buildActivity(Home.class).setup()){
            Home a=c.get();
            a.action.performClick();
            assertNull(shadowOf(a).getLastRequestedPermission());
            assertTrue(prefs.getBoolean("enabled",false));
            assertEquals(Monitor.class.getName(),shadowOf(app).getNextStartedService().getComponent().getClassName());
            open(a);
            ((View)find(a.preferences,"Status notification").getParent().getParent()).performClick();
            Intent intent=shadowOf(a).getNextStartedActivity();
            assertEquals(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS,intent.getAction());
            assertEquals(a.getPackageName(),intent.getStringExtra(android.provider.Settings.EXTRA_APP_PACKAGE));
            assertTrue(prefs.getBoolean("enabled",false));
        }
    }

    @Test public void setupAndWarningsStayOnHome(){
        shadowOf(app.getSystemService(NotificationManager.class)).setNotificationPolicyAccessGranted(false);
        prefs.edit().putBoolean("enabled",false).commit();
        shadowOf(app.getSystemService(ActivityManager.class)).setBackgroundRestricted(true);
        try(var c=Robolectric.buildActivity(Home.class).setup()){
            Home a=c.get();
            assertEquals("Set up Hush",a.status.getText().toString());
            assertEquals("Open Do Not Disturb access",a.action.getText().toString());
            assertTrue(find(a.body,"Background activity is restricted. Tap to review battery settings for automatic startup.").isClickable());
            a.action.performClick();
            assertEquals(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS,
                shadowOf(a).getNextStartedActivity().getAction());
        }
    }

    @Test public void stateChangesOnReturn(){
        try(var c=Robolectric.buildActivity(Home.class).setup()){
            Home a=c.get();
            open(a);
            Monitor.running.active=true;
            a.backToHome.onBackInvoked();
            assertEquals("Face down",a.status.getText().toString());
            Monitor.running.active=false;
            Monitor.running.proximity=null;
            a.refresh();
            assertTrue(a.hint.getText().toString().startsWith("Proximity unavailable"));
            prefs.edit().putString("error","Test warning").commit();
            a.refresh();
            assertEquals("Test warning",a.hint.getText().toString());
            a.action.performClick();
            assertEquals("▶  Enable Hush",a.action.getText().toString());
            assertEquals("Enable Hush",a.action.getContentDescription());
        }
    }

    private void capture(Home a,int w,int h,String name)throws Exception{
        View root=a.findViewById(android.R.id.content);
        int width=a.dp(w),height=a.dp(h);
        root.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
        root.layout(0,0,width,height);
        boolean home=a.body.getVisibility()==View.VISIBLE;
        int content=(home?a.body:a.preferences).getHeight();
        System.out.println(name+" "+w+"x"+h+" content="+content+" viewport="+height);
        if(home || h>=640) assertTrue(content<=height);
        if(home){
            assertEquals(((View)a.badge.getParent()).getWidth(),a.badge.getRight());
            View link=find(a.body,"Settings");
            assertTrue(link instanceof ImageButton);
            assertEquals("Settings",link.getContentDescription());
            assertTrue(link.isClickable());
            assertNotNull(((ImageButton)link).getDrawable());
            assertTrue(link.getWidth()>=a.dp(48));
            assertEquals(width,link.getLeft()+link.getRight(),1);
            assertTrue(link.getBottom()<=height);
            assertTrue(link.getHeight()>=a.dp(48));
        }
        if(!home){
            TextView title=(TextView)find(a.preferences,"Settings");
            assertEquals(1,title.getLineCount());
            assertTrue(find(a.preferences,"APPEARANCE").getTop()<find(a.preferences,"GESTURE").getTop());
            for(String theme:Home.THEMES){
                TextView option=(TextView)find(a.preferences,"Theme, "+theme);
                assertEquals(1,option.getLineCount());
                assertTrue(option.getHeight()>=a.dp(48));
            }
        }
        Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bitmap));
        try(FileOutputStream f=new FileOutputStream(name+".png")){
            bitmap.compress(Bitmap.CompressFormat.PNG,100,f);
        }
        bitmap.recycle();
    }

    @Test public void screenSizes()throws Exception {
        for(int theme:new int[]{1,2}){
            prefs.edit().putInt("appearance",theme).commit();
            String name=theme==1?"day":"night";
            try(var c=Robolectric.buildActivity(Home.class).setup()){
                Home a=c.get();
                capture(a,412,840,"active-"+name);
                prefs.edit().putBoolean("enabled",false).commit();
                a.refresh();
                capture(a,412,840,name);
                prefs.edit().putBoolean("enabled",true).commit();
                a.refresh();
                capture(a,360,640,"compact-"+name);
                capture(a,320,480,"small-"+name);
                open(a);
                capture(a,412,840,"settings-"+name);
                capture(a,360,640,"compact-settings-"+name);
                capture(a,320,480,"small-settings-"+name);
                a.scroll.scrollTo(0,a.preferences.getHeight());
                assertTrue(a.scroll.getScrollY()>0);
                assertEquals(a.preferences.getHeight(),a.scroll.getScrollY()+a.scroll.getHeight());
                a.backToHome.onBackInvoked();
                assertEquals(0,a.scroll.getScrollY());
            }
        }
    }
}

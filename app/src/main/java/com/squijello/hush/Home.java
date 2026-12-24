package com.squijello.hush;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class Home extends Activity {
    static final String[] THEMES={"System","Day","Night"};
    int ink,foreground,secondary,accent,cardColor,selected,unselected,button,buttonText;
    boolean night;
    int appearance;
    void applyAppearance() {
        appearance=p.getInt("appearance",0);
        int mode=getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        night=appearance==2 || (appearance==0 && mode==Configuration.UI_MODE_NIGHT_YES);
        setTheme(night?R.style.HushNight:R.style.HushDay);
        ink=night?0xff020607:0xfff1f6f8;
        foreground=night?0xffeef7f7:0xff0c2027;
        secondary=night?0xffa1b4bb:0xff465d67;
        accent=night?0xff42f3ff:0xff006875;
        cardColor=night?0xff10191e:0xffffffff;
        selected=night?0xff10383f:0xffb7f4f7;
        unselected=night?0xff1b272d:0xffedf3f5;
        button=night?accent:0xff0b232a;
        buttonText=night?ink:0xffffffff;
    }
    void showAppearance(View anchor) {
        PopupMenu popup=new PopupMenu(this,anchor,Gravity.END);
        for(int i=0;i<THEMES.length;i++) popup.getMenu().add(1,i+1,i,THEMES[i]);
        popup.getMenu().setGroupCheckable(1,true,true);
        popup.getMenu().findItem(appearance+1).setChecked(true);
        popup.setOnMenuItemClickListener(item->{
            int choice=item.getItemId()-1;
            if(choice!=appearance) {
                p.edit().putInt("appearance",choice).apply();
                recreate();
            }
            return true;
        });
        popup.show();
    }
    SharedPreferences p;
    LinearLayout body;
    NotificationManager nm;
    TextView status,hint,action,badge;
    Orbit orbit;
    final Handler handler=new Handler(Looper.getMainLooper());
    final Runnable pulse=new Runnable(){
        public void run(){refresh();handler.postDelayed(this,600);}
    };
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    LinearLayout box(boolean row){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(row?0:1);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    void add(LinearLayout l,View v,int w,int h,int top){
        LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(w,h,w==0?1:0);
        a.topMargin=dp(top);
        l.addView(v,a);
    }
    // The ScrollView measures natural heights first. Only spare space is
    // distributed, so labels and touch targets retain their intrinsic sizes.
    void flexible(View v,int minDp,float weight){
        body.addView(v,new LinearLayout.LayoutParams(-1,dp(minDp),weight));
    }
    void gap(float weight){ flexible(new Space(this),0,weight); }
    TextView label(String s,int size,int color){
        TextView v=new TextView(this);
        v.setText(s);v.setTextSize(size);v.setTextColor(color);
        v.setGravity(Gravity.CENTER);v.setIncludeFontPadding(false);
        return v;
    }
    TextView code(String s){
        TextView v=label(s,11,accent);
        v.setTypeface(Typeface.MONOSPACE);v.setLetterSpacing(.13f);
        return v;
    }
    GradientDrawable shape(int color,int radius){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;
    }
    void surface(View v,int color,int radius){
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44689eaa),shape(color,radius),null));
    }
    public void onCreate(Bundle saved){
        p=getSharedPreferences("settings",0);
        BootLog.record(this,"App opened · "+(Monitor.running==null?"no service":"already running"));
        BootLog.sync(this,p);
        applyAppearance();
        super.onCreate(saved);
        int bars=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS |
            WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        nm=getSystemService(NotificationManager.class);
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(ink);
        scroll.setFillViewport(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        scroll.setOnApplyWindowInsetsListener((view,insets)->{
            Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            view.setPadding(i.left,i.top,i.right,i.bottom);return insets;
        });
        FrameLayout frame=new FrameLayout(this);
        scroll.addView(frame);
        body=new LinearLayout(this){
            @Override protected void onMeasure(int width,int height){
                int limit=dp(520);
                if(MeasureSpec.getSize(width)>limit)
                    width=MeasureSpec.makeMeasureSpec(limit,MeasureSpec.EXACTLY);
                super.onMeasure(width,height);
            }
        };
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18),dp(8),dp(18),dp(8));
        frame.addView(body,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER_HORIZONTAL));
        gap(.4f);
        LinearLayout header=box(true);
        TextView title=label("Hush",32,foreground);
        title.setTypeface(Typeface.create("sans-serif-medium",0));title.setLetterSpacing(-.04f);
        title.setGravity(Gravity.START);
        add(header,title,0,-2,0);
        badge=code("");
        add(header,badge,-2,-2,0);
        add(header,new Space(this),dp(14),1,0);
        TextView mode=label(THEMES[appearance]+"  ▾",14,foreground);
        mode.setContentDescription("Appearance, "+THEMES[appearance]);
        mode.setPadding(dp(13),0,dp(13),0);
        mode.setMinHeight(dp(48));
        surface(mode,cardColor,24);
        mode.setOnClickListener(this::showAppearance);
        add(header,mode,-2,-2,0);
        add(body,header,-1,-2,0);
        orbit=new Orbit(this,night);
        flexible(orbit,72,6f);
        status=label("",25,foreground);
        add(body,status,-1,-2,2);
        hint=label("",15,secondary);hint.setLineSpacing(dp(3),1);
        add(body,hint,-1,-2,4);
        action=label("",16,ink);
        action.setTypeface(Typeface.create("sans-serif-medium",0));
        action.setMinHeight(dp(54));
        action.setOnClickListener(v->toggle());
        gap(.7f);
        add(body,action,-1,-2,9);
        section("GESTURE");
        choices("Activation delay","delay",2000,new String[]{"1 s","2 s","3 s","5 s"},new int[]{1000,2000,3000,5000});
        choices("Haptics","touch",1,new String[]{"Off","Soft","Firm"},new int[]{0,1,2});
        section("DETECTION");
        setting("Pocket guard","Require a covered proximity sensor.","guard");
        setting("Start after reboot","Resume after first unlock.","boot");
        setting("Do Not Disturb","Manage modes and exceptions.",null);
        TextView footer=code("HUSH  0.1.3 α    ·    STARTUP REPORT");
        footer.setTextColor(secondary);
        footer.setMinHeight(dp(48));
        footer.setContentDescription("Hush 0.1.3 alpha. View startup report");
        footer.setOnClickListener(v->showStartup());
        gap(.7f);
        add(body,footer,-1,-2,0);
        gap(.4f);
        setContentView(scroll);
        getWindow().getInsetsController().setSystemBarsAppearance(night?0:bars,bars);
        if(getSystemService(ActivityManager.class).isBackgroundRestricted()){
            TextView warning=label("Background activity is restricted. Tap to review battery settings for automatic startup.",14,accent);
            warning.setMinHeight(dp(48));
            warning.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.parse("package:"+getPackageName()))));
            add(body,warning,-1,-2,8);
        }
    }
    void showStartup(){
        NotificationChannel channel=nm.getNotificationChannel("flip");
        boolean visible=nm.areNotificationsEnabled() &&
            (channel==null || channel.getImportance()!=NotificationManager.IMPORTANCE_NONE);
        String summary="Start after reboot: "+(p.getBoolean("boot",true)?"on":"off")
            +"\nBackground restricted: "+(getSystemService(ActivityManager.class).isBackgroundRestricted()?"yes":"no")
            +"\nNotification allowed: "+(visible?"yes":"no")
            +"\n\nSeconds since restart\n"+BootLog.report(this);
        new AlertDialog.Builder(this).setTitle("Startup report").setMessage(summary)
            .setPositiveButton("Close",null)
            .setNeutralButton("App info",(d,w)->startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.parse("package:"+getPackageName())))).show();
    }
    void section(String title){
        TextView v=code(title);v.setGravity(Gravity.START);gap(.9f);add(body,v,-1,-2,11);
    }
    LinearLayout card(boolean row){
        LinearLayout l=box(row);l.setBackground(shape(cardColor,20));
        int pad=dp(row?5:7);
        l.setPadding(dp(14),pad,dp(14),pad);gap(.25f);add(body,l,-1,-2,5);return l;
    }
    void choices(String title,String key,int initial,String[] strings,int[] values){
        LinearLayout l=card(false);
        add(l,label(title,16,foreground),-2,-2,0);
        LinearLayout row=box(true);add(l,row,-1,-2,5);
        for(int i=0;i<values.length;i++){
            final int value=values[i];
            TextView v=label(strings[i],15,secondary);v.setMinHeight(dp(48));
            if(i>0) add(row,new Space(this),dp(6),1,0);
            add(row,v,0,-2,0);
            v.setContentDescription(title+", "+strings[i]);
            v.setOnClickListener(view->{
                p.edit().putInt(key,value).apply();
                select(row,values,value);refresh();
                if(key.equals("touch") && value!=0)
                    getSystemService(VibratorManager.class).getDefaultVibrator().vibrate(VibrationEffect.createOneShot(38,value==1?95:210));
            });
        }
        select(row,values,p.getInt(key,initial));
    }
    void select(LinearLayout row,int[] values,int value){
        for(int i=0;i<values.length;i++){
            TextView v=(TextView)row.getChildAt(2*i);boolean on=values[i]==value;
            v.setSelected(on);v.setTextColor(on?accent:secondary);
            surface(v,on?selected:unselected,13);
        }
    }
    void setting(String name,String help,String key){
        LinearLayout l=card(true),text=box(false);
        add(l,text,0,-2,0);text.setPadding(0,0,dp(12),0);
        add(text,label(name,16,foreground),-2,-2,0);
        TextView sub=label(help,14,secondary);sub.setGravity(Gravity.START);add(text,sub,-1,-2,2);
        surface(l,cardColor,20);
        if(key==null){
            add(l,label("↗",23,accent),dp(42),-2,0);
            l.setOnClickListener(v->settings("android.settings.ZEN_MODE_SETTINGS"));
        }else{
            Switch s=new Switch(this);s.setChecked(p.getBoolean(key,true));
            s.setContentDescription(name);s.setMinHeight(dp(48));
            s.setOnCheckedChangeListener((button,on)->{
                p.edit().putBoolean(key,on).apply();
                if(key.equals("boot")) BootLog.sync(this,p);
            });
            add(l,s,-2,-2,0);l.setOnClickListener(v->s.toggle());
        }
    }
    void settings(String page){
        try{startActivity(new Intent(page));}
        catch(ActivityNotFoundException e){startActivity(new Intent(Settings.ACTION_SETTINGS));}
    }
    void toggle(){
        if(p.getBoolean("enabled",false)){
            p.edit().putBoolean("enabled",false).apply();
            BootLog.sync(this,p);
            if(!stopService(new Intent(this,Monitor.class))) Monitor.clearPrevious(this,p);
        }else if(!nm.isNotificationPolicyAccessGranted()){
            settings(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
        }else{
            if(!p.getBoolean("asked",false) && !nm.areNotificationsEnabled()){
                p.edit().putBoolean("asked",true).apply();
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
            }
            Monitor.start(this);
        }
        refresh();
    }
    void refresh(){
        boolean allowed=nm.isNotificationPolicyAccessGranted(),on=p.getBoolean("enabled",false);
        Monitor m=Monitor.running;
        boolean down=on && m!=null && m.active;
        int state=down?2:on?1:0;
        if(orbit.state!=state){orbit.state=state;orbit.invalidate();}
        badge.setText(on?(down?"●  FACE DOWN":"●  ON"):"○  OFF");
        badge.setTextColor(on?accent:secondary);
        status.setText(!allowed?"Set up Hush":down?"Face down":on?(m==null?"Starting…":"Ready to flip"):"Flip to silence");
        String help="Place your phone face down for "+p.getInt("delay",2000)/1000+" s.\nLift it to release Hush.";
        if(down) help="Lift your phone to release Hush.\nOther modes stay in place.";
        if(on && m!=null && m.proximity==null && p.getBoolean("guard",true)) help="Proximity unavailable. Using tilt and stillness only.";
        if(!allowed) help="Allow Do Not Disturb access so Hush can switch its own mode on and off.";
        hint.setText(p.getString("error",help));
        String button=on?"Pause Hush":allowed?"Enable Hush":"Open Do Not Disturb access";
        if(!button.contentEquals(action.getText())){
            action.setText(button);action.setTextColor(on?accent:buttonText);surface(action,on?selected:this.button,27);
        }
    }
    protected void onResume(){
        super.onResume();
        if(p.getBoolean("enabled",false) && Monitor.running==null && nm.isNotificationPolicyAccessGranted())
            Monitor.start(this);
        pulse.run();
    }
    protected void onPause(){handler.removeCallbacks(pulse);super.onPause();}
}

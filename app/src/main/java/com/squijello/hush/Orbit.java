package com.squijello.hush;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.graphics.drawable.Drawable;

final class Orbit extends View {
    final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Drawable moon;
    int state;
    final Shader glow=new RadialGradient(0,0,103,new int[]{0x4542f3ff,0x1142f3ff,0x0042f3ff},null,Shader.TileMode.CLAMP);
    final boolean night;
    Orbit(Context c,boolean night){
        super(c);
        this.night=night;
        moon=c.getDrawable(R.drawable.moon).mutate();
        moon.setBounds(-32,-32,32,32);
    }
    protected void onDraw(Canvas c){
        float unit=Math.min(getHeight()/202f,getWidth()/338f);
        c.translate(getWidth()/2f,getHeight()/2f);
        c.scale(unit,unit);
        pen.setStyle(Paint.Style.FILL);
        pen.setColor(0x293f898d);
        for(int i=-16;i<=16;i++) for(int j=-8;j<=8;j++)
            if(i*i+j*j>90 && i*i+j*j<266) c.drawCircle(i*10,j*10,.85f,pen);
        pen.setColor(0xffffffff);
        pen.setShader(glow);
        pen.setAlpha(state==0?90:255);
        c.drawCircle(0,0,103,pen);
        pen.setShader(null);
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeWidth(1);
        pen.setColor(night?0x3542f3ff:0x42208091);
        c.drawCircle(0,0,56,pen);
        c.drawCircle(0,0,77,pen);
        for(int i=0;i<120;i++){
            pen.setColor(night?(i%10==0?0x9973ccdf:0x3847aebf):(i%10==0?0xaa14778a:0x50208091));
            c.drawLine(0,-87,0,i%10==0?-94:-90,pen);
            c.rotate(3);
        }
        pen.setColor(state==0?0xaa59868f:night?0xff42f3ff:0xff007687);
        pen.setStrokeWidth(1.6f);
        pen.setStrokeCap(Paint.Cap.ROUND);
        float angle=state==2?270:state==1?315:224;
        c.drawArc(-77,-77,77,77,angle-53,53,false,pen);
        c.save();c.rotate(angle);
        pen.setStyle(Paint.Style.FILL);
        c.drawCircle(77,0,3.3f,pen);
        pen.setAlpha(42);c.drawCircle(77,0,8,pen);
        c.restore();
        moon.setTint(night?(state==0?0xff83acae:0xff42f3ff):(state==0?0xff516e79:0xff006875));
        moon.draw(c);
    }
}

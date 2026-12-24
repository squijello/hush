package com.squijello.hush;

/** Samples are in m/s² and monotonic milliseconds. */
final class Flip {
    boolean down;
    long since=-1, lifted=-1, last=-1;
    void sample(long time,float x,float y,float z,boolean covered,int delay) {
        double g=Math.sqrt(x*x+y*y+z*z);
        if(time<last || time-last>600) since=lifted=-1;
        last=time;
        if(down) {
            if(z > -8.5 || Math.hypot(x,y)>4.2 || g>12.5) {
                if(lifted<0) lifted=time;
                if(time-lifted>=200) {down=false; lifted=since=-1;}
            } else lifted=-1;
        } else {
            boolean flat=z < -9 && Math.hypot(x,y)<2.1;
            if(!covered || !flat || Math.abs(g-9.81)>.55) since=-1;
            else if(since<0) since=time;
            else if(time-since>=delay) {down=true; since=-1;}
        }
    }
}

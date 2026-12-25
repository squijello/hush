package com.squijello.hush;

/** Samples are in m/s² and monotonic milliseconds. */
final class Flip {
    boolean down;
    long since=-1, lifted=-1, last=-1;
    private boolean pocketBlocked,previousGuard;
    private long coveredUnstableSince=-1;
    private float previousX,previousY,previousZ;

    // An actual far event releases the pocket latch, even between acceleration samples.
    void uncovered() {
        pocketBlocked=false;
        coveredUnstableSince=-1;
        if(!down) since=-1;
    }

    void sample(long time,float x,float y,float z,boolean guard,boolean covered,int delay) {
        double g=Math.sqrt(x*x+y*y+z*z);
        boolean continuous=last>=0 && time>=last && time-last<=600;
        double change=continuous?Math.sqrt(
            (x-previousX)*(x-previousX)+(y-previousY)*(y-previousY)+(z-previousZ)*(z-previousZ)):0;
        if(!continuous) since=lifted=coveredUnstableSince=-1;
        last=time;
        previousX=x; previousY=y; previousZ=z;
        if(guard!=previousGuard) {
            since=coveredUnstableSince=-1; pocketBlocked=false; previousGuard=guard;
        }
        if(!guard || !covered) { pocketBlocked=false; coveredUnstableSince=-1; }

        if(down) {
            if(z > -8.5 || Math.hypot(x,y)>4.2 || g>12.5) {
                if(lifted<0) lifted=time;
                if(time-lifted>=200) {
                    down=false; lifted=since=-1;
                    // A lift directly into a pocket is not another deliberate placement.
                    pocketBlocked=guard && covered;
                }
            } else lifted=-1;
        } else {
            boolean flat=z < -9 && Math.hypot(x,y)<2.1 && Math.abs(g-9.81)<=.55;
            boolean stable=flat && (!guard || change<=.8);
            if(guard && covered) {
                // Allow brief occlusion during placement, but latch sustained
                // covered movement/non-horizontal posture until uncovered.
                if(!stable) {
                    if(coveredUnstableSince<0) coveredUnstableSince=time;
                    else if(time-coveredUnstableSince>=300) pocketBlocked=true;
                } else coveredUnstableSince=-1;
            }
            if((guard && (!covered || pocketBlocked)) || !stable) since=-1;
            else if(since<0) since=time;
            else if(time-since>=delay) {down=true; since=-1;}
        }
    }
}

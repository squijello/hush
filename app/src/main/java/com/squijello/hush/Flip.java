package com.squijello.hush;

/** Acceleration in m/s². Both sensors use monotonic event time in milliseconds. */
final class Flip {
    static final int UNCOVER_MS=350;
    boolean down, covered;
    long since=-1, edge=-1;
    private boolean blocked, guarded;
    private long last=-1, lifted=-1, steepSince=-1, motionSince=-1, lastMotion=-1;
    private float previousX,previousY,previousZ;

    // Record edges even when no accelerometer samples arrive between them.
    boolean proximity(long time,boolean near) {
        if(time<edge || (edge>=0 && near==covered)) return false;
        if(near && time-edge>=UNCOVER_MS) blocked=false;
        edge=time;
        steepSince=lastMotion=-1;
        covered=near;
        if(guarded) since=-1;
        return true;
    }

    void release() {
        down=false;
        lifted=-1;
        blocked=guarded && covered;
    }

    private void observePocket(long time,boolean steep,boolean moving) {
        // A shallow approach to a table can take much longer than a pocket insertion.
        if(!steep) steepSince=-1;
        else if(steepSince<0) steepSince=time;
        else if(time-steepSince>=200) blocked=true;

        // A quiet sample between footsteps is not the end of a walk.
        if(moving) {
            if(lastMotion<0 || time-lastMotion>400) motionSince=time;
            lastMotion=time;
            if(time-motionSince>=600) blocked=true;
        }
    }

    void sample(long time,float x,float y,float z,boolean guard,int delay) {
        if(time<last || (guard && time<edge)) return;
        boolean continuous=last>=0 && time-last<=600 && guard==guarded;
        if(!continuous) {
            since=lifted=steepSince=lastMotion=-1;
            if(guard!=guarded) blocked=false;
        }
        guarded=guard;
        float dx=x-previousX,dy=y-previousY,dz=z-previousZ;
        boolean moving=continuous && last>=edge && dx*dx+dy*dy+dz*dz>.8f*.8f;
        last=time;
        previousX=x; previousY=y; previousZ=z;
        double lateral=Math.hypot(x,y);
        double g=Math.sqrt(x*x+y*y+z*z);
        if(down) {
            if(z > -8.5 || lateral>4.2 || g>12.5) {
                if(lifted<0) lifted=time;
                if(time-lifted>=200) release();
            } else lifted=-1;
            return;
        }

        if(guard) {
            if(!covered || blocked) return;
            observePocket(time,z>-6 || lateral>7,moving);
        }
        boolean flat=z < -9 && lateral<2.1 && Math.abs(g-9.81)<=.55;
        if(!flat || (guard && (moving || blocked))) since=-1;
        else if(since<0) since=time;
        else if(time-since>=delay) {down=true; since=-1;}
    }
}

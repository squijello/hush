package com.squijello.hush;
import java.util.Arrays;
public class Test {
 static void sample(Flip f,long t,float x,float y,float z,boolean near,int delay) {
  f.proximity(t,near);
  f.sample(t,x,y,z,true,delay);
 }
 static void flat(Flip f,long start,long end,boolean guard,boolean near,int delay) {
  f.proximity(start,near);
  for(long t=start;t<=end;t+=100) f.sample(t,0,0,-9.81f,guard,delay);
 }
 public static void main(String[] args) {
  for(int delay:new int[]{1000,2000,3000,5000}){
   // Covered upright posture must never activate; sitting flat afterwards must not either.
   Flip pocket=new Flip();
   for(int t=0;t<2000;t+=100) sample(pocket,t,0,9.81f,0,true,delay);
   flat(pocket,2000,9000,true,true,delay); assert !pocket.down;
   // Sensor delivery may pause when locked; do not forget the pocket latch.
   flat(pocket,20000,27000,true,true,delay); assert !pocket.down;
   // Far then near between motion samples must reset the latch.
   pocket.proximity(27010,false);
   flat(pocket,27060,29060+delay,true,true,delay); assert !pocket.down;
   pocket.proximity(29100+delay,false);
   pocket.proximity(29500+delay,true);
   flat(pocket,29500+delay,29500+2*delay-100,true,true,delay); assert !pocket.down;
   flat(pocket,29500+2*delay,29500+2*delay,true,true,delay); assert pocket.down;
   // Preserve pickup hysteresis and do not re-engage following a covered pickup.
   sample(pocket,43000,0,0,9.81f,true,delay); assert pocket.down;
   sample(pocket,43100,0,0,-9.81f,true,delay); assert pocket.down;
   for(int t=43200;t<=43400;t+=100) sample(pocket,t,0,0,9.81f,true,delay);
   assert !pocket.down;
   flat(pocket,43500,50000,true,true,delay); assert !pocket.down;
   // Slow, shallow placement must not be misclassified as pocket insertion.
   Flip slow=new Flip();
   for(int t=0;t<900;t+=100) sample(slow,t,3,0,-9.35f,true,delay);
   flat(slow,900,1000+delay,true,true,delay); assert slow.down;

   Flip intermittent=new Flip();
   for(int t=0;t<3000;t+=100) sample(intermittent,t,t%300==0?1.2f:0,0,-9.81f,true,delay);
   flat(intermittent,3000,9000,true,true,delay); assert !intermittent.down;

   Flip insertion=new Flip();
   for(int t=0;t<=200;t+=100) sample(insertion,t,0,9.81f,0,true,delay);
   flat(insertion,2000,9000,true,true,delay); assert !insertion.down;

   Flip queued=new Flip();
   queued.proximity(6000,true);
   for(int t=0;t<6000;t+=100) queued.sample(t,0,0,-9.81f,true,delay);
   assert !queued.down && queued.since<0;
   assert !queued.proximity(5000,false);
   flat(queued,6000,6000+delay,true,true,delay); assert queued.down;
   // Normal face-down placement: briefly cover at an angle, then settle.
   Flip table=new Flip();
   flat(table,0,6000,true,false,delay); assert !table.down;
   sample(table,6100,3,0,-9.2f,true,delay);
   sample(table,6200,0,0,-9.81f,true,delay);
   flat(table,6300,6300+delay-100,true,true,delay); assert !table.down;
   flat(table,6300+delay,6300+delay,true,true,delay); assert table.down;
   // Motion (walking) continually invalidates a candidate; subsequent sitting stays blocked.
   Flip walking=new Flip();
   for(int t=0;t<3000;t+=100) sample(walking,t,t%200==0?1:-1,0,-9.8f,true,delay);
   assert !walking.down;
   flat(walking,3000,10000,true,true,delay); assert !walking.down;
   // Gaps reset pending activation even when covered and flat.
   Flip sleeping=new Flip();
   flat(sleeping,0,delay-100,true,true,delay); assert !sleeping.down;
   flat(sleeping,10000,10000+delay-100,true,true,delay); assert !sleeping.down;
   flat(sleeping,10000+delay,10000+delay,true,true,delay); assert sleeping.down;
   // Guard disabled or proximity unavailable retains original behavior.
   Flip noProximity=new Flip();
   flat(noProximity,0,delay-100,false,false,delay); assert !noProximity.down;
   flat(noProximity,delay,delay,false,false,delay); assert noProximity.down;
   for(int t=delay+100;t<=delay+300;t+=100) noProximity.sample(t,0,0,9.81f,false,delay);
   assert !noProximity.down;
  }
  Flip toggle=new Flip();
  flat(toggle,0,900,false,false,1000); assert !toggle.down;
  flat(toggle,1000,1900,true,true,1000); assert !toggle.down;
  flat(toggle,2000,2000,true,true,1000); assert toggle.down;
  assert Arrays.equals(Haptics.timings(true),new long[]{0,38,75,38});
  assert Arrays.equals(Haptics.timings(false),new long[]{0,22});
  for(int strength:new int[]{0,1,2}){
   int a=strength==0?0:strength==1?95:210;
   assert Arrays.equals(Haptics.amplitudes(true,strength),new int[]{0,a,0,a});
   assert Arrays.equals(Haptics.amplitudes(false,strength),new int[]{0,a});
  }
  for(boolean resume:new boolean[]{false,true}) {
   assert Startup.decide(true,false,true,resume)==(resume?Startup.Decision.RESUME:Startup.Decision.RESET);
   assert Startup.decide(false,true,true,resume)==Startup.Decision.RESUME;
   assert Startup.decide(false,true,false,resume)==Startup.Decision.IGNORE;
   assert Startup.decide(true,false,false,resume)==Startup.Decision.IGNORE;
   assert Startup.decide(false,false,true,resume)==Startup.Decision.IGNORE;
  }
  System.out.println("Flip, pocket guard, haptics and startup tests passed");
 }
}

package com.squijello.hush;
public class Test {
 public static void main(String[] args) {
  for(int delay:new int[]{1000,2000,3000,5000}){
   Flip f=new Flip();
   for(int i=0;i<6000;i+=100){
    f.sample(i,0,0,-9.81f,false,delay); assert !f.down;
   }
   for(int i=6000;i<12000;i+=100){
    f.sample(i,4,0,-9.2f,true,delay); assert !f.down;
   }
   f.sample(12000,0,0,-9.8f,true,delay);
   for(int i=15000;i<15000+delay;i+=100){
    f.sample(i,0,0,-9.81f,true,delay); assert !f.down;
   }
   f.sample(15000+delay,0,0,-9.81f,true,delay); assert f.down;
   f.sample(21000,0,0,9,true,delay); assert f.down;
   f.sample(21100,0,0,-9.8f,true,delay); assert f.down;
   for(int i=21200;i<=21400;i+=100) f.sample(i,0,0,9.81f,false,delay);
   assert !f.down;
  }
  for(boolean resume:new boolean[]{false,true}) {
   assert Startup.decide(true,false,true,resume)==(resume?Startup.Decision.RESUME:Startup.Decision.RESET);
   assert Startup.decide(false,true,true,resume)==Startup.Decision.RESUME;
   assert Startup.decide(false,true,false,resume)==Startup.Decision.IGNORE;
   assert Startup.decide(true,false,false,resume)==Startup.Decision.IGNORE;
   assert Startup.decide(false,false,true,resume)==Startup.Decision.IGNORE;
  }
  System.out.println("Flip and startup tests passed");
 }
}

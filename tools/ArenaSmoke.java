package com.example.sololeveling;
import java.util.*;
public class ArenaSmoke {
 public static void main(String[] args){
  var camera=new ArenaMesh.Camera(360,205);
  int n=0;
  for(String role:new String[]{"HERO","GRUNT","TANK","ASSASSIN","MAGE","HEALER","BERSERK","BOSS"}){
   List<ArenaMesh.Poly> a=new ArrayList<>(),b=new ArrayList<>();
   var idle=new ArenaMesh.Pose(0,0,0,1,.8f);
   var hit=new ArenaMesh.Pose(.7f,.15f,0,1,1.2f);hit.armR=-2.2f;hit.armL=-.75f;hit.legL=.48f;hit.cloak=.2f;hit.flash=.7f;
   ArenaMesh.project(role,idle,camera,a);ArenaMesh.project(role,hit,camera,b);
   if(a.size()<60 || a.size()!=b.size())throw new AssertionError(role+" mesh");
   boolean moved=false;
   for(int i=0;i<a.size();i++){
    var p=a.get(i);var q=b.get(i);
    if(!Float.isFinite(p.depth)||!Float.isFinite(q.depth))throw new AssertionError(role+" depth");
    for(float x:p.xy)if(!Float.isFinite(x))throw new AssertionError(role+" coordinates");
    for(float x:q.xy)if(!Float.isFinite(x))throw new AssertionError(role+" coordinates");
    moved|=!Arrays.equals(p.xy,q.xy);
   }
   if(!moved)throw new AssertionError(role+" static");
   n+=a.size();System.out.println(role+": "+a.size()+" polygons, pose changed");
  }
  System.out.println("PASS: "+n+" polygons across 8 roles with finite animated projection.");
 }
}

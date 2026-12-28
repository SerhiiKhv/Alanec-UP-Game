package com.example.sololeveling;

import java.util.*;

public final class CinemaSmoke {
    public static void main(String[] args) {
        int cases=0;
        for(int[] viewport:new int[][]{{490,232},{568,320},{640,360},{780,360},{915,412},{1024,768}}){
            for(int count=1;count<=5;count++){
                float w=viewport[0],h=viewport[1];
                var names=new ArrayList<ArenaHudLayout.Anchor>();
                for(int i=0;i<count;i++){
                    CinemaStage stage=new CinemaStage(w,h,1,i,count,i%2==0?"TANK":"GRUNT");
                    if(stage.x-stage.height*.54f<.34f*w || stage.x+stage.height*.54f>w
                        || stage.ground>h-Math.min(h*.35f,105)+.1f || stage.height<32)
                        throw new AssertionError("Unsafe lane "+i+" / "+count+" at "+w+"x"+h);
                    names.add(new ArenaHudLayout.Anchor("e"+i,stage.x,
                        stage.ground-stage.height,stage.nameWidth,29));
                }
                var boxes=ArenaHudLayout.place(w,h,1,names);
                for(var b:boxes.values()){
                    if(b.top<47 || b.right>w || b.left<0)throw new AssertionError("HUD bounds "+b.top);
                    for(var other:boxes.values())if(other!=b && b.intersects(other,0))
                        throw new AssertionError("HUD overlap");
                }
                cases++;
            }
        }
        for(String kind:List.of("MELEE","MAGIC","ULTIMATE","GUARD")){
            if(CinemaStage.closeUp(kind,true,0)!=1 || CinemaStage.closeUp(kind,true,1)!=1
                || CinemaStage.closeUp(kind,true,ArenaMotion.IMPACT)!=0
                || CinemaStage.closeUp(kind,false,ArenaMotion.IMPACT)!=1)throw new AssertionError(kind);
        }
        System.out.println("Cinema: "+cases+" formations and 4 camera sequences passed");
    }
}

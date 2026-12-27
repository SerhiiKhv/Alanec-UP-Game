package com.example.sololeveling;

import java.util.*;
import static com.example.sololeveling.ArenaMotion.*;

/** Verify physical placement, impact pose and the active camera with the painted roster. */
public class ArenaMotionSmoke {
    private static void require(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    public static void main(String[] args){
        int layouts=0;
        for(float w:new float[]{280,320,360,370,412,480})
        for(float h:new float[]{140,180,240,300,400})
        for(int n=1;n<=5;n++)
        for(int attack=-1;attack<=n;attack++)
        for(int step=0;step<=10;step++){
            float p=step/10f;
            var cam=new ArenaMesh.Camera(w,h,48);
            List<ArenaHudLayout.Anchor> anchors=new ArrayList<>();
            Spot[] places=new Spot[n+1];
            for(int i=0;i<=n;i++)places[i]=place(i==0,i==1&&n<=2,i-1,n);
            for(int i=0;i<=n;i++){
                Spot s=places[i];
                float x=s.x,z=s.z;
                if(i==attack){
                    Spot d=places[i==0?n:0];
                    x+=(d.x-(i==0?1:-1)*1.58f*s.scale*(4.4f*cam.unit/cam.cx)-x)*advance(p);
                    z+=(d.z+.05f-z)*advance(p);
                }
                float[] pt=cam.project(new ArenaMesh.V(x,lift(z),z));
                pt[0]=cam.cx+(pt[0]-cam.cx)*cam.cx/(4.4f*cam.unit);
                float ht=height(cam.unit,s.scale,z);
                require(pt[0]>0 && pt[0]<w && pt[1]<h && pt[1]>ht, "actor out of stage");
                float anchor=pt[1]-ht-2;
                if(i>0&&n>=4&&h<185)anchor=Math.min(anchor,s.z>0?68f:36f);
                anchors.add(new ArenaHudLayout.Anchor("a"+i,pt[0],anchor,
                        i==0?102:n>=4?61:n==3?66:76,i==0?44:29));
            }
            var hud=ArenaHudLayout.place(w,h,1f,anchors);
            require(hud.size()==n+1,"missing health bars");
            for(var b:hud.values()){
                require(b.left>=0&&b.top>=0&&b.right<=w&&b.bottom<=h,"outside viewport");
                for(var other:hud.values())if(other!=b)
                    require(!b.intersects(other,0),"overlapping panels "+w+"x"+h+", "+n+" enemies");
            }
            layouts++;
        }
        require(pose("MELEE",.26f,true,false)==WINDUP,"windup");
        require(pose("MELEE",IMPACT,true,false)==STRIKE&&advance(IMPACT)==1f,"strike");
        require(pose("MELEE",IMPACT,false,true)==HURT,"impact");
        require(pose("MELEE",IMPACT,false,false)==READY,"miss");
        require(pose("GUARD",.5f,true,false)==BLOCK,"shield");
        require(pose("ULTIMATE",.5f,true,false)==CAST,"cast");
        require(advance(0)==0&&advance(1)==0,"recovery");
        System.out.println("PASS: "+layouts+" formation and melee layouts, all 6 key poses");
    }
}

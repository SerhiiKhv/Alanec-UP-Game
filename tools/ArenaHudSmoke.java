package com.example.sololeveling;
import java.util.*;

/** Desktop geometry check; no Android SDK required. */
public class ArenaHudSmoke {
    public static void main(String[] args) {
        String[] roles={"TANK","ASSASSIN","HEALER","MAGE","BERSERK"};
        int cases=0;
        for(float dpWidth:new float[]{280,320,360,412})
        for(float dpHeight:new float[]{140,180,240,340,450})
        for(float density:new float[]{1,2.75f})
        for(int count=1;count<=5;count++)
        for(int phase=0;phase<5;phase++){
            float w=dpWidth*density,h=dpHeight*density;
            ArenaMesh.Camera cam=new ArenaMesh.Camera(w,h,48*density);
            List<ArenaHudLayout.Anchor> anchors=new ArrayList<>();
            // Simulate the hero's overhead anchor in idle and across a melee dash.
            float heroX=-2.66f+phase*.98f;
            float[] hero=cam.project(new ArenaMesh.V(heroX,ArenaMesh.height("HERO")*1.04f+.12f,.24f));
            anchors.add(new ArenaHudLayout.Anchor("hero",hero[0],hero[1],102*density,44*density));
            for(int i=0;i<count;i++){
                float x=2.55f,z=.04f,s=.97f;
                if(count==2){x=i==0?1.66f:3.04f;z=i==0?.60f:-.50f;s=.81f;}
                if(count==3){x=i==0?1.42f:i==1?2.60f:3.39f;z=i==0?.90f:i==1?-.70f:.32f;s=.75f;}
                if(count==4){x=1.15f+(i%2)*1.76f+(i/2)*.36f;z=i<2?.82f:-.80f;s=.66f;}
                if(count==5){x=1.0f+(i%3)*1.30f+(i/3)*.40f;z=i<3?.77f:-.95f;s=.60f;}
                float[] p=cam.project(new ArenaMesh.V(x,ArenaMesh.height(roles[i])*s+.12f,z));
                anchors.add(new ArenaHudLayout.Anchor("enemy"+i,p[0],p[1],(count>=4?64:76)*density,29*density));
            }
            Map<String,ArenaHudLayout.Box> result=ArenaHudLayout.place(w,h,density,anchors);
            if(result.size()!=anchors.size())throw new AssertionError("Missing panels");
            List<ArenaHudLayout.Box> boxes=new ArrayList<>(result.values());
            for(int i=0;i<boxes.size();i++){
                ArenaHudLayout.Box a=boxes.get(i);
                if(a.left<0||a.top<0||a.right>w+.01f||a.bottom>h+.01f)throw new AssertionError("Out of bounds");
                for(int j=0;j<i;j++)if(a.intersects(boxes.get(j),0))
                    throw new AssertionError("Overlap at "+dpWidth+"x"+dpHeight+", "+count+" enemies, phase "+phase);
            }
            cases++;
        }
        System.out.println("PASS: "+cases+" overhead layout cases, 1–5 enemies, multiple viewport sizes and melee poses.");
    }
}

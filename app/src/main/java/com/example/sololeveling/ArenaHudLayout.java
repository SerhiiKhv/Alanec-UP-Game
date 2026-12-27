package com.example.sololeveling;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Places readable, non-overlapping overhead name/resource panels in viewport pixels. */
public final class ArenaHudLayout {
    private ArenaHudLayout() {}
    public static final class Anchor {
        public final String id;
        public final float x,y,width,height;
        public Anchor(String id,float x,float y,float width,float height) {
            this.id=id;this.x=x;this.y=y;this.width=width;this.height=height;
        }
    }
    public static final class Box {
        public final float left,top,right,bottom;
        Box(float x,float y,float w,float h){left=x;top=y;right=x+w;bottom=y+h;}
        public float centerX(){return (left+right)*.5f;}
        public boolean intersects(Box b,float gap){
            return left<b.right+gap && right+gap>b.left && top<b.bottom+gap && bottom+gap>b.top;
        }
    }
    private static float clamp(float v,float min,float max){return Math.max(min,Math.min(v,max));}

    public static Map<String,Box> place(float width,float height,float density,List<Anchor> anchors) {
        Map<String,Box> placed=new LinkedHashMap<>();
        float margin=Math.min(3*density,Math.min(width,height)*.05f),gap=3*density;
        for(Anchor a:anchors){
            float w=Math.min(a.width,Math.max(1,width-2*margin)),h=Math.min(a.height,Math.max(1,height-2*margin));
            float maxX=Math.max(margin,width-margin-w),maxY=Math.max(margin,height-margin-h);
            float dx=clamp(a.x-w*.5f,margin,maxX),dy=clamp(a.y-h-4*density,margin,maxY);
            List<Float> xs=new ArrayList<>(),ys=new ArrayList<>();
            xs.add(dx);xs.add(margin);xs.add(maxX);
            ys.add(dy);ys.add(margin);ys.add(maxY);
            for(Box b:placed.values()){
                xs.add(clamp(b.left-w-gap,margin,maxX));xs.add(clamp(b.right+gap,margin,maxX));
                ys.add(clamp(b.top-h-gap,margin,maxY));ys.add(clamp(b.bottom+gap,margin,maxY));
            }
            Box best=null;float bestCost=Float.MAX_VALUE;
            for(float x:xs)for(float y:ys){
                Box candidate=new Box(x,y,w,h);
                boolean blocked=false;
                for(Box b:placed.values())if(candidate.intersects(b,gap-.05f)){blocked=true;break;}
                if(blocked)continue;
                // Prefer immediately above the actor, then a short, clearly connected offset.
                float cost=Math.abs(x-dx)*1.6f+Math.abs(y-dy)+(y>dy?2.5f*(y-dy)+22*density:0);
                if(cost<bestCost){bestCost=cost;best=candidate;}
            }
            // A viewport smaller than all the panels combined cannot avoid overlap.
            // In that case clamp the fallback rather than allowing content off-screen.
            if(best==null)best=new Box(dx,dy,w,h);
            placed.put(a.id,best);
        }
        return placed;
    }
}

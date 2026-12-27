package com.example.sololeveling;
import android.view.MotionEvent;
import android.graphics.RectF;
import java.util.*;
public class PressTest {
    static BattleArenaView v=new BattleArenaView(new android.content.Context());
    static void touch(int action,float x,float y){MotionEvent m=new MotionEvent(x,y);m.action=action;v.onTouchEvent(m);}
    static void box(String key,String id,RectF r)throws Exception{
        var field=BattleArenaView.class.getDeclaredField(key);field.setAccessible(true);
        ((Map<String,RectF>)field.get(v)).put(id,r);
    }
    public static void main(String... args)throws Exception{
        var log=new ArrayList<String>();
        v.setTargetListener(id->log.add("tap "+id));
        v.setInspectListener(id->log.add("hold "+id));
        box("hitBoxes","a",new RectF(10,30,50,100));
        box("hitBoxes","b",new RectF(40,30,80,100));
        box("labelHitBoxes","b",new RectF(30,10,65,36));
        touch(0,23,40);touch(1,23,40);
        touch(0,31,32);v.queued.run();touch(1,31,32);
        touch(0,22,41);v.queued.run();touch(1,22,41);
        for(int cancel:new int[]{2,3,5}){
            touch(0,23,40);touch(cancel,40,80);if(v.queued!=null)throw new AssertionError();
            touch(1,23,40);
        }
        touch(0,23,40);v.onDetachedFromWindow();
        if(v.queued!=null || !log.equals(List.of("tap a","hold b","hold a"))) throw new AssertionError(log);
        System.out.println("Gesture test passed: "+log);
    }
}

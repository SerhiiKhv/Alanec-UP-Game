package com.example.sololeveling;

import android.graphics.*;
import java.util.HashMap;
import java.util.Map;

/** Points on the painted frames, in a 200-unit square. Each triple is eye X, eye Y, helm width.
 * These are local to the source cell, before the arena applies its own foot pivot and scale. */
final class HeroMarks {
    private static final Map<String,int[]> eyes=new HashMap<>();
    static {
        eyes.put("PALADIN",new int[]{109,15,25,133,32,41,126,65,29,116,41,30,84,14,36,102,16,33});
        eyes.put("RISE_STAR",new int[]{107,15,25,137,54,36,120,63,28,101,44,29,71,13,36,101,23,31});
        eyes.put("RISE_VEIL",new int[]{105,15,25,148,25,45,119,45,30,110,41,30,71,14,39,99,16,31});
        eyes.put("BERSERKER",new int[]{102,15,25,131,56,36,126,70,29,104,45,29,62,15,41,100,16,31});
        eyes.put("HUNTER",new int[]{107,15,25,130,47,36,122,46,28,100,44,30,56,15,36,104,16,32});
        eyes.put("WARDEN",new int[]{107,15,25,134,50,37,126,44,29,100,46,31,60,14,38,102,16,32});
        eyes.put("NOCTURNE",new int[]{111,15,26,133,50,36,127,47,27,98,46,30,58,15,37,96,22,29});
        eyes.put("MONARCH",new int[]{109,15,25,132,50,36,126,47,29,99,47,29,54,15,38,108,19,29});
        eyes.put("RISE_BLADE",new int[]{108,15,24,139,42,38,132,63,27,101,43,30,67,13,32,104,16,31});
        eyes.put("RISE_AEGIS",new int[]{105,15,24,133,41,40,123,57,29,101,38,30,57,14,35,103,17,31});
        eyes.put("RISE_LIGHT",new int[]{107,15,24,123,42,37,116,63,26,96,41,30,51,14,34,104,22,30});
        eyes.put("RISE_WIND",new int[]{100,14,24,119,24,38,116,61,26,106,40,30,54,14,33,107,16,31});
        eyes.put("SPELLBLADE",new int[]{105,15,24,129,66,32,118,48,26,102,43,31,36,14,35,102,17,30});
        eyes.put("SHADOW",new int[]{105,15,24,130,66,34,117,43,27,102,44,30,44,14,34,104,27,30});
        eyes.put("ALCHEMIST",new int[]{106,15,25,137,23,43,96,46,29,92,41,32,40,14,35,101,16,31});
        eyes.put("TIME",new int[]{103,15,24,130,69,33,119,50,27,83,45,31,35,14,36,104,29,29});
        eyes.put("ABYSS",new int[]{108,15,25,129,73,33,116,51,27,106,45,29,60,14,35,98,16,30});
        eyes.put("VOYAGER",new int[]{108,15,25,122,65,32,117,50,25,103,44,29,60,14,35,89,16,30});
        eyes.put("TIMBER",new int[]{103,15,24,117,42,39,118,55,25,102,42,29,57,16,36,90,16,30});
        eyes.put("LANCE",new int[]{103,22,24,121,74,29,119,51,26,98,51,27,52,15,35,94,21,30});
        eyes.put("DUNE",new int[]{108,15,25,132,53,36,121,56,27,126,33,32,74,13,34,101,16,31});
        eyes.put("DUELIST",new int[]{105,14,24,124,55,36,111,58,26,119,46,26,75,14,35,97,15,30});
        eyes.put("FORGE",new int[]{103,15,24,116,40,40,110,57,26,104,44,29,64,14,35,100,16,30});
        eyes.put("SAGE",new int[]{97,15,24,120,50,39,111,59,26,94,43,31,68,14,35,95,15,30});
        eyes.put("FROSTWAND",new int[]{105,15,24,130,58,34,109,54,26,108,43,31,56,24,35,96,19,29});
        eyes.put("VIPER",new int[]{105,15,24,126,28,38,103,46,27,104,48,34,63,13,34,98,15,30});
        eyes.put("SCRIBE",new int[]{104,15,24,128,29,39,108,54,27,126,42,32,65,14,33,95,17,30});
        eyes.put("HERO",new int[]{107,15,24,129,62,34,108,46,28,103,49,28,47,14,34,99,17,30});
        eyes.put("PLAIN",new int[]{101,19,27,127,78,31,126,39,26,116,50,27,82,24,30,97,30,30});
    }
    static int[] anchors(String role){return eyes.get(role);}
    final int helm, mastery, aura, runeA, runeB;
    final boolean effects;
    final float weaponX,weaponY;
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect src=new Rect();
    private final RectF dst=new RectF();
    HeroMarks(int helm,int mastery,int aura,int runeA,int runeB,boolean effects,float weaponX,float weaponY){
        this.weaponX=weaponX;this.weaponY=weaponY;
        src.set(0,0,480,320);
        this.helm=helm;this.mastery=mastery;this.aura=aura;
        this.runeA=runeA;this.runeB=runeB;this.effects=effects;
    }
    void head(Canvas c,Bitmap hat,Paint ink,float x,float y,float width,float tilt){
        if(hat==null||helm==0)return;
        int save=c.save();
        c.translate(x,y);
        c.rotate(tilt);
        float unit=width/1040f;
        dst.set(-1010*unit,-571*unit,526*unit,586*unit);
        c.drawBitmap(hat,src,dst,ink);
        c.restoreToCount(save);
    }
    void frame(Canvas c,Bitmap hat,Paint ink,String role,int pose,float left,float top,float side){
        int[] a=eyes.get(role);
        if(a==null||hat==null)return;
        int i=pose*3;
        float u=side/200;
        head(c,hat,ink,left+u*a[i],top+u*a[i+1],u*a[i+2],pose==4?-24:pose==1||pose==3?8:0);
    }
    private void line(int tint,float alpha,float width){
        pen.setStyle(Paint.Style.STROKE);
        pen.setColor((tint&0xffffff)|((int)(255*ArenaMotion.unit(alpha))<<24));
        pen.setStrokeWidth(Math.max(.8f,width));
        pen.setStrokeCap(Paint.Cap.ROUND);
    }
    void glint(Canvas c,float x,float y,float h,float t){
        if(!effects)return;
        float phase=t%5.8f;
        float a=1-Math.abs(phase-2.8f)/.52f;
        if(a<=0)return;
        float r=.033f*h*a;
        line(runeA==0?0xffffde91:runeA,a*.45f,r*.45f);
        c.drawCircle(x,y,r*.52f,pen);
        line(0xfffff5d4,a,h*.0035f);
        c.drawLine(x-r*1.3f,y+r*.25f,x+r*1.3f,y-r*.25f,pen);
        c.drawLine(x-r*.14f,y-r*.8f,x+r*.14f,y+r*.8f,pen);
    }
    void ready(Canvas c,float x,float feet,float h,float t){
        glint(c,x+h*weaponX,feet+h*(weaponY-1),h,t);
    }
    // Project the ring onto the floor. Glyphs stand perpendicular to it, outside the silhouette.
    void circle(Canvas c,float x,float y,float h,float t,float opacity){
        if(!effects || opacity<=0 || (mastery==0 && runeA==0 && aura==0))return;
        int color=aura!=0?aura:0xffdca5ff;
        float r=h*(.195f+.022f*mastery);
        float pulse=(float)Math.sin(2.3*t);
        float a=opacity*(.54f+.10f*pulse);
        line(color,a,h*.003f);
        c.drawOval(x-r,y-r*.16f,x+r,y+r*.16f,pen);
        if(mastery>=2){
            line(0xffffd696,.65f*a,h*.002f);
            c.drawOval(x-r*1.1f,y-r*.19f,x+r*1.1f,y+r*.19f,pen);
        }
        for(int i=0;i<mastery*6;i++){
            float phase=t*.32f+i*6.283185f/(mastery*6);
            float dx=(float)Math.cos(phase)*r,dy=(float)Math.sin(phase)*r*.16f;
            line(color,a,h*.004f);
            c.drawLine(x+dx,y+dy,x+dx*1.08f,y+dy*1.08f,pen);
        }
        for(int i=0;i<2;i++){
            int tint=i==0?runeA:runeB;
            if(tint==0)continue;
            float cx=x+(i==0?-1:1)*r*1.12f;
            float cy=y-h*(.115f+.013f*(float)Math.sin(t*1.6f+3*i));
            float d=h*.024f;
            for(int pass=0;pass<2;pass++){
                line(pass==0?0xff1c0b28:tint,opacity*(pass==0?.75f:.97f),h*(pass==0?.011f:.005f));
                for(int sign=-1;sign<=1;sign+=2){
                    c.drawLine(cx,cy-d*1.6f,cx+sign*d,cy,pen);
                    c.drawLine(cx,cy+d*1.6f,cx+sign*d,cy,pen);
                }
                c.drawLine(cx,cy-d*2,cx,cy+d*2,pen);
            }
        }
    }
}

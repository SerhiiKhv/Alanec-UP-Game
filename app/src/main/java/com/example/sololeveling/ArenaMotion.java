package com.example.sololeveling;

/** Key poses, depth lanes and impact timing shared by the renderer and desktop checks. */
public final class ArenaMotion {
    private ArenaMotion(){}
    public static final int READY=0, BLOCK=1, WINDUP=2, STRIKE=3, HURT=4, CAST=5;
    public static final float IMPACT=.43f;
    static float unit(float x){return Math.max(0,Math.min(1,x));}
    static float ease(float x){x=unit(x);return x*x*(3-2*x);}
    static float arc(float p){return (float)Math.sin(Math.PI*unit(p));}
    static float advance(float p){return ease((p-.08f)/.32f)*(1-ease((p-.59f)/.38f));}
    static float recoil(float p){
        float t=unit((p-IMPACT)/.41f);
        return (float)Math.sin(t*7.2f)*(1-t)*(1-t);
    }
    static int pose(String kind,float p,boolean caster,boolean hit){
        if(hit&&p>=IMPACT&&p<.72f)return HURT;
        if(!caster||p<.04f||p>.91f)return READY;
        switch(kind){
            case "MELEE": return p<.16f?BLOCK:p<.375f?WINDUP:p<.65f?STRIKE:BLOCK;
            case "PREPARE": return p<.21f?BLOCK:WINDUP;
            case "GUARD": return BLOCK;
            case "ULTIMATE": return p<.26f?WINDUP:p<.76f?CAST:BLOCK;
            default: return p<.18f||p>.78f?BLOCK:CAST;
        }
    }
    static final class Spot {
        final float x,z,scale;
        Spot(float x,float z,float scale){
            // Compensate for perspective when distributing feet along the stage.
            this.x=x*(9-z)/9f;this.z=z;this.scale=scale;
        }
    }
    static Spot place(boolean hero,boolean boss,int i,int count){
        if(hero)return new Spot(count>=4?-2.85f:-2.53f,.20f,count>=4?.88f:1.02f);
        if(count<=1)return new Spot(2.36f,.08f,boss?1.10f:.99f);
        boolean back=i%2==1;
        if(count==2)return new Spot(i==0?1.06f:3.1f,back?-.79f:.45f,boss?.94f:.80f);
        if(count==3)return new Spot(.17f+1.56f*i,back?-.96f:.43f,back?.70f:.67f);
        if(count==4)return new Spot(-.52f+1.32f*i,back?-1.03f:.42f,back?.61f:.56f);
        return new Spot(-.87f+1.12f*i,back?-1.1f:.40f,back?.54f:.49f);
    }
    static float lift(float z){return Math.max(0,-z)*.64f;}
    static float height(float unit,float scale,float z){return unit*3.18f*scale*9/(9-z);}
    static int tint(String role){
        switch(role){
            case "BOSS":return 0xffff4985;
            case "TANK":return 0xffffb248;
            case "ASSASSIN":return 0xff55e2fc;
            case "MAGE":return 0xffbf74ff;
            case "HEALER":return 0xff63f6bc;
            case "BERSERK":return 0xffff6b36;
            case "FROST":return 0xff65eaff;
            case "EMBER":return 0xffff6124;
            case "GRUNT":return 0xff9372f8;
            default:return 0xffc199ff;
        }
    }
}

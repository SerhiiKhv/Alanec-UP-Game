package com.example.sololeveling;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import com.example.sololeveling.ArenaMotion.Spot;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.HapticFeedbackConstants;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Painted keyframe combat on the perspective stage. Only the engine commits the results. */
public final class BattleArenaView extends View {
    public boolean shakeEnabled=true;
    public interface TargetListener {void onTarget(String id);}
    public static final class Actor {
        public int warning=-1,weakTint; public int aura, radiance; public String artwork; public final String id,role,label,status; public final int hp,maxHp,shield,mp,maxMp;
        public Actor(String id,String role,String label,int hp,int maxHp,int shield,int mp,int maxMp,String status){
            this.id=id;this.status=status;this.role=role;this.artwork=role;this.label=label;this.hp=hp;this.maxHp=maxHp;this.shield=shield;this.mp=mp;this.maxMp=maxMp;
        }
    }
    public static final class Cue {
        public final long token; public final String source,kind,title;
        public final List<String> targets; public final Map<String,Integer> afterHp,afterShield,afterMp;
        public boolean heavy,finisher; public int afterEnergy;
        public final List<String> evaded=new ArrayList<>(), crits=new ArrayList<>(), weak=new ArrayList<>(), broken=new ArrayList<>(),
            interrupted=new ArrayList<>(), thawed=new ArrayList<>();
        public final long length; public final int tint;
        public Cue(long token,String source,String kind,String title,List<String> targets,
                   Map<String,Integer> afterHp,Map<String,Integer> afterShield,Map<String,Integer> afterMp,long length,int tint){
            this.token=token;this.source=source;this.kind=kind;this.title=title;
            this.targets=new ArrayList<>(targets);this.afterHp=new HashMap<>(afterHp);this.afterShield=new HashMap<>(afterShield);this.afterMp=new HashMap<>(afterMp);this.length=length;this.tint=tint;
        }
    }
    private static final class Rendered {
        Actor actor;
        Spot spot;
        int lane;
        CinemaStage stage;
        float recoil, swing;
        int frame,previousFrame; float mix;
        float hpX,hpY,footY,feet,height,z,opacity,light;
        float torso(){return feet-height*.54f;}
    }
    private final CinemaArt cinemaArt=new CinemaArt();
    private boolean cinema;
    public void setCinema(boolean wide){cinema=wide;}
    private final ArenaArt art=new ArenaArt();
    private final ArenaEffects fx=new ArenaEffects();
    private final List<Rendered> renders=new ArrayList<>();
    private final Map<String,Rendered> byId=new HashMap<>();
    private Map<String,ArenaHudLayout.Box> idleHud;
    private float idleWidth,idleHeight;
    private int ambience=0xffd09cff;
    private HeroMarks marks;
    void style(String role,HeroMarks value){
        marks=value;
        art.style(getResources(),role,value);
    }
    public void setAmbience(int color){ambience=color;}
    private void form(List<Actor> list){
        art.prepare(getResources(),list);
        renders.clear();byId.clear();idleHud=null;
        int count=0,index=0;
        for(Actor a:list)if(a.hp>0&&!a.id.equals("hero"))count++;
        boolean tankFirst=count==2 && list.stream().anyMatch(a->a.hp>0&&a.role.equals("TANK"))
            && list.stream().anyMatch(a->a.hp>0&&a.role.equals("GRUNT"));
        if(cinema)cinemaArt.prepare(getResources(),list.stream().anyMatch(a->cutout(a)));
        for(Actor a:list){
            if(a.hp<=0)continue;
            Rendered r=new Rendered();r.actor=a;
            boolean hero="hero".equals(a.id);
            r.lane=hero?-1:tankFirst?(a.role.equals("TANK")?0:1):index;
            r.spot=ArenaMotion.place(hero,"BOSS".equals(a.role),hero?0:index++,count);
            renders.add(r);byId.put(a.id,r);
        }
    }
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Map<String,RectF> hitBoxes=new HashMap<>();
    private final Map<String,RectF> labelHitBoxes=new HashMap<>();
    private TargetListener listener;
    private String selected="",current="";
    private boolean running=true;
    private Cue cue;
    private long began=0,pauseAt=0;
    private float density;
    public BattleArenaView(Context context){
        super(context);density=getResources().getDisplayMetrics().density;
        setFocusable(true);setClickable(true);
        setContentDescription("Бойова арена. Торкніться ворога, щоб вибрати ціль, або утримуйте для огляду.");
    }
    public void setTargetListener(TargetListener l){listener=l;}
    public void setScene(List<Actor> list,String selected,String current,Cue next,boolean active){
        form(list);this.selected=selected;this.current=current;
        final long now=SystemClock.uptimeMillis();
        if((cue==null)!=(next==null)||(cue!=null&&next!=null&&cue.token!=next.token)){began=now;pauseAt=0;}
        if(running&&!active)pauseAt=now;
        if(!running&&active&&pauseAt!=0){began+=now-pauseAt;pauseAt=0;}
        if(!active || next!=null)cancelPress();
        running=active;cue=next;
        invalidate();
    }
    private static float clamp(float a){return Math.max(0,Math.min(1,a));}
    private static float smooth(float a){a=clamp(a);return a*a*(3f-2f*a);}
    private static float lerp(float a,float b,float t){return a+(b-a)*t;}
    private void fill(int c){paint.setShader(null);paint.setStyle(Paint.Style.FILL);paint.setColor(c);}
    private void stroke(int c,float w){paint.setShader(null);paint.setStyle(Paint.Style.STROKE);paint.setColor(c);paint.setStrokeWidth(w);paint.setStrokeCap(Paint.Cap.ROUND);}
    private void text(Canvas c,String s,float x,float y,float size,int col){
        fill(col);paint.setTextSize(size);paint.setTypeface(android.graphics.Typeface.create("sans-serif-condensed",android.graphics.Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);paint.setShadowLayer(3*density,0,1*density,Color.BLACK);
        c.drawText(s,x,y,paint);paint.clearShadowLayer();
    }
    private static int windPose(float p){
        if(p<.04f||p>.91f)return ArenaMotion.READY;
        return p<.38f?ArenaMotion.BLOCK:p<.71f?ArenaMotion.STRIKE:ArenaMotion.CAST;
    }
    private void update(Rendered r,ArenaMesh.Camera cam,float t,float p){
        Actor a=r.actor; Spot s=r.spot;
        boolean hero=a.id.equals("hero");
        int dir=hero?1:-1;
        boolean source=cue!=null&&a.id.equals(cue.source);
        boolean melee=source&&cue.kind.equals("MELEE");
        int after=cue==null?a.hp:cue.afterHp.getOrDefault(a.id,a.hp);
        boolean hit=after<a.hp;
        float phase=t*2.6f+(a.id.hashCode()&15)*.37f;
        float x=s.x,z=s.z,scale=s.scale;
        float lift=0;
        r.frame=ArenaMotion.pose(cue==null?"":cue.kind,p,source,hit);
        // Sample both sides of each pose boundary at the same foot anchor, even at low FPS.
        float span=cue==null?.04f:Math.min(.055f,48f/cue.length);
        r.previousFrame=ArenaMotion.pose(cue==null?"":cue.kind,p-span,source,hit);
        if(source && "RISE_WIND".equals(a.artwork) && "MAGIC".equals(cue.kind)){
            r.frame=windPose(p);r.previousFrame=windPose(p-span);
        }
        if(hero && marks!=null && marks.effects && marks.mastery>=2 && a.shield>0 && cue==null){
            r.frame=r.previousFrame=ArenaMotion.BLOCK;
        }
        r.mix=1f;
        if(r.previousFrame!=r.frame){
            int steps=1;
            for(;steps<6;steps++){
                float q=p-span*steps/6;
                int prev=source && "RISE_WIND".equals(a.artwork) && "MAGIC".equals(cue.kind)
                    ?windPose(q):ArenaMotion.pose(cue.kind,q,source,hit);
                if(prev!=r.frame)break;
            }
            r.mix=smooth(steps/6f);
        }
        if(melee&&!cue.targets.isEmpty()){
            Rendered target=byId.get(cue.targets.get(0));
            if(target!=null){
                Spot dest=target.spot;
                float dash=ArenaMotion.advance(p);
                float reach=("BOSS".equals(a.role)?1.92f:1.58f)*s.scale*(4.4f*cam.unit/cam.cx);
                x=lerp(s.x,dest.x-dir*reach,dash);
                z=lerp(z,dest.z+.05f,dash);
                lift=.215f*ArenaMotion.arc((p-.12f)/.30f)+.11f*ArenaMotion.arc((p-.60f)/.32f);
            }
        }else if(source&&!"GUARD".equals(cue.kind)&&(!hero||"ULTIMATE".equals(cue.kind))){
            lift=("ULTIMATE".equals(cue.kind)?.36f:.11f)*ArenaMotion.arc(p);
        }
        if(hit)x-=dir*.51f*ArenaMotion.recoil(p);
        if("ASSASSIN".equals(a.role)||"MAGE".equals(a.role))lift+=.09f+.06f*(float)Math.sin(phase);
        float death=after<=0?smooth((p-.60f)/.35f):0;
        r.opacity=1-death;
        lift+=death*.46f;
        r.light=hit&&p>=ArenaMotion.IMPACT?1-clamp((p-ArenaMotion.IMPACT)/.18f):0;
        float[] base=cam.project(new ArenaMesh.V(x,ArenaMotion.lift(z),z));
        r.z=z+(melee?2:0);
        r.height=ArenaMotion.height(cam.unit,scale,z);
        // Keep lanes spread across short phone screens even when height constrains the camera.
        r.hpX=cam.cx+(base[0]-cam.cx)*cam.cx/(4.4f*cam.unit);r.footY=base[1];
        r.feet=base[1]-lift*cam.unit;
        r.hpY=r.feet-r.height-2*density;
        // Keep the hero planted on the contact shadow between jumps.
        if(!hero)r.feet-=cam.unit*.018f*(float)Math.sin(phase);
    }

    private static boolean cutout(Actor a){
        return a.role.equals("GRUNT") || a.role.equals("TANK");
    }
    private void stage(Rendered r,float w,float h,float p){
        boolean hero=r.lane<0;
        boolean source=cue!=null && cue.source.equals(r.actor.id);
        boolean melee=source && cue.kind.equals("MELEE");
        float dash=melee?ArenaMotion.advance(p):0;
        float x=hero?w*.235f:r.stage.x;
        float ground=hero?h*.68f:r.stage.ground;
        float height=hero?h*.46f:r.stage.height;
        r.recoil=cue!=null && cue.afterHp.getOrDefault(r.actor.id,r.actor.hp)<r.actor.hp
                ?ArenaMotion.recoil(p):0;
        r.swing=melee?ArenaMotion.arc((p-.23f)/.42f):0;
        r.z=hero?3:r.stage.z;
        if(melee && !cue.targets.isEmpty()){
            Rendered victim=byId.get(cue.targets.get(0));
            if(victim!=null){
                float end=hero?victim.stage.x-height*.52f:w*.32f+height*.25f;
                x=lerp(x,end,dash);
                ground=lerp(ground,hero?victim.stage.ground:h*.69f,dash);
                if(!hero)height*=1+.31f*dash;
                r.z+=2;
            }
        }
        float lift=melee?.07f*ArenaMotion.arc((p-.10f)/.31f):0;
        if(source && cue.kind.equals("ULTIMATE"))lift=.095f*ArenaMotion.arc(p);
        r.height=height;
        r.hpX=x+height*(hero?-.105f:.105f)*r.recoil;
        r.footY=ground;
        r.feet=ground-h*lift-(1-r.opacity)*height*.24f;
        r.hpY=r.feet-height;
    }

    private static final Comparator<Rendered> BACK_TO_FRONT=Comparator.comparingDouble(r->r.z);
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);if(renders.isEmpty())return;
        float w=getWidth(),h=getHeight();if(w<20||h<20)return;
        long now=!running&&pauseAt!=0?pauseAt:SystemClock.uptimeMillis();
        float dt=(now%600000L)/1000f;
        float progress=cue==null?0:clamp((now-began)/(float)Math.max(1,cue.length));
        ArenaMesh.Camera cam=new ArenaMesh.Camera(w,h,48*density);
        hitBoxes.clear();labelHitBoxes.clear();
        if(cinema && (idleWidth!=w || idleHeight!=h || idleHud==null)){
            for(Rendered r:renders)if(r.lane>=0)
                r.stage=new CinemaStage(w,h,density,r.lane,renders.size()-1,r.actor.role);
        }
        for(Rendered r:renders){
            update(r,cam,dt,progress);
            if(cinema)stage(r,w,h,progress);
        }
        renders.sort(BACK_TO_FRONT);
        int save=c.save();
        if(cue!=null && shakeEnabled && (cue.heavy || cue.finisher || !cue.crits.isEmpty())){
            float q=clamp((progress-ArenaMotion.IMPACT)/.16f);
            float kick=(cue.heavy?3f:2f)*density*(1-q)*(1-q);
            c.translate(kick*(float)Math.sin(q*16),kick*.58f*(float)Math.sin(q*25));
        }
        if(cinema && shakeEnabled && cue!=null && (cue.finisher||cue.kind.equals("ULTIMATE"))){
            float zoom=1+.044f*ArenaMotion.advance(progress);
            c.translate(w*.52f*(1-zoom),h*.48f*(1-zoom));
            c.scale(zoom,zoom);
        }
        fx.environment(c,w,h,dt,ambience,density);
        for(Rendered r:renders){
            Actor a=r.actor;
            boolean chosen=a.id.equals(selected);
            int accent=chosen?0xffffca69:(a.aura!=0?a.aura:ArenaMotion.tint(a.role));
            fx.contact(c,r.hpX,r.footY,r.height,accent,chosen||a.id.equals(current),r.opacity,dt);
            boolean hero=a.id.equals("hero");
            if(hero && marks!=null)marks.circle(c,r.hpX,r.footY,r.height,dt,r.opacity);
            if(a.radiance!=0 && (!hero || marks==null || marks.effects))fx.crown(c,r.hpX,r.feet,r.height,dt,a.radiance,r.opacity);
        }
        for(Rendered r:renders){
            Actor a=r.actor;
            boolean source=cue!=null&&a.id.equals(cue.source);
            int dir="hero".equals(a.id)?1:-1;
            if(cinema && cutout(a)){
                cinemaArt.enemy(c,a.role.equals("TANK"),r.hpX,r.feet,r.height,r.opacity,r.light,
                        dt+r.lane,r.swing,r.recoil);
            }else{
                float alpha=r.opacity;
                if(source&&"MELEE".equals(cue.kind)&&progress>.20f&&progress<.46f){
                    float e=ArenaMotion.arc((progress-.20f)/.26f);
                    for(int j=2;j>=1;j--)art.draw(c,a.artwork,r.frame,r.hpX-j*dir*r.height*.14f*e,r.feet,
                        r.height,(.28f-j*.09f)*e,.35f);
                }
                if(r.mix<1)art.draw(c,a.artwork,r.previousFrame,r.hpX,r.feet,r.height,alpha*(1-r.mix),r.light);
                art.draw(c,a.artwork,r.frame,r.hpX,r.feet,r.height,alpha*r.mix,r.light);
            }
            if(a.warning>=0 && (cue==null || progress<ArenaMotion.IMPACT || !cue.interrupted.contains(a.id)) && !source)
                fx.sigil(c,r.hpX,r.torso(),r.height*.155f,dt*(a.warning==1?2f:1f),a.weakTint,r.opacity*(.83f+.16f*(float)Math.sin(dt*5)));
            if(r.frame==ArenaMotion.READY && r.opacity==1){
                if(dir>0 && marks!=null)marks.ready(c,r.hpX,r.feet,r.height,dt);
                else fx.idle(c,a.role,r.hpX,r.feet,r.height,dt+(a.id.hashCode()&15)*.3f,a.aura!=0?a.aura:ArenaMotion.tint(a.role));
            }
            if(r.opacity==1 && (r.frame==ArenaMotion.READY || (dir>0 && cue==null && r.frame==ArenaMotion.BLOCK)))
                fx.status(c,a.status,r.hpX,r.feet,r.height,dt);
            int shield=cue!=null&&progress>=ArenaMotion.IMPACT?cue.afterShield.getOrDefault(a.id,a.shield):a.shield;
            if(shield>0)fx.ward(c,r.hpX,r.torso(),r.height*.53f,dt,0xff77dfff,.57f*r.opacity);
            if(r.opacity<1)fx.ashes(c,r.hpX,r.torso(),r.height,ArenaMotion.tint(a.role),1-r.opacity);
        }
        if(cue!=null)effects(c,progress,dt);
        c.restoreToCount(save);
        // Calculate all overhead panels together so nearby opponents don't hide each other's values.
        Map<String,ArenaHudLayout.Box> hud=idleHud;
        if(cue!=null || hud==null || w!=idleWidth || h!=idleHeight){
            List<ArenaHudLayout.Anchor> anchors=new ArrayList<>();
            int opponents=renders.size()-1;
            for(Rendered r:renders){
                Actor a=r.actor;
                boolean hero=a.id.equals("hero");
                if(cinema){
                    if(!hero)anchors.add(new ArenaHudLayout.Anchor(a.id,r.stage.x,
                        r.stage.ground-r.stage.height,r.stage.nameWidth,29*density));
                    continue;
                }
                float barW=(hero?102:opponents>=4?61:opponents==3?66:76)*density;
                float panelH=(a.maxMp>0?44:29)*density;
                float anchorY=r.hpY;
                if(!hero&&opponents>=4&&h<185*density)
                    anchorY=Math.min(anchorY,(r.spot.z>0?68f:36f)*density);
                anchors.add(new ArenaHudLayout.Anchor(a.id,r.hpX,anchorY,barW,panelH));
            }
            hud=ArenaHudLayout.place(w,h,density,anchors);
            if(cue==null){idleHud=hud;idleWidth=w;idleHeight=h;}
        }
        // Connect offset labels with their actor before drawing the actual bars.
        if(!cinema)for(Rendered r:renders){
            ArenaHudLayout.Box b=hud.get(r.actor.id);if(b==null)continue;
            if(Math.abs(b.centerX()-r.hpX)>8*density || Math.abs(b.bottom-r.hpY)>9*density){
                stroke(r.actor.id.equals(selected)?0xeaffd98d:0xd6e5d2ae,1.05f*density);
                c.drawLine(b.centerX(),b.bottom,r.hpX,r.hpY,paint);
                fill(0xffead7b7);c.drawCircle(r.hpX,r.hpY,1.5f*density,paint);
            }
        }
        // Damage floats over the bodies, never in the resource bars.
        for(Rendered r:renders){
            Actor a=r.actor;ArenaHudLayout.Box b=hud.get(a.id);
            if(b!=null&&!a.id.equals("hero")&&a.hp>0){
                hitBoxes.put(a.id,new RectF(r.hpX-Math.max(23*density,r.height*.36f),Math.min(r.hpY,r.footY),r.hpX+Math.max(23*density,r.height*.36f),r.footY+14*density));
                labelHitBoxes.put(a.id,new RectF(b.left,b.top,b.right,b.bottom));
            }
            if(cue!=null&&progress>=ArenaMotion.IMPACT&&cue.afterHp.containsKey(a.id)){
                int delta=cue.afterHp.get(a.id)-a.hp;
                float rise=smooth((progress-.43f)/.57f)*25*density;
                float damageY=cinema?r.torso()+r.height*.12f-rise:Math.max(r.hpY+12*density,r.footY-18*density-rise);
                boolean critical=cue.crits.contains(a.id);
                int absorbed=Math.max(0,a.shield-cue.afterShield.getOrDefault(a.id,a.shield));
                String label=cue.evaded.contains(a.id)?"УХИЛЕННЯ":cue.interrupted.contains(a.id)?"ЗІРВАНО":cue.broken.contains(a.id)?"ПРОБИТТЯ":
                    cue.weak.contains(a.id)?"СЛАБКЕ МІСЦЕ":cue.thawed.contains(a.id)?"РОЗКОЛ":
                    cue.finisher&&cue.targets.contains(a.id)?"ФІНІШ":critical?"КРИТ":"";
                if(!label.isEmpty()){
                    float tx=Math.max(41*density,Math.min(w-41*density,r.hpX));
                    text(c,label,tx,Math.max(r.hpY+16*density,damageY-23*density),11*density,critical?0xffffcd54:0xffa4f4ff);
                }
                if(delta!=0)text(c,(delta>0?"+":"")+delta,r.hpX,damageY,(critical?23:19)*density,delta>0?0xffa0ffc5:critical?0xffffc73e:0xffffe6b3);
                else if(absorbed>0)text(c,"−"+absorbed,r.hpX,damageY,16*density,0xff88ddff);
                else if(!cue.evaded.contains(a.id)&&cue.targets.contains(a.id)&&("MELEE".equals(cue.kind)||"MAGIC".equals(cue.kind)||"ULTIMATE".equals(cue.kind))){
                    text(c,"0",r.hpX,damageY,12*density,0xffe6d8ff);
                }
            }
        }
        for(Rendered r:renders){
            Actor a=r.actor;ArenaHudLayout.Box b=hud.get(a.id);if(b==null)continue;
            boolean hero=a.id.equals("hero"),chosen=a.id.equals(selected);
            int hp=a.hp,mp=a.mp;
            if(cue!=null){
                if(progress>=ArenaMotion.IMPACT&&cue.afterHp.containsKey(a.id))hp=cue.afterHp.get(a.id);
                if(progress>.24f&&cue.afterMp.containsKey(a.id))mp=cue.afterMp.get(a.id);
            }
            if(cinema){
                float cx=b.centerX(),top=b.top;
                if(chosen){
                    float y=top-2*density;
                    stroke(0x99000000,4*density);
                    for(int pass=0;pass<2;pass++){
                        if(pass==1)stroke(0xffffda84,2*density);
                        c.drawLine(cx-5*density,y-5*density,cx,y,paint);
                        c.drawLine(cx+5*density,y-5*density,cx,y,paint);
                    }
                }
                String name=a.warning>=0?"! "+a.label+" · "+a.warning:a.label;
                text(c,name,cx,top+11*density,Math.min(12.5f,(b.right-b.left)/density/
                        Math.max(1,name.length())*1.45f)*density,chosen?0xffffdf96:0xfffff5e0);
                resourceBar(c,b.left,top+14*density,b.right,top+27*density,hp,a.maxHp,"",0xffb92743);
                stroke(a.warning>=0?0xffff8251:chosen?0xffffd687:0xffb89466,chosen?1.2f*density:.75f*density);
                c.drawRoundRect(b.left,top+14*density,b.right,top+27*density,5*density,5*density,paint);
                continue;
            }
            fill(0xee120e1b);c.drawRoundRect(b.left,b.top,b.right,b.bottom,5*density,5*density,paint);
            stroke(a.warning>=0?0xffff7b57:chosen?0xfff4cc85:0xff947e71,chosen?1.5f*density:.8f*density);
            c.drawRoundRect(b.left,b.top,b.right,b.bottom,5*density,5*density,paint);
            fittedText(c,hero?"ВИ":a.warning>=0?"! "+a.label+" · "+a.warning:a.label,b.centerX(),b.top+6.8f*density,9.6f*density,b.right-b.left-5*density,chosen?0xffffe19f:0xfff8f2ff);
            float left=b.left+2*density,right=b.right-2*density;
            resourceBar(c,left,b.top+12*density,right,b.top+26*density,hp,a.maxHp,hero?"HP ":"",hero?0xff277b50:0xff9e3c55);
            if(a.maxMp>0)resourceBar(c,left,b.top+27*density,right,b.top+41*density,mp,a.maxMp,"MP ",0xff345fa9);
        }
        if(running && isShown()){if(cue==null)postInvalidateDelayed(33);else postInvalidateOnAnimation();}
    }
    private void fittedText(Canvas c,String label,float x,float centerY,float size,float available,int color){
        fill(color);paint.setTypeface(android.graphics.Typeface.create("sans-serif-condensed",android.graphics.Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(size);
        float measured=paint.measureText(label);
        if(measured>available&&measured>0)paint.setTextSize(size*available/measured);
        Paint.FontMetrics metrics=paint.getFontMetrics();
        paint.setShadowLayer(density,0,.6f*density,Color.BLACK);
        c.drawText(label,x,centerY-(metrics.ascent+metrics.descent)*.5f,paint);
        paint.clearShadowLayer();
    }
    private void resourceBar(Canvas c,float left,float top,float right,float bottom,int value,int max,String prefix,int color){
        float rounding=3*density;
        fill(0xff33283f);c.drawRoundRect(left,top,right,bottom,rounding,rounding,paint);
        float fraction=clamp(value/(float)Math.max(1,max));
        if(fraction>0){
            int save=c.save();
            c.clipRect(left,top,left+(right-left)*fraction,bottom);
            fill(color);c.drawRoundRect(left,top,right,bottom,rounding,rounding,paint);
            c.restoreToCount(save);
        }
        fittedText(c,prefix+Math.max(0,value)+"/"+max,(left+right)*.5f,(top+bottom)*.5f,9.7f*density,right-left-3*density,Color.WHITE);
    }
    private void effects(Canvas c,float p,float t){
        Rendered from=byId.get(cue.source);
        if(from==null)return;
        int dir="hero".equals(cue.source)?1:-1;
        float power=ArenaMotion.arc(p),h=from.height;
        int color=cue.tint;
        boolean ult=cue.kind.equals("ULTIMATE");
        switch(cue.kind){
            case "GUARD":
                fx.ward(c,from.hpX,from.torso(),h*(.38f+.20f*smooth(p*2)),t,color,power);
                return;
            case "PREPARE":
                fx.sigil(c,from.hpX,from.torso(),h*.64f,-t,color,power);
                fx.ashes(c,from.hpX,from.torso(),h,color,p);
                return;
            case "SUPPORT":
                for(String id:cue.targets){
                    Rendered ally=byId.get(id);
                    if(ally!=null)fx.bless(c,ally.hpX,ally.feet,ally.height,t,p,color);
                }
                return;
        }
        boolean melee="MELEE".equals(cue.kind);
        float palmX=from.hpX+dir*h*.41f,palmY=from.feet-h*.77f;
        if(!melee)fx.sigil(c,palmX,palmY,h*(ult?.41f:.205f),t,color,ArenaMotion.arc(p/.71f));
        for(String id:cue.targets){
            Rendered to=byId.get(id);if(to==null)continue;
            float x=to.hpX,y=to.torso(),radius=to.height;
            if(melee)fx.cut(c,x,y,radius,dir,p,color);
            else fx.spell(c,palmX,palmY,x,y,radius,ult,t,p,color);
            if(p>=ArenaMotion.IMPACT){
                float impact=clamp((p-ArenaMotion.IMPACT)/.48f);
                boolean blocked=cue.afterHp.getOrDefault(id,to.actor.hp)>=to.actor.hp;
                boolean crit=cue.crits.contains(id);
                fx.burst(c,x,y,radius*(ult||crit||cue.finisher?1.25f:.90f),impact,crit?0xffffb72a:blocked?0xff96ddff:color,ult||crit);
                if(cue.broken.contains(id)||cue.thawed.contains(id)||cue.interrupted.contains(id))
                    fx.fracture(c,x,y,radius,impact,cue.interrupted.contains(id)?0xffef9eff:0xff90f0ff);
                if(cue.finisher)fx.cut(c,x,y,radius,-dir,Math.max(0,p-.065f),0xffffcf60);
            }
        }
    }
    private TargetListener inspectListener;
    private String pressedId;
    private float downX, downY;
    public void setInspectListener(TargetListener l){inspectListener=l;}
    private final Runnable inspect = () -> {
        String id=pressedId;
        pressedId=null;
        if(id!=null && running && cue==null && hitBoxes.containsKey(id) && inspectListener!=null) {
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            inspectListener.onTarget(id);
        }
    };
    private void cancelPress(){
        removeCallbacks(inspect);
        pressedId=null;
    }
    private String enemyAt(float x,float y) {
        for(Map.Entry<String,RectF> ent:labelHitBoxes.entrySet()){
            if(ent.getValue().contains(x,y)) return ent.getKey();
        }
        String best=null;
        float d=Float.MAX_VALUE;
        for(Map.Entry<String,RectF> ent:hitBoxes.entrySet()){
            RectF r=ent.getValue();
            if(r.contains(x,y)){
                float delta=Math.abs(r.centerX()-x)+.33f*Math.abs(r.centerY()-y);
                if(delta<d){d=delta;best=ent.getKey();}
            }
        }
        return best;
    }
    @Override protected void onDetachedFromWindow(){
        cancelPress();
        super.onDetachedFromWindow();
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                cancelPress();
                if(!running || cue!=null) return false;
                downX=e.getX(); downY=e.getY();
                pressedId=enemyAt(downX,downY);
                if(pressedId!=null)postDelayed(inspect,ViewConfiguration.getLongPressTimeout());
                return pressedId!=null;
            case MotionEvent.ACTION_MOVE:
                if(Math.hypot(e.getX()-downX,e.getY()-downY)>ViewConfiguration.get(getContext()).getScaledTouchSlop())
                    cancelPress();
                break;
            case MotionEvent.ACTION_UP:
                String id=pressedId;
                cancelPress();
                if(id!=null && running && cue==null && id.equals(enemyAt(e.getX(),e.getY())) && listener!=null){
                    listener.onTarget(id);
                    performClick();
                }
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_CANCEL:
                cancelPress();
                break;
        }
        return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
}

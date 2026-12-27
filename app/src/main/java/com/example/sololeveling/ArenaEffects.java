package com.example.sololeveling;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import java.util.LinkedHashMap;
import static com.example.sololeveling.ArenaMotion.*;

/** Deterministic effects sampled from the same clock as the impact and resource bars. */
final class ArenaEffects {
    private static final float TAU=6.2831853f;
    private static final int ICE=0xffeafdff;
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final LinkedHashMap<Integer,RadialGradient> glows=new LinkedHashMap<>();
    private float dp=1;
    private static float sin(float a){return (float)Math.sin(a);}
    private static float cos(float a){return (float)Math.cos(a);}
    private static int alpha(int c,float a){return (c&0xffffff)|((int)(255*unit(a))<<24);}
    private void fill(int c,float a){pen.setStyle(Paint.Style.FILL);pen.setColor(alpha(c,a));}
    private void line(int c,float a,float w){
        pen.setStyle(Paint.Style.STROKE);pen.setColor(alpha(c,a));pen.setStrokeWidth(Math.max(.5f,w));
        pen.setStrokeCap(Paint.Cap.ROUND);
    }
    private void haze(Canvas c,float x,float y,float rx,float ry,int col,float a){
        if(a<.005f||rx<1||ry<1)return;
        RadialGradient gl=glows.get(col);
        if(gl==null){
            if(glows.size()>=18)glows.remove(glows.keySet().iterator().next());
            gl=new RadialGradient(0,0,1,new int[]{col,alpha(col,.46f),alpha(col,0)},new float[]{0,.36f,1},Shader.TileMode.CLAMP);
            glows.put(col,gl);
        }
        fill(0xffffffff,a);pen.setShader(gl);
        c.save();c.translate(x,y);c.scale(rx,ry);c.drawCircle(0,0,1,pen);c.restore();
        pen.setShader(null);
    }
    private void star(Canvas c,float x,float y,float size,float opacity,int color){
        fill(color,opacity);path.rewind();
        for(int k=0;k<8;k++){
            float a=k*TAU/8,r=k%2==0?size:size*.21f;
            float px=x+cos(a)*r,py=y+sin(a)*r*1.3f;
            if(k==0)path.moveTo(px,py);else path.lineTo(px,py);
        }
        path.close();c.drawPath(path,pen);
    }
    void environment(Canvas c,float w,float h,float t,int col,float density){
        dp=density;
        float pulse=.5f+.5f*sin(t*2.2f);
        haze(c,w*.5f,h*.46f,h*.35f,h*.37f,col,.07f+.12f*pulse);
        haze(c,w*.5f,h*.83f,h*.46f,h*.08f,col,.08f+.11f*pulse);
        for(int i=0;i<32;i++){
            float f=(t*(.041f+.014f*(i%4))+i*.618f)%1;
            float x=w*((i*.382f)%1)+h*.048f*sin(f*7+i), y=h*(.98f-f*.88f);
            float a=arc(f)*(.58f+.38f*sin(t*2+i)),r=dp*(.5f+.28f*(i%5));
            if(i%5==0){haze(c,x,y,r*5,r*5,col,a*.72f);star(c,x,y,r*2.6f,a,ICE);}
            else{fill(i%2==0?col:ICE,a);c.drawCircle(x,y,r,pen);}
        }
    }
    void contact(Canvas c,float x,float y,float h,int col,boolean chosen,float a,float t){
        float rx=h*.345f,ry=h*.069f;
        haze(c,x,y,rx*1.42f,ry*1.55f,0xff040211,.98f*a);
        if(!chosen)return;
        haze(c,x,y,rx*1.16f,ry*1.34f,col,a*.4f);
        line(col,a*.92f,dp*1.25f);
        c.drawOval(x-rx,y-ry,x+rx,y+ry,pen);
        for(int i=0;i<4;i++){
            float angle=i*90+t*29;
            line(ICE,a*.81f,dp*.8f);
            c.drawArc(x-rx*.87f,y-ry*.72f,x+rx*.87f,y+ry*.72f,angle,43,false,pen);
            float q=angle*TAU/360;
            star(c,x+rx*cos(q),y+ry*sin(q),dp*2.2f,a,col);
        }
    }
    // World-space points on the idle artwork: steel catches light, catalysts and cores pulse.
    void crown(Canvas c,float x,float feet,float h,float t,int col,float opacity){
        float y=feet-h*.71f;
        float radius=h*(.27f+.014f*sin(t*2.4f));
        haze(c,x,y,radius*1.6f,radius*1.6f,col,opacity*.42f);
        line(col,opacity*.83f,dp*.85f);
        c.drawCircle(x,y,radius,pen);
        for(int i=0;i<8;i++){
            float angle=i*45+t*22;
            line(col,opacity*.7f,dp*1.4f);
            float outer=radius*1.09f;
            c.drawArc(x-outer,y-outer,x+outer,y+outer,angle,29,false,pen);
            float q=angle*TAU/360;
            star(c,x+outer*cos(q),y+outer*sin(q),dp*2.3f,opacity,ICE);
        }
    }
    void idle(Canvas c,String role,float x,float feet,float h,float t,int col){
        float f=(t*.35f)%1,dx,dy;
        switch(role){
            case "HERO": dx=-.05f+.39f*f;dy=.45f-.21f*f;break;
            case "BOSS": dx=-.21f-.38f*f;dy=.38f-.32f*f;break;
            case "TANK": dx=-.05f;dy=.70f;break;
            case "HEALER": dx=-.20f;dy=.86f;break;
            case "MAGE": dx=-.28f;dy=.90f;break;
            case "BERSERK": dx=-.30f;dy=.30f;break;
            case "ASSASSIN": dx=-.10f-.21f*f;dy=.52f-.18f*f;break;
            default: dx=-.15f-.24f*f;dy=.47f-.16f*f;
        }
        float power=arc(f);power*=power;
        float px=x+dx*h,py=feet-dy*h;
        haze(c,px,py,h*.118f,h*.118f,col,power*.83f);
        star(c,px,py,h*.034f*power,power,ICE);
    }
    void status(Canvas c,String effect,float x,float y,float h,float t){
        if(effect.isEmpty())return;
        boolean fire=effect.equals("BURN"),stun=effect.equals("STUN");
        int col=fire?0xffff923e:stun?0xffffd66c:effect.equals("POISON")?0xffb1f252:0xff76ffd3;
        if(effect.equals("FREEZE")){
            ward(c,x,y-h*.46f,h*.48f,t,0xff75eaff,.84f);
            for(int i=-2;i<=2;i++)star(c,x+i*h*.12f,y-h*(.2f+.04f*cos(t+i)),h*.045f,.86f,ICE);
            return;
        }
        if(effect.equals("SILENCE")){
            float mid=y-.82f*h,r=.09f*h;
            line(0xffd38dff,.94f,dp*1.8f);c.drawCircle(x,mid,r,pen);
            c.drawLine(x-r,mid-r,x+r,mid+r,pen);return;
        }
        if(effect.equals("BLEED"))col=0xfffb315a;
        if(effect.equals("BREACH"))col=0xffffa756;
        if(stun){
            for(int i=0;i<3;i++){
                float a=t*4+i*TAU/3;
                star(c,x+h*.19f*cos(a),y-h*.91f+h*.028f*sin(a),h*.035f,1,col);
            }
            return;
        }
        for(int i=0;i<9;i++){
            float f=(t*(fire?1.25f:.57f)+i*.618f)%1;
            float xx=x+h*(sin(i*4.15f)*.26f+.06f*cos(6*f+i));
            float yy=y-h*(.04f+f*(fire?.43f:.83f));
            float r=h*(fire?.086f:.05f)*arc(f);
            haze(c,xx,yy,r,fire?r*1.7f:r,col,.8f*arc(f));
            fill(col,arc(f));c.drawCircle(xx,yy,h*.013f,pen);
        }
    }
    void fracture(Canvas c,float x,float y,float h,float q,int tint){
        if(q>=1)return;
        for(int i=0;i<13;i++){
            float a=TAU*i/13f+.5f*q;
            float rad=h*(.08f+q*(.38f+(i%4)*.055f));
            float dx=cos(a),dy=sin(a),cx=x+rad*dx,cy=y+rad*dy+h*.18f*q*q;
            float s=h*.054f*(1-q);
            path.rewind();path.moveTo(cx+dx*s,cy+dy*s);
            path.lineTo(cx-dy*s*.42f,cy+dx*s*.42f);
            path.lineTo(cx-dx*s,cy-dy*s);path.close();
            fill(i%3==0?ICE:tint,1-q);c.drawPath(path,pen);
        }
    }
    void ward(Canvas c,float x,float y,float r,float t,int col,float a){
        float w=.73f*r;
        fill(col,.10f*a);c.drawOval(x-w,y-r,x+w,y+r,pen);
        line(col,.88f*a,dp*1.25f);c.drawOval(x-w,y-r,x+w,y+r,pen);
        for(int i=0;i<6;i++){
            float angle=t*39+i*60;
            line(ICE,.87f*a,dp);
            c.drawArc(x-w,y-r,x+w,y+r,angle,24,false,pen);
            float q=angle*TAU/360;
            star(c,x+w*cos(q),y+r*sin(q),dp*3,a,ICE);
        }
    }
    void sigil(Canvas c,float x,float y,float r,float t,int col,float a){
        if(a<.01f)return;
        r*=.60f+.4f*a;
        haze(c,x,y,r*1.45f,r*1.45f,col,.64f*a);
        line(col,a,dp*1.3f);c.drawCircle(x,y,r,pen);
        line(ICE,.84f*a,dp*.85f);c.drawCircle(x,y,.86f*r,pen);
        c.drawCircle(x,y,.32f*r,pen);
        for(int i=0;i<12;i++){
            float q=t*1.2f+TAU*i/12;
            float u=x+r*.86f*cos(q),v=y+r*.86f*sin(q);
            line(i%2==0?ICE:col,.82f*a,dp*.85f);
            c.drawLine(u,v,x+r*1.09f*cos(q),y+r*1.09f*sin(q),pen);
            if(i%2==0){
                c.drawLine(u,v,x+r*.86f*cos(q+TAU/3),y+r*.86f*sin(q+TAU/3),pen);
                star(c,u,v,dp*2.6f,a,ICE);
            }
        }
    }
    void bless(Canvas c,float x,float y,float h,float t,float p,int col){
        float power=arc(p);
        haze(c,x,y-h*.46f,h*.47f,h*.66f,col,.67f*power);
        for(int j=0;j<2;j++){
            float f=(p*1.55f+j*.5f)%1;
            float r=h*(.31f+.075f*arc(f)),cy=y-h*f;
            line(col,power*arc(f),dp*1.32f);c.drawOval(x-r,cy-r*.23f,x+r,cy+r*.23f,pen);
        }
        ashes(c,x,y-h*.55f,h,col,p);
    }
    void ashes(Canvas c,float x,float y,float h,int col,float p){
        for(int i=0;i<24;i++){
            float f=(i*.371f+p)%1,offset=sin(i*2.39f+f*1.58f)*(.13f+.24f*f);
            star(c,x+h*offset,y+h*(.50f-f*1.21f),h*(.011f+i%3*.007f),arc(f)*arc(p),i%3==0?ICE:col);
        }
    }
    void cut(Canvas c,float x,float y,float h,int dir,float p,int col){
        float k=unit((p-.344f)/.27f);
        if(k<=0||k>=1)return;
        c.save();c.translate(x,y);c.scale(dir,1);c.rotate(-28);
        float a=arc(k);
        // A tapered crescent. The cutting edge reaches the target at IMPACT.
        float tip=h*(-.52f+1.21f*ease(unit(k*1.86f)));
        for(int j=0;j<3;j++){
            float thick=(.22f-.083f*j)*h*a;
            path.rewind();path.moveTo(-h*.67f,-h*.55f);
            path.quadTo(h*.30f+thick,-h*.38f,tip*.42f,tip);
            path.quadTo(h*.30f,-h*.38f,-h*.67f,-h*.55f);
            path.close();fill(j==2?ICE:col,(j==0?.31f:.92f)*a);c.drawPath(path,pen);
        }
        c.restore();
    }
    void spell(Canvas c,float sx,float sy,float x,float y,float h,boolean ult,float t,float p,int col){
        float u=unit((p-.20f)/(IMPACT-.20f));
        if(p>=.19f&&p<=.57f){
            for(int j=9;j>=0;j--){
                float f=unit(u-.032f*j),r=h*(ult?.24f:.16f)*(1-j*.085f);
                float xx=sx+(x-sx)*f,yy=sy+(y-sy)*f-h*.16f*arc(f);
                float a=unit((.57f-p)/.14f);
                haze(c,xx,yy,r,r,col,.93f*a);
                fill(ICE,.94f*a);c.drawCircle(xx,yy,.19f*r,pen);
            }
        }
        if(ult){
            sigil(c,x,y,h*.63f,-t,col,arc((p-.26f)/.66f));
            float k=arc((p-.34f)/.43f);
            if(k>0){
                haze(c,x,y*.48f,h*.23f,y*.82f,col,.83f*k);
                line(ICE,.86f*k,h*.04f*k);c.drawLine(x,0,x,y,pen);
                for(int i=-1;i<=1;i+=2){
                    line(col,k,1.8f*dp);
                    path.rewind();path.moveTo(x,0);
                    for(int j=1;j<=9;j++)path.lineTo(x+i*h*(.085f+.07f*sin(j*19f+t*31f)),j*y/10);
                    path.lineTo(x,y);c.drawPath(path,pen);
                }
            }
        }
    }
    void burst(Canvas c,float x,float y,float h,float u,int col,boolean ult){
        if(u>=1)return;
        float a=(1-u)*(1-u),r=h*(.14f+.42f*u);
        haze(c,x,y,h*.49f,h*.49f,col,.92f*a);
        haze(c,x,y,h*.44f,h*.048f,ICE,a);
        star(c,x,y,h*.19f*a,a,ICE);
        line(col,.82f*a,dp*1.7f*a);c.drawCircle(x,y,r,pen);
        for(int j=0;j<(ult?34:18);j++){
            float q=2.39996f*j, speed=h*(.26f+j%7*.08f);
            float dx=speed*cos(q),dy=speed*sin(q);
            float f=1-(1-u)*(1-u),g=Math.max(0,f-.17f*a);
            float xx=x+dx*f,yy=y+dy*f+h*u*u*.28f;
            line(j%3==0?ICE:col,1-u,dp*(j%4==1?2:1)*(.35f+a));
            c.drawLine(x+dx*g,y+dy*g+h*u*u*.28f,xx,yy,pen);
        }
    }
}

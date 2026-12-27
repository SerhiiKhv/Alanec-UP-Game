package com.example.sololeveling;

/** Coordinates use native pixels of the full-bleed market painting. */
public final class MarketMotion {
    public interface Layer {
        void canopy(int id, float[] vertices);
        void haze(int color,float x,float y,float rx,float ry,float opacity);
        void streak(int color,float x,float y,float dx,float dy,float width,float opacity);
    }
    static final int SMOKE=0, EMBER=1, HOT=2, AMETHYST=3, ICE=4, PEARL=5, LAMP=6;
    static final int[] COLORS={0xffc4c0b9,0xffff852d,0xffffdc8a,0xffbb90ff,0xff70ecdf,0xfffff8eb,0xffffb355};
    static final int COLS=24, ROWS=12;
    static float sin(double t){return (float)Math.sin(t);}
    static float cos(double t){return (float)Math.cos(t);}
    static float cycle(double t){return (float)(t-Math.floor(t));}
    static final class Awning {
        final int left, top, width, height;
        final float[] mesh=new float[(COLS+1)*(ROWS+1)*2];
        final float start, middle, end, depth;
        Awning(int x,int y,int w,int h,float start,float middle,float end,float depth) {
            left=x;top=y;width=w;height=h;
            this.start=start;this.middle=middle;this.end=end;this.depth=depth;
        }
        void wave(double t) {
            int k=0;
            for (int r=0;r<=ROWS;r++) {
                float v=r/(float)ROWS;
                for(int c=0;c<=COLS;c++) {
                    float u=c/(float)COLS, x=left+width*u, y=top+height*v;
                    // The seams, sides and roofline stay pinned. The hem follows two traveling waves.
                    if (c>0 && c<COLS && r>0 && r<ROWS) {
                        float hem=u<.5f ? start+(middle-start)*2*u : middle+(end-middle)*(2*u-1);
                        float weight=Math.max(0,1-Math.abs(y-hem)/depth);
                        weight=weight*weight*(3-2*weight)*sin(Math.PI*u);
                        float gust=.78f+.22f*sin(.83*t);
                        x+=weight*gust*(1.8f*sin(2.1*t-u*7)+.7f*sin(3.7*t-u*12));
                        y+=weight*gust*(3.6f*sin(2.1*t-u*8+v)+1.1f*sin(3.4*t-u*15));
                    }
                    mesh[k++]=x;mesh[k++]=y;
                }
            }
        }
    }

    // Coordinates in the 941 x 1672 plaza. Only the fabric between the posts moves.
    final Awning[] awnings = {
        new Awning(109,905,240,105,977,970,962,33),
        new Awning(598,903,298,109,934,967,981,33)
    };
    private static final float[][] LIGHTS={
        {204,478,36},{410,474,36},{573,422,27},{844,431,30},
        {62,973,28},{392,901,28},{560,923,29},{726,1021,40},
        {326,1202,51},{560,1226,51},{779,1311,37},{472,576,22}
    };
    private static final float[][] STONES={
        {767,67,66,AMETHYST},{722,274,24,AMETHYST},{773,857,41,ICE},
        {758,1040,18,ICE},{678,1040,17,AMETHYST},{470,670,43,ICE}
    };

    public void draw(Layer layer, double t) {
        for(int i=0;i<awnings.length;i++) {
            awnings[i].wave(t+i*.94);
            layer.canopy(i,awnings[i].mesh);
        }
        chimney(layer,t);
        forge(layer,t);
        for(int i=0;i<LIGHTS.length;i++) {
            float[] l=LIGHTS[i];
            float flicker=.17f+.05f*sin(3.6*t+3*i)+.03f*cos(7.5*t+2*i);
            layer.haze(LAMP,l[0],l[1],l[2],l[2]*1.12f,flicker);
        }
        for(int i=0;i<STONES.length;i++) {
            float[] stone=STONES[i];
            float x=stone[0],y=stone[1],r=stone[2];
            float pulse=.5f+.5f*sin(t*(1.75+i*.13)+i*2.3);
            layer.haze((int)stone[3],x,y,r,r*1.15f,.11f+.36f*pulse);
            float shine=Math.max(0,(pulse-.82f)/.18f);
            if(shine>0) star(layer,x-r*.12f,y-r*.16f,6+r*.13f,shine*.86f);
        }
        tower(layer,t);
        // Small moving reflections on the fountain, inside its stone rim.
        for(int i=0;i<12;i++){
            double phase=t*.55+i*2.4;
            float r=33+(i%4)*13;
            float x=472+r*cos(phase), y=666+r*.26f*sin(phase);
            float glow=.28f+.24f*sin(3*t+i*2.5);
            layer.streak(PEARL,x,y,6+3*cos(t+i),.4f,1.8f,glow);
        }
    }

    private static void chimney(Layer l,double t) {
        // Puffs grow, drift and fade on the way up. Smoke trails left over the forge roof.
        for(int i=0;i<16;i++) {
            float f=cycle(t/3.25+i/16.0);
            float x=231-90*f*f+f*13*sin(t*1.9+4*f)+5*sin(i*3.22);
            float y=235-151*f;
            float radius=10+f*36;
            float a=.20f*sin(Math.PI*f);
            l.haze(SMOKE,x,y,radius,radius*.84f,a);
            l.haze(SMOKE,x-10*f,y-4,radius*.62f,radius*.64f,.64f*a);
        }
    }

    private static void forge(Layer l,double t) {
        l.haze(EMBER,269,509,79,58,.20f+.085f*sin(6*t)+.04f*sin(15*t));
        double beat=t/2.85;
        double age=cycle(beat)*2.85;
        if(age>1.15) return;
        float flash=(float)Math.exp(-age*8);
        l.haze(HOT,293,541,45,15,.85f*flash);
        // Small irregular bursts with ballistic arcs and a staggered start.
        for(int i=0;i<15;i++) {
            float s=(float)age-.026f*(i%5);
            float life=.45f+.055f*(i%9);
            if(s<0 || s>life) continue;
            double angle=i*2.39996+Math.floor(beat)*.91;
            float vx=cos(angle)*(68+10*(i%7));
            float vy=-68-148*Math.abs(sin(angle));
            float x=293+vx*s+5*sin(i),y=541+vy*s+181*s*s;
            float strength=(1-s/life);
            l.haze(EMBER,x,y,10,10,.66f*strength);
            l.streak(HOT,x,y,-vx*.036f,-(vy+362*s)*.036f,2.6f*strength+.7f,strength);
        }
    }

    private static void star(Layer l,float x,float y,float r,float a) {
        l.streak(PEARL,x-r*.62f,y,r*1.24f,0,1.65f,a);
        l.streak(PEARL,x,y-r,0,2*r,1.65f,a);
        l.haze(PEARL,x,y,r*.68f,r*.68f,a*.9f);
    }

    private static void tower(Layer l,double t) {
        for(int i=0;i<18;i++) {
            float f=cycle(t/(4.8+.36*(i%5))+i*.618);
            double angle=t*(.7+.08*(i%4))+i*2.4;
            float x=767+(67+24*sin(i*3.71))*cos(angle);
            float y=180-155*f+sin(angle)*19;
            float glow=sin(Math.PI*f)*(.68f+.31f*sin(i+t*3.8));
            float r=7+3*cos(i);
            l.haze(AMETHYST,x,y,r,r,glow*.86f);
            l.haze(PEARL,x,y,3.6f,3.6f,glow);
        }
        l.haze(AMETHYST,716,475,51,66,.33f+.13f*sin(t*2.5));
        for(int i=0;i<3;i++) {
            double phase=1.8*t+2.0944*i;
            float x=716+38*cos(phase),y=475+52*sin(phase);
            l.haze(PEARL,x,y,5,5,.85f);
        }
    }
}

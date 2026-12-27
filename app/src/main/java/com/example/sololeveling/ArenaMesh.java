package com.example.sololeveling;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

/**
 * Original, articulated, low-poly 3-D models. Geometry is in model space, not a
 * collection of character pictures. A perspective camera and per-face lighting
 * project all meshes together. Kept independent of Android for desktop tests.
 */
public final class ArenaMesh {
    private ArenaMesh() {}
    public static final class V {
        public final float x,y,z;
        public V(float x,float y,float z){this.x=x;this.y=y;this.z=z;}
        V add(V v){return new V(x+v.x,y+v.y,z+v.z);}
        V sub(V v){return new V(x-v.x,y-v.y,z-v.z);}
        V mul(float v){return new V(x*v,y*v,z*v);}
        V cross(V v){return new V(y*v.z-z*v.y,z*v.x-x*v.z,x*v.y-y*v.x);}
        float dot(V v){return x*v.x+y*v.y+z*v.z;}
        V norm(){return mul(1f/Math.max(.00001f,(float)Math.sqrt(dot(this))));}
    }
    private static V v(float x,float y,float z){return new V(x,y,z);}
    private enum Bone { BODY, HEAD, ARM_L, ARM_R, LEG_L, LEG_R, CLOAK }
    private static final class Face {
        final V[] p; final int color; final boolean emit; final Bone bone;
        Face(Bone b,int c,boolean e,V... p){bone=b;color=c;emit=e;this.p=p;}
    }
    private static final class Model {
        final List<Face> faces=new ArrayList<>();
        final Map<Bone,V> pivots=new EnumMap<>(Bone.class);
        float height=2.75f;
        Model(){
            pivots.put(Bone.BODY,v(0,1.38f,0));pivots.put(Bone.HEAD,v(0,2.02f,0));
            pivots.put(Bone.ARM_L,v(-.36f,1.94f,0));pivots.put(Bone.ARM_R,v(.36f,1.94f,0));
            pivots.put(Bone.LEG_L,v(-.19f,1.23f,0));pivots.put(Bone.LEG_R,v(.19f,1.23f,0));
            pivots.put(Bone.CLOAK,v(0,1.88f,-.18f));
        }
        void f(Bone b,int c,boolean emit,V... p){faces.add(new Face(b,c,emit,p));}
    }
    /** Character-specific armor and material colors. */
    private static final class Palette {
        final int armor,edge,cloth,glow,skin,metal,hair;
        Palette(int a,int e,int c,int g,int s,int m,int h){armor=a;edge=e;cloth=c;glow=g;skin=s;metal=m;hair=h;}
    }
    private static final int BLACK=0xff151421, DARK=0xff222331, WHITE=0xffe7e5fb;
    private static final Map<String,Model> MODELS=new HashMap<>();
    private static Palette palette(String role){
        switch(role){
            case "HERO": return new Palette(0xff25213f,0xffc9a9ef,0xff392864,0xffd395ff,0xffdbc6c5,0xff817fbe,0xff171529);
            case "BOSS": return new Palette(0xff272331,0xffbb7eab,0xff3d1c4a,0xffff53b3,0xff3a303f,0xff62516e,0xff292037);
            case "TANK": return new Palette(0xff525668,0xffb8a67f,0xff2c3544,0xffffba63,0xff535961,0xff8d8da3,0xff3b3c42);
            case "ASSASSIN": return new Palette(0xff242b45,0xff7bd6ff,0xff1d344a,0xff5bf5f7,0xffa4bacd,0xff637e9d,0xff182336);
            case "MAGE": return new Palette(0xff3d2059,0xffb784e9,0xff482a61,0xffcf79ff,0xffc7b4d1,0xff70638c,0xff291c43);
            case "HEALER": return new Palette(0xff1f4b4a,0xffb6dba6,0xff21483f,0xff8bffc3,0xffb6d3c8,0xff7a9e94,0xff223739);
            case "BERSERK": return new Palette(0xff53403b,0xffe29f65,0xff562c2b,0xffff723b,0xffa66c56,0xffb1846c,0xff35252d);
            default: return new Palette(0xff34314b,0xff9b89c4,0xff352751,0xffae7cff,0xff7b6b99,0xff6d678a,0xff25243a);
        }
    }
    private static int scale(int c,float q){
        return 0xff000000 | (Math.min(255,(int)(((c>>16)&255)*q))<<16) | (Math.min(255,(int)(((c>>8)&255)*q))<<8) | Math.min(255,(int)((c&255)*q));
    }
    // Layered faceted frustum, with individually tapered elliptical rings.
    private static void tube(Model m,Bone b,int col,boolean emit,int sides,
                             float[] ys,float[] xs,float[] zs,float[] rx,float[] rz){
        V[][] pts=new V[ys.length][sides];
        for(int j=0;j<ys.length;j++)for(int i=0;i<sides;i++){
            double a=(i+.5)*2*Math.PI/sides;
            pts[j][i]=v(xs[j]+rx[j]*(float)Math.cos(a),ys[j],zs[j]+rz[j]*(float)Math.sin(a));
        }
        for(int j=0;j<ys.length-1;j++)for(int i=0;i<sides;i++){
            int k=(i+1)%sides;
            int c=scale(col,i%3==0?1.07f:i%3==1?.94f:1f);
            m.f(b,c,emit,pts[j][i],pts[j+1][i],pts[j+1][k],pts[j][k]);
        }
        m.f(b,col,emit,pts[0]);
        m.f(b,col,emit,pts[pts.length-1]);
    }
    private static void cyl(Model m,Bone b,int c,float x,float z,float y1,float y2,float a,float d,float aa,float dd,int sides){
        tube(m,b,c,false,sides,new float[]{y1,y2},new float[]{x,x},new float[]{z,z},new float[]{a,aa},new float[]{d,dd});
    }
    private static void sphere(Model m,Bone b,int c,boolean e,V center,float rx,float ry,float rz,int seg,int rings){
        float[] ys=new float[rings+1],xs=new float[rings+1],zs=new float[rings+1],xx=new float[rings+1],zz=new float[rings+1];
        for(int j=0;j<=rings;j++){
            double a=-Math.PI/2+j*Math.PI/rings;
            ys[j]=center.y+ry*(float)Math.sin(a);xs[j]=center.x;zs[j]=center.z;
            xx[j]=rx*Math.max(.001f,(float)Math.cos(a));zz[j]=rz*Math.max(.001f,(float)Math.cos(a));
        }
        tube(m,b,c,e,seg,ys,xs,zs,xx,zz);
    }
    private static void diamond(Model m,Bone b,int c,boolean e,float x,float y,float z,float w,float h,float depth){
        V top=v(x,y+h,z),bot=v(x,y-h,z),left=v(x-w,y,z),right=v(x+w,y,z),front=v(x,y,z+depth),back=v(x,y,z-depth);
        m.f(b,c,e,top,left,front);m.f(b,scale(c,.8f),e,top,front,right);m.f(b,scale(c,.75f),e,bot,front,left);m.f(b,c,e,bot,right,front);
        m.f(b,c,e,top,back,left);m.f(b,c,e,top,right,back);m.f(b,c,e,bot,left,back);m.f(b,c,e,bot,back,right);
    }
    private static void spike(Model m,Bone b,int c,V center,V tip,float w,float d){
        V[] r={center.add(v(-w,0,-d)),center.add(v(w,0,-d)),center.add(v(w,0,d)),center.add(v(-w,0,d))};
        for(int i=0;i<4;i++)m.f(b,c,false,r[i],r[(i+1)%4],tip);
    }
    private static void plate(Model m,Bone b,int c,V... points){m.f(b,c,false,points);}
    private static void cloak(Model m,Palette p,boolean longCoat){
        float y=longCoat?.15f:.72f,w=longCoat?.57f:.48f;
        // Multiple panels instead of a flat single sheet, edged in metal thread.
        for(int i=0;i<6;i++){
            float a=-1f+i/3f,bb=-1f+(i+1)/3f;
            float za=-.26f-.14f*(1-Math.abs(a)),zb=-.26f-.14f*(1-Math.abs(bb));
            V tl=v(a*.34f,1.97f,za),tr=v(bb*.34f,1.97f,zb);
            V bl=v(a*w,y+(i%2)*.08f,-.46f-.12f*(1-Math.abs(a))),br=v(bb*w,y+((i+1)%2)*.08f,-.46f-.12f*(1-Math.abs(bb)));
            m.f(Bone.CLOAK,scale(p.cloth,i%2==0?1f:.75f),false,tl,tr,br,bl);
            m.f(Bone.CLOAK,p.edge,false,bl,br,br.add(v(0,.025f,0)),bl.add(v(0,.025f,0)));
        }
    }
    private static void legs(Model m,Palette p,boolean robe,boolean tank){
        for(int side:new int[]{-1,1}){
            Bone b=side<0?Bone.LEG_L:Bone.LEG_R;float x=side*.19f;
            tube(m,b,p.armor,false,7,new float[]{.17f,.4f,.74f,1.22f},new float[]{x+side*.04f,x+side*.035f,x,x},
                new float[]{.01f,0,0,0},new float[]{.12f,.135f,.17f,.18f},new float[]{.13f,.13f,.16f,.18f});
            // articulated knee, wrist-like boot bands and metal toe.
            sphere(m,b,p.metal,false,v(x,.68f,.055f),.14f,.13f,.16f,7,4);
            cyl(m,b,p.edge,x,0,.33f,.37f,.136f,.14f,.136f,.14f,7);
            tube(m,b,BLACK,false,8,new float[]{.035f,.18f,.27f},new float[]{x+side*.04f,x+side*.04f,x+side*.04f},
                new float[]{.10f,.09f,0},new float[]{.15f,.15f,.115f},new float[]{.26f,.23f,.14f});
            plate(m,b,p.metal,v(x-.12f,.18f,.22f),v(x+.12f,.18f,.22f),v(x+.09f,.22f,.02f),v(x-.09f,.22f,.02f));
        }
        if(robe){
            for(int s:new int[]{-1,1}){
                Bone b=s<0?Bone.LEG_L:Bone.LEG_R;
                m.f(b,p.cloth,false,v(s*.05f,1.44f,.20f),v(s*.31f,1.42f,.13f),v(s*.6f,.25f,.12f),v(s*.22f,.32f,.36f));
                m.f(b,p.edge,false,v(s*.05f,1.44f,.205f),v(s*.08f,1.44f,.21f),v(s*.255f,.32f,.38f),v(s*.22f,.32f,.36f));
            }
        } else {
            for(int s:new int[]{-1,1})plate(m,Bone.BODY,p.metal,v(s*.12f,1.4f,.21f),v(s*.34f,1.35f,.16f),v(s*.40f,1.01f,.16f),v(s*.19f,.94f,.26f));
        }
    }
    private static void body(Model m,Palette p,boolean robes,boolean heavy){
        float shoulder=heavy?.48f:.36f;
        tube(m,Bone.BODY,p.armor,false,9,new float[]{1.13f,1.38f,1.56f,1.86f,2.02f},new float[]{0,0,0,0,0},
            new float[]{0,0,0,.01f,0},new float[]{.28f,.24f,.29f,shoulder,.23f},new float[]{.21f,.20f,.22f,.25f,.19f});
        cyl(m,Bone.BODY,p.edge,0,0,1.29f,1.37f,.29f,.235f,.29f,.235f,9);
        diamond(m,Bone.BODY,p.glow,true,0,1.34f,.25f,.09f,.07f,.055f);
        // Lapels / cuirass center seam, inset magic core and filigree.
        for(int s:new int[]{-1,1}){
            plate(m,Bone.BODY,p.metal,v(s*.31f,1.96f,.17f),v(s*.10f,1.72f,.29f),v(s*.05f,1.48f,.227f),v(s*.19f,1.57f,.255f),v(s*.36f,1.85f,.21f));
            plate(m,Bone.BODY,p.edge,v(s*.31f,1.96f,.176f),v(s*.10f,1.72f,.295f),v(s*.125f,1.73f,.30f),v(s*.34f,1.96f,.18f));
            diamond(m,Bone.BODY,p.glow,true,s*.17f,1.79f,.266f,.027f,.05f,.01f);
        }
        diamond(m,Bone.BODY,p.edge,false,0,1.79f,.30f,.085f,.11f,.045f);
        diamond(m,Bone.BODY,p.glow,true,0,1.80f,.35f,.041f,.065f,.018f);
        cyl(m,Bone.HEAD,p.skin,0,0,1.99f,2.12f,.10f,.10f,.10f,.10f,7);
        if(robes) {
            for(int s:new int[]{-1,1}){
                plate(m,Bone.BODY,p.cloth,v(s*.21f,2.03f,-.16f),v(s*.25f,2.2f,-.08f),v(s*.12f,2.05f,.22f),v(s*.12f,1.94f,.21f));
            }
        }
    }
    private static void arms(Model m,Palette p,boolean heavy,boolean mage,boolean boss){
        for(int s:new int[]{-1,1}){
            Bone b=s<0?Bone.ARM_L:Bone.ARM_R;
            float x=s*(heavy?.44f:.36f),hand=s*(heavy?.66f:.51f);
            m.pivots.put(b,v(x,1.92f,0));
            tube(m,b,p.armor,false,7,new float[]{1.04f,1.2f,1.45f,1.76f,1.96f},new float[]{hand,hand,s*.46f,x,x},
                new float[]{.105f,.10f,.055f,0,0},new float[]{.092f,.13f,.105f,.145f,.14f},new float[]{.09f,.12f,.10f,.14f,.14f});
            sphere(m,b,p.skin,false,v(hand,1.04f,.12f),.10f,.13f,.11f,7,4);
            cyl(m,b,p.edge,hand,.10f,1.19f,1.24f,.14f,.12f,.13f,.12f,7);
            sphere(m,b,p.metal,false,v(x,1.94f,0),heavy?.27f:.21f,heavy?.22f:.14f,.23f,7,4);
            plate(m,b,p.edge,v(x-s*.15f,1.96f,.18f),v(x+s*.20f,1.94f,.18f),v(x+s*.25f,1.79f,.09f),v(x,1.81f,.23f));
            if(heavy||boss)spike(m,b,p.metal,v(x+s*.04f,2.02f,0),v(x+s*.37f,2.34f,-.05f),.14f,.16f);
        }
    }
    private static void head(Model m,Palette p,String role,boolean helmet,boolean boss){
        Bone b=Bone.HEAD;
        if(helmet){
            sphere(m,b,p.armor,false,v(0,2.29f,.005f),.23f,.31f,.225f,9,5);
            plate(m,b,p.metal,v(-.21f,2.38f,.175f),v(-.145f,2.47f,.23f),v(0,2.42f,.28f),v(.145f,2.47f,.23f),v(.21f,2.38f,.175f),v(.145f,2.27f,.23f),v(0,2.19f,.25f),v(-.145f,2.27f,.23f));
            plate(m,b,BLACK,v(-.17f,2.40f,.235f),v(.17f,2.40f,.235f),v(.11f,2.33f,.264f),v(-.11f,2.33f,.264f));
            for(int s:new int[]{-1,1}) m.f(b,p.glow,true,v(s*.017f,2.35f,.274f),v(s*.15f,2.391f,.245f),v(s*.11f,2.35f,.266f));
            if(boss || role.equals("BERSERK")){
                spike(m,b,p.metal,v(-.17f,2.48f,-.02f),v(-.39f,2.91f,-.13f),.12f,.12f);
                spike(m,b,p.metal,v(.17f,2.48f,-.02f),v(.39f,2.91f,-.13f),.12f,.12f);
                diamond(m,b,p.glow,true,0,2.53f,.19f,.055f,.09f,.04f);m.height=2.94f;
            }
        } else {
            sphere(m,b,p.skin,false,v(0,2.28f,.02f),.19f,.27f,.20f,10,6);
            // Jaw, sharp ears and sculpted face.
            plate(m,b,p.skin,v(-.15f,2.21f,.14f),v(0,2.06f,.15f),v(.15f,2.21f,.14f),v(0,2.16f,.215f));
            for(int s:new int[]{-1,1}){
                plate(m,b,p.skin,v(s*.16f,2.31f,.04f),v(s*.28f,2.40f,-.025f),v(s*.18f,2.23f,.05f));
                m.f(b,BLACK,false,v(s*.025f,2.34f,.211f),v(s*.15f,2.36f,.16f),v(s*.115f,2.30f,.185f));
                m.f(b,p.glow,true,v(s*.065f,2.326f,.217f),v(s*.105f,2.343f,.195f),v(s*.10f,2.312f,.20f));
                plate(m,b,p.hair,v(s*.03f,2.53f,.10f),v(s*.19f,2.44f,.15f),v(s*.22f,2.13f,.12f),v(s*.145f,2.32f,.21f));
            }
            // Long swept-back hair and individual tapered locks.
            sphere(m,b,p.hair,false,v(0,2.48f,-.05f),.24f,.18f,.245f,9,5);
            for(int i=0;i<5;i++){
                float x=(i-2)*.09f;
                tube(m,b,scale(p.hair,i%2==0?1.25f:.9f),false,5,new float[]{1.45f+(i%2)*.15f,2.14f,2.49f},
                    new float[]{x*.87f,x,x*.7f},new float[]{-.29f,-.25f,-.08f},new float[]{.015f,.065f,.08f},new float[]{.02f,.08f,.09f});
            }
        }
    }
    private static void sword(Model m,Palette p,float x,float z,boolean longBlade,boolean left){
        Bone b=left?Bone.ARM_L:Bone.ARM_R;
        float w=longBlade?.155f:.095f, bottom=longBlade?-.28f:.12f;
        float upper=.91f;
        cyl(m,b,p.metal,x,z,.91f,1.15f,.048f,.05f,.047f,.05f,7);
        diamond(m,b,p.edge,false,x,.91f,z,w*1.8f,.075f,.06f);
        // Split bevels and glowing fuller on both blade faces.
        V topL=v(x-w,upper,z),topR=v(x+w,upper,z),loL=v(x-w*.65f,bottom+.24f,z),loR=v(x+w*.65f,bottom+.24f,z),tip=v(x,bottom,z);
        V midT=v(x,upper,z+.056f),midB=v(x,bottom+.19f,z+.045f);
        m.f(b,p.metal,false,topL,midT,midB,tip,loL);m.f(b,p.edge,false,midT,topR,loR,tip,midB);
        m.f(b,p.metal,false,topL,loL,tip,loR,topR);
        m.f(b,p.glow,true,v(x-.019f,upper-.08f,z+.058f),v(x+.019f,upper-.08f,z+.058f),v(x+.013f,bottom+.24f,z+.047f),v(x,bottom+.12f,z+.038f),v(x-.013f,bottom+.24f,z+.047f));
    }
    private static void staff(Model m,Palette p,float x){
        Bone b=Bone.ARM_R;
        cyl(m,b,p.metal,x,.18f,.05f,2.46f,.035f,.035f,.046f,.046f,7);
        cyl(m,b,p.edge,x,.18f,1.02f,1.16f,.055f,.056f,.055f,.056f,7);
        diamond(m,b,p.edge,false,x,2.34f,.18f,.18f,.21f,.13f);
        diamond(m,b,p.glow,true,x,2.48f,.18f,.115f,.25f,.12f);
        m.height=Math.max(m.height,2.75f);
    }
    private static void shield(Model m,Palette p){
        Bone b=Bone.ARM_L;V c=v(-.59f,1.40f,.34f);
        sphere(m,b,p.metal,false,c,.32f,.46f,.12f,9,5);
        sphere(m,b,p.armor,false,c.add(v(0,0,.09f)),.27f,.40f,.075f,9,5);
        diamond(m,b,p.edge,false,c.x,c.y,c.z+.18f,.17f,.24f,.055f);
        diamond(m,b,p.glow,true,c.x,c.y,c.z+.23f,.07f,.11f,.035f);
    }
    private static void axe(Model m,Palette p){
        Bone b=Bone.ARM_R;float x=.64f;
        cyl(m,b,p.edge,x,.16f,.18f,1.82f,.05f,.05f,.05f,.05f,7);
        plate(m,b,p.metal,v(x-.02f,1.74f,.15f),v(x+.39f,1.90f,.15f),v(x+.52f,1.63f,.15f),v(x+.38f,1.25f,.15f),v(x-.01f,1.43f,.15f));
        plate(m,b,p.edge,v(x+.39f,1.90f,.17f),v(x+.52f,1.63f,.17f),v(x+.38f,1.25f,.17f),v(x+.32f,1.31f,.18f),v(x+.43f,1.63f,.18f),v(x+.32f,1.84f,.18f));
        diamond(m,b,p.glow,true,x+.17f,1.62f,.18f,.09f,.14f,.04f);
    }

    private static Model build(String role){
        Model m=new Model();Palette p=palette(role);
        boolean hero=role.equals("HERO"), boss=role.equals("BOSS"), tank=role.equals("TANK"),
            mage=role.equals("MAGE")||role.equals("HEALER"), assassin=role.equals("ASSASSIN"), berserk=role.equals("BERSERK");
        boolean robe=hero||mage||assassin,heavy=boss||tank||berserk;
        cloak(m,p,robe||boss);legs(m,p,robe,tank);body(m,p,robe,heavy);arms(m,p,heavy,mage,boss);
        head(m,p,role,!(hero||mage),boss);
        if(mage)staff(m,p,.51f);
        else if(berserk)axe(m,p);
        else {
            sword(m,p,heavy?.66f:.51f,.14f,boss,false);
            if(tank)shield(m,p);
            if(assassin)sword(m,p,-.51f,.14f,false,true);
            if(hero)diamond(m,Bone.ARM_L,p.glow,true,-.51f,1.08f,.25f,.09f,.13f,.08f);
        }
        if(tank) {
            for(int s:new int[]{-1,1})diamond(m,Bone.BODY,p.glow,true,s*.25f,1.62f,.24f,.055f,.085f,.02f);
        }
        return m;
    }
    private static Model model(String role){
        Model m=MODELS.get(role);if(m==null){m=build(role);MODELS.put(role,m);}return m;
    }
    public static final class Pose {
        public float x,y,z,scale=1,yaw,lean,armR,armL,legR,legL,head,cloak;
        public float flash=0,fall=0;
        public Pose(float x,float y,float z,float scale,float yaw){this.x=x;this.y=y;this.z=z;this.scale=scale;this.yaw=yaw;}
    }
    private static V rotX(V p,float a){float c=(float)Math.cos(a),s=(float)Math.sin(a);return v(p.x,c*p.y-s*p.z,s*p.y+c*p.z);}
    private static V rotY(V p,float a){float c=(float)Math.cos(a),s=(float)Math.sin(a);return v(c*p.x+s*p.z,p.y,-s*p.x+c*p.z);}
    private static V rotZ(V p,float a){float c=(float)Math.cos(a),s=(float)Math.sin(a);return v(c*p.x-s*p.y,s*p.x+c*p.y,p.z);}
    private static V transform(V p,Face f,Model m,Pose q){
        V pivot=m.pivots.get(f.bone);
        float a=0,b=0;
        switch(f.bone){
            case ARM_L: a=q.armL;b=-.10f;break;
            case ARM_R: a=q.armR;b=.10f;break;
            case LEG_L: a=q.legL;break;
            case LEG_R: a=q.legR;break;
            case HEAD: b=q.head;break;
            case CLOAK: a=q.cloak;break;
            default: break;
        }
        p=rotZ(rotX(p.sub(pivot),a),b).add(pivot);
        p=rotX(p.sub(v(0,1.25f,0)),q.lean).add(v(0,1.25f,0));
        p=rotY(p,q.yaw);
        p=rotZ(p,q.fall);
        return p.mul(q.scale).add(v(q.x,q.y,q.z));
    }
    public static final class Camera {
        public final float cx,ground,unit,pitch;
        public Camera(float w,float h){cx=w*.5f;ground=h*.82f;unit=Math.min(w/8.8f,h/4.1f);pitch=.14f;}
        /** Alternate composition reserves room for overhead status panels. */
        public Camera(float w,float h,float topReserve){
            cx=w*.5f;ground=h*.88f;pitch=.14f;
            unit=Math.min(w/8.8f,Math.min(h/4.1f,Math.max(h*.12f,(ground-topReserve)/3.8f)));
        }
        V space(V p){return v(p.x,p.y*(float)Math.cos(pitch)-p.z*(float)Math.sin(pitch),p.y*(float)Math.sin(pitch)+p.z*(float)Math.cos(pitch));}
        public float[] project(V p){V c=space(p);float f=unit*9f/Math.max(3f,9f-c.z);return new float[]{cx+c.x*f,ground-c.y*f,c.z};}
    }
    public static final class Poly {
        public final float[] xy; public final float depth; public final int color;
        Poly(float[] xy,float d,int c){this.xy=xy;depth=d;color=c;}
    }
    private static int blend(int a,int b,float t){
        t=Math.max(0,Math.min(1,t));int r=(int)(((a>>16)&255)*(1-t)+((b>>16)&255)*t),g=(int)(((a>>8)&255)*(1-t)+((b>>8)&255)*t),bb=(int)((a&255)*(1-t)+(b&255)*t);
        return 0xff000000|(r<<16)|(g<<8)|bb;
    }
    /** Adds all model faces to a shared depth-sorted render list. */
    public static void project(String role,Pose q,Camera c,List<Poly> output){
        Model m=model(role);
        V light=v(-.5f,.8f,.6f).norm();
        for(Face f:m.faces){
            V[] pts=new V[f.p.length];float[] xy=new float[pts.length*2];float dep=0;
            for(int i=0;i<pts.length;i++){
                pts[i]=transform(f.p[i],f,m,q);float[] p=c.project(pts[i]);xy[2*i]=p[0];xy[2*i+1]=p[1];dep+=p[2];
            }
            V n=pts[1].sub(pts[0]).cross(pts[2].sub(pts[0])).norm();
            if(c.space(n).z<0)n=n.mul(-1);
            float lit=f.emit?1.08f:(.62f+.48f*Math.max(0,n.dot(light))+.15f*Math.max(0,n.y));
            int col=blend(scale(f.color,lit),0xfff7e6ff,q.flash*.65f);
            output.add(new Poly(xy,dep/pts.length,col));
        }
    }
    public static float height(String role){return model(role).height;}
    public static int accent(String role){return palette(role).glow;}
}

package com.example.sololeveling;

import android.content.res.Resources;
import android.graphics.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A 3 by 2 sheet per role. Source rectangles, foot anchors and flashes are reused. */
final class ArenaArt {
    private static final int CELL=356;
    private static final class Sheet {
        final int id;
        final int[] heights;
        final float[] pivots;
        Sheet(int id,int[] heights,float... pivots){this.id=id;this.heights=heights;this.pivots=pivots;}
    }
    private static final Map<String,Sheet> sheets=new HashMap<>();
    static {
        sheets.put("PLAIN",new Sheet(R.drawable.alanec_combat,new int[]{483,432,482,380,446,446},.48f,.52f,.57f,.39f,.48f,.47f));
        sheets.put("HUNTER",new Sheet(R.drawable.actor_up_hunter,new int[]{346,346,346,250,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("WARDEN",new Sheet(R.drawable.actor_up_warden,new int[]{346,346,346,244,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("NOCTURNE",new Sheet(R.drawable.actor_up_nocturne,new int[]{346,346,346,242,346,324},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("MONARCH",new Sheet(R.drawable.actor_up_monarch,new int[]{346,346,346,238,344,335},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("SPELLBLADE",new Sheet(R.drawable.actor_up_spellblade,new int[]{346,346,346,257,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("SHADOW",new Sheet(R.drawable.actor_up_shadow,new int[]{346,346,346,252,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("PALADIN",new Sheet(R.drawable.actor_up_paladin,new int[]{346,310,346,258,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("ALCHEMIST",new Sheet(R.drawable.actor_up_alchemist,new int[]{346,346,346,262,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("BERSERKER",new Sheet(R.drawable.actor_up_berserker,new int[]{346,346,346,247,342,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("TIME",new Sheet(R.drawable.actor_up_time,new int[]{346,346,346,246,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("ABYSS",new Sheet(R.drawable.actor_up_abyss,new int[]{346,346,346,239,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("VOYAGER",new Sheet(R.drawable.actor_up_voyager,new int[]{346,346,346,245,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("TIMBER",new Sheet(R.drawable.actor_up_timber,new int[]{346,346,346,255,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("LANCE",new Sheet(R.drawable.actor_up_lance,new int[]{346,346,346,221,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("DUNE",new Sheet(R.drawable.actor_up_dune,new int[]{346,346,346,295,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("DUELIST",new Sheet(R.drawable.actor_up_duelist,new int[]{346,346,346,237,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("FORGE",new Sheet(R.drawable.actor_up_forge,new int[]{346,346,346,252,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("SAGE",new Sheet(R.drawable.actor_up_sage,new int[]{346,346,346,256,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("FROSTWAND",new Sheet(R.drawable.actor_up_frostwand,new int[]{346,346,346,258,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("VIPER",new Sheet(R.drawable.actor_up_viper,new int[]{346,333,346,242,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("SCRIBE",new Sheet(R.drawable.actor_up_scribe,new int[]{346,323,346,259,344,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("FROST",new Sheet(R.drawable.actor_frost,new int[]{333,307,335,245,321,331},.49f,.50f,.48f,.59f,.53f,.52f));
        sheets.put("EMBER",new Sheet(R.drawable.actor_ember,new int[]{330,258,327,226,315,332},.48f,.52f,.50f,.63f,.53f,.53f));
        sheets.put("RISE_BLADE",new Sheet(R.drawable.actor_up_warrior,new int[]{346,346,346,254,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("RISE_STAR",new Sheet(R.drawable.actor_up_mage,new int[]{346,346,346,245,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("RISE_VEIL",new Sheet(R.drawable.actor_up_assassin,new int[]{346,346,346,262,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("RISE_AEGIS",new Sheet(R.drawable.actor_up_guard,new int[]{346,346,346,269,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("RISE_LIGHT",new Sheet(R.drawable.actor_up_healer,new int[]{346,346,346,260,346,346},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("RISE_WIND",new Sheet(R.drawable.actor_up_tactic,new int[]{346,338,346,258,346,345},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("HERO",new Sheet(R.drawable.actor_up_novice,new int[]{346,346,346,230,346,337},.50f,.54f,.52f,.41f,.50f,.47f));
        sheets.put("BOSS",new Sheet(R.drawable.actor_boss,new int[]{324,349,350,191,280,349},.57f,.43f,.43f,.62f,.55f,.54f));
        sheets.put("TANK",new Sheet(R.drawable.actor_tank,new int[]{350,349,349,239,350,297},.51f,.50f,.50f,.585f,.50f,.56f));
        sheets.put("GRUNT",new Sheet(R.drawable.actor_grunt,new int[]{350,350,350,238,350,350},.505f,.49f,.46f,.56f,.50f,.54f));
        sheets.put("ASSASSIN",new Sheet(R.drawable.actor_assassin,new int[]{350,350,349,222,350,349},.45f,.45f,.45f,.55f,.47f,.52f));
        sheets.put("MAGE",new Sheet(R.drawable.actor_mage,new int[]{350,350,349,243,350,350},.48f,.46f,.45f,.58f,.50f,.56f));
        sheets.put("HEALER",new Sheet(R.drawable.actor_healer,new int[]{350,350,348,223,349,350},.49f,.46f,.45f,.58f,.50f,.55f));
        sheets.put("BERSERK",new Sheet(R.drawable.actor_berserk,new int[]{350,350,349,209,305,349},.55f,.52f,.45f,.63f,.55f,.58f));
    }
    private static final float[] span={1f,.90f,1.04f,.78f,.92f,1f};
    private final Map<String,Bitmap> active=new HashMap<>();
    private HeroMarks marks;
    private String heroArt;
    private Bitmap helmet;
    void style(Resources res,String role,HeroMarks style){
        marks=style;
        heroArt=role;
        if(style.helm!=0 && helmet==null)helmet=BitmapFactory.decodeResource(res,style.helm);
    }
    private final Rect src=new Rect();
    private final RectF dst=new RectF();
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final LightingColorFilter flash=new LightingColorFilter(0xffffff,0x985D43);
    private final LightingColorFilter gleam=new LightingColorFilter(0xffffff,0x422b18);
    void prepare(Resources resources,List<BattleArenaView.Actor> cast){
        active.keySet().removeIf(role -> {
            for(BattleArenaView.Actor a:cast)if(a.artwork.equals(role))return false;
            return true;
        });
        for(BattleArenaView.Actor a:cast){
            if(active.containsKey(a.artwork))continue;
            Sheet sheet=sheets.get(a.artwork);
            if(sheet!=null)active.put(a.artwork,BitmapFactory.decodeResource(resources,sheet.id));
        }
    }
    void preparePreview(Resources resources,String role){
        Sheet sheet=sheets.get(role);
        if(sheet!=null)active.put(role,BitmapFactory.decodeResource(resources,sheet.id));
    }
    void draw(Canvas canvas,String role,int pose,float x,float feet,float h,float opacity,float light){
        Bitmap art=active.get(role);
        if(art==null||opacity<=0)return;
        Sheet sheet=sheets.get(role);
        ink.setAlpha((int)(255*ArenaMotion.unit(opacity)));
        ink.setColorFilter(light>.66f?flash:light>.20f?gleam:null);
        if(sheet.id==R.drawable.alanec_combat){
            drawBase(canvas,art,sheet,pose,x,feet,h);
            return;
        }
        float size=h*span[pose]*CELL/sheet.heights[pose];
        float left=x-size*sheet.pivots[pose];
        float top=feet-(size+h*span[pose])*.5f;
        int sx=pose%3*CELL,sy=pose/3*CELL;
        src.set(sx,sy,sx+CELL,sy+CELL);
        dst.set(left,top,left+size,top+size);
        canvas.drawBitmap(art,src,dst,ink);
        if(role.equals(heroArt))marks.frame(canvas,helmet,ink,role,pose,left,top,size);
    }
    private static final int[] BASE_FEET={497,488,491,985,995,995};

    private void drawBase(Canvas canvas,Bitmap art,Sheet sheet,int pose,float x,float feet,float h){
        final int cell=512;
        int left=(pose%3)*cell,top=(pose/3)*cell;
        boolean strike=pose==ArenaMotion.STRIKE;
        float scale=h*span[pose]/sheet.heights[pose];
        float originX=x-(left+(strike?600:cell)*sheet.pivots[pose])*scale;
        float originY=feet-BASE_FEET[pose]*scale;
        // The sword tip crosses into the recoil cell above the cape.
        if(strike || pose==ArenaMotion.HURT){
            drawPart(canvas,art,originX,originY,scale,strike?0:600,top,strike?600:1024,713);
            top=713;
        }
        drawPart(canvas,art,originX,originY,scale,left,top,left+cell,(pose/3+1)*cell);
        if("PLAIN".equals(heroArt))marks.frame(canvas,helmet,ink,heroArt,pose,
            originX+left*scale,originY+(pose/3)*cell*scale,cell*scale);
    }

    private void drawPart(Canvas canvas,Bitmap art,float x,float y,float scale,int l,int t,int r,int b){
        src.set(l,t,r,b);
        dst.set(x+l*scale,y+t*scale,x+r*scale,y+b*scale);
        canvas.drawBitmap(art,src,dst,ink);
    }
}

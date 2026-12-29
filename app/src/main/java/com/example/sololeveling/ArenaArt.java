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
        sheets.put("PLAIN",new Sheet(R.drawable.actor_plain,new int[]{348,348,348,333,348,348},0.500f,0.498f,0.498f,0.470f,0.490f,0.394f));
        sheets.put("HUNTER",new Sheet(R.drawable.actor_hunter,new int[]{348,348,348,260,348,348},0.600f,0.543f,0.555f,0.405f,0.490f,0.486f));
        sheets.put("WARDEN",new Sheet(R.drawable.actor_warden,new int[]{348,348,348,256,348,348},0.579f,0.501f,0.537f,0.403f,0.490f,0.505f));
        sheets.put("NOCTURNE",new Sheet(R.drawable.actor_nocturne,new int[]{348,348,348,259,348,348},0.600f,0.528f,0.574f,0.404f,0.490f,0.457f));
        sheets.put("MONARCH",new Sheet(R.drawable.actor_monarch,new int[]{348,348,348,255,348,348},0.593f,0.524f,0.569f,0.405f,0.490f,0.557f));
        sheets.put("SPELLBLADE",new Sheet(R.drawable.actor_spellblade,new int[]{348,348,348,254,348,348},0.600f,0.530f,0.551f,0.394f,0.490f,0.518f));
        sheets.put("SHADOW",new Sheet(R.drawable.actor_shadow,new int[]{348,348,348,260,348,329},0.587f,0.550f,0.568f,0.405f,0.490f,0.454f));
        sheets.put("PALADIN",new Sheet(R.drawable.actor_paladin,new int[]{347,348,348,269,348,347},0.582f,0.495f,0.511f,0.428f,0.490f,0.508f));
        sheets.put("ALCHEMIST",new Sheet(R.drawable.actor_alchemist,new int[]{348,348,348,283,348,348},0.600f,0.552f,0.561f,0.432f,0.490f,0.526f));
        sheets.put("BERSERKER",new Sheet(R.drawable.actor_berserker,new int[]{348,348,348,271,348,348},0.581f,0.500f,0.521f,0.414f,0.490f,0.531f));
        sheets.put("TIME",new Sheet(R.drawable.actor_time,new int[]{348,348,348,254,347,348},0.600f,0.558f,0.558f,0.425f,0.490f,0.472f));
        sheets.put("ABYSS",new Sheet(R.drawable.actor_abyss,new int[]{348,348,348,247,348,348},0.515f,0.544f,0.575f,0.399f,0.530f,0.577f));
        sheets.put("VOYAGER",new Sheet(R.drawable.actor_voyager,new int[]{348,348,348,258,348,348},0.585f,0.525f,0.535f,0.402f,0.490f,0.490f));
        sheets.put("TIMBER",new Sheet(R.drawable.actor_timber,new int[]{348,348,348,265,348,348},0.600f,0.551f,0.557f,0.419f,0.490f,0.540f));
        sheets.put("LANCE",new Sheet(R.drawable.actor_lance,new int[]{344,346,347,257,346,344},0.580f,0.529f,0.552f,0.402f,0.490f,0.515f));
        sheets.put("DUNE",new Sheet(R.drawable.actor_dune,new int[]{348,348,348,255,348,348},0.600f,0.545f,0.553f,0.385f,0.490f,0.534f));
        sheets.put("DUELIST",new Sheet(R.drawable.actor_duelist,new int[]{348,348,348,253,348,348},0.584f,0.534f,0.557f,0.409f,0.490f,0.524f));
        sheets.put("FORGE",new Sheet(R.drawable.actor_forge,new int[]{348,348,348,265,348,348},0.513f,0.499f,0.497f,0.433f,0.490f,0.428f));
        sheets.put("SAGE",new Sheet(R.drawable.actor_sage,new int[]{348,348,348,264,348,348},0.600f,0.548f,0.547f,0.413f,0.490f,0.500f));
        sheets.put("FROSTWAND",new Sheet(R.drawable.actor_frostwand,new int[]{348,348,348,268,348,348},0.600f,0.532f,0.547f,0.423f,0.490f,0.522f));
        sheets.put("VIPER",new Sheet(R.drawable.actor_viper,new int[]{348,348,348,273,348,347},0.575f,0.560f,0.557f,0.412f,0.490f,0.525f));
        sheets.put("SCRIBE",new Sheet(R.drawable.actor_scribe,new int[]{348,348,348,275,348,348},0.543f,0.508f,0.556f,0.411f,0.490f,0.482f));
        sheets.put("FROST",new Sheet(R.drawable.actor_frost,new int[]{333,307,335,245,321,331},.49f,.50f,.48f,.59f,.53f,.52f));
        sheets.put("EMBER",new Sheet(R.drawable.actor_ember,new int[]{330,258,327,226,315,332},.48f,.52f,.50f,.63f,.53f,.53f));
        sheets.put("RISE_BLADE",new Sheet(R.drawable.actor_rise_0,new int[]{349,349,350,244,350,328},.505f,.50f,.50f,.42f,.51f,.45f));
        sheets.put("RISE_STAR",new Sheet(R.drawable.actor_rise_1,new int[]{350,345,349,248,350,335},.505f,.50f,.50f,.42f,.51f,.45f));
        sheets.put("RISE_VEIL",new Sheet(R.drawable.actor_rise_2,new int[]{350,350,349,284,350,330},.505f,.50f,.50f,.42f,.51f,.45f));
        sheets.put("RISE_AEGIS",new Sheet(R.drawable.actor_rise_3,new int[]{349,342,350,258,349,313},.505f,.50f,.50f,.42f,.51f,.45f));
        sheets.put("RISE_LIGHT",new Sheet(R.drawable.actor_rise_4,new int[]{349,342,350,277,350,331},.505f,.50f,.50f,.42f,.51f,.45f));
        sheets.put("RISE_WIND",new Sheet(R.drawable.actor_rise_5,new int[]{350,349,349,276,350,340},.505f,.50f,.50f,.42f,.51f,.45f));
        sheets.put("HERO",new Sheet(R.drawable.alanec_combat,new int[]{483,432,482,380,446,446},.48f,.52f,.57f,.39f,.48f,.47f));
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
            drawNovice(canvas,art,sheet,pose,x,feet,h);
            return;
        }
        float size=h*span[pose]*CELL/sheet.heights[pose];
        float left=x-size*sheet.pivots[pose];
        float top=feet-(size+h*span[pose])*.5f;
        int sx=pose%3*CELL,sy=pose/3*CELL;
        src.set(sx,sy,sx+CELL,sy+CELL);
        dst.set(left,top,left+size,top+size);
        canvas.drawBitmap(art,src,dst,ink);
    }
    private static final int[] NOVICE_FEET={497,488,491,985,995,995};

    private void drawNovice(Canvas canvas,Bitmap art,Sheet sheet,int pose,float x,float feet,float h){
        final int cell=512;
        int left=(pose%3)*cell,top=(pose/3)*cell;
        boolean strike=pose==ArenaMotion.STRIKE;
        float scale=h*span[pose]/sheet.heights[pose];
        float originX=x-(left+(strike?600:cell)*sheet.pivots[pose])*scale;
        float originY=feet-NOVICE_FEET[pose]*scale;
        // The sword tip crosses into the recoil cell above the cape.
        if(strike || pose==ArenaMotion.HURT){
            drawPart(canvas,art,originX,originY,scale,strike?0:600,top,strike?600:1024,713);
            top=713;
        }
        drawPart(canvas,art,originX,originY,scale,left,top,left+cell,(pose/3+1)*cell);
    }

    private void drawPart(Canvas canvas,Bitmap art,float x,float y,float scale,int l,int t,int r,int b){
        src.set(l,t,r,b);
        dst.set(x+l*scale,y+t*scale,x+r*scale,y+b*scale);
        canvas.drawBitmap(art,src,dst,ink);
    }
}

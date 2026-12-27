package com.example.sololeveling;

/** Desktop motion and registration checks. Run from the project root alongside MarketSmoke. */
public final class MarketMotionSmoke implements MarketMotion.Layer {
    private final MarketMotion motion = new MarketMotion();
    private int smoke, sparks, magic, stones, panels;
    private float largest, minX=Float.MAX_VALUE, maxX=-1;
    private static void check(boolean ok) { if(!ok) throw new AssertionError(); }
    public void canopy(int id,float[] v) {
        MarketMotion.Awning a=motion.awnings[id];
        check(a.left>=0 && a.top>=0 && a.left+a.width<=941 && a.top+a.height<=1672);
        int cols=MarketMotion.COLS,rows=MarketMotion.ROWS;
        for(int j=0;j<=rows;j++) for(int i=0;i<=cols;i++){
            int k=2*(j*(cols+1)+i);
            float dx=v[k]-(a.left+a.width*(i/(float)cols));
            float dy=v[k+1]-(a.top+a.height*(j/(float)rows));
            check(Math.abs(dx)<2.6f && Math.abs(dy)<4.8f);
            if(i==0||i==cols||j==0||j==rows) check(dx==0 && dy==0);
            if(i>0)check(v[k]>v[k-2]);
            if(j>0)check(v[k+1]>v[k+1-2*(cols+1)]);
            largest=Math.max(largest,Math.abs(dy));
        }
        panels++;
    }
    public void haze(int c,float x,float y,float rx,float ry,float alpha) {
        check(x>0 && x<941 && y>-25 && y<1672 && rx>0 && ry>0);
        check(alpha>=-.00001f && alpha<=1.001f);
        if(c==MarketMotion.SMOKE) {smoke++; check(x>108 && x<245 && y>=80 && y<=235);}
        if(c==MarketMotion.AMETHYST && y<340) magic++;
        if(c==MarketMotion.ICE && x>730 && y>820) stones++;
    }
    public void streak(int c,float x,float y,float dx,float dy,float width,float alpha){
        check(width>0 && Float.isFinite(dx) && Float.isFinite(dy) && alpha>=0 && alpha<=1);
        if(c==MarketMotion.HOT) {sparks++;minX=Math.min(minX,x);maxX=Math.max(maxX,x);}
    }
    public static void main(String[] args) {
        MarketMotionSmoke test=new MarketMotionSmoke();
        for(int i=0;i<2400;i++) test.motion.draw(test,i/24.0);
        check(test.smoke>0 && test.magic>0 && test.stones>0 && test.sparks>0);
        check(test.panels==4800 && test.largest>3 && test.minX<260 && test.maxX>330);
        System.out.println("PASS: 2400 frames, smoke, sparks, crystal light, particles and two pinned cloth meshes.");
    }
}

package com.example.sololeveling;
import java.util.Random;
public final class CombatMathSmoke {
    public static void main(String[] args) {
        Random rng=new Random(422);
        int total=0;
        for(int r=-20;r<=30;r+=5) for(double crit:new double[]{1,1.5,2.23,3}) {
            for(double armor:new double[]{0,15,999}) for(int trial=0;trial<100;trial++) {
                double base=1+rng.nextDouble()*200;
                double power=CombatMath.power(base,1.45,armor,.2,.1,.35,.3,r);
                double expected=base*1.45*Math.max(.2,100/(100+armor))*1.2*.9*1.35*.7*(1-r/100.0);
                if(Math.abs(power-expected)>1e-8)throw new AssertionError("wrong power");
                int lo=CombatMath.hit(power,crit,0),hi=CombatMath.hit(power,crit,Math.nextDown(1.0));
                for(int i=0;i<50;i++) {
                    int hit=CombatMath.hit(power,crit,rng.nextDouble());
                    if(hit<lo||hit>hi||lo<1)throw new AssertionError("wrong range");
                    total++;
                }
            }
        }
        if(CombatMath.tick(1000,CombatMath.typed(.08,25),1)!=60
            ||CombatMath.tick(1000,CombatMath.typed(.08,-20),1)!=96
            ||CombatMath.tick(1000,.32,.33)!=66||CombatMath.tick(1000,0,1)!=0)
            throw new AssertionError("periodic damage");
        System.out.println("Damage, crit, resistances, ticks OK. Rolls: "+total);
    }
}

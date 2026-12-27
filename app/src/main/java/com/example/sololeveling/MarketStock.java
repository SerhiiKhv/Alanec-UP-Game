package com.example.sololeveling;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.HashSet;
import java.util.Set;

/** Lot keys identify a single unit at a merchant during a local day or ISO week. */
public final class MarketStock {
    private MarketStock() {}
    public static final int FORGE=0, ARCANA=1, ARMORY=2, JEWELER=3;
    private static final Integer[] ARMOR={1,2,3,4,7};
    public static final class Lot {
        public final String key;
        public final int vendor, slot, tier, variant;
        Lot(String key,int vendor,int slot,int tier,int variant) {
            this.key=key;this.vendor=vendor;this.slot=slot;this.tier=tier;this.variant=variant;
        }
    }
    public static boolean magical(int shape) {
        return shape==3 || shape==4 || shape==5 || shape==12 || shape==19 || shape==22;
    }
    public static boolean current(String key,long day,int week) {
        return key.startsWith("md"+day+"_") || key.startsWith("mw"+week+"_");
    }
    public static List<Lot> stock(long day,int week,int[] daily,int[] weekly) {
        List<Lot> result = new ArrayList<>(20);
        // Generate the weekly showcase first so daily selections cannot duplicate it.
        int legendary = Math.floorMod(week,4);
        Set<String> used = new HashSet<>();
        for(int v=0; v<4; v++) {
            Random r = new Random(903071L*week+v*311L);
            int slot = v==FORGE?0:v==ARCANA?0:v==ARMORY?ARMOR[r.nextInt(ARMOR.length)]:5+r.nextInt(2);
            result.add(pick("mw"+week+"_"+v,v,slot,v==legendary?3:2,weekly,r,used));
        }
        for(int v=0; v<4; v++) {
            Random r = new Random(574837L*day+v*2473L);
            List<Integer> armor = new ArrayList<>(java.util.Arrays.asList(ARMOR));
            if(v==ARMORY)Collections.shuffle(armor,r);
            else Collections.shuffle(armor.subList(0,4),r); // preserve other vendors’ seeded offers
            for(int i=0;i<4;i++) {
                int slot = v==FORGE?0:v==ARCANA?(i%2==0?0:6):v==ARMORY?armor.get(i):5+(i%2);
                result.add(pick("md"+day+"_"+v+"_"+i,v,slot,i<2?0:1,daily,r,used));
            }
        }
        return result;
    }
    private static Lot pick(String key,int vendor,int slot,int tier,int[] unlocked,Random r,Set<String> used) {
        List<Integer> pool = new ArrayList<>();
        for(int variant=0;variant<=GearCatalog.MAX_VARIANT;variant++) {
            int family = GearCatalog.family(variant);
            if(family>=2) {
                boolean available=false;
                for(int f:unlocked) if(f==family){ available=true; break; }
                if(!available) continue;
            }
            int shape=GearIconCatalog.shapeIndex(variant,slot);
            if(slot==0 && magical(shape)!=(vendor==ARCANA)) continue;
            if(!used.contains(slot+"/"+shape)) pool.add(variant);
        }
        // Common starter weapons include blades at the forge and a staff or wand at the tower.
        if(slot==0 && tier==0 && vendor==ARCANA)
            pool.removeIf(v -> GearIconCatalog.shapeIndex(v,0)!=3 && GearIconCatalog.shapeIndex(v,0)!=4);
        int variant=pool.get(r.nextInt(pool.size()));
        used.add(slot+"/"+GearIconCatalog.shapeIndex(variant,slot));
        return new Lot(key,vendor,slot,tier,variant);
    }
}

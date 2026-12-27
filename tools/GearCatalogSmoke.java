package com.example.sololeveling;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.Arrays;

public final class GearCatalogSmoke {
    private static void check(boolean pass, String what) {
        if (!pass) throw new AssertionError(what);
    }
    public static void main(String[] args) {
        Set<String> names = new HashSet<>();
        int count = 0;
        for (int tier=0;tier<5;tier++) for (int slot=0;slot<8;slot++) {
            for (int v=1;v<=GearCatalog.MAX_VARIANT;v++) {
                String name=GearCatalog.name(v,tier,slot);
                check(!name.isEmpty() && names.add(name), "duplicate: "+name);
                int f=GearCatalog.family(v);
                check(GearCatalog.variantFor(f,GearCatalog.variantNumber(v)-1)==v,"stable ID");
                int main=GearCatalog.primary(v,slot),sec=GearCatalog.secondary(v,slot);
                check(main>=0 && main<4 && sec>=0 && sec<4 && main!=sec,"stat allocation");
                check(GearCatalog.mainFactor(v,slot)<=((slot==5 && main==3)?1.59:1.06),"main budget");
                check(GearCatalog.secondaryFactor(v)<=1.12,"secondary budget");
                count++;
            }
            int[] legacyMain={0,2,1,0,1,3,2,1}, legacySec={1,3,0,3,2,2,3,2};
            check(GearCatalog.primary(0,slot)==legacyMain[slot] && GearCatalog.secondary(0,slot)==legacySec[slot],"legacy unchanged");
            check(GearCatalog.mainFactor(0,slot)==(slot==5?1.5:1.0),"legacy power");
        }
        check(count==1960,"catalog size");
        int[] publicFamilies={2,3,4,5,6,7};
        int[] allFamilies=new int[GearCatalog.CLASS_COUNT];
        Arrays.setAll(allFamilies,i->i+2);
        for(int family=0;family<15;family++) {
            Random r=new Random(100+family);
            Set<Integer> variants=new HashSet<>();
            for(int i=0;i<1000;i++){
                int v=GearCatalog.rollVariant(r,family,allFamilies);
                check(GearCatalog.family(v)==family,"targeted loot");
                variants.add(v);
            }
            check(variants.size()==(family==0?1:family==1?10:3),"every variant can drop");
        }
        int[] countBy=new int[3];
        Random r=new Random(19L);
        for(int i=0;i<100000;i++){
            int f=GearCatalog.family(GearCatalog.rollVariant(r,-1,publicFamilies));
            check(f<8,"hidden class leaked");
            countBy[Math.min(f,2)]++;
        }
        check(Math.abs(countBy[0]-15000)<700 && Math.abs(countBy[1]-35000)<700 && Math.abs(countBy[2]-50000)<700,"pool shares");
        check(GearCatalog.setBonus(0)==0 && GearCatalog.setBonus(2)==0 && GearCatalog.setBonus(3)==.04
            && GearCatalog.setBonus(5)==.08 && GearCatalog.setBonus(7)==.12 && GearCatalog.setBonus(99)==.12,"set caps");
        System.out.println("PASS: "+count+" unique new names, stable IDs, bounded stats, old item budgets, loot focus, hidden classes, set thresholds.");
    }
}

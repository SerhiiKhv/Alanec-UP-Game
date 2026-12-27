package com.example.sololeveling;
import java.util.*;
public final class MarketSmoke {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args) {
        int[] open={2,3,4,5,6,7}, all=new int[13];
        Arrays.setAll(all,i->i+2);
        for(int i=0;i<2000;i++){
            long day=19920+i;
            int week=202600+i/7;
            int[] today=i%2==0?all:open;
            List<MarketStock.Lot> stock=MarketStock.stock(day,week,today,open);
            List<MarketStock.Lot> later=MarketStock.stock(day+1,week,all,open);
            check(stock.size()==20);
            Set<String> shapes=new HashSet<>(),keys=new HashSet<>();
            int[] count=new int[4];int legendary=0;
            for (MarketStock.Lot l:stock) {
                check(MarketStock.current(l.key,day,week));
                check(keys.add(l.key));
                check(GearCatalog.family(l.variant)<=(l.tier>=2||today==open?7:14));
                count[l.vendor]++;
                if(l.tier==3)legendary++;
                int shape=GearIconCatalog.shapeIndex(l.variant,l.slot);
                check(shapes.add(l.slot+"/"+shape));
                switch(l.vendor) {
                    case 0: check(l.slot==0 && !MarketStock.magical(shape));break;
                    case 1: check(l.slot==6 || l.slot==0 && MarketStock.magical(shape));break;
                    case 2: check((l.slot>=1 && l.slot<=4) || l.slot==7);break;
                    case 3: check(l.slot==5 || l.slot==6);break;
                }
                check(MarketStock.current(l.key,day+1,week)==(l.tier>=2));
                if(l.tier>=2)check(later.stream().anyMatch(x->x.key.equals(l.key)&&x.variant==l.variant&&x.slot==l.slot));
            }
            check(legendary==1);
            for(int c:count)check(c==5);
        }
        System.out.println("PASS: 2000 days, 40000 vendor lots, specializations, uniqueness, weekly retention, class gates.");
    }
}

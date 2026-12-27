package com.example.sololeveling;

public final class HuntRulesSmoke {
    private static void check(boolean b) { if (!b) throw new AssertionError(); }

    public static void main(String[] args) {
        final long start = 1800000000000L;
        final long period = 72*3600000L;
        final long lifetime = 48*3600000L;
        check(HuntRules.DURATION==lifetime);
        long cursor = HuntRules.nextWindow(0,start);
        check(cursor==start+period);
        int first = HuntRules.region(start);
        for (int cycle=0;cycle<10000;cycle++) {
            long born=start+period*cycle;
            for (long elapsed : new long[]{0,1,lifetime-1,lifetime,period-1}) {
                long now=born+elapsed;
                long next=HuntRules.nextWindow(cursor,now);
                check(next==born+period);
                check(next==HuntRules.nextWindow(next,now));
                check((now < next-period+HuntRules.DURATION)==(elapsed<lifetime));
                check(HuntRules.region(next-period)==(first+cycle)%5);
            }
        }
        for (int t=0;t<5;t++) {
            check(HuntRules.craftCost(t)==2+2*t);
            for (int i=0;i<5;i++) {
                int n=HuntRules.upgradeCost(t,i);
                check(n==2+t+i);
                check(!HuntRules.affordable(9,10,500,100,n,n));
                check(!HuntRules.affordable(10,10,99,100,n,n));
                check(!HuntRules.affordable(10,10,100,100,n-1,n));
                check(HuntRules.affordable(10,10,100,100,n,n));
            }
        }
        System.out.println("PASS: 50000 invasion clock cases, 5 regions, material and level gates.");
    }
}

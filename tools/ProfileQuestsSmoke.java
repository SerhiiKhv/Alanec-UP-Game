package com.example.sololeveling;

import java.util.HashSet;
import java.util.Set;

/** Plain JVM regression tests for the profile title and the custom timer. */
public final class ProfileQuestsSmoke {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        check(HeroTitle.describe(0,0,0,0,0).equals("Новачок"), "new hero");
        check(HeroTitle.describe(20,18,7,5,6).equals("Атлет"), "within ten percent");
        check(HeroTitle.describe(20,17,7,5,6).equals("Воїн"), "strength");
        check(HeroTitle.describe(20,18,7,5,7).equals("Незламний атлет"), "streak");
        check(HeroTitle.describe(3,4,22,1,1).equals("Шукач знань"), "intellect");
        check(HeroTitle.describe(3,4,22,1,7).equals("Хранитель знань"), "scholar streak");
        check(HeroTitle.describe(1,1,1,0,1).equals("Універсал"), "tie");
        check(HeroTitle.describe(Integer.MAX_VALUE,0,1,0,0).equals("Воїн"), "large counters");
        Set<String> titles = new HashSet<>();
        for (int mask=1; mask<16; mask++) {
            for (int streak : new int[]{0,7}) {
                String result=HeroTitle.describe(mask&1,(mask>>1)&1,(mask>>2)&1,(mask>>3)&1,streak);
                check(!result.isEmpty() && !result.equals("Ідеальний день"),"unexpected title");
                titles.add(result);
            }
        }
        check(titles.size()==22, "all single, pair, and balanced profiles");

        check(QuestTimer.duration("","","")==0,"empty time");
        check(QuestTimer.duration("00","00","00")==0,"zero time");
        check(QuestTimer.duration("","","1")==1,"one second");
        check(QuestTimer.duration("","2","15")==135,"mixed minutes and seconds");
        check(QuestTimer.duration("01","02","03")==3723,"hours");
        check(QuestTimer.duration("99","59","59")==359999,"upper bound");
        for (String bad : new String[]{"-1","60","99","000","xx"," 1"}) {
            check(QuestTimer.duration("0",bad,"1")==0,"bad minutes "+bad);
            check(QuestTimer.duration("0","1",bad)==0,"bad seconds "+bad);
        }
        check(QuestTimer.duration("100","1","1")==0,"bad hours");
        check(QuestTimer.secondsLeft(1L)==1 && QuestTimer.secondsLeft(1000L)==1,"rounding");
        check(QuestTimer.secondsLeft(1001L)==2 && QuestTimer.secondsLeft(-1L)==0,"delayed frame");
        check(QuestTimer.display(59).equals("0:59"),"seconds display");
        check(QuestTimer.display(3600).equals("1:00:00"),"hour display");
        check(QuestTimer.display(359999).equals("99:59:59"),"limit display");
        for (int t=1;t<=QuestTimer.MAX_SECONDS;t++) {
            int fromFields=QuestTimer.duration(Integer.toString(t/3600),Integer.toString(t/60%60),Integer.toString(t%60));
            check(t==fromFields, "duration conversion");
        }
        System.out.println("PASS: all 22 earned titles, initial title, 359999 timer values, validation and time formatting.");
    }
}

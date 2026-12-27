package com.example.sololeveling

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class LifeTest {
    private val d=LocalDate.parse("2026-12-21").toEpochDay()
    private val l=Life().createTopic("Побут").edit(null,"home","дім").edit(null,"book","книга")
    @Test fun pairedExerciseCountsEachSetOnlyOnce(){
        val x=l.add(WorkSet(d,"S29",20,0),1).add(WorkSet(d,"S29",30,0),2)
        assertEquals(50,x.count("S29",d))
        assertEquals(0,x.count("S29",d+1))
        assertEquals(20,x.undoSet("S29",d).count("S29",d))
        assertEquals("на кожну руку",allEx.getValue("S29").side)
        assertEquals("на кожну ногу",allEx.getValue("E25").side)
        assertEquals("хв",allEx.getValue("E24").unitName)
        assertEquals("с",allEx.getValue("E28").unitName)
    }
    @Test fun singleDumbbellUsesDecimalWeight(){
        assertEquals(75,"7,5".toWeight())
        assertEquals(75,"7.5".toWeight())
        assertEquals("7,5",75.kilos())
        assertNull("7.73".toWeight())
        assertNull("-1".toWeight())
        assertNull("NaN".toWeight())
        assertEquals(75,l.add(WorkSet(d,"S25",10,75),10).sets.single().load)
        assertEquals(l,l.add(WorkSet(d,"E6",10,75),1))
        assertEquals(l,l.add(WorkSet(d,"L4",10,0),1))
        assertEquals(l,l.add(WorkSet(d,"S25",0,0),1))
    }
    @Test fun timerSurvivesModelChanges(){
        val x=l.copy(pause=90).add(WorkSet(d,"E6",20,0),30000)
        assertEquals(120000L,x.until)
        assertEquals(60,QuestTimer.secondsLeft(x.until-60000))
        assertEquals(0L,x.undoSet("E6",d).until)
        assertEquals(0L,l.copy(pause=0).add(WorkSet(d,"E6",1,0),100).until)
    }
    @Test fun ratingsOnlyAffectLaterSessions(){
        val e=allEx.getValue("S0")
        val a=l.copy(adaptive=true).add(WorkSet(d,e.key,10,0),0).rate(e.key,d,0)
        val b=a.add(WorkSet(d+1,e.key,20,0),0).rate(e.key,d+1,0)
        assertEquals(20,a.target(e,1,1,d+1))
        assertEquals(20,b.target(e,1,1,d+1))
        assertEquals(22,b.target(e,1,1,d+2))
        assertEquals(18,b.rate(e.key,d+1,2).target(e,1,1,d+2))
        assertEquals(20,b.copy(adaptive=false).target(e,1,1,d+2))
        assertEquals(20,b.undoSet(e.key,d+1).target(e,1,1,d+2))
        assertEquals(20,b.target(e,1,1,d+55))
    }
    @Test fun defaultPlanRemainsConsistent(){
        for(e in allEx.values)for(t in 1..20)for(diff in 0..2){
            assertEquals(questOf(e.key,t,volMult(diff)).title,e.title.replace("{n}",l.target(e,t,diff,d).toString()))
        }
    }
    @Test fun recoveryLimitAndMondayReset(){
        val a=l.toggleRest(d,false).toggleRest(d+1,false)
        assertEquals(0,a.freeDays(d+6))
        assertEquals(2,a.freeDays(d+7))
        assertEquals(a,a.toggleRest(d+6,false))
        assertEquals(1,a.toggleRest(d+1,false).freeDays(d+1))
        assertEquals(l,l.toggleRest(d,true))
        assertEquals(a,a.add(WorkSet(d,"S3",5,0),1))
        val b=l.add(WorkSet(d,"S3",10,0),1)
        assertEquals(b,b.toggleRest(d,false))
    }
    @Test fun intervalsOnlyAdvanceOncePerDay(){
        var card=l.cards.first()
        var day=d
        for((i,n) in listOf(1,3,7,14,30,30).withIndex()){
            card=card.review(day,true)
            assertEquals(day+n,card.due)
            assertEquals(i>=3,card.learned)
            assertEquals(card,card.review(day,false))
            assertEquals(card,card.review(day+n-1,true))
            day+=n
        }
        assertEquals(0,card.review(day,false).stage)
    }
    @Test fun failedWordsReturnAndCountersCannotDoubleCount(){
        var s=l.study(l.cards.first(),d,false)
        assertEquals(l.cards.first().en,s.due(d).last().en)
        assertEquals(0,s.count("L0",d))
        s=s.study(s.cards.first(),d,true)
        assertEquals(1,s.count("L0",d))
        assertEquals(0,s.count("L4",d))
        assertEquals(s,s.study(s.cards.first(),d,true))
        s=s.study(s.cards.first(),d+1,true)
        assertEquals(0,s.count("L0",d+1))
        assertEquals(1,s.count("L4",d+1))
        assertEquals(s,s.study(s.cards.first(),d+2,true))
    }
    @Test fun dictionaryAndRenaming(){
        assertEquals(2,l.cards.size)
        assertEquals(l,l.edit(null," HOME ","дім"))
        assertEquals(l,l.edit(null,"","дім"))
        val a=l.edit(null,"quest","завдання")
        val b=a.study(a.cards.first(),d,true)
        assertEquals(1,b.edit(b.cards.first(),"quest","квест").cards.first().stage)
        assertEquals(0,b.edit(b.cards.first(),"task","завдання").cards.first().stage)
    }
    @Test fun practiceCannotGrantExtraTranslations(){
        assertEquals(40,phrases.size)
        assertTrue(phrases[0].accepts("   I’M    HOME! "))
        assertTrue(phrases[3].accepts("I don't drink milk"))
        assertEquals(l,l.translate(0,"She is home.",d))
        val a=l.translate(0,"I am at home.",d)
        assertEquals(a,a.translate(0,"i am home",d))
        assertEquals(1,a.count("L7",d))
        assertEquals(0,a.count("L7",d+1))
        assertEquals(40,phrases.indices.fold(l){s,i->s.translate(i,phrases[i].en,d)}.count("L7",d))
    }
}

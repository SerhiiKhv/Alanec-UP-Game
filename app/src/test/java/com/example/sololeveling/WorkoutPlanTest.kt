package com.example.sololeveling

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class WorkoutPlanTest {
    private val day=LocalDate.parse("2026-12-21").toEpochDay()
    private val goal=MoveGoal("S23",3,15)
    private val plan=Program(1,"Руки",setOf(1,3,7),listOf(goal))
    private val base=Life(book=WorkoutBook().update(plan))
    private fun Life.start(p:Program?=plan)=begin(day,1000,p,listOf("S3","L4"))
    private fun Life.log(key:String,n:Int,w:Int=0)=add(WorkSet(day,key,n,w),2000)
    private fun Life.close(expired:Boolean=false)=finish(book.run!!.id,62000,expired){15}

    @Test fun scheduleAndEditing(){
        assertEquals(listOf(plan),base.book.scheduled(day))
        assertTrue(base.book.scheduled(day+1).isEmpty())
        assertEquals(listOf(plan),base.book.scheduled(day+6))
        val edited=plan.copy(days=setOf(2))
        assertEquals(listOf(edited),base.book.update(edited).scheduled(day+1))
        assertEquals(listOf(plan),base.book.scheduled(day+7))
    }
    @Test fun invalidGoals(){
        for(bad in listOf(goal.copy(key="L4"),goal.copy(sets=0),goal.copy(amount=-1),goal.copy(amount=10000),goal.copy(sets=21)))
            assertFalse(plan.copy(moves=listOf(bad)).valid())
        assertFalse(plan.copy(moves=listOf(goal,goal)).valid())
        assertFalse(plan.copy(days=setOf(8)).valid())
        assertFalse(plan.copy(name=" ").valid())
        assertFalse(plan.copy(moves=emptyList()).valid())
    }
    @Test fun noConcurrentRunsOrRest(){
        val rest=base.toggleRest(day,false)
        assertEquals(rest,rest.start())
        val live=base.start()
        assertEquals(live,live.toggleRest(day,false))
        assertEquals(live,live.start(null))
        assertTrue(live.close().book.reports.isEmpty())
    }
    @Test fun strictIndividualGoals(){
        val live=base.start().log("S23",14).log("S23",31).log("S23",15)
        assertEquals(2,goal.reached(live.sessionSets()))
        val r=live.log("S23",15).log("S23",20).close().book.reports.single()
        assertEquals(3,r.reached)
        assertEquals(3,r.planned)
        assertEquals(5,r.sets)
        assertEquals(61,r.seconds)
    }
    @Test fun mixedUnitsAndPairedWeight(){
        val x=base.start(null).log("S23",20,100).log("E21",30).log("E24",2).log("E27",10,100)
        val r=x.close().book.reports.single()
        assertEquals(40,r.reps)
        assertEquals("400",r.weight)
        assertEquals(200,r.timed)
        assertEquals("7,5",base.start().log("S0",1,75).close().book.reports.single().weight)
    }
    @Test fun onlyCurrentSetsAndUndo(){
        val prior=base.log("S23",40)
        val live=prior.start()
        assertEquals(live,live.undoSet("S23",day))
        assertEquals(0,live.log("S23",15).undoSet("S23",day).sessionSets().size)
        val ended=live.log("S23",5).close()
        assertEquals(0,ended.book.reports.single().xp)
        assertEquals(10,ended.book.reports.single().reps)
        assertEquals(ended,ended.undoSet("S23",day))
        assertEquals(45,ended.count("S23",day))
    }
    @Test fun rewardDoesNotDependOnEditorOrDailyQuest(){
        val tiny=plan.copy(moves=listOf(goal.copy(sets=1,amount=1)))
        val l=base.copy(book=base.book.update(tiny)).start(tiny).log("S23",1).log("S3",50).close()
        assertEquals(1,l.book.reports.single().reached)
        assertEquals(0,l.book.reports.single().xp)
    }
    @Test fun oncePerMovementDailyCapAndRollover(){
        val x=base.start().log("S23",10).log("S23",5).close()
        assertEquals(5,x.book.reports.single().xp)
        assertEquals(x,x.finish(x.book.reports.single().id,80000){1})
        val y=x.start().log("S23",99).log("S15",20).log("S0",20).close()
        assertEquals(setOf("S23","S15"),y.book.paid)
        assertEquals(10,y.book.reports.sumOf { it.xp })
        val z=y.start().log("S0",20).close()
        assertEquals(0,z.book.reports.last().xp)
        assertTrue(z.begin(day+1,90000,plan,emptyList()).book.paid.isEmpty())
    }
    @Test fun midnightAndStaleTaps(){
        val x=base.start().log("S23",15)
        assertEquals(x,x.finish(99,1){1})
        assertEquals(x,x.add(WorkSet(day+1,"S23",30,0),10000))
        val r=x.close(true).book.reports.single()
        assertEquals(0,r.xp)
        assertTrue(r.expired)
    }
    @Test fun longVolumeAndBoundedHistory(){
        var l=base.start()
        repeat(200){l=l.log("S23",9999,5000)}
        assertEquals(19998000000L,l.close().book.reports.single().volume)
        l=base
        repeat(102){l=l.start().log("S23",15).close()}
        assertEquals(100,l.book.reports.size)
        assertEquals(setOf("S23"),l.book.paid)
    }
}

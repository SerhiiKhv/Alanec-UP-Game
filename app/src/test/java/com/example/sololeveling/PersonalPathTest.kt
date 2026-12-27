package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class PersonalPathTest {
    private fun Life.today(t:Long=100)=practice(t,t,emptySet())
    @Test fun dayAndUndo(){
        val l=Life().add(WorkSet(100,"S3",10,0),1).add(WorkSet(100,"S3",8,0),2)
        assertEquals(PracticeRecord(1,4,10,0,1),l.today().record("S3"))
        val a=l.undoSet("S3",100)
        assertEquals(3,a.today().record("S3").points)
        assertTrue(a.undoSet("S3",100).today().sport.isEmpty())
    }
    @Test fun historicalWeight(){
        val l=Life(sets=listOf(WorkSet(96,"S23",8,100),WorkSet(97,"S23",9,110)))
        val archived=l.archivePractice(100,97,setOf("S23"))
        assertEquals(PracticeRecord(2,9,9,110,2),archived.today().record("S23"))
        assertEquals(archived,archived.archivePractice(100,97,setOf("S23")))
        assertEquals("11,5",115.kilos())
    }
    @Test fun calendar(){
        assertEquals(95L,startOfWeek(100))
        val l=Life().practice(100,100,setOf("S3","L4"))
        assertEquals(setOf(100L),l.english)
        assertEquals(l.english,l.repeats)
        assertEquals(0,l.record("S3").best)
        assertEquals(4,l.record("S3").points)
    }
    @Test fun words(){
        val card=NoteCard("test","тест",4,110,85,99,99)
        val l=Life(cards=listOf(card,card.copy(topic="B"),NoteCard("ball","м'яч")))
        assertEquals(1,l.masteredWords)
        assertEquals(setOf(85L,99L),l.today().english)
        assertEquals(setOf(99L),l.today().repeats)
        assertTrue(Life(cards=listOf(NoteCard("new","новий"))).today().english.isEmpty())
    }
    @Test fun sessionCredit(){
        val r=WorkoutResult(1,100,"Test",10,1,2,0,0,1,1,emptyList(),false,listOf("S3"))
        val l=Life(sets=listOf(WorkSet(100,"S3",2,0)),book=WorkoutBook(reports=listOf(r,r.copy(id=2,expired=true))))
        assertEquals(1,l.today().sessions)
        assertEquals(4,l.today().record("S3").points)
        assertEquals(1,l.archivePractice(101,100,emptySet()).today(102).sessions)
    }
    @Test fun preventReplay(){
        val g=PersonalGoal(Aim.SET,"S3",10,30,100)
        val p=PersonalPath(active=listOf(g))
        assertFalse(p.canStart(g))
        assertEquals(p,p.finish(g,29,101))
        val next=p.finish(g,30,101)
        assertEquals(next,next.finish(g,30,101))
        assertFalse(next.canStart(g))
        assertTrue(next.canStart(g.copy(target=40)))
        assertEquals(0.5f,g.fraction(20),0.001f)
    }
    @Test fun invalidGoals(){
        val g=PersonalGoal(Aim.WEIGHT,"S3",0,25,1)
        assertFalse(g.valid())
        assertTrue(g.copy(key="S23").valid())
        assertFalse(g.copy(aim=Aim.WORDS,key="",target=MAX_CARDS+1).valid())
        assertFalse(g.copy(aim=Aim.SET,target=0).valid())
        assertFalse(g.copy(aim=Aim.SET,key="L4").valid())
    }
    @Test fun awardsAndGrades(){
        val l=Life(sets=(1L..50L).map{WorkSet(it,"S3",15,0)}).today()
        assertEquals('S',l.record("S3").rank)
        assertEquals('F',l.record("S23").rank)
        assertTrue(personalPrizes[2].score(l,0)>=30)
        assertFalse(personalPrizes[4].score(l,500)>=25)
        assertEquals(25,personalPrizes[4].score(l.copy(repeats=(1L..6L).toSet()),20))
    }
}

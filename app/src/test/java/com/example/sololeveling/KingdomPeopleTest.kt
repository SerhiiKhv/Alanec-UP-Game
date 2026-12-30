package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class KingdomPeopleTest {
    private val day=20870L
    private val fresh=KingdomPeople().forDay(day)

    @Test fun everyStoryPathUnlocksFiveLevelsAndSurvivesReload(){
        for(who in Resident.values())for(bits in 0..31){
            var state=fresh
            val pages=mutableListOf<Conversation>()
            for(i in 0..4){
                state=state.forDay(day+i)
                val before=state.bond(who)
                assertEquals(Trust.values()[i],before.trust)
                assertTrue(state.ready(who))
                val chapter=who.chapter(i,before)
                assertNotEquals(chapter.first,chapter.second)
                pages+=chapter
                state=state.answer(who,i,bits.shr(i) and 1)
                assertFalse(state.ready(who))
                assertEquals(state,KingdomPeople.decode(state.encode()))
                assertSame(state,state.answer(who,i,1))
                assertSame(state,state.answer(who,i+1,1))
            }
            val final=state.bond(who)
            assertTrue(final.complete)
            assertEquals(Trust.CLOSE,final.trust)
            assertFalse(state.forDay(day+20).ready(who))
            for(i in pages.indices)assertEquals(pages[i],who.chapter(i,final))
            assertEquals(Bond(),state.bond(Resident.values().first { it!=who }))
        }
    }

    @Test fun previousChoiceAffectsTheNextConversation(){
        for(who in Resident.values())for(i in 1..4){
            val before="0".repeat(i-1)
            assertNotEquals(who.chapter(i,Bond(before+"0")).opening,who.chapter(i,Bond(before+"1")).opening)
        }
    }

    @Test fun encountersAreOptionalBankedAndNeverRepeatAnAnswer(){
        var p=fresh
        for(guest in Guest.values()){
            assertNotEquals(guest.encounter(day),guest.encounter(day+1))
            assertNull(p.visit(guest))
            p=p.meet(guest,1)
            assertEquals(1,p.visit(guest))
            assertSame(p,p.meet(guest,0))
        }
        assertEquals(0,p.available)
        assertEquals(4,p.allowance)
        for(who in Resident.values())repeat(4){p=p.answer(who,it,0)}
        assertFalse(p.ready(Resident.LIA))
        assertFalse(p.ready(Resident.BRAN))
        p=p.freshNews(day,"Колізей")
        for(who in Resident.values()){
            assertTrue(p.ready(who))
            p=p.answer(who,4,0)
        }
        assertEquals(p,KingdomPeople.decode(p.encode()))
        assertSame(p,p.forDay(day-1))
        val next=p.forDay(day+1)
        assertEquals(1,next.allowance)
        assertEquals(3,next.available)
        assertEquals(p.lia.answers,next.lia.answers)
        assertEquals("Колізей",next.victory)
    }

    @Test fun staleButtonsAndRereadingDoNotChangeProgress(){
        val w=BattleWorld(records=CombatRecords(wins=17),district=DistrictState(bank=230))
        val choice=TownReply.Story(Resident.LIA,0,1)
        assertSame(w,w.saveReply(fresh,choice,day+1))
        assertSame(w,w.saveReply(fresh,choice.copy(chapter=1),day))
        assertSame(w,w.saveReply(fresh,choice.copy(answer=2),day))
        val updated=w.saveReply(fresh,choice,day)
        assertEquals("1",updated.people.lia.answers)
        assertSame(updated,updated.saveReply(fresh,choice,day))
        val visit=TownReply.Meeting(Guest.COURIER,0)
        val met=updated.saveReply(updated.people,visit,day)
        assertSame(met,met.saveReply(updated.people,visit,day))
        assertSame(met,met.saveReply(met.people,visit.copy(answer=1),day))
        assertEquals(w,met.copy(people=w.people))
    }

    @Test fun actualVictoriesOnlyAndOriginalChronicleDrivesReaction(){
        val r=Rift("r1",RiftType.WORLD,3,100,200,9)
        val win=BattleWorld(result=BattleResult(true,false))
        val loss=BattleWorld(result=BattleResult(false,false))
        assertSame(loss,loss.hearVictory(r,day))
        assertSame(win,win.hearVictory(r.copy(type=RiftType.TRAINING),day))
        val world=win.hearVictory(r,day)
        assertTrue(world.people.victory.contains("Світовий бос"))
        assertEquals(2,world.people.allowance)
        val arena=r.copy(id="col:$day:1",type=RiftType.TRAINING)
        assertSame(win,win.hearVictory(arena,day))
        val round=win.copy(district=DistrictState(arenaDay=day,wins=1)).hearVictory(arena,day)
        assertTrue(round.people.victory.contains("раунд 1"))
        for(who in Resident.values()){
            val test=world.copy(storyTest=Chronicle(knot=Knot.REFLECTION))
            assertEquals(who.news(world,world.people),who.news(test,test.people))
            val first=world.copy(chronicle=Chronicle(knot=Knot.CAPITAL))
            val second=world.copy(chronicle=Chronicle(knot=Knot.REFLECTION))
            assertNotEquals(who.news(first,world.people),who.news(second,world.people))
            assertEquals(Expression.JOY,who.news(world,world.people).first().mood)
        }
    }

    @Test fun oldSaveIsEmptyAndMalformedAnswersAreRejected(){
        assertEquals(KingdomPeople(),KingdomPeople.decode(""))
        assertEquals(KingdomPeople(),KingdomPeople.decode(KingdomPeople().encode()))
        for(p in listOf(fresh.copy(guests="0000"),fresh.copy(news=-1),
            fresh.copy(bran=Bond("000000")),fresh.copy(lia=Bond("2")),fresh.copy(lia=Bond("11",2)))){
            assertTrue(runCatching { KingdomPeople.decode(p.encode()) }.isFailure)
        }
    }

    @Test fun neighboursRememberSpecificAdviceAndVictoryTypes(){
        for(who in Resident.values()){
            val guest=if(who==Resident.LIA)Guest.COURIER else Guest.PARTY
            for(answer in 0..1){
                val p=fresh.meet(guest,answer)
                val advice=guest.encounter(day).option(answer).text
                assertTrue(who.news(BattleWorld(),p).any{advice in it.text})
                assertFalse(who.news(BattleWorld(),p.forDay(day+1)).any{advice in it.text})
            }
        }
        val world=BattleWorld(result=BattleResult(true,false))
        val r=Rift("r",RiftType.INVASION,4,day*GUILD_DAY,(day+1)*GUILD_DAY,14)
        val invasion=world.hearVictory(r,day)
        val patrol=world.hearVictory(r.copy(type=RiftType.NORMAL,danger=40),day)
        assertTrue(patrol.people.victory.startsWith("Патруль"))
        assertTrue(invasion.people.victory.contains(r.region.shortName))
        assertEquals(world,patrol.copy(people=world.people))
        assertEquals(world,invasion.copy(people=world.people))
    }
}

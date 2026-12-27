package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class EstateTest {
    private val hero=HeroSource(4,0,0,0,0,CombatAttributes(),1,"E")
    private val start=12*HOUR
    private val luna=Familiar.LUNA

    @Test fun expeditionUsesWallClockAndCanOnlyPayOnce(){
        for(route in Route.values()){
            val e=Estate().dispatch(luna,route,start)
            val w=BattleWorld(estate=e)
            assertNull(e.companion)
            assertEquals(e,e.dispatch(luna,route,start+10))
            assertNull(w.collect(start-1))
            assertNull(w.collect(start+route.hours*HOUR-1))
            val result=w.collect(start+route.hours*HOUR)!!
            assertEquals(route.prize,result.world.materials.countOf(route.material))
            assertEquals(route.first,result.relic)
            assertEquals(route.hours/12,result.loot.shards)
            assertEquals(luna,result.world.estate.companion)
            assertTrue(result.world.estate.owns(Familiar.OWL))
            assertNull(result.world.collect(Long.MAX_VALUE))
        }
    }
    @Test fun galleryHasNoDuplicatesAndCompletionBonusIsOneTime(){
        var w=BattleWorld()
        for(r in Route.values())for(i in 0..3){
            val result=w.copy(estate=w.estate.dispatch(luna,r,start)).collect(start+24*HOUR)!!
            assertEquals(i==2,result.completed)
            assertEquals(if(i==3)null else r.first+i,result.relic)
            assertEquals(r.hours/12+(if(i==2)5 else 0),result.loot.shards)
            w=result.world
        }
        val e=w.estate
        assertEquals(3,e.rank(luna))
        assertEquals(9,e.relics.size)
        assertTrue(e.hasTrophy(6,w.records))
        assertEquals(e,e.exhibit(3,w.records))
        assertEquals(7,e.exhibit(7,w.records).display)
        assertNull(e.exhibit(6,w.records).exhibit(null,w.records).display)
    }
    @Test fun busyAndLockedFamiliarsCannotBeSelected(){
        val e=Estate()
        assertEquals(e,e.choose(Familiar.DRAKE))
        assertEquals(e,e.dispatch(Familiar.FOX,Route.RIDGE,start))
        val busy=e.copy(journeys=mapOf("LUNA" to 2)).dispatch(luna,Route.GROVE,start)
        val swapped=busy.choose(Familiar.OWL)
        assertEquals(Familiar.OWL,swapped.companion)
        assertEquals(swapped,swapped.choose(luna))
        assertEquals(2,busy.rank(luna))
        assertEquals(1,swapped.rank(Familiar.OWL))
    }
    @Test fun snapshotInBattleHasOneCompanion(){
        val r=Trial(Trail.TOWER,1).rift(start,3)
        fun battle(p:Familiar?)=BattleEngine.start(r,hero,CombatBuild(),kit=Loadout(pet=p,petRank=1))
        val ref=battle(null)
        assertEquals(ref.energy+6,battle(luna).energy)
        assertEquals(40,Loadout(potion=Formula.SPARK,pet=luna,petRank=3).startingEnergy)
        assertTrue(battle(Familiar.OWL).hero.mp>ref.hero.mp)
        assertTrue(battle(Familiar.FOX).hero.shield>ref.hero.shield)
        assertTrue(battle(Familiar.DRAKE).hero.atk>ref.hero.atk)
        assertEquals(ref.hero.maxHp,battle(Familiar.DRAKE).hero.maxHp)
    }
    @Test fun trialsConsumeSharedDailyAttemptsNotRifts(){
        val t=Trial(Trail.TOWER,1)
        val e=Estate()
        assertNull(e.enter(Trial(Trail.ICE,1),100))
        assertNull(e.enter(Trial(Trail.TOWER,2),100))
        val loss=e.enter(t,100)!!
        assertEquals(0,loss.floor)
        val win=loss.enter(t,100)!!.advance(t)
        assertEquals(1,win.floor)
        assertEquals(win,win.advance(t))
        assertNull(win.enter(t,100))
        val ice=win.next(Trail.ICE)
        val last=win.enter(ice,100)!!.advance(ice)
        assertTrue(last.owns(Familiar.FOX))
        assertFalse(last.owns(Familiar.DRAKE))
        assertNull(last.enter(last.next(Trail.TOWER),100))
        assertNull(last.enter(last.next(Trail.TOWER),99))
        assertEquals(3,last.remaining(101))
        assertEquals(2,last.enter(last.next(Trail.TOWER),101)!!.remaining(101))
    }
    @Test fun allWavesHaveValidOpponentsAndLootAtPlayerLevel(){
        for(path in Trail.values()) for(i in 1..215){
            val t=Trial(path,i)
            val f=BattleEngine.start(t.rift(start,3),hero,CombatBuild(),Omen.MIST)
            assertEquals(t.lineup(),f.foes.map{it.role})
            assertEquals(i%5==0,f.rift.type.boss)
            assertNull(f.omen)
            assertTrue(f.foes.all{ it.maxHp>0 && it.atk>0.0 })
            val victory=f.copy(status=FightStatus.WON)
            val loot=victory.pathLoot(GearData(),4,0,intArrayOf(0))
            assertEquals(t.boss,loot.item!=null)
            loot.item?.let {assertTrue(GearInfo.minLevel[it.tier]<=4)}
            assertTrue(loot.materials.isNotEmpty())
            val records=CombatRecords(misses=10,hints=setOf(1))
            val reward=rewardFor(victory,records)
            assertEquals(records.misses,reward.records.misses)
            assertEquals(records.hints,reward.records.hints)
            assertEquals(-1,reward.hint)
        }
    }
    @Test fun towerAndSidePathsHaveIndependentProgress(){
        var e=Estate()
        for(i in 1..5)e=e.advance(Trial(Trail.TOWER,i))
        val fire=e.next(Trail.FIRE)
        val after=e.enter(fire,1)!!.advance(fire)
        assertEquals(5,after.floor)
        assertEquals(1,after.done(Trail.FIRE))
        assertTrue(after.owns(Familiar.DRAKE))
        assertTrue(after.hasTrophy(3,CombatRecords()))
        assertTrue(after.hasTrophy(5,CombatRecords()))
        assertEquals(100,Trial(Trail.FIRE,300).level)
        assertTrue(Trial(Trail.TOWER,300).pressure>Trial(Trail.TOWER,200).pressure)
    }
}

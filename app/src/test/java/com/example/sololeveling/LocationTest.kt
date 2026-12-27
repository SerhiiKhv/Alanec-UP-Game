package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class LocationTest {
    private val now = 1_800_000_000_000L
    private val hero = HeroSource(4,0,0,0,0,CombatAttributes(attack=4.0,defense=4.0),1,"E")

    @Test fun independentTimersAndOldSaveDefaults() {
        val legacy = BattleWorld(next=now+HOUR,weekly=24)
        val updated = legacy.refresh(now,4)
        assertEquals(now+HOUR, updated.next)
        assertEquals(now+72*HOUR, updated.nextInvasion)
        assertEquals(now+48*HOUR, updated.invasion!!.ends)
        assertEquals(updated, updated.refresh(now,4))
        assertNull(updated.refresh(now+48*HOUR,4).invasion)
        assertNull(updated.refresh(now+71*HOUR,4).invasion)
        assertEquals(now+72*HOUR,updated.refresh(now+72*HOUR,4).invasion!!.born)
        val future = updated.refresh(now+72*HOUR*100+HOUR,4)
        assertEquals(now+72*HOUR*100,future.invasion!!.born)
        assertEquals(1,future.events.count { it.type==RiftType.INVASION })
        assertTrue(future.rifts.none { it.type==RiftType.INVASION })
        assertTrue(future.rifts.count { it.id.startsWith("r") }<=RIFT_CAP)
    }

    private fun pending(time:Long=now): BattleWorld {
        val world = BattleWorld().refresh(time,4)
        return world.copy(battle=BattleEngine.start(world.invasion!!,hero,CombatBuild()))
    }

    @Test fun onlyOneAwardForAnEntireDefeatedPack() {
        val visited=mutableSetOf<Region>()
        for (i in 0..4) {
            val time=now+72*HOUR*i
            val w=pending(time)
            val f=w.battle!!
            visited.add(f.rift.region)
            assertEquals(f.rift.region.pack,f.foes.map { it.role })
            assertEquals(w,w.finishInvasion(f.copy(status=FightStatus.WON),time))
            val won=f.copy(status=FightStatus.WON,units=listOf(f.hero)+f.foes.map { it.copy(hp=0) })
            val settled=w.finishInvasion(won,time)
            assertNull(settled.invasion)
            assertNull(settled.battle)
            assertEquals(w.rifts,settled.rifts)
            assertEquals(6,settled.materials.values.sum())
            assertEquals(dropsFor(f.rift.region.pack),settled.result!!.materials)
            assertEquals(0,settled.result!!.xp)
            assertEquals(settled,settled.finishInvasion(won,time))
            assertNull(settled.copy(result=null).refresh(time+HOUR,4).invasion)
        }
        assertEquals(5,visited.size)
    }

    @Test fun aRetreatCostsOneTryAndExpiredFightsNeverReopen() {
        val active=pending()
        val f=active.battle!!
        val fled=f.copy(status=FightStatus.RETREATED)
        val after=active.finishInvasion(fled,now)
        assertEquals(2,after.invasion!!.attempts)
        assertTrue(after.materials.isEmpty())
        assertEquals(after,after.finishInvasion(fled,now))
        val late=active.refresh(now+49*HOUR,4)
        assertEquals(active.invasion,late.invasion)
        assertNull(late.finishInvasion(fled,now+49*HOUR).invasion)
        val last=f.rift.copy(attempts=1)
        val state=active.copy(invasion=last,battle=f.copy(rift=last))
        val lost=state.finishInvasion(f.copy(rift=last,status=FightStatus.LOST),now)
        assertNull(lost.invasion)
        assertTrue(lost.materials.isEmpty())
        assertNull(lost.refresh(now+1,4).invasion)
    }

    @Test fun recipesChargeOnceAndDoNotBypassLevelOrUpgradeCap() {
        for(tier in 0..4) for(slot in 0..6) {
            val gear=GearData(gold=1000000,shards=11)
            val recipe=craftRecipe(gear,slot,tier)
            val bag=mapOf(recipe.material.name to 100)
            assertNull(forge(gear,100,emptyMap(),recipe))
            assertNull(forge(gear.copy(gold=0),100,bag,recipe))
            assertNull(forge(gear,100,bag,recipe.copy(gold=1)))
            if(tier>0) assertNull(forge(gear,GearInfo.minLevel[tier]-1,bag,recipe))
            var result=forge(gear,100,bag,recipe)!!
            assertEquals(100-recipe.quantity,result.second.countOf(recipe.material))
            assertEquals(gear.gold-recipe.gold,result.first.gold)
            assertEquals(gear.nextId+1,result.first.nextId)
            assertNull(forge(result.first,100,result.second,recipe))
            repeat(5) {
                val upgrade=temperRecipe(result.first.items.single())!!
                result=forge(result.first,100,result.second,upgrade)!!
                assertNull(forge(result.first,100,result.second,upgrade))
            }
            assertEquals(5,result.first.items.single().upg)
            assertEquals(11,result.first.shards)
            assertNull(temperRecipe(result.first.items.single()))
        }
    }
}

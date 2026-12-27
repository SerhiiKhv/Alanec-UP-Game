package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class HomeTierTest {
    @Test fun missingTierStartsInHutAndExistingNamesRoundTrip(){
        assertEquals(HomeTier.HUT,HomeTier.fromSave(""))
        assertEquals(HomeTier.HUT,HomeTier.fromSave("UNKNOWN"))
        assertEquals(HomeTier.HUT,BattleWorld().estate.home)
        for(tier in HomeTier.values())assertEquals(tier,HomeTier.fromSave(tier.name))
    }
    @Test fun upgradeConsumesExactGoldOnlyAndKeepsBusyPetAndTrophies(){
        val estate=Estate(display=7,relics=setOf(7),journeys=mapOf("LUNA" to 2),
            cleared=mapOf("TOWER" to 4),stamp=200,attempts=1).dispatch(Familiar.OWL,Route.CRATER,1000)
        val w=BattleWorld(estate=estate,materials=allMaterials(6))
        val gear=GearData(gold=350,shards=45)
        val (bag,world)=w.renovate(gear,HomeTier.HUT)!!
        assertEquals(gear.copy(gold=0),bag)
        assertEquals(w.copy(estate=estate.copy(home=HomeTier.COTTAGE)),world)
    }
    @Test fun noSkippingNoStaleConfirmationNoOverdraft(){
        val w=BattleWorld()
        val rich=GearData(gold=10000)
        assertNull(w.renovate(GearData(gold=349),HomeTier.HUT))
        assertNull(w.renovate(rich,HomeTier.COTTAGE))
        val purchase=w.renovate(rich,HomeTier.HUT)!!
        assertNull(purchase.second.renovate(purchase.first,HomeTier.HUT))
    }
    @Test fun lateHomesRequireSavings() {
        for ((home,cost) in listOf(HomeTier.COTTAGE to 18_000,HomeTier.HOUSE to 250_000)) {
            val world=BattleWorld(estate=Estate(home=home))
            assertNull(world.renovate(GearData(gold=cost-1),home))
            assertEquals(0,world.renovate(GearData(gold=cost),home)!!.first.gold)
        }
    }
    @Test fun upgradeStopsAtTheManor(){
        var w=BattleWorld()
        var g=GearData(gold=270000)
        for(index in 1..3) {
            val (paid,next)=w.renovate(g,w.estate.home)!!
            w=next; g=paid
            assertEquals(index+1,w.estate.home.level)
        }
        assertEquals(1650,g.gold)
        assertNull(w.estate.home.next)
        assertNull(w.renovate(g,HomeTier.MANOR))
    }
}

package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.util.Random

class LivingWorldTest {
    @Test fun localLightAndPreviewCoverSixPhasesContinuously(){
        val phases=Sun.values().toList()
        assertEquals(phases,phases.map { sunlight(it.previewHour).phase })
        val now=java.time.Instant.parse("2026-06-01T06:00:00Z").toEpochMilli()
        val dawn=climate(now,ZoneId.of("UTC"))
        val morning=climate(now,ZoneId.of("+02:00"))
        assertEquals(Sun.DAWN,dawn.sun)
        assertEquals(Sun.MORNING,morning.sun)
        assertEquals(dawn.cycle,morning.cycle)
        var prev=sunlight(0f)
        for(i in 1..8640){
            val s=sunlight(i/360f)
            assertTrue(s.light in 0f..1f && s.gold in 0f..1f && s.violet in 0f..1f)
            assertEquals(prev.light,s.light,.004f)
            assertEquals(prev.gold,s.gold,.004f)
            assertEquals(prev.violet,s.violet,.004f)
            assertEquals(prev.shadow,s.shadow,.004f)
            prev=s
        }
        assertEquals(sunlight(0f),prev)
        assertEquals(1f,sunlight(12f).light,0f)
        assertEquals(0f,sunlight(22f).light,0f)
    }

    private val hero=HeroSource(4,0,0,0,0,CombatAttributes(),1,"E")
    private val families=intArrayOf(2,3,4,5,6,7)
    private fun fight(type:RiftType=RiftType.NORMAL,event:Omen?=null,book:Map<String,Int> = emptyMap()) =
        BattleEngine.start(Rift("test",type,4,0L,Long.MAX_VALUE,42L),hero,CombatBuild(),event,book)

    @Test fun safeRewardsAcrossAllLevelsAndDifficulties() {
        val rng=Random(42)
        val data=GearData()
        for(level in 1..100) for(grade in 0..4) repeat(10) {
            val item=artifact(data,level,grade,rng,2,families)
            assertTrue(GearInfo.minLevel[item.tier]<=level)
            if(level<10) assertEquals(0,item.tier)
            val loot=workLoot(data,level,grade,rng,2,families)
            assertTrue(loot.materials.values.sum()>0)
            if(grade>=2)assertNotNull(loot.item)
            loot.item?.let { assertTrue(GearInfo.minLevel[it.tier]<=level) }
        }
        assertEquals(listOf(0,1,1,2,2,3,3,4),listOf(9,10,24,25,44,45,69,70).map(::eligibleTier))
    }

    @Test fun migrationIsIdempotentAndPreservesOldGear() {
        val old=GearData(gold=234,shards=5,items=listOf(Item(1,0,2,92)),nextId=2,
            chests=List(5){1},pityE=3,pityL=5,pityM=7,dailyDay="2026-12-26",shopBought=setOf("caravan_2_0"),inited=true)
        val (data,loot)=GearData.decode(old.encode()).convertLegacy()!!
        assertEquals(allMaterials(20),loot.materials)
        assertEquals(135,loot.shards)
        val saved=GearData.decode(data.encode())
        assertEquals(old.copy(shards=140,chests=List(5){0},pityE=0,pityL=0,pityM=0),saved)
        assertNull(saved.convertLegacy())
        assertNull(GearData().convertLegacy())
        assertEquals(1,GearData(pityM=1).convertLegacy()!!.first.shards)
    }

    @Test fun everyRiftHasMaterialsAndGuaranteedDropRespectsRealLevel() {
        for(type in RiftType.values().filter { it!=RiftType.INVASION && it!=RiftType.TRAINING }){
            val f=fight(type,Omen.STARS).copy(status=FightStatus.WON)
            val reward=rewardFor(f,CombatRecords(misses=10))
            assertTrue(reward.artifact)
            assertEquals(0,reward.records.misses)
            if(type.boss)assertTrue(rewardFor(f,CombatRecords()).artifact)
            val loot=f.victoryLoot(GearData(),4,2,families,reward.artifact)
            assertTrue(loot.materials.values.sum()>0)
            assertEquals(0,loot.item!!.tier)
            assertTrue(loot.shards>=2)
            assertEquals(2,loot.applyTo(GearData()).nextId)
        }
    }

    @Test fun worldCalendarHasRestAndWorksOffline() {
        for(i in -12L..12L) {
            val start=FIRST_WINDOW+i*CYCLE
            val cycle=worldCycle(start)
            assertNotNull(cycle.event)
            assertEquals(cycle,worldCycle(start+48*HOUR-1))
            assertNull(worldCycle(cycle.until).event)
            assertNull(worldCycle(start+CYCLE-1).event)
            assertEquals(cycle.next,worldCycle(start+CYCLE).event)
        }
        val utc=ZoneId.of("UTC")
        val times=listOf(0,6,9,18,21).map { climate(FIRST_WINDOW+it*HOUR,utc).sun }
        assertEquals(listOf(Sun.NIGHT,Sun.DAWN,Sun.DAY,Sun.DUSK,Sun.NIGHT),times)
        assertEquals(0,climate(FIRST_WINDOW,utc).season)
        assertEquals(2,climate(FIRST_WINDOW+180*24*HOUR,utc).season)
        assertEquals(Sky.FOG,climate(FIRST_WINDOW+4*CYCLE,utc).sky)
        assertEquals(Sky.THUNDER,climate(FIRST_WINDOW+3*CYCLE,utc).sky)
    }

    @Test fun caravanOnlyDuringVisitAndNoDuplicatePurchase() {
        val visit=worldCycle(FIRST_WINDOW+2*CYCLE)
        val stock=caravanOffers(visit,4)
        assertEquals(3,stock.size)
        assertTrue(stock.all { it.tier==0 && it.price==160 })
        assertTrue(caravanOffers(worldCycle(visit.until),4).isEmpty())
        val data=GearData(gold=2000)
        val bought=buyOffer(data,stock.first(),0.0,4).g
        assertEquals(1,bought.items.size)
        val restored=GearData.decode(bought.encode())
        assertEquals(restored,buyOffer(restored,stock.first(),0.0,4).g)
        assertEquals(data,buyOffer(data,stock.first().copy(tier=1),0.0,4).g)
    }

    @Test fun researchIncludesAllWavesButCountsEachSpeciesOnlyOnce() {
        val base=fight()
        val foe=base.foes.first()
        val f=base.copy(previousSpecies=setOf("BOSS",foe.role.name),units=base.units+foe.copy(id="twin"))
        var book=emptyMap<String,Int>().observe(f.copy(status=FightStatus.LOST))
        assertEquals(0,book[foe.role.name])
        repeat(25) { book=book.observe(f.copy(status=FightStatus.WON)) }
        assertEquals(25,book[foe.role.name])
        assertEquals(25,book["BOSS"])
        val learned=fight(book=book)
        assertEquals(1.03,learned.worldFactor(learned.hero,foe,false),1e-8)
        val training=fight(RiftType.TRAINING,Omen.STORM,book)
        assertNull(training.omen)
        assertTrue(training.mastered.isEmpty())
        assertEquals(book,book.observe(training.copy(status=FightStatus.WON)))
    }

    @Test fun worldEventsAffectOnlyIntendedTargets() {
        val mist=fight(event=Omen.MIST)
        assertEquals(EnemyRole.ASSASSIN,mist.foes.first().role)
        assertEquals(2,mist.omenLoot().materials.countOf(MaterialDrop.FANG))
        val blood=fight(event=Omen.BLOOD)
        val foe=blood.foes.first()
        assertEquals(1.08,blood.worldFactor(foe,blood.hero,false),1e-8)
        assertEquals(1.0,blood.worldFactor(blood.hero,foe,true),1e-8)
        assertEquals(allMaterials(1),blood.omenLoot().materials)
        val storm=fight(event=Omen.STORM)
        assertEquals(1.10,storm.worldFactor(storm.hero,foe,true),1e-8)
        assertEquals(1.0,storm.worldFactor(storm.hero,foe,false),1e-8)
    }

    @Test fun hardWorkImprovesLootWithoutSkippingEquipmentGates() {
        val g=GearData(gold=10000)
        val easy=workLoot(g,4,2,Random(11),2,families,0)
        val hard=workLoot(g,4,2,Random(11),2,families,2)
        assertEquals(easy.materials.values.sum()+1,hard.materials.values.sum())
        assertEquals(easy.item!!.quality+8,hard.item!!.quality)
        assertEquals(0,hard.item!!.tier)
        assertNull(forge(g,4,allMaterials(20),craftRecipe(g,0,2)))
        val crafted=forge(g,4,hard.materials,craftRecipe(g,0,0))!!
        assertEquals(0,crafted.first.items.single().tier)
        assertEquals(hard.materials.values.sum()-2,crafted.second.values.sum())
    }
}

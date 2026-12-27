package com.example.sololeveling

import java.util.Random
import org.junit.Assert.*
import org.junit.Test

class QuestGearUpdateTest {
    @Test fun sameStatReplacementAcrossAllQuestPools() {
        for (seed in 0L..500L) {
            val keys = generateKeys(seed, emptyList())
            for (id in keys) {
                val first = questOf(id, 1)
                val choices = alternativeKeys(id,keys,emptySet(),emptySet(),emptySet())
                assertTrue(choices.isNotEmpty())
                for (chosen in choices) {
                    val replacement = questOf(chosen, 1)
                    assertEquals(first.stat,replacement.stat)
                    assertEquals(first.xp,replacement.xp)
                    assertFalse(chosen in keys)
                    val next = requireNotNull(replaceDailyKey(id,chosen,keys,emptySet(),emptySet(),emptySet()))
                    assertEquals(keys.size,next.size)
                    assertEquals(next.size,next.distinct().size)
                    assertEquals(chosen,next[keys.indexOf(id)])
                    assertEquals(keys.map { allEx.getValue(it).stat },next.map { allEx.getValue(it).stat })
                }
            }
        }
    }

    @Test fun rejectCompletedDisabledDuplicateAndNonDaily() {
        val keys = listOf("S0","S3","E1","L0","L1")
        assertNull(replaceDailyKey("S0","S12",keys,setOf("S0"),emptySet(),emptySet()))
        assertNull(replaceDailyKey("S0","S12",keys,emptySet(),setOf("S0"),emptySet()))
        assertNull(replaceDailyKey("S0","S12",keys,emptySet(),emptySet(),setOf("S12")))
        assertNull(replaceDailyKey("S0","S3",keys,emptySet(),emptySet(),emptySet()))
        assertNull(replaceDailyKey("S0","E6",keys,emptySet(),emptySet(),emptySet()))
        assertNull(replaceDailyKey("x","S12",keys+"x",emptySet(),emptySet(),emptySet()))
        assertNull(replaceDailyKey("b0","S12",keys,emptySet(),emptySet(),emptySet()))
        val options = alternativeKeys("S0",keys,emptySet(),emptySet(),emptySet())
        assertFalse(options.first() in equipmentExercises)
    }

    @Test fun legacyAndNewItemsRoundTrip() {
        val old = "42:3:4:90:2:81:1"
        assertEquals(old,requireNotNull(Item.dec(old)).enc())
        for (v in 0..GearCatalog.MAX_VARIANT) {
            val i=Item(v+1,v%7,v%5,106,2,87,true,v)
            assertEquals(i,Item.dec(i.enc()))
            val data=GearData(items=listOf(i),nextId=v+2,gold=99)
            assertEquals(data,GearData.decode(data.encode()))
        }
    }

    @Test fun gearSetOnlyCountsMatchingUnbrokenEquippedItemsAcrossTiers() {
        val warrior=(0..6).map { i -> Item(i+1,i,i%5,100,eq=true,variant=GearCatalog.variantFor(2,i%3)) }
        val base=warrior.fold(CombatAttributes()) { b,it -> b.add(it.mainStat,it.main).add(it.secStat,it.sec) }
        val b=computeBonuses(warrior,0)
        assertEquals(base.attack*1.12,b.combat.attack,0.00001)
        assertEquals(base.defense*1.12,b.combat.defense,0.00001)
        assertEquals(base.mana,b.combat.mana,0.00001)
        val mixed=warrior.mapIndexed { i,it -> if (i>=2) it.copy(variant=GearCatalog.variantFor(1,i)) else it }
        val m=computeBonuses(mixed,0)
        assertTrue(m.lines.any { it.contains("2/8") })
        assertFalse(m.lines.any { it.contains("5/8") })
        val six=warrior.mapIndexed { i,it -> if(i==1)it.copy(dur=0) else it }
        assertTrue(computeBonuses(six,0).lines.any { it.contains("6/8") })
        val separate=warrior.mapIndexed { i,it -> it.copy(variant=GearCatalog.variantFor(1,i)) }
        val only=computeBonuses(separate,0)
        assertEquals(7,only.lines.count { it.contains("1/8") })
    }

    @Test fun shopsAndDirectDropsHonorFocusWithoutChangingTierOrQuality() {
        val available = intArrayOf(2,3,4,5,6,7)
        val data = GearData(gold=100000)
        for (seed in 1L..100L) {
            val focus=2+(seed%6).toInt()
            for (t in 0..4) {
                val a=artifact(data,70,t,Random(seed),GearCatalog.ANY,available)
                val c=artifact(data,70,t,Random(seed),focus,available)
                assertEquals(a.tier,c.tier)
                assertEquals(a.quality,c.quality)
                assertEquals(a.slot,c.slot)
                assertEquals(focus,c.family)
            }
        }
        val offers=shopOffers(100,202650,available,available)
        assertEquals(20,offers.size)
        assertEquals(8,offers.count { it.tier==0 })
        assertEquals(8,offers.count { it.tier==1 })
        assertEquals(3,offers.count { it.tier==2 })
        assertEquals(1,offers.count { it.tier==3 })
        assertTrue(offers.groupBy { it.vendor }.values.all { it.size==5 })
        assertEquals(offers.size,offers.map { it.key }.distinct().size)
        for (o in offers) {
            val purchase=buyOffer(data,o,0.0,100)
            val bought=requireNotNull(purchase.item)
            assertEquals(o.name,bought.name)
            assertEquals(o.preview.statText(),bought.statText())
            assertEquals(o.variant,bought.variant)
            val restored=GearData.decode(purchase.g.encode())
            assertEquals(purchase.g,restored)
            assertEquals(restored,buyOffer(restored,o,0.0,100).g)
            assertEquals(o.tier>=2, o.key in pruneShop(restored,101,202650).shopBought)
            assertTrue(pruneShop(restored,107,202651).shopBought.isEmpty())
            assertEquals(data.copy(gold=0),buyOffer(data.copy(gold=0),o,0.0,100).g)
            if(o.minLevel>0) assertEquals(data,buyOffer(data,o,0.0,1).g)
        }
        val tomorrow=shopOffers(101,202650,available,available)
        assertEquals(offers.filter { it.tier>=2 },tomorrow.filter { it.tier>=2 })
        assertEquals(offers,shopOffers(100,202650,available,available))
    }

    @Test fun setTalentsRespectLearnedBranchesAndDurability() {
        for (family in 2..14) {
            val items=(0..6).map { slot ->
                Item(slot+1,slot,1,100,eq=true,variant=GearCatalog.variantFor(family,slot%3))
            }
            val skill=SkillBook.byId.values.first { it.branch.name==GearCatalog.BRANCH_KEYS[family-2] }
            val trained=CombatBuild(learned=mapOf(skill.id to 1))
            val t=setTalent(family)
            assertTrue(combatSetTalents(items,CombatBuild()).isEmpty())
            for(count in 0..7) {
                val totals=combatSetTalents(items.take(count),trained)
                val steps=when(count) { 7->3; 5,6->2; 3,4->1; else->0 }
                assertEquals(t.step*steps,totals[t.effect] ?: 0.0,1e-8)
            }
            val broken=items.map { if(it.slot==1) it.copy(dur=0) else it }
            assertEquals(t.step*2,combatSetTalents(broken,trained).getValue(t.effect),1e-8)
        }
    }

    @Test fun warriorTalentChangesAttackAtBattleStart() {
        val source=HeroSource(1,0,0,0,0,CombatAttributes(),1,"E")
        val rift=Rift("test",RiftType.TRAINING,1,1L,Long.MAX_VALUE,42L)
        val original=BattleEngine.start(rift,source,CombatBuild()).hero
        val other=BattleEngine.start(rift,source.copy(setTalents=mapOf(Passive.PHYSICAL to .045)),CombatBuild()).hero
        assertEquals(original.atk*1.045,other.atk,1e-8)
        assertEquals(original.magic,other.magic,1e-8)
    }
}

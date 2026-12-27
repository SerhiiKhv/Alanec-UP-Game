package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test
import java.util.Random

class WearPlanTest {
    private fun pieces(v:Int,tier:Int?=null)=(0..7).map {
        Item(it+1,it,tier ?: (1+it%4),100,eq=true,variant=v)
    }

    @Test fun everyCatalogItemIdentifiesExactlyOneCompleteSet() {
        val all=(0..GearCatalog.MAX_VARIANT).flatMap { v -> (0..4).flatMap { pieces(v,it) } }
        assertEquals(2000,all.size)
        val groups=all.groupBy { requireNotNull(SetLook.of(it)) }
        assertEquals(28,groups.size)
        assertEquals(29,SetLook.values().map { it.role }.distinct().size)
        assertEquals(29,SetLook.values().map { it.face }.distinct().size)
        for((look,items) in groups) {
            assertNotEquals(SetLook.PLAIN,look)
            assertTrue(items.all { look.title in it.familyLabel })
            val set=items.distinctBy { it.slot }
            assertEquals(8,set.size)
            for(n in 0..8) assertEquals(if(n>=4) look else SetLook.PLAIN,set.take(n).activeLook())
        }
    }
    @Test fun differentModelsMixOnlyInsideTheSameSet() {
        for(f in 2..14) {
            val gear=pieces(11).mapIndexed { i,p -> p.copy(variant=GearCatalog.variantFor(f,i%3)) }
            assertEquals(f,gear.takeLast(4).activeLook().family)
        }
        assertEquals(SetLook.PLAIN,pieces(0).activeLook())
        assertEquals(SetLook.PLAIN,pieces(1).mapIndexed { i,p -> p.copy(variant=i+1) }.activeLook())
        assertEquals(SetLook.PLAIN,pieces(1).take(3).plus(pieces(2).drop(3).take(3)).activeLook())
    }
    @Test fun previewReplacesOneSlotAndRemovalReverts() {
        val gear=pieces(6).take(3)
        val fourth=pieces(6)[3].copy(eq=false)
        val bag=gear+fourth
        assertEquals(SetLook.PLAIN,bag.activeLook())
        val preview=bag.previewWith(fourth)
        assertEquals(SetLook.FORGE,preview.activeLook())
        assertEquals(SetLook.PLAIN,preview.previewWith(fourth.copy(variant=7)).activeLook())
        assertEquals(SetLook.PLAIN,preview.previewWith(fourth.copy(dur=0)).activeLook())
        assertEquals(SetLook.PLAIN,(gear+gear).activeLook())
        assertFalse(fourth.eq)
        assertEquals(gear,bag.worn())
    }
    @Test fun tiesStayStableWhenInventoryIsSorted() {
        val gear=pieces(7).take(4)+pieces(14).takeLast(4)
        assertEquals(SetLook.SAGE,gear.reversed().activeLook())
        assertEquals(SetLook.MAGE,gear.drop(1).activeLook())
        assertEquals(2,gear.lookCounts().size)
        assertEquals(2,computeBonuses(gear,0).lines.count { "4/8" in it })
    }
    @Test fun universalBonusesApplyOnlyToTheirOwnWorkingItems() {
        val outside=pieces(0,0).last()
        for(v in 1..10) for(n in 1..7) {
            val gear=pieces(v,1).take(n)
            val bonus=GearCatalog.universalBonus(v,n)
            assertTrue(bonus in 0.0..0.12)
            assertEquals(n>=3,bonus>0)
            val expected=(gear+outside).fold(CombatAttributes()) { b,it ->
                val factor=if(it.variant==v) 1+bonus else 1.0
                b.add(it.mainStat,it.main*factor).add(it.secStat,it.sec*factor)
            }
            val actual=computeBonuses(gear+outside+pieces(v,1)[n].copy(dur=0),0).combat
            assertEquals(expected.attack,actual.attack,1e-6)
            assertEquals(expected.defense,actual.defense,1e-6)
            assertEquals(expected.mana,actual.mana,1e-6)
            assertEquals(expected.luck,actual.luck,1e-6)
        }
        assertEquals(setOf(.06,.09,.12),(1..10).map { GearCatalog.universalBonus(it,7) }.toSet())
    }
    @Test fun craftAndFindEveryUniversalSetWithoutChangingSavedGear() {
        val g=GearData(gold=100000)
        for(v in 1..10) {
            val id=GearCatalog.FOCUS_BASE+v
            assertEquals(v,artifact(g,50,4,Random(88),id,intArrayOf(2,3)).variant)
            for(slot in 0..7) for(tier in 0..4) {
                val r=craftRecipe(g,slot,tier,v)
                val done=forge(g,100,mapOf(r.material.name to r.quantity),r)!!
                val item=done.first.items.single()
                assertEquals(v,item.variant)
                assertEquals(GearCatalog.familyName(id),SetLook.of(item)?.title)
                assertEquals(item,Item.dec(item.enc()))
                assertNull(forge(g,100,mapOf(r.material.name to r.quantity),r.copy(gold=0)))
            }
        }
    }
}

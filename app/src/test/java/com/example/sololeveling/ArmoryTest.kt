package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ArmoryTest {
    private fun kit(v:Int=11)=(0..7).map { Item(it+1,it,0,100,eq=true,variant=v) }
    private val gear=GearData(items=kit(),nextId=9,inited=true)
    private val a=Armory.read(null,gear)

    @Test fun terraceMatchesFrozenBattleAppearance() {
        for ((look,models) in modelsByLook) {
            val set=models.distinctBy { it.slot }.mapIndexed { i,p -> p.copy(id=i+1,eq=true) }
            for(n in 0..8) {
                val items=set.take(n)
                val kit=Armory().snapshot(Loadout(),items)
                assertEquals(if(n>=4) look else SetLook.PLAIN,kit.battleLook(set))
                assertEquals(Armory().display(items),kit.battleLook())
            }
        }
        val mixed=kit().take(4)+kit(14).drop(4)
        assertEquals(SetLook.WARRIOR,Armory().snapshot(Loadout(),mixed.reversed()).battleLook())
        assertEquals(SetLook.WARRIOR,a.copy(skin=SetLook.WARRIOR).snapshot(Loadout(),kit(14)).battleLook())
        assertEquals(SetLook.MAGE,Armory(skin=SetLook.WARRIOR).snapshot(Loadout(),kit(14)).battleLook())
        assertEquals(SetLook.MAGE,Loadout().battleLook(kit(14)))
    }

    @Test fun catalogueIsPermanentAndDistinctByModel() {
        val all=modelsByLook.values.flatten().mapIndexed { i,item -> item.copy(id=i+1) }
        val state=Armory.read(null,gear.copy(items=all,nextId=2001))
        assertEquals(2000,state.catalog.size)
        assertEquals(28,wardrobe.count { state.complete(it) })
        assertTrue(state.fresh.isEmpty())
        val empty=gear.copy(items=emptyList(),nextId=2001)
        val after=state.scan(empty)
        assertEquals(state,Armory.read(after.encode(),empty))
        assertTrue(after.complete(SetLook.ABYSS))
        val oneSlot=gear.copy(items=kit().map { it.copy(slot=0,upg=it.id%5,quality=90+it.id) })
        assertEquals(1,Armory.read(null,oneSlot).catalog.size)
    }
    @Test fun unlockedCosmeticIsSeparateFromEquipmentAndPersists() {
        val state=a.copy(skin=SetLook.WARRIOR)
        assertEquals(SetLook.WARRIOR,state.display(emptyList()))
        assertEquals(SetLook.WARRIOR,state.display(kit(14)))
        assertEquals(SetLook.MAGE,state.copy(skin=null).display(kit(14)))
        assertEquals(state,Armory.read(state.encode(),gear))
        assertThrows(IllegalArgumentException::class.java){Armory.read(a.copy(skin=SetLook.MAGE).encode(),gear)}
        assertEquals(SetLook.PLAIN,Armory().copy(skin=SetLook.MAGE).display(emptyList()))
    }
    @Test fun freshIdsAndSortingSurviveRestart() {
        val bag=gear.copy(items=gear.items+Item(9,1,0,95),nextId=10)
        val state=a.scan(bag).copy(order=BagOrder.NEW)
        assertEquals(setOf(9),state.fresh)
        assertEquals(9,state.orderOf(bag.items).first().id)
        val seen=state.copy(fresh=emptySet())
        assertEquals(seen,Armory.read(seen.encode(),bag))
        assertEquals(seen,seen.scan(bag))
    }
    @Test fun presetPreservesEmptySlotsAndChecksEverythingBeforeSwitching() {
        val saved=a.saveKit(0,"Бос | ; : 🔥",gear.items.take(4))
        assertEquals(saved,Armory.read(saved.encode(),gear))
        assertEquals(kit().take(4),saved.applyKit(0,gear,1).g.items.worn())
        assertTrue(saved.protected(1))
        assertFalse(saved.protected(5))
        for(items in listOf(kit().drop(1),kit().map{it.copy(tier=1,dur=0)},kit().map{it.copy(tier=4)})){
            val before=gear.copy(items=items)
            val result=saved.applyKit(0,before,1)
            assertNotNull(result.msg)
            assertEquals(before,result.g)
        }
    }
    @Test fun batchDismantleIsAllOrNothingWithLocksAndPresets() {
        val bag=gear.copy(items=gear.items.map { it.copy(eq=it.id==8) })
        val state=a.saveKit(0,"Комплект",kit().take(2)).copy(locks=setOf(3))
        for(id in listOf(1,2,3,8,99)){
            val bad=state.bulk(bag,setOf(id,5))
            assertEquals(bag,bad.g)
            assertNotNull(bad.msg)
        }
        val good=state.bulk(bag,setOf(4,5,6,7)).g
        assertEquals(4,good.shards)
        assertEquals(4,good.items.size)
        assertEquals(good,state.bulk(good,setOf(4,5,6,7)).g)
        assertTrue(state.scan(good).complete(SetLook.WARRIOR))
    }
    @Test fun comparisonUsesRealSetBonusesAndClassBreakpoints() {
        val items=kit().take(3)
        val compare=compareGear(items,items[0],0,CombatBuild())
        assertTrue(compare.any { it.title==SetLook.WARRIOR.title && it.delta<0 })
        val before=computeBonuses(items,0).combat.attack
        val after=computeBonuses(items.drop(1),0).combat.attack
        assertEquals(after-before,compare.single { it.title=="Атака" }.delta,1e-6)
        assertTrue(compareGear(items.drop(1),items.first().copy(eq=false),0,CombatBuild())
            .any { it.title==SetLook.WARRIOR.title && it.delta>0 })
    }
}

class ProgressArchiveTest {
    private val base=mapOf<String,Any>("xp" to 101,"day" to "2026-12-27","week" to "202652",
        "playerName" to "Аламай\t|\\\n\r","gear" to GearData(items=listOf(Item(1,2,0,100)),nextId=2).encode(),
        "cStr" to 2,"cEnd" to 0,"cInt" to 0,"cDisc" to 0,"questsDone" to 12,"done" to "S1,S2","penalty" to false)
    @Test fun checkTypesDatesAndIntegrityBeforeImport() {
        val backup=ProgressCodec.encode(base)
        assertEquals(base,ProgressCodec.parse(backup))
        assertEquals(base,ProgressCodec.parse(backup.replace("\n","\r\n")))
        assertEquals(base,ProgressCodec.parse(BACKUP_HEADER+"\n"+ProgressCodec.body(base)))
        assertNull(ProgressCodec.parse(backup.replace("101","111")))
        assertNull(ProgressCodec.parse(backup.dropLast(1)))
        assertNull(ProgressCodec.parse(BACKUP_HEADER+"\ni\txp\t900\n"))
        for(bad in listOf("xp" to -1,"xp" to "1","gear" to "x","day" to "2026-13-99","diff" to 5,"done" to false))
            assertNull(ProgressCodec.parse(ProgressCodec.encode(base+bad)))
        assertNull(ProgressCodec.checked(base+(ProgressCodec.seal to "bad")))
    }
    @Test fun boundedHistoryAndRecoverySkipCorruptSnapshots() {
        val dir=Files.createTempDirectory("armory-").toFile()
        try {
            val h=ProgressArchive(dir)
            assertNull(h.newest())
            h.auto(base)
            for(i in 1..10) {
                h.checkpoint(base+("xp" to i),"manual")
                Thread.sleep(4)
            }
            h.auto(base+("xp" to 22))
            assertEquals(7,h.list().size)
            assertEquals(22,h.newest()!!.fields["xp"])
            File(dir,"current.sav").writeText("broken")
            assertEquals(10,h.newest()!!.fields["xp"])
            h.newest()!!.file.writeText("broken")
            assertEquals(9,h.newest()!!.fields["xp"])
            assertThrows(IllegalArgumentException::class.java){h.checkpoint(base+("gear" to "bad"),"manual")}
            assertEquals(9,h.newest()!!.fields["xp"])
        } finally { dir.deleteRecursively() }
    }
}

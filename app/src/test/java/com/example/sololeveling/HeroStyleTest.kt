package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class HeroStyleTest {
    private val suit=(0..7).map { Item(it+1,it,0,100,eq=true,variant=11) }
    private val gear=GearData(items=suit,nextId=9,inited=true)
    private val old=Armory.read(null,gear).saveKit(0,"Перша зброя",suit)
    private val before=HeroGrowth(9,4,CombatBuild(),CombatRecords(),null,emptySet())

    @Test fun oldAndNewWardrobesPreserveUnlocksAndKits(){
        assertEquals(8,old.encode().split('|').size)
        assertEquals(old,Armory.read(old.encode(),gear))
        for(show in listOf(true,false))for(effects in listOf(true,false)){
            val next=old.copy(showHelm=show,effects=effects,skin=SetLook.WARRIOR)
            assertEquals(next,Armory.read(next.encode(),gear))
            val kit=next.snapshot(Loadout(),suit)
            assertEquals(show,kit.showHelm)
            assertEquals(next.display(suit),kit.battleLook())
            assertEquals(old.applyKit(0,gear,100).g,next.applyKit(0,gear,100).g)
        }
        assertThrows(IllegalArgumentException::class.java){Armory.read(old.encode()+"|9|0",gear)}
    }

    @Test fun allSixPosesAndEveryLookHaveFittedHelms(){
        for(look in SetLook.values()){
            val pins=HeroMarks.anchors(look.role)
            assertEquals(18,pins.size)
            for((x,y,w) in pins.toList().chunked(3)){
                assertTrue(x in 25..165 && y in 10..90 && w in 20..50)
                assertTrue(x-w*.75f>0 && x+w*.32f<200)
            }
            val face=look.landmarks()
            val weapon=look.weaponPoint()
            assertTrue(weapon.v in 0f..1f)
            assertTrue(abs(weapon.dx)<face.width*.5f/face.height)
            val pose=TerracePose(face.width.toFloat()/face.height,look==SetLook.PLAIN,face)
            for(i in 0..180){
                val t=i/15f
                pose.update(t,breeze(t,Sky.THUNDER),3)
                assertTrue(abs(pose.project(face.eyeU,face.eyeV,1)-face.eyeV)<.021f)
                assertEquals(1f,pose.project(.5f,1f,1),.0001f)
                assertEquals(0f,pose.project(.5f,1f,0),.0001f)
            }
        }
    }

    @Test fun realLoadoutSuppliesRunesAndMasteryIndependentlyOfCosmetics(){
        val artisan=Artisan(sockets=listOf(Formula.FLAME,Formula.TIDE))
        for(n in 0..5){
            val world=BattleWorld(build=CombatBuild(learned=mapOf("w1" to n)),artisan=artisan)
            val live=world.heroStyle(suit,old.copy(showHelm=true))
            assertEquals(listOf(0,1,1,2,2,3)[n],live.mastery)
            assertEquals(listOf(DamageType.FIRE,DamageType.WATER),live.runes)
            val kit=old.copy(showHelm=true).snapshot(artisan.loadout(RiftType.NORMAL,true,world.build,world.records),suit)
            assertEquals(live,world.build.style(kit,true))
            assertEquals(live.copy(effects=false),world.build.style(kit,false))
            assertTrue(world.heroStyle(suit.drop(1),old).runes.isEmpty())
        }
    }

    @Test fun eachGrowthCelebrationIsOnlyEmittedOnChange(){
        val learned=before.copy(build=CombatBuild(learned=mapOf("w1" to 1)))
        assertEquals("Вивчено навичку",before.changes(learned).single().title)
        val master=learned.copy(build=CombatBuild(learned=mapOf("w1" to 5)))
        assertEquals("Навичку опановано",learned.changes(master).single().title)
        val open=master.copy(records=CombatRecords(wins=3))
        assertEquals("Відкрито пробудження",master.changes(open).single().title)
        val active=open.copy(form=PathForm.BLADE)
        assertEquals("Пробудження",open.changes(active).single().title)
        val full=active.copy(records=CombatRecords(wins=10,bosses=1),level=10,combat=5,catalog=old.catalog)
        assertEquals(listOf("Новий рівень","Бойовий рівень","Пробудження","Комплект зібрано"),
            active.changes(full).map { it.title })
        assertTrue(full.changes(full).isEmpty())
        assertTrue(full.changes(before).isEmpty())
        assertTrue(before.changes(before.copy(catalog=old.catalog.drop(1).toSet())).isEmpty())
    }

    @Test fun helmetAndPinLeaveBattleStateUntouched(){
        val r=Rift("try",RiftType.NORMAL,6,0L,1000000L,991L)
        val source=HeroSource(6,0,0,0,0,CombatAttributes(),5,"E")
        val baseline=BattleEngine.start(r,source,CombatBuild(),kit=old.snapshot(Loadout(),suit))
        val cosmetic=old.copy(showHelm=true,skin=SetLook.WARRIOR)
        val styled=BattleEngine.start(r,source,CombatBuild(),kit=cosmetic.snapshot(Loadout(),suit))
        assertEquals(baseline,styled.copy(kit=baseline.kit))
        val target=styled.foes.first().id
        assertEquals(BattleEngine.action(baseline,"attack",target),
            BattleEngine.action(styled,"attack",target).copy(kit=baseline.kit))
    }

    @Test fun comparingAPresetDoesNotWriteToGear(){
        val equipment=gear.copy(items=suit.map { it.copy(eq=it.slot!=0) })
        val worn=equipment.items.worn()
        val trial=old.applyKit(0,equipment,99).g.items.worn()
        assertEquals(7,equipment.items.worn().size)
        assertEquals(8,trial.size)
        assertEquals(compareGear(equipment.items,equipment.items.first(),0,CombatBuild()),
            compareWorn(worn,trial,0,CombatBuild()))
        assertTrue(compareWorn(worn,worn,0,CombatBuild()).isEmpty())
    }
}

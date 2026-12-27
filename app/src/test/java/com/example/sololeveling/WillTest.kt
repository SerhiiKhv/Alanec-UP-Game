package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class WillTest {
    private val start=Will(net=200,day=100)
    @Test fun syncOnce(){
        val w=Will().sync(100,5,true,true)
        assertEquals(50,w.balance)
        assertEquals(w,w.sync(100,5,true,true))
        assertEquals(50,w.sync(101,0,false,true).balance)
        assertEquals(50,w.sync(107,0,false,false).balance)
        assertEquals(10,Will().sync(100,2,false,false).balance)
    }
    @Test fun undoAfterSpending(){
        val w=Will().sync(100,2,false,false).pay(10)!!
        val undo=w.sync(100,1,false,false)
        assertEquals(0,undo.balance)
        assertNull(undo.pay(1))
        assertEquals(w,undo.sync(100,2,false,false))
        assertEquals(0,undo.sync(101,1,false,false).balance)
    }
    @Test fun milestones(){
        val g=PersonalGoal(Aim.SET,"S3",15,16,100)
        assertEquals(0,start.goalBonus(g))
        assertEquals(20,start.goalBonus(g.copy(target=18)))
        assertEquals(30,start.goalBonus(g.copy(target=21)))
        assertEquals(50,start.goalBonus(g.copy(target=30)))
        assertEquals(20,start.copy(goalPaid=30).goalBonus(g.copy(target=30)))
        assertEquals(0,start.copy(goalPaid=50).goalBonus(g.copy(target=30)))
    }
    @Test fun altar(){
        assertNull(Will().light(Shrine.SPARK))
        val w=start.light(Shrine.SHIELD)!!
        assertEquals(190,w.balance)
        assertNull(w.light(Shrine.SPARK))
        assertNull(w.pay(-1))
    }
    @Test fun vault(){
        val world=BattleWorld(will=start)
        val opened=world.openVault(100,1,7)!!
        val r=opened.rifts.single()
        assertTrue(r.vault)
        assertEquals(Region.RUINS,r.region)
        assertEquals(165,opened.will.balance)
        assertEquals(2,r.waves)
        assertNull(opened.openVault(101,2,7))
        assertNull(opened.copy(rifts=emptyList()).openVault(100,2,7))
        assertNotNull(opened.openVault(101,r.ends,7))
        assertEquals(EnemyRole.FROST,BattleEngine.enemies(r,1).single().role)
        assertEquals(2,BattleEngine.enemies(r,2).size)
    }
    @Test fun bonusOnlyForVault(){
        val r=BattleWorld(will=start).openVault(100,1,7)!!.rifts.single()
        val loot=Loot(allMaterials(1),1)
        assertEquals(loot,loot.withVaultBonus(r.copy(id="weekly")))
        assertEquals(Loot(allMaterials(3),4),loot.withVaultBonus(r))
    }
    @Test fun echoIndependent(){
        val w=start.send(Route.GROVE,1)!!
        val world=BattleWorld(will=w,estate=Estate().dispatch(Familiar.LUNA,Route.RIDGE,1))
        assertNull(w.send(Route.RIDGE,5))
        assertNull(world.collectEcho(4*HOUR))
        val next=world.collectEcho(4*HOUR+1)!!
        assertEquals(world.estate,next.estate)
        assertEquals(3,next.materials.countOf(MaterialDrop.FANG))
        assertNull(next.collectEcho(5*HOUR))
    }
    @Test fun secrets(){
        val land=SecretLand.MINE
        assertNull(BattleWorld().harvest(land,100))
        val w=start.discover(land)!!
        assertNull(w.discover(land))
        val world=BattleWorld(will=w).harvest(land,100)!!
        assertNull(world.harvest(land,100))
        assertNull(world.harvest(land,99))
        assertEquals(2,world.harvest(land,101)!!.materials.countOf(land.material))
    }
}

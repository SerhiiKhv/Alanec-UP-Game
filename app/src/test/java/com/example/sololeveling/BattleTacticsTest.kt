package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class BattleTacticsTest {
    private val hero=Fighter("hero",EnemyRole.HERO,2000,2000,500,500,atk=50.0,magic=50.0,
        defense=30.0,resist=18.0,speed=120.0,accuracy=1.0,crit=0.0,dodge=0.0)
    private val foe=hero.copy(id="e1_0",role=EnemyRole.BOSS,maxHp=5000,hp=5000,turns=1,speed=70.0,atk=135.0,magic=120.0)
    private val r=Rift("r",RiftType.BOSS,4,0,Long.MAX_VALUE,7)
    private val skills=listOf("m1","m2","m7","t5","x11","w6","x1","w1").associateWith { 1 }
    private fun initial(b:Fighter=foe,h:Fighter=hero)=Fight(r,listOf(h,b),skills,current=b.id,heroTurns=1)
    private fun cast(b:Fighter=foe,h:Fighter=hero)=BattleEngine.enemy(initial(b,h))
    private fun act(f:Fight,action:String)=BattleEngine.action(f,action,foe.id)

    @Test fun twoResponsesEvenIfBossIsFaster(){
        val f=cast(foe.copy(speed=300.0),hero.copy(speed=45.0))
        assertTrue(f.heroTurn)
        assertEquals(2,f.urgent!!.charge)
        assertEquals(listOf("hero","hero",foe.id),BattleEngine.queue(f,3).map { it.id })
        val next=act(f,"attack")
        assertTrue(next.heroTurn)
        assertEquals(1,next.urgent!!.charge)
        val guarded=act(next,"defend")
        assertEquals(0,guarded.urgent!!.charge)
        assertEquals(foe.id,guarded.current)
        val after=BattleEngine.enemy(guarded)
        assertTrue(guarded.hero.hp-after.hero.hp in next.castRange(next.urgent!!,guard=true))
        assertNull(after.urgent)
    }
    @Test fun previewAndCriticalDamageAgreeAcrossSeeds(){
        for(i in 0..129)for(crit in listOf(true,false))for(guard in listOf(true,false)){
            val b=foe.copy(crit=if(crit)1.0 else 0.0,charge=0)
            val h=if(guard)hero.copy(statuses=listOf(Status(Effect.GUARD,.5,1))) else hero
            val f=initial(b,h).copy(sequence=i)
            val hits=mutableMapOf<String,Strike>()
            val out=BattleEngine.enemy(f,hits)
            assertTrue(h.hp-out.hero.hp in f.castRange(b,guard,crit))
            assertEquals(crit,hits.getValue("hero").critical)
        }
    }
    @Test fun everyPhaseHasItsOwnInterrupt(){
        for((hp,t) in listOf(5000 to DamageType.LIGHTNING,3000 to DamageType.WATER,1200 to DamageType.LIGHT)){
            val f=cast(foe.copy(hp=hp)).copy(kit=Loadout(runes=listOf(t)))
            assertEquals(t,f.urgent!!.weakPoint)
            val range=f.damageRange(f.urgent!!,null)
            val out=act(f,"attack")
            assertNull(out.urgent)
            assertTrue(out.foes.single().shield>0)
            assertTrue(f.urgent!!.shield-out.foes.single().shield in range)
            assertTrue(out.log.any { "зірвано" in it })
        }
    }
    @Test fun controlInterruptsUnlessResisted(){
        for(id in listOf("m7","t5","x11")){
            val result=act(cast(),id)
            assertNull(result.urgent)
            assertTrue(result.foes.single().has(SkillBook.byId.getValue(id).effect!!))
            assertEquals(1,act(cast(foe.copy(resistance=1.0)),id).urgent!!.charge)
        }
    }
    @Test fun freezeShattersOnceWithFire(){
        val cold=act(cast(),"m7")
        val ice=cold.foes.first()
        val skill=SkillBook.byId.getValue("m2")
        assertTrue(cold.damageRange(ice,skill).first>cold.damageRange(ice.copy(statuses=emptyList()),skill).last)
        val fire=act(cold,"m2")
        assertFalse(fire.foes.single().has(Effect.FREEZE))
        assertTrue(fire.log.any { "Розкол" in it })
    }
    @Test fun sunderIsConditionalAndSpendsOnce(){
        val f=cast(foe.copy(maxHp=1500,hp=1500))
        val b=f.urgent!!
        val out=act(f,BREAK_ACTION)
        val hurt=out.foes.single()
        assertTrue(b.hp+b.shield-hurt.hp-hurt.shield in f.sunderRange(b))
        assertEquals(0,hurt.shield)
        assertTrue(hurt.has(Effect.BREACH))
        assertNull(out.urgent)
        assertTrue(out.breakWait()>0)
        assertTrue(out.log.any { "зірвано" in it })
        val noShield=initial().copy(current="hero")
        assertEquals(noShield,act(noShield,BREAK_ACTION))
        val poor=cast(h=hero.copy(maxMp=8,mp=8))
        assertEquals(poor,act(poor,BREAK_ACTION))
        val mage=cast(foe.copy(role=EnemyRole.MAGE,turns=2))
        assertEquals(hero.mp-BREAK_COST,act(mage,BREAK_ACTION).hero.mp)
    }
    @Test fun mageAndUltimateDelays(){
        val f=cast(foe.copy(role=EnemyRole.MAGE,turns=2)).copy(energy=100)
        assertEquals(1,f.urgent!!.charge)
        assertEquals(1,act(f,"ultimate").urgent!!.charge)
        assertNull(act(f,"m2").urgent)
        assertEquals(0,act(f,"x1").urgent!!.charge)
        assertEquals(f,act(f,"mana"))
        val real=act(f,"defend")
        assertEquals("Вогняний вибух",BattleEngine.intent(real.foes.first(),real))
        assertTrue(real.hero.hp-BattleEngine.enemy(real).hero.hp in f.castRange(f.urgent!!,true))
    }
    @Test fun finishingHitIsNotAnExecutionAndCannotBypassShield(){
        val low=foe.copy(hp=750)
        val f=initial(low).copy(current="hero")
        assertTrue(low.finishable)
        assertFalse(low.copy(hp=751).finishable)
        assertFalse(low.copy(shield=1).finishable)
        val hit=act(f,"attack").foes.single()
        assertTrue(hit.alive)
        assertTrue(low.hp-hit.hp in f.damageRange(low,null))
        assertTrue(f.damageRange(low,null).first>f.damageRange(low.copy(hp=751),null).last)
    }
    @Test fun wardBreakAndMagicResistanceSharePreview(){
        val b=foe.copy(shield=1)
        val after=act(initial(b).copy(current="hero"),"attack")
        val foeNow=after.foes.first()
        assertTrue(foeNow.has(Effect.BREACH))
        for(s in listOf(null,SkillBook.byId.getValue("m1"))){
            assertTrue(after.damageRange(foeNow,s).last>after.damageRange(foeNow.copy(statuses=emptyList()),s).last)
        }
    }
    @Test fun simultaneousEnemiesOnlyAdvanceOnPlayerInput(){
        val b=foe.copy(charge=2)
        val mage=foe.copy(id="e1_1",role=EnemyRole.MAGE,charge=1)
        val f=initial().copy(current="hero",units=listOf(hero,b,mage))
        val release=act(f,"defend")
        assertEquals(mage.id,release.current)
        val out=BattleEngine.enemy(release)
        assertEquals(1,out.urgent!!.charge)
        assertEquals(foe.id,out.urgent!!.id)
    }
}

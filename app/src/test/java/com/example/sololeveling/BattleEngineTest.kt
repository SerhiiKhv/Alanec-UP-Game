package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class BattleEngineTest {
    private val now=1_800_000_000_000L
    private val hero=HeroSource(1,0,0,0,0,CombatAttributes(attack=2.0),1,"E")
    private fun rift(type:RiftType=RiftType.NORMAL,level:Int=1)=Rift("test",type,level,now,now+RIFT_LIFETIME,42)
    @Test fun independentCombatLevel() {
        assertEquals(1,CombatProgress().level)
        assertEquals(2,CombatProgress(80).level)
        assertEquals(3,CombatProgress(180).level)
        assertEquals(0,CombatProgress(180).xpInLevel)
        val real=RealLifeProgress(xp=123, strength=15)
        val combat=CombatProgress().earnBattleXp(80,Bonuses(),false)
        assertEquals(2,combat.level)
        assertEquals(123,real.xp)
        assertEquals(15,real.strength)
    }
    @Test fun refreshHasBoundedOfflineBackfillAndNoDuplicates() {
        val initial=BattleWorld().refresh(now,1)
        assertEquals(3,initial.rifts.size) // immediate + two weekly
        assertEquals(initial,initial.refresh(now,1))
        val later=initial.refresh(now+30*24*HOUR,1)
        assertTrue(later.rifts.count { it.type!=RiftType.WORLD && it.type!=RiftType.DUNGEON }<=RIFT_CAP)
        assertEquals(later.rifts.size,later.rifts.map { it.id }.distinct().size)
        assertTrue(later.rifts.all { it.ends>now+30*24*HOUR })
        val removed=initial.copy(rifts=initial.rifts.drop(1))
        assertEquals(removed,removed.refresh(now,1))
    }
    @Test fun eighteenHourScheduleMigratesWithoutRemovingLiveRifts() {
        val initial=BattleWorld().refresh(now,1)
        assertEquals(now+18*HOUR,initial.next)
        val legacy=initial.copy(next=now+8*HOUR,interval=8*HOUR)
        val migrated=legacy.refresh(now+HOUR,1)
        assertEquals(now+18*HOUR,migrated.next)
        assertEquals(initial.rifts,migrated.rifts)
        assertEquals(RIFT_INTERVAL,migrated.interval)
        assertEquals(migrated,migrated.refresh(now+17*HOUR,1))
        val next=migrated.refresh(now+18*HOUR,1)
        assertEquals(now+36*HOUR,next.next)
        assertEquals(initial.rifts.size+1,next.rifts.size)
    }
    @Test fun hardRiftsRewardPreparationButDoNotScaleEnemiesToGear() {
        val r=rift(RiftType.BOSS)
        val naked=hero.copy(gear=CombatAttributes())
        val equipped=hero.copy(gear=CombatAttributes(attack=4.0,defense=4.0,mana=4.0))
        val weak=riftPreparation(r,naked.gear)
        val ready=riftPreparation(r,equipped.gear)
        assertFalse(weak.ready)
        assertTrue(ready.ready)
        assertEquals(.17,weak.damageFactor,1e-6)
        assertEquals(1.0,ready.damageFactor,1e-6)
        val f0=BattleEngine.start(r,naked,CombatBuild())
        val f1=BattleEngine.start(r,equipped,CombatBuild())
        assertEquals(f0.foes.map{it.maxHp},f1.foes.map{it.maxHp})
        assertEquals(f0.foes.map{it.atk},f1.foes.map{it.atk})
        assertTrue(f1.hero.atk>f0.hero.atk*5)
        assertTrue(f1.hero.defense>f0.hero.defense)
        assertTrue(f1.hero.maxHp>f0.hero.maxHp)
        assertTrue(riftPreparation(rift(RiftType.NORMAL),naked.gear).ready)
    }
    @Test fun availableSkillsAndSecretRules() {
        assertEquals(108,SkillBook.skills.size)
        assertEquals(SkillBook.skills.size,SkillBook.byId.size)
        for (s in SkillBook.skills) s.previous?.let { assertTrue(it in SkillBook.byId) }
        val build=CombatBuild()
        val hidden=SkillBook.byId.getValue("blood_will")
        assertFalse(build.visible(hidden))
        assertEquals(build,build.learn(hidden.id,hero))
        assertFalse(build.discover(hero,CombatRecords(lowHpElite=2)).visible(hidden))
        val discovered=build.discover(hero,CombatRecords(lowHpElite=3))
        assertTrue(discovered.visible(hidden))
        assertTrue(discovered.discover(hero,CombatRecords()).visible(hidden))
        val learned=build.learn("w1",hero)
        assertEquals(1,learned.learned["w1"])
        assertEquals(2,learned.points(1))
        assertTrue("w1" in learned.equipped)
        assertEquals(learned,learned.learn("w2",hero))
    }
    @Test fun turnEnforcementAndDeterministicAction() {
        val build=CombatBuild().learn("w1",hero)
        val start=BattleEngine.start(rift(),hero,build)
        assertTrue(start.heroTurn)
        assertEquals("hero",BattleEngine.queue(start).first().id)
        val next=BattleEngine.action(start,"w1",start.foes.first().id)
        assertEquals(next,BattleEngine.action(start,"w1",start.foes.first().id))
        assertTrue(next.hero.mp<start.hero.mp)
        assertTrue(next.dealt>0 || next.log.any{it.contains("ухиляється")})
        if(next.status==FightStatus.ACTIVE && !next.heroTurn) {
            assertEquals(next,BattleEngine.action(next,"attack"))
            val enemy=BattleEngine.enemy(next)
            assertNotEquals(next,enemy)
        }
        assertEquals(start,BattleEngine.action(start,"ultimate"))
        assertEquals(start,BattleEngine.action(start,"potion"))
    }
    @Test fun finishAndRewardOnlyForRealVictory() {
        val strong=hero.copy(strength=500,endurance=200,gear=CombatAttributes(attack=50.0))
        var f=BattleEngine.start(rift(),strong,CombatBuild())
        repeat(100) {
            if(f.status==FightStatus.ACTIVE) f=if(f.heroTurn) BattleEngine.action(f,"attack") else BattleEngine.enemy(f)
        }
        assertEquals(FightStatus.WON,f.status)
        val reward=rewardFor(f,CombatRecords())
        assertEquals(25,reward.baseXp)
        assertEquals(1,reward.records.wins)
        assertEquals(reward,rewardFor(f,CombatRecords()))
        val retreat=BattleEngine.action(BattleEngine.start(rift(),hero,CombatBuild()),"retreat")
        assertEquals(FightStatus.RETREATED,retreat.status)
        try { rewardFor(retreat,CombatRecords()); fail("Retreat rewarded") } catch (_:IllegalArgumentException) {}
        try { rewardFor(f.copy(rift=rift(RiftType.TRAINING)),CombatRecords()); fail("Training rewarded") } catch (_:IllegalArgumentException) {}
    }
    @Test fun queueForecastAndBossIntent() {
        val boss=BattleEngine.start(rift(RiftType.WORLD),hero,CombatBuild())
        val foe=boss.foes.first()
        assertEquals("Підготовка",BattleEngine.intent(foe.copy(turns=1),boss))
        assertEquals("Потужний удар!",BattleEngine.intent(foe.copy(turns=2,charge=0),boss))
        assertEquals(7,BattleEngine.queue(boss).size)
    }
    @Test fun dungeonTwoWavesHaveNoMidpointVictory() {
        val strong=hero.copy(strength=1000,endurance=100,gear=CombatAttributes(attack=100.0))
        var f=BattleEngine.start(rift(RiftType.DUNGEON),strong,CombatBuild())
        repeat(150) {
            if(f.status==FightStatus.ACTIVE) f=if(f.heroTurn) BattleEngine.action(f,"attack") else BattleEngine.enemy(f)
        }
        assertEquals(2,f.wave)
        assertEquals(FightStatus.WON,f.status)
    }
}

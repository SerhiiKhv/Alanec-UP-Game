package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class VisualCombatTest {
    private val hero=HeroSource(1,0,0,0,0,CombatAttributes(attack=2.0),1,"E")
    @Test fun atlasHidesUndiscoveredSkillsAndPreservesDependencies() {
        val graph=atlasGraph(CombatBuild(),hero)
        assertEquals(72,graph.nodes.size)
        val ids=graph.nodes.map { it.id }.toSet()
        assertEquals(72,ids.size)
        assertEquals(6,graph.groups.size)
        graph.nodes.forEach { node ->
            val skill=SkillBook.byId.getValue(node.id)
            assertEquals(skill.previous ?: "",node.parent)
            if(node.parent.isNotEmpty()) assertTrue(node.parent in ids)
            assertTrue(!skill.branch.hidden && !skill.secret)
        }
        val unlocked=CombatBuild().discover(hero,CombatRecords(lowHpElite=3))
        assertTrue(atlasGraph(unlocked,hero).nodes.any { it.id=="blood_will" })
    }

    @Test fun animationCueDoesNotMutateFightAndMatchesEngine() {
        val r=Rift("test",RiftType.TRAINING,1,0L,Long.MAX_VALUE,42L)
        val f=BattleEngine.start(r,hero,CombatBuild())
        assertTrue(f.heroTurn)
        val enemy=f.foes.first()
        val command=commandFor(f,"attack",enemy.id)!!
        val after=BattleEngine.action(f,"attack",enemy.id)
        assertEquals(f.sequence,command.sequence)
        assertEquals("hero",command.cue.source)
        assertEquals("MELEE",command.cue.kind)
        assertEquals(listOf(enemy.id),command.cue.targets)
        assertEquals(after.units.first { it.id==enemy.id }.hp,command.cue.afterHp[enemy.id])
        assertEquals(f, BattleEngine.start(r,hero,CombatBuild()))
        assertNull(commandFor(f,"ultimate",enemy.id))
    }

    @Test fun overheadManaMatchesEnginePreview() {
        val r=Rift("hud",RiftType.TRAINING,1,0L,Long.MAX_VALUE,42L)
        val started=BattleEngine.start(r,hero,CombatBuild())
        val f=started.copy(current="hero",units=started.units.map {
            if(it.id=="hero")it.copy(mp=it.maxMp/3) else it
        })
        val target=f.foes.first().id
        val actor=arenaActors(f).first { it.id=="hero" }
        assertEquals(f.hero.mp,actor.mp)
        assertEquals(f.hero.maxMp,actor.maxMp)
        val cue=commandFor(f,"mana",target)!!.cue
        assertEquals(BattleEngine.action(f,"mana",target).hero.mp,cue.afterMp.getValue("hero"))
    }
}

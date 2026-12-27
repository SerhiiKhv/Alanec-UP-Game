package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class DamagePreviewTest {
    private val source=HeroSource(4,0,0,0,0,CombatAttributes(),1,"E")
    private val rift=Rift("test",RiftType.TRAINING,4,0L,Long.MAX_VALUE,42L)
    private val hero=Fighter("hero",EnemyRole.HERO,500,500,500,500,atk=100.0,magic=100.0,defense=0.0,
        resist=0.0,speed=100.0,accuracy=1.0,crit=0.0)
    private val tank=hero.copy(id="e1_0",role=EnemyRole.TANK,maxHp=5000,hp=5000,dodge=0.0,resist=25.0,defense=45.0)
    private val mage=tank.copy(id="e1_1",role=EnemyRole.MAGE)
    private val fight=Fight(rift,listOf(hero,tank,mage),mapOf("m2" to 1,"m5" to 2,"w1" to 4),current="hero")

    @Test fun elementsAndStatusResistanceAreIndependent() {
        val fire=SkillBook.byId.getValue("m2")
        val ice=SkillBook.byId.getValue("m5")
        assertTrue(fight.damageRange(tank,fire).last < fight.damageRange(mage,fire).first)
        assertTrue(fight.damageRange(tank,ice).first > fight.damageRange(mage,ice).last)
        assertEquals(fight.damageRange(tank,fire),fight.damageRange(tank.copy(resistance=1.0),fire))
        val text=fight.skillText(ice,tank.id)
        for(u in fight.foes) {
            assertTrue(text.contains(fighterLabel(u)))
            assertTrue(text.contains(fight.damageRange(u,ice).damageText()))
        }
        assertFalse(text.contains("MAG"))
        assertFalse(fight.skillText(fire,tank.id).contains("%"))
        assertFalse(fight.skillText(fire,tank.id).contains(fighterLabel(mage)))
        assertEquals(300,fight.tickDamage(tank,listOf(Status(Effect.BURN,.08,2))))
        assertEquals(460,fight.tickDamage(mage,listOf(Status(Effect.BURN,.08,2))))
    }

    @Test fun directHitsStayWithinDisplayedBoundsIncludingShieldsAndCriticalHits() {
        for(critical in listOf(false,true)) for(i in 0..99) for(id in listOf("m5","w1","attack","ultimate")) {
            val s=SkillBook.byId[id]
            val actor=hero.copy(crit=if(critical)1.0 else 0.0,statuses=listOf(Status(Effect.POWER,.23,2)))
            val guarded=tank.copy(shield=9,statuses=listOf(Status(Effect.GUARD,.22,1)))
            val f=fight.copy(sequence=i,energy=100,units=listOf(actor,guarded,mage))
            val result=BattleEngine.action(f,id,guarded.id)
            for(u in f.foes) {
                val after=result.foes.first { it.id==u.id }
                val amount=u.hp-after.hp+u.shield-after.shield
                if(u.id!=guarded.id && s?.all!=true) assertEquals(0,amount)
                else assertTrue(amount in f.damageRange(u,s,critical,if(id=="ultimate")AWAKENING_MULTIPLIER else 1.0))
            }
        }
    }

    @Test fun lifestealCannotChangeLaterTargetsOfTheSameCast() {
        val f=fight.copy(units=listOf(hero.copy(hp=125),tank,mage),
            skills=fight.skills + mapOf("blood_will" to 1,"y2" to 1))
        val result=BattleEngine.action(f,"m5",tank.id)
        assertTrue(result.hero.hp > 125)
        val range=f.damageRange(mage,SkillBook.byId.getValue("m5"))
        assertTrue(mage.hp-result.foes.last().hp in range)
    }

    @Test fun everyDirectSkillUsesNumericBoundsForLiveTargetsOnly() {
        for(skill in SkillBook.skills.filter { it.multiplier>0 }) for(rank in listOf(1,5)) {
            val f=fight.copy(skills=mapOf(skill.id to rank),units=listOf(hero.copy(crit=.15),tank,mage.copy(hp=0)))
            val text=f.skillText(skill,tank.id)
            assertTrue(skill.name,text.contains(f.damageRange(tank,skill).damageText()))
            assertTrue(skill.name,text.contains(f.damageRange(tank,skill,true).damageText()))
            assertFalse(text.contains(fighterLabel(mage)))
            assertFalse(text.contains("% MAG") || text.contains("% ATK"))
            assertTrue(text.contains(skill.damageType.label))
        }
    }

    @Test fun treeCoversEachVisibleSkillExactlyOnce() {
        val all=CombatBuild(branches=Branch.values().toSet(),revealed=SkillBook.byId.keys)
        for(b in listOf(CombatBuild(),all)) {
            val graph=atlasGraph(b,source)
            val paths=graph.groups.flatMap { it.paths }
            val visible=SkillBook.skills.filter { b.visible(it) }.map { it.id }.sorted()
            assertEquals(visible,paths.flatten().map { it.id }.sorted())
            for(path in paths) {
                assertEquals("",path.first().parent)
                path.zipWithNext().forEach { (parent,node)->assertEquals(parent.id,node.parent) }
            }
        }
    }
}

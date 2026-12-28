package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class BattleChoicesTest {
    private val r=Rift("training",RiftType.TRAINING,4,0,Long.MAX_VALUE,41)
    private val hero=Fighter("hero",EnemyRole.HERO,387,292,144,142,atk=40.0,magic=50.0,
        defense=14.0,resist=12.0,speed=120.0)
    private val foe=Fighter("e1_0",EnemyRole.ASSASSIN,209,76,atk=20.0,magic=14.0,
        defense=5.0,resist=3.0,speed=85.0)
    private val f=Fight(r,listOf(hero,foe),linkedMapOf("m1" to 1,"m5" to 1,"w1" to 1),
        current="hero",sequence=7,heroTurns=4,energy=70)

    @Test fun skillCardsKeepTheEngineTargetCostAndCooldown() {
        val options=f.battleChoices(false,foe.id)
        assertEquals(listOf("m1","m5","w1","ultimate"),options.map { it.key })
        assertEquals("14 MP",options.first().cost)
        assertEquals(f.skillText(SkillBook.byId.getValue("m1"),foe.id),options.first().details)
        assertNotNull(options.last().blocked)
        assertNull(options.first().blocked)
        val cooldown=f.copy(cooldowns=mapOf("m1" to 6),energy=100).battleChoices(false,foe.id)
        assertNotNull(cooldown.first().blocked)
        assertNull(cooldown.last().blocked)
    }

    @Test fun selectingItemsDoesNotSpendThemAndDisabledItemsStayLocked() {
        val options=f.battleChoices(true,foe.id)
        assertEquals(listOf("potion","mana"),options.map { it.key })
        assertTrue(options.all { it.blocked==null })
        assertEquals(2,f.potions)
        assertEquals(1,f.manaPotions)
        val blocked=f.copy(units=listOf(hero.copy(hp=387),foe),manaPotions=0)
        assertTrue(blocked.battleChoices(true,foe.id).all { it.blocked!=null })
    }

    @Test fun breakAndUltimateAppearEvenWithNoEquippedSkills() {
        val bare=f.copy(skills=emptyMap(),units=listOf(hero,foe.copy(shield=50)))
        val actions=bare.battleChoices(false,foe.id)
        assertEquals(listOf(BREAK_ACTION,"ultimate"),actions.map { it.key })
        assertNull(actions.first().blocked)
        assertTrue(f.copy(skills=emptyMap()).battleChoices(false,foe.id).single().details.contains("спорядити"))
    }
}

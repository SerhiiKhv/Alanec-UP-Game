package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class ChronicleTest {
    private val hero = HeroSource(1,0,0,0,0, CombatAttributes(),1,"E")
    private val now = 1_800_000_000_000L

    private fun read(start: Chronicle): Chronicle {
        var c = start
        while (c.current?.prompt == Prompt.NEXT) {
            val next = c.advance()
            assertNotEquals(c, next)
            c = Chronicle.decode(next.encode())
            assertEquals(next,c)
        }
        return c
    }

    private fun bridge(who: Witness = Witness.OREST): BattleWorld {
        val question = read(Chronicle())
        assertEquals(question,question.advance())
        assertEquals(question,question.confirm(Knot.CAPITAL))
        val reply = question.ask(who)
        assertEquals(who.question,reply.current?.text)
        assertEquals(who.answer,reply.advance().current?.text)
        val ghost = read(reply)
        assertEquals(Prompt.GHOST,ghost.current?.prompt)
        assertEquals(ghost,ghost.advance())
        val questions = ghost.journal(1).filter { it.speaker == "Герой" }.map { it.text }
        assertEquals(listOf(who.question, Witness.values().single { it != who }.question), questions)
        return BattleWorld(chronicle = ghost, records = CombatRecords(wins = 12), will = Will(net = 23, shrine = Shrine.SPARK))
    }

    @Test fun choiceLocksAndOnlyOneDrawingSurvivesRepeatedReading() {
        for (who in Witness.values()) for (k in Knot.values()) {
            val w = bridge(who).beginBridge(hero,Loadout(),now)
            val win = w.resolveBridge(w.battle!!.copy(status = FightStatus.WON))
            val choice = read(win.chronicle)
            assertEquals(Prompt.KNOT,choice.current?.prompt)
            assertEquals(choice,choice.advance())
            assertTrue(choice.journal(4).isEmpty())
            assertTrue(choice.journal(3).last().text.contains("Обери за нас"))
            val confirmed = Chronicle.decode(choice.confirm(k).encode())
            assertEquals(k,confirmed.knot)
            assertFalse(confirmed.hasDrawing)
            Knot.values().forEach { assertEquals(confirmed,confirmed.confirm(it)) }
            val finished = read(confirmed)
            assertTrue(finished.finished && finished.hasDrawing)
            val ending = if (k == Knot.CAPITAL) TwoShores.capital else TwoShores.reflection
            assertEquals(ending.beats,finished.journal(4))
            assertEquals(k.choice,finished.journal(3).last().text)
            repeat(3) {
                (0..4).forEach { i -> assertTrue(finished.journal(i).isNotEmpty()) }
                assertEquals(finished,finished.advance().confirm(Knot.CAPITAL).ask(Witness.OREST))
            }
        }
    }

    @Test fun lossAndRetreatAllowRetryWithoutChangingTheWorld() {
        val w = bridge()
        val started = w.beginBridge(hero,Loadout(),now)
        val f = started.battle!!
        assertTrue(started.inCity)
        assertEquals(started,started.beginBridge(hero,Loadout(),now+1))
        assertEquals(EnemyRole.ASSASSIN,f.foes.single().role)
        assertEquals(-20,f.foes.single().damageResist(DamageType.LIGHTNING))
        assertEquals(-20,f.foes.single().damageResist(DamageType.LIGHT))
        for (status in listOf(FightStatus.LOST,FightStatus.RETREATED)) {
            val retry = started.resolveBridge(f.copy(status = status))
            assertEquals(w.copy(chronicle = w.chronicle.copy(retry = true)),retry)
            assertEquals(retry.chronicle,Chronicle.decode(retry.chronicle.encode()))
            val second = retry.beginBridge(hero.copy(gear = CombatAttributes(attack = 9.0)),Loadout(),now+1)
            assertTrue(second.battle!!.hero.atk > f.hero.atk)
            assertEquals(second, second.resolveBridge(f.copy(status = FightStatus.WON)))
        }
        val busy = w.copy(result = BattleResult(true,false))
        assertEquals(busy,busy.beginBridge(hero,Loadout(),now))
    }

    @Test fun ordinaryBasicAttacksCanWinWithoutClassOrResources() {
        val w = bridge()
        var active = w.beginBridge(hero,Loadout(),now)
        repeat(80) {
            val f = active.battle ?: return@repeat
            val next = if (f.heroTurn) BattleEngine.action(f,"attack") else BattleEngine.enemy(f)
            active = active.resolveBridge(next)
        }
        assertNull(active.battle)
        assertFalse(active.chronicle.atGhost)
        assertEquals(w,active.copy(chronicle = w.chronicle))
        assertEquals(active,active.beginBridge(hero,Loadout(),now))
    }

    @Test fun missingFieldStartsAtLibraryAndImpossibleStatesAreRejected() {
        assertEquals(Chronicle(),Chronicle.decode(""))
        for (value in listOf("0|3|-|CAPITAL|0","2|1|-|-|0","5|0|OREST|-|0","3|999|OREST|-|0","0|1|-|-|1"))
            assertTrue(runCatching { Chronicle.decode(value) }.isFailure)
    }
}

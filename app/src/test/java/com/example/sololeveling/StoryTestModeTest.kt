package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class StoryTestModeTest {
    private val hero = HeroSource(4,10,3,5,7,CombatAttributes(attack=4.0),2,"E")
    private val saved = BattleWorld(chronicle=Chronicle(5,0,Witness.YARYNA,Knot.CAPITAL),
        records=CombatRecords(wins=21), will=Will(net=10,shrine=Shrine.SHIELD))

    @Test fun replayCanChooseTheOtherEndingAndRestoreTheExactMainGame() {
        var world = saved.switchStoryTest(true)
        var steps = 0
        while (!world.story.finished) {
            assertTrue(steps++ < 100)
            assertEquals(saved.chronicle,world.chronicle)
            val c = world.story
            assertEquals(c,Chronicle.decode(c.encode()))
            val f = world.battle
            world = when {
                f != null -> {
                    assertEquals(world,world.switchStoryTest(false))
                    assertEquals(world,world.switchStoryTest(true))
                    world.resolveBridge(if(f.heroTurn) BattleEngine.action(f,"attack") else BattleEngine.enemy(f))
                }
                c.atGhost -> world.beginBridge(hero,Loadout(),1800000000000L+steps)
                c.current?.prompt==Prompt.QUESTION -> world.writeStory(c.ask(Witness.OREST))
                c.current?.prompt==Prompt.KNOT -> world.writeStory(c.confirm(Knot.REFLECTION))
                else -> world.writeStory(c.advance())
            }
        }
        assertEquals(Knot.REFLECTION,world.story.knot)
        assertEquals(Knot.CAPITAL,world.chronicle.knot)
        assertEquals(saved,world.switchStoryTest(false))
        assertEquals(saved.switchStoryTest(true),world.switchStoryTest(true))
    }

    @Test fun leavingMidChapterKeepsBothTheOriginalPositionAndSubsequentWorldChanges() {
        val started = saved.copy(chronicle=Chronicle(3,6,Witness.OREST))
        val active = started.switchStoryTest(true).writeStory(Chronicle(2,2,Witness.YARYNA))
        val fight = active.beginBridge(hero,Loadout(),42L)
        val lost = fight.resolveBridge(fight.battle!!.copy(status=FightStatus.LOST))
        assertTrue(lost.story.retry)
        assertFalse(lost.chronicle.retry)
        assertEquals(started.switchStoryTest(true),lost.switchStoryTest(true))
        assertEquals(started.copy(will=Will(net=90)),lost.copy(will=Will(net=90)).switchStoryTest(false))
    }

    @Test fun everyLineHasAnIllustrationInBothQuestionOrdersAndJournal() {
        val seen = mutableSetOf<Shot>()
        for (who in Witness.values()) for (knot in Knot.values()) {
            val c = Chronicle(5,0,who,knot)
            c.episodes.forEachIndexed { scene, ep ->
                ep.beats.indices.forEach { line -> seen += Shot.forPage(scene,line,c) }
                for ((i,beat) in c.journalPages(scene)) {
                    if (ep.beats[i].prompt==Prompt.NEXT) assertEquals(ep.beats[i],beat)
                    assertNotNull(Shot.forPage(scene,i,c))
                }
            }
            assertEquals(if(who==Witness.OREST)Shot.OREST else Shot.CAPITAL,Shot.forPage(1,10,c))
            assertEquals(Shot.TWINS,Shot.forPage(3,6,c))
            assertEquals(Shot.KNOTS,Shot.forPage(3,8,c))
        }
        assertEquals(Shot.values().toSet(),seen)
    }
}

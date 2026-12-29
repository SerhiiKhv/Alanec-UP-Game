package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class RewardPresentationTest {
    private val initial=RewardBalance(60,100,7,12,1)

    @Test fun summaryUsesFinalBalancesIncludingDailyAndLevelBonuses(){
        val result=initial.copy(xp=105,gold=155,will=27,level=2)
        val shown=requireNotNull(initial.changeTo(result))
        assertEquals(listOf(45,55,0,15),listOf(shown.xp,shown.gold,shown.shards,shown.will))
        assertTrue(shown.leveled)
        assertEquals(1,shown.previousLevel)
        assertEquals(2,shown.currentLevel)
    }

    @Test fun noRewardForRepeatOrUndo(){
        val completed=initial.copy(xp=80,gold=112,will=17)
        assertNull(completed.changeTo(completed))
        assertNull(completed.changeTo(initial))
        val first=requireNotNull(initial.changeTo(completed))
        val repeated=requireNotNull(initial.changeTo(completed))
        assertNotSame(first,repeated)
        assertEquals(20,repeated.xp)
        assertFalse(repeated.leveled)
    }

    @Test fun cappedCurrencyAndOutstandingWillAreNotAdvertised(){
        val start=initial.copy(shards=Int.MAX_VALUE,will=Will(net=-7).balance)
        val end=start.copy(xp=85,will=Will(net=-2).balance)
        val receipt=requireNotNull(start.changeTo(end))
        assertEquals(0,receipt.shards)
        assertEquals(0,receipt.will)
        assertEquals(25,receipt.xp)
        assertNull(end.changeTo(end.copy(level=1)))
    }

    @Test fun battleLevelUsesTheRecordedXpAndDoesNotSettleTheFightAgain(){
        val fight=BattleResult(won=true,training=false,xp=20,gold=4)
        assertEquals(1,fight.previousCombatLevel(80))
        assertEquals(2,fight.previousCombatLevel(185))
        assertNull(fight.previousCombatLevel(79))
        assertNull(fight.previousCombatLevel(100))
        assertNull(fight.previousCombatLevel(10))
        assertNull(fight.copy(won=false).previousCombatLevel(80))
        assertNull(fight.copy(training=true).previousCombatLevel(80))
        assertNull(fight.copy(xp=0).previousCombatLevel(80))
        assertEquals(1,fight.previousCombatLevel(80))
    }
}

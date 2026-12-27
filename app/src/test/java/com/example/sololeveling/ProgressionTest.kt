package com.example.sololeveling

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionTest {
    @Test
    fun originalLevelCurveAndRankGatesArePreserved() {
        for (level in 1..120) {
            val oldCurve = 97 * (level - 1) + 3 * (level - 1) * level / 2
            val p = RealLifeProgress(xp = oldCurve, examIndex = 5)
            assertEquals(oldCurve.toLong(), RealLifeProgress.cumulativeXp(level))
            assertEquals(level, p.rawLevel)
            assertEquals(level, p.level)
            assertEquals(97 + 3 * level, p.xpNeed)
            assertEquals(0, p.xpInLevel)
        }

        val atD = RealLifeProgress(xp = RealLifeProgress.cumulativeXp(16).toInt(), examIndex = 0)
        assertEquals(15, atD.level)
        assertEquals("E", atD.rank)
        assertTrue(atD.examAvailable)
        assertEquals(atD.xpNeed, atD.xpInLevel)
        val passed = atD.passRankExam()
        assertEquals(16, passed.level)
        assertEquals("D", passed.rank)
        assertEquals(atD.xp, passed.xp)
        assertFalse(passed.examAvailable)
    }

    @Test
    fun gearDoesNotChangeRealExperienceButChangesBattleExperience() {
        val mythic = (0..6).map { slot -> Item(slot + 1, slot, 4, 100, upg = 5, eq = true) }
        val powerful = computeBonuses(mythic, 30)
        val empty = computeBonuses(emptyList(), 30)
        assertTrue(powerful.combat.attack > empty.combat.attack)
        assertTrue(powerful.combat.defense > 0.0)
        assertTrue(powerful.combat.mana > 0.0)
        assertEquals(0.30, powerful.combatXpBonus(true), 0.0001)

        val real = RealLifeProgress(xp = 1000, strength = 8, endurance = 7, intellect = 6, discipline = 5, examIndex = 0)
        val realReward = RealActivityReward(RealLifeProgress.xpForActivity(20, 1), RealStat.STR)
        val withoutGear = real.earn(realReward)
        val withGear = real.earn(realReward)
        assertEquals(withoutGear, withGear)
        assertEquals(1020, withGear.xp)
        assertEquals(9, withGear.strength)

        val battle = CombatProgress().earnBattleXp(100, powerful, true)
        assertEquals(130, battle.xp)
        assertEquals(100, CombatProgress().earnBattleXp(100, empty, true).xp)
        assertEquals(1000, real.xp)
        assertEquals(8, real.strength)
    }

    @Test
    fun realRewardDifficultyIsPreservedAndUndoUsesExactAward() {
        assertEquals(16, RealLifeProgress.xpForActivity(20, 0))
        assertEquals(20, RealLifeProgress.xpForActivity(20, 1))
        assertEquals(24, RealLifeProgress.xpForActivity(20, 2))
        assertEquals(15, RealLifeProgress.xpForActivity(15, 1))
        val real = RealLifeProgress(xp = 500, strength = 10, endurance = 8, intellect = 4, discipline = 3, examIndex = 0)
        val reward = RealActivityReward(26, RealStat.STR) // exact saved legacy award
        val after = real.earn(reward)
        assertEquals(526, after.xp)
        assertEquals(11, after.strength)
        assertEquals(real, after.reverse(reward))
    }

    @Test
    fun weeklyCompletionNoLongerCreatesUnrelatedRealStats() {
        val before = RealLifeProgress(xp = 1000, strength = 10, endurance = 10, intellect = 10, discipline = 10, examIndex = 0)
        // A weekly challenge with endurance and two language tasks, no strength task.
        val tasksDone = before.earn(RealActivityReward(30, RealStat.END))
            .earn(RealActivityReward(30, RealStat.INT))
            .earn(RealActivityReward(30, RealStat.INT))
        val win = RealChallengeGrant.newGrant
        val after = tasksDone.earn(RealActivityReward(win.xp))
        assertEquals(1240, after.xp)
        assertEquals(10, after.strength)
        assertEquals(11, after.endurance)
        assertEquals(12, after.intellect)
        assertEquals(10, after.discipline)
        val saved = mapOf(RealChallengeGrant.KEY to Pair(150, 150))
        assertEquals(tasksDone, RealChallengeGrant.fromSaved(saved).reverseFrom(after))
    }

    @Test
    fun undoOfOldWeeklyCompletionReversesOriginalAllStatBonus() {
        val old = RealLifeProgress(xp = 1150, strength = 12, endurance = 13, intellect = 14, discipline = 15, examIndex = 0)
        val oldSaved = mapOf(RealChallengeGrant.LEGACY_KEY to Pair(150, 150))
        val original = RealChallengeGrant.fromSaved(oldSaved).reverseFrom(old)
        assertEquals(RealLifeProgress(xp = 1000, strength = 10, endurance = 11, intellect = 12, discipline = 13, examIndex = 0), original)
        assertTrue(RealChallengeGrant.fromSaved(oldSaved).legacyAllStatBonus)
    }

    @Test
    fun existingRankExamMigrationAndMaxXpAreSafe() {
        val xp = RealLifeProgress.cumulativeXp(70).toInt()
        val old = RealLifeProgress(xp = xp, strength = 40, endurance = 30, intellect = 20, discipline = 10)
        val migrated = old.initializeLegacyExam()
        assertEquals(xp, migrated.xp)
        assertEquals(40, migrated.strength)
        assertEquals("A", migrated.rank)
        val huge = RealLifeProgress(xp = Int.MAX_VALUE, examIndex = 5)
        assertTrue(huge.rawLevel > 100)
        assertTrue(huge.xpInLevel in 0 until huge.xpNeed)
    }

    @Test
    fun itemSerializationRemainsCompatible() {
        val saved = "42:3:4:90:2:81:1"
        val item = requireNotNull(Item.dec(saved))
        assertEquals(saved, item.enc())
        assertTrue(item.statText().contains("Атака"))
        assertFalse(item.statText().contains("Сила"))
        assertFalse(item.statText().contains("Дисципліна"))
    }
}

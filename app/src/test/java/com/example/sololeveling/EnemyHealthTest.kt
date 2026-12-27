package com.example.sololeveling

import kotlin.math.roundToInt
import org.junit.Assert.*
import org.junit.Test

class EnemyHealthTest {
    private fun rift(type: RiftType, level: Int, seed: Long = 42L) =
        Rift("test", type, level, 0L, RIFT_LIFETIME, seed)

    @Test fun levelFourEliteDoesNotCopyPlayerStats() {
        val elite = rift(RiftType.ELITE, 5)
        val hero = HeroSource(4, 0, 0, 0, 0, CombatAttributes(defense = 4.0), 1, "E")
        val normal = BattleEngine.start(elite, hero, CombatBuild())
        val weak = BattleEngine.start(elite, hero.copy(gear = CombatAttributes()), CombatBuild())
        val strong = BattleEngine.start(elite, hero.copy(endurance = 90, combatLevel = 42), CombatBuild())
        assertEquals(292, normal.hero.maxHp)
        assertEquals(252, weak.hero.maxHp)
        assertTrue(strong.hero.maxHp > normal.hero.maxHp)
        assertEquals(normal.foes.map { it.maxHp }, weak.foes.map { it.maxHp })
        assertEquals(normal.foes.map { it.maxHp }, strong.foes.map { it.maxHp })
        val byRole = (1L..100L).map { BattleEngine.enemies(elite.copy(seed = it), 1).single() }
            .associate { it.role to it.maxHp }
        assertEquals(mapOf(EnemyRole.ASSASSIN to 380, EnemyRole.BERSERK to 453, EnemyRole.TANK to 526), byRole)
    }

    @Test fun tiersUseSpawnLevelAndAccountForTheLevelCap() {
        for (level in 1..100) {
            val expected = expectedHeroHp(rift(RiftType.NORMAL, level))
            for (type in listOf(RiftType.DUNGEON, RiftType.RARE, RiftType.TRAINING, RiftType.WORLD))
                assertEquals(expected, expectedHeroHp(rift(type, level)))
            for (type in listOf(RiftType.BOSS, RiftType.ANOMALY, RiftType.ELITE)) {
                val ref = if (level == 99) expectedHeroHp(rift(RiftType.NORMAL, 100)) else expected
                assertEquals(ref, expectedHeroHp(rift(type, (level + 1).coerceAtMost(100))))
            }
        }
        assertEquals(356, expectedHeroHp(rift(RiftType.ELITE, 10)))
        assertEquals(414, expectedHeroHp(rift(RiftType.ELITE, 11)))
    }

    @Test fun dungeonBudgetIsPerWaveAndRoundingPreservesTotals() {
        for (level in listOf(1, 4, 15, 45, 100)) for (seed in 1L..100L) {
            val r = rift(RiftType.DUNGEON, level, seed)
            val first = BattleEngine.enemies(r, 1)
            val second = BattleEngine.enemies(r, 2)
            assertTrue(first.all { it.maxHp > 0 && it.hp == it.maxHp })
            assertEquals((expectedHeroHp(r) * 1.30).roundToInt(), first.sumOf { it.hp })
            assertEquals((expectedHeroHp(r) * 1.50).roundToInt(), second.sumOf { it.hp })
            assertTrue(second.first().hp > second.last().hp)
        }
    }

    @Test fun bossDoesNotLoseHealthWhenAccompanied() {
        for ((type, ratio) in mapOf(RiftType.BOSS to 2.8, RiftType.WORLD to 4.6, RiftType.ANOMALY to 6.1)) {
            for (level in listOf(4, 14, 15, 100)) {
                val r = rift(type, level)
                val units = BattleEngine.enemies(r, 1)
                assertEquals(if (level >= 15 && type != RiftType.WORLD) 2 else 1, units.size)
                assertEquals((expectedHeroHp(r) * ratio).roundToInt(), units.first().maxHp)
            }
        }
    }
}

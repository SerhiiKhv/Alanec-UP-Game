package com.example.sololeveling

import kotlin.math.roundToInt

/** Equipment attributes and future battle-trained attributes are NOT real-life stats. */
enum class CombatStat(val label: String) {
    ATK("Атака"), DEF("Захист"), MP("Мана"), LCK("Удача")
}

data class CombatAttributes(
    val attack: Double = 0.0,
    val defense: Double = 0.0,
    val mana: Double = 0.0,
    val luck: Double = 0.0
) {
    fun add(stat: CombatStat, points: Double): CombatAttributes = when (stat) {
        CombatStat.ATK -> copy(attack = attack + points)
        CombatStat.DEF -> copy(defense = defense + points)
        CombatStat.MP -> copy(mana = mana + points)
        CombatStat.LCK -> copy(luck = luck + points)
    }
}

/**
 * Independent battle progression. Only verified combat victories should call
 * earnBattleXp. No ordinary quest, weekly real-life challenge or shop action awards it.
 * Does not reference RealLifeProgress or have access to its state.
 */
internal data class CombatProgress(val xp: Int = 0) {
    // Cumulative cost: 80 + 20 * (level - 1) per level, combat-only.
    val level: Int get() {
        var lo = 1
        var hi = 20000
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (threshold(mid) <= xp.toLong()) lo = mid else hi = mid - 1
        }
        return lo
    }
    val xpNeed get() = 80 + 20 * (level - 1)
    val xpInLevel get() = (xp.toLong() - threshold(level)).toInt().coerceAtLeast(0)
    private fun threshold(l: Int): Long = 80L * (l-1) + 10L * (l-1) * (l-2)

    fun earnBattleXp(baseXp: Int, bonuses: Bonuses, isBoss: Boolean): CombatProgress {
        val reward = (baseXp.coerceAtLeast(0) * (1.0 + bonuses.combatXpBonus(isBoss))).roundToInt()
        return copy(xp = (xp.toLong() + reward).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt())
    }
}

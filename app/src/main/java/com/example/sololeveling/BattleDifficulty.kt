package com.example.sololeveling

import kotlin.math.min

/** Fixed rift difficulty; enemy stats never scale down to an unequipped hero. */
internal data class RiftDifficulty(
    val atk: Double, val armor: Double, val gearTarget: Double, val nakedDamage: Double
) {
    companion object {
        fun of(type: RiftType): RiftDifficulty = when(type) {
            RiftType.TRAINING, RiftType.NORMAL, RiftType.INVASION -> RiftDifficulty(1.0,1.0,0.0,1.0)
            RiftType.RARE -> RiftDifficulty(1.22,1.20,.70,.50)
            RiftType.ELITE -> RiftDifficulty(1.78,1.32,.75,.13)
            RiftType.BOSS -> RiftDifficulty(1.63,1.40,1.00,.17)
            RiftType.WORLD -> RiftDifficulty(1.83,1.55,1.20,.13)
            RiftType.ANOMALY -> RiftDifficulty(1.93,1.75,1.35,.10)
            RiftType.DUNGEON -> RiftDifficulty(1.25,1.15,.85,.33)
        }
    }
}

private fun referenceTier(level: Int) = GearInfo.minLevel.indexOfLast { level>=it }.coerceAtLeast(0)

internal fun expectedHeroHp(rift: Rift): Int {
    val level = EncounterHealth.referenceLevel(rift.type, rift.level)
    val tier = referenceTier(level)
    val defense = 2 * GearInfo.mainVal[tier] + GearInfo.secVal[tier]
    return EncounterHealth.referenceHp(level, RealLifeProgress.cumulativeXp(level), defense)
}

/**
 * Recommended effective equipment stats, not a hard admission requirement.
 * Broken/unequipped gear already contributes zero in computeBonuses().
 * Mana gear can serve as offense for casters; both offense and protection matter.
 */
internal data class RiftPreparation(val target: Double,val offense: Double,val protection: Double,val ratio: Double,val damageFactor: Double) {
    val ready get() = ratio>=.999
}
internal fun riftPreparation(rift: Rift, gear: CombatAttributes): RiftPreparation {
    val d=RiftDifficulty.of(rift.type)
    val tier=referenceTier(EncounterHealth.referenceLevel(rift.type, rift.level))
    val target=GearInfo.mainVal[tier]*2*d.gearTarget
    val offense=maxOf(gear.attack,gear.mana*.75).coerceAtLeast(0.0)
    val protection=gear.defense.coerceAtLeast(0.0)
    val ratio=if(target==0.0) 1.0 else min(offense/target,protection/target).coerceIn(0.0,1.0)
    return RiftPreparation(target,offense,protection,ratio,d.nakedDamage+(1-d.nakedDamage)*ratio)
}

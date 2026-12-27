package com.example.sololeveling

/** Additional class talent, calculated once when a fight starts. Values share
 * the same additive calculation and caps as the existing passive skills. */
internal data class SetTalent(val title: String, val effect: Passive, val step: Double) {
    fun amount(count: Int) = step * when {
        count >= 7 -> 3
        count >= 5 -> 2
        count >= 3 -> 1
        else -> 0
    }
    fun description(count: Int): String {
        val unit = if (effect in listOf(Passive.DODGE,Passive.CRIT,Passive.RESIST,Passive.CRIT_DAMAGE))
            pct(amount(count)).removeSuffix("%") + " в. п." else pct(amount(count))
        return "${effect.label} +$unit"
    }
}

internal fun setTalent(family: Int) = when (GearCatalog.BRANCH_KEYS[family-2]) {
    "WARRIOR" -> SetTalent("Сталева міць",Passive.PHYSICAL,.015)
    "MAGE" -> SetTalent("Потік аркани",Passive.MAGIC,.015)
    "ASSASSIN" -> SetTalent("Точний удар",Passive.CRIT,.010)
    "GUARD" -> SetTalent("Жива фортеця",Passive.DEFENSE,.020)
    "HEALER" -> SetTalent("Джерело світла",Passive.MP,.025)
    "TACTIC" -> SetTalent("Маневр",Passive.DODGE,.008)
    "SPELLBLADE" -> SetTalent("Рунне лезо",Passive.CRIT_DAMAGE,.030)
    "SHADOW" -> SetTalent("Завіса",Passive.DODGE,.010)
    "PALADIN" -> SetTalent("Священна клятва",Passive.HP,.020)
    "ALCHEMIST" -> SetTalent("Антидот",Passive.RESIST,.020)
    "BERSERKER" -> SetTalent("Лють",Passive.CRIT_DAMAGE,.040)
    "TIME" -> SetTalent("Випередження",Passive.SPEED,.015)
    "ABYSS" -> SetTalent("Голос пітьми",Passive.MAGIC,.018)
    else -> error("Unknown class set")
}

internal fun CombatBuild.trained(family: Int): Boolean =
    learned.any { (id,lv) -> lv > 0 && SkillBook.byId[id]?.branch?.name == GearCatalog.BRANCH_KEYS[family-2] }

internal fun activeSetCounts(items: List<Item>): Map<Int, Int> =
    items.filter { it.eq && !it.broken && it.family >= 2 }
        .groupBy { it.family }.mapValues { (_,pieces) -> pieces.distinctBy { it.slot }.size }

internal fun combatSetTalents(items: List<Item>, build: CombatBuild): Map<Passive, Double> {
    val result = mutableMapOf<Passive, Double>()
    for ((family,count) in activeSetCounts(items)) {
        if (count < 3 || !build.trained(family)) continue
        val t = setTalent(family)
        result[t.effect] = (result[t.effect] ?: 0.0) + t.amount(count)
    }
    return result
}

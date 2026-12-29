package com.example.sololeveling

/** A receipt is transient. It observes amounts already credited, including bonuses and caps. */
internal data class RewardBalance(val xp:Int,val gold:Int,val shards:Int,val will:Int,val level:Int) {
    fun changeTo(after:RewardBalance):RewardReceipt? {
        val gain=RewardReceipt(
            (after.xp-xp).coerceAtLeast(0),(after.gold-gold).coerceAtLeast(0),
            (after.shards-shards).coerceAtLeast(0),(after.will-will).coerceAtLeast(0),
            level,after.level)
        return gain.takeIf { it.xp>0 || it.gold>0 || it.shards>0 || it.will>0 || it.leveled }
    }
}

// Reference identity lets a second identical reward restart its own display timer.
internal class RewardReceipt(val xp:Int,val gold:Int,val shards:Int,val will:Int,
                             val previousLevel:Int,val currentLevel:Int) {
    val leveled get()=currentLevel>previousLevel
}

internal enum class Award(val title:String) {
    LOOT("Здобич"), DAY("Ідеальний день"), WEEK("Боса подолано"),
    GOAL("Особисте досягнення"), JOURNEY("Експедицію завершено"),
    CONTRACT("Контракт виконано"), EQUIPMENT("Спорядження"), DISCOVERY("Відкриття")
}

internal fun BattleResult.previousCombatLevel(totalXp:Int):Int? {
    if(!won || training || xp<=0 || xp>totalXp)return null
    val before=CombatProgress(totalXp-xp).level
    return before.takeIf { it<CombatProgress(totalXp).level }
}

package com.example.sololeveling

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

fun pct(v: Double): String {
    val x = (v * 1000).roundToInt() / 10.0
    return (if (x == Math.floor(x)) x.toInt().toString() else x.toString()) + "%"
}

fun f1(v: Double): String = ((v * 10).roundToInt() / 10.0).toString()

object GearInfo {
    val tierNames = listOf("Звичайний", "Рідкісний", "Епічний", "Легендарний", "Міфічний")
    val setNames = listOf("Новачок", "Мисливець", "Страж", "Тінь-Монарх", "Монарх")
    val slotNames = listOf("Зброя", "Шолом", "Броня", "Рукавиці", "Взуття", "Кільце", "Амулет", "Штани")
    val slotMain = listOf(CombatStat.ATK, CombatStat.MP, CombatStat.DEF, CombatStat.ATK, CombatStat.DEF, CombatStat.LCK, CombatStat.MP, CombatStat.DEF)
    val slotSec = listOf(CombatStat.DEF, CombatStat.LCK, CombatStat.ATK, CombatStat.LCK, CombatStat.MP, CombatStat.MP, CombatStat.LCK, CombatStat.MP)
    val mainVal = doubleArrayOf(2.0, 4.0, 7.0, 11.0, 16.0)
    val secVal = doubleArrayOf(0.0, 1.0, 2.0, 4.0, 6.0)
    val price = intArrayOf(200, 900, 4000, 14000, 30000)
    val shardVal = intArrayOf(1, 4, 15, 50, 150)
    val minLevel = intArrayOf(0, 10, 25, 45, 70)

    val names = arrayOf(
        arrayOf("Кинджал новачка", "Каптур новачка", "Шкіряний жилет", "Рукавиці новачка", "Чоботи новачка", "Залізне кільце", "Кулон новачка", "Штани новачка"),
        arrayOf("Кинджал мисливця", "Шолом мисливця", "Нагрудник мисливця", "Рукавиці мисливця", "Чоботи мисливця", "Перстень мисливця", "Амулет мисливця", "Штани мисливця"),
        arrayOf("Клинок Стража", "Шолом Стража", "Обладунок Стража", "Рукавиці Стража", "Наголінники Стража", "Перстень Стража", "Амулет Стража", "Поножі Стража"),
        arrayOf("Клинок Тіні-Монарха", "Корона Тіні", "Броня Тіні", "Кігті Тіні", "Чоботи Тіні", "Перстень Тіні", "Амулет Тіні", "Штани Тіні"),
        arrayOf("Клинок Монарха", "Корона Монарха", "Обладунок Монарха", "Рукавиці Монарха", "Чоботи Монарха", "Перстень Монарха", "Амулет Монарха", "Поножі Монарха")
    )

    val passiveNames = listOf(
        "Мисливець на босів", "Золотий слід", "Загартування", "Критичний день",
        "Торговець", "Удача монарха", "Полум'я серії", "Міцні шви"
    )

    // [slot][tier - 2]
    val passiveVals = arrayOf(
        doubleArrayOf(0.10, 0.15, 0.25),
        doubleArrayOf(0.05, 0.08, 0.12),
        doubleArrayOf(0.25, 0.40, 0.60),
        doubleArrayOf(0.10, 0.15, 0.25),
        doubleArrayOf(0.03, 0.05, 0.08),
        doubleArrayOf(0.04, 0.07, 0.10),
        doubleArrayOf(0.005, 0.008, 0.012),
        doubleArrayOf(0.03, 0.05, 0.08)
    )
    val flameCap = doubleArrayOf(0.05, 0.08, 0.12)

    val upgGold = doubleArrayOf(0.10, 0.15, 0.20, 0.30, 0.45)
    val upgShards = doubleArrayOf(1.0, 1.5, 2.0, 3.0, 4.0)
}

data class Item(
    val id: Int,
    val slot: Int,
    val tier: Int,
    val quality: Int,
    val upg: Int = 0,
    val dur: Int = 100,
    val eq: Boolean = false,
    val variant: Int = 0
) {
    val family: Int get() = GearCatalog.family(variant)
    val name: String get() = if (family == GearCatalog.LEGACY) GearInfo.names[tier][slot] else GearCatalog.name(variant,tier,slot)
    val familyLabel: String get() = if (family == GearCatalog.LEGACY) "Комплект «${GearInfo.setNames[tier]}»" else if (family == GearCatalog.UNIVERSAL) "Універсальний комплект «${GearCatalog.universalName(variant)}»" else "${GearCatalog.familyName(family)} · комплект «${GearCatalog.setName(family)}»"
    val mainStat: CombatStat get() = CombatStat.values()[GearCatalog.primary(variant,slot)]
    val secStat: CombatStat get() = CombatStat.values()[GearCatalog.secondary(variant,slot)]
    val mult: Double get() = quality / 100.0 * (1.0 + 0.08 * upg)
    val main: Double get() = GearInfo.mainVal[tier] * GearCatalog.mainFactor(variant,slot) * mult
    val sec: Double get() = GearInfo.secVal[tier] * GearCatalog.secondaryFactor(variant) * mult
    val broken: Boolean get() = tier >= 1 && dur <= 0

    fun enc(): String = "$id:$slot:$tier:$quality:$upg:$dur:${if (eq) 1 else 0}" + if (variant == 0) "" else ":$variant"

    fun statText(): String {
        val m = mainStat.label
        val s = secStat.label
        return if (sec > 0.0) "$m +${f1(main)}  •  $s +${f1(sec)}" else "$m +${f1(main)}"
    }

    fun passiveBody(): String? {
        if (tier < 2) return null
        val k = tier - 2
        val v = GearInfo.passiveVals[slot][k]
        return when (slot) {
            0 -> "+${pct(v)} золота за реальні випробування; +${pct(v)} бойового XP за ігрових босів"
            1 -> "+${pct(v)} золота"
            2,7 -> "−${pct(v)} втрати міцності"
            3 -> "${pct(v)} шанс подвоїти золото ідеального дня"
            4 -> "−${pct(v)} ціни в магазині"
            5 -> "+${pct(v)} удачі"
            else -> "+${pct(v)} бойового XP за кожен день серії (до ${pct(GearInfo.flameCap[k])})"
        }
    }

    fun passiveText(): String? {
        val body = passiveBody() ?: return null
        val cond = when (tier) {
            3 -> " (потрібна серія 3+ дн.)"
            4 -> " (потрібна серія 7+ дн.)"
            else -> ""
        }
        return "${GearInfo.passiveNames[slot]}: $body$cond"
    }

    companion object {
        fun dec(s: String): Item? {
            val p = s.split(":")
            if (p.size < 7) return null
            return try {
                Item(p[0].toInt(), p[1].toInt(), p[2].toInt(), p[3].toInt(), p[4].toInt(), p[5].toInt(), p[6] == "1", (p.getOrNull(7)?.toIntOrNull() ?: 0).coerceIn(0,GearCatalog.MAX_VARIANT))
            } catch (e: Exception) {
                null
            }
        }
    }
}

data class GearData(
    val gold: Int = 0,
    val shards: Int = 0,
    val items: List<Item> = emptyList(),
    val nextId: Int = 1,
    val chests: List<Int> = listOf(0, 0, 0, 0, 0), // common, rare, boss, epic, monarch
    val pityE: Int = 0,
    val pityL: Int = 0,
    val pityM: Int = 0,
    val qMark: Int = 0,
    val levelMark: Int = 0,
    val rankMark: Int = 0,
    val weekPerfect: Int = 0,
    val perfWeekChest: String = "",
    val bossChestWeek: String = "",
    val dailyDay: String = "",
    val streakKey: String = "",
    val shopBought: Set<String> = emptySet(),
    val buyWeek: String = "",
    val buyCount: Int = 0,
    val inited: Boolean = false
) {
    fun encode(): String = listOf(
        gold.toString(), shards.toString(), nextId.toString(), chests.joinToString(","),
        pityE.toString(), pityL.toString(), pityM.toString(), qMark.toString(),
        levelMark.toString(), rankMark.toString(), weekPerfect.toString(),
        perfWeekChest, bossChestWeek, dailyDay, streakKey,
        shopBought.joinToString(","), buyWeek, buyCount.toString(),
        if (inited) "1" else "0",
        items.joinToString(";") { it.enc() }
    ).joinToString("|")

    companion object {
        fun decode(s: String): GearData {
            val p = s.split("|")
            if (p.size < 20) return GearData()
            return try {
                val ch = p[3].split(",").map { it.toInt() }
                GearData(
                    gold = p[0].toInt(),
                    shards = p[1].toInt(),
                    nextId = p[2].toInt(),
                    chests = if (ch.size == 5) ch else listOf(0, 0, 0, 0, 0),
                    pityE = p[4].toInt(),
                    pityL = p[5].toInt(),
                    pityM = p[6].toInt(),
                    qMark = p[7].toInt(),
                    levelMark = p[8].toInt(),
                    rankMark = p[9].toInt(),
                    weekPerfect = p[10].toInt(),
                    perfWeekChest = p[11],
                    bossChestWeek = p[12],
                    dailyDay = p[13],
                    streakKey = p[14],
                    shopBought = p[15].split(",").filter { it.isNotEmpty() }.toSet(),
                    buyWeek = p[16],
                    buyCount = p[17].toInt(),
                    inited = p[18] == "1",
                    items = p[19].split(";").filter { it.isNotEmpty() }.mapNotNull { Item.dec(it) }
                )
            } catch (e: Exception) {
                GearData()
            }
        }
    }
}

data class Bonuses(
    val combat: CombatAttributes = CombatAttributes(),
    val combatXpGlobal: Double = 0.0,
    val combatXpBoss: Double = 0.0,
    val gold: Double = 0.0,
    val luck: Double = 0.0,
    val challengeGoldBonus: Double = 0.0,
    val crit: Double = 0.0,
    val discount: Double = 0.0,
    val durRed: Double = 0.0,
    val weeklyCommon: Boolean = false,
    val bossExtraRare: Boolean = false,
    val weeklyRareIfPerfect5: Boolean = false,
    val perfGoldBonus: Boolean = false,
    val weeklyEpic: Boolean = false,
    val lines: List<String> = emptyList()
) {
    // Applied exclusively by CombatProgress, never by real-life rewards.
    fun combatXpBonus(isBoss: Boolean): Double =
        (combatXpGlobal + (if (isBoss) combatXpBoss else 0.0)).coerceIn(0.0, 0.30)
}

fun computeBonuses(items: List<Item>, streak: Int): Bonuses {
    val act = items.filter { it.eq && !it.broken }
    var combat = CombatAttributes()
    for (itm in act) {
        combat = combat.add(itm.mainStat, itm.main)
        combat = combat.add(itm.secStat, itm.sec)
    }
    val lines = mutableListOf<String>()
    // One set per variant, including items acquired before the wardrobe update.
    // Only its own equipment contributions scale. Apply before deriving gold from luck.
    for ((v,pieces) in act.filter { it.family==GearCatalog.UNIVERSAL }.distinctBy { it.slot }.groupBy { it.variant }) {
        val count=pieces.size
        val bonus=GearCatalog.universalBonus(v,count)
        if (bonus>0) for (piece in pieces) {
            combat=combat.add(piece.mainStat,piece.main*bonus).add(piece.secStat,piece.sec*bonus)
        }
        lines.add("Комплект «${GearCatalog.universalName(v)}» $count/8 · " +
            if (bonus>0) "+${pct(bonus)} до характеристик його речей" else "бонус із 3 предметів")
    }
    // Preserve the old gold and loot bonus balance; luck is now a game-only attribute.
    var gold = combat.luck * 0.005
    var luck = combat.luck * 0.0025
    var combatXp = 0.0
    var bossBonus = 0.0
    var crit = 0.0
    var disc = 0.0
    var dur = 0.0

    for (itm in act) {
        if (itm.tier < 2) continue
        val k = itm.tier - 2
        val v = GearInfo.passiveVals[itm.slot][k]
        val name = GearInfo.passiveNames[itm.slot]
        val on = itm.tier == 2 || (itm.tier == 3 && streak >= 3) || (itm.tier == 4 && streak >= 7)
        if (!on) {
            lines.add("Пасив «$name» спить: потрібна серія ${if (itm.tier == 3) 3 else 7}+ дн.")
            continue
        }
        when (itm.slot) {
            0 -> { bossBonus += v }
            1 -> { gold += v }
            2,7 -> { dur += v }
            3 -> { crit += v }
            4 -> { disc += v }
            5 -> { luck += v }
            else -> { combatXp += min(GearInfo.flameCap[k], v * streak) }
        }
        lines.add("$name: ${itm.passiveBody() ?: ""}")
    }

    val cnt = IntArray(5)
    for (itm in act) if (itm.family == GearCatalog.LEGACY) cnt[itm.tier]++
    val setGold = doubleArrayOf(0.02, 0.03, 0.04, 0.05, 0.06)
    val setCombatXp = doubleArrayOf(0.02, 0.03, 0.04, 0.05, 0.06)
    var weeklyCommon = false
    var bossExtraRare = false
    var weeklyRare5 = false
    var perfGoldBonus = false
    var weeklyEpic = false
    for (t in 0..4) {
        val c = cnt[t]
        if (c == 0) continue
        val parts = mutableListOf<String>()
        if (c >= 3) {
            gold += setGold[t]
            parts.add("3 шт.: +${pct(setGold[t])} золота" + (if (t == 3) " і +5% удачі" else ""))
            if (t == 3) luck += 0.05
        }
        if (c >= 5) {
            combatXp += setCombatXp[t]
            parts.add("5 шт.: +${pct(setCombatXp[t])} бойового XP")
        }
        if (c >= 7) {
            when (t) {
                0 -> { weeklyCommon = true; parts.add("7 шт.: щотижня додатковий матеріал") }
                1 -> { bossExtraRare = true; parts.add("7 шт.: матеріали й уламок за випробування тижня") }
                2 -> { weeklyRare5 = true; parts.add("7 шт.: матеріали й уламок за 5 ідеальних днів") }
                3 -> { perfGoldBonus = true; parts.add("7 шт.: ідеальний день дає +50% золота дня") }
                else -> { combatXp += 0.10; weeklyEpic = true; parts.add("7 шт.: +10% бойового XP і щотижня артефакт і матеріали") }
            }
        }
        lines.add("Сет «${GearInfo.setNames[t]}» $c/8" + (if (parts.isEmpty()) "" else ": " + parts.joinToString("; ")))
    }

    // Class sets count by family across rarities; universal sets are handled separately.
    // The bonus scales only the two matching stats contributed by those pieces, not the hero or other gear.
    for ((family,pieces) in act.filter { it.family >= 2 }.groupBy { it.family }) {
        val count = pieces.map { it.slot }.distinct().size
        val bonus = GearCatalog.setBonus(count)
        val focus = (0..1).map { CombatStat.values()[GearCatalog.classFocus(family,it)] }.distinct()
        if (bonus > 0) {
            for (stat in focus) {
                val points = pieces.sumOf { (if (it.mainStat == stat) it.main else 0.0) + (if (it.secStat == stat) it.sec else 0.0) }
                combat = combat.add(stat, points * bonus)
            }
        }
        lines.add("Комплект «${GearCatalog.setName(family)}» $count/8 · " +
            if (bonus > 0) "+${pct(bonus)} до ${focus.joinToString(" / ") { it.label.lowercase() }} цього комплекту" else "бонус із 3 предметів")
    }
    return Bonuses(
        combat = combat, combatXpGlobal = combatXp, combatXpBoss = bossBonus,
        gold = min(0.40, gold), luck = min(0.20, luck), challengeGoldBonus = bossBonus, crit = min(0.5, crit),
        discount = min(0.15, disc), durRed = min(0.9, dur),
        weeklyCommon = weeklyCommon, bossExtraRare = bossExtraRare,
        weeklyRareIfPerfect5 = weeklyRare5, perfGoldBonus = perfGoldBonus, weeklyEpic = weeklyEpic,
        lines = lines
    )
}

class Res(val g: GearData, val msg: String? = null, val item: Item? = null)

data class Offer(val key: String, val tier: Int, val slot: Int, val price: Int, val minLevel: Int, val variant: Int = 0, val vendor: Int = 0) {
    val preview: Item get() = Item(0,slot,tier,100,variant=variant)
    val name: String get() = preview.name
}

fun levelGold(level: Int): Int = when {
    level <= 15 -> 10
    level <= 24 -> 15
    level <= 44 -> 20
    level <= 69 -> 25
    level <= 99 -> 30
    else -> 40
}

fun shopOffers(epochDay: Long, weekId: Int, daily: IntArray, weekly: IntArray): List<Offer> =
    MarketStock.stock(epochDay,weekId,daily,weekly).map { lot ->
        Offer(lot.key, lot.tier, lot.slot, GearInfo.price[lot.tier],
            GearInfo.minLevel[lot.tier], lot.variant, lot.vendor)
    }

fun offerPrice(o: Offer, discount: Double): Int = (o.price * (1.0 - discount)).roundToInt()

fun pruneShop(g: GearData, epochDay: Long, weekId: Int): GearData {
    val keep = g.shopBought.filter {
        MarketStock.current(it,epochDay,weekId)
    }.toSet()
    return if (keep.size == g.shopBought.size) g else g.copy(shopBought = keep)
}

fun buyOffer(g: GearData, o: Offer, discount: Double, level: Int): Res {
    val required=max(o.minLevel,GearInfo.minLevel[o.tier])
    if (level < required) return Res(g, "Доступно з $required рівня")
    if (o.key in g.shopBought) return Res(g, "Уже куплено")
    val p = offerPrice(o, discount)
    if (g.gold < p) return Res(g, "Недостатньо золота")
    val item = Item(g.nextId, o.slot, o.tier, 100, variant=o.variant)
    val bought = g.shopBought + o.key
    return Res(g.copy(gold = g.gold - p, items = g.items + item, nextId = g.nextId + 1, shopBought = bought), null, item)
}

fun sellValue(it: Item): Int = if (it.tier >= 4) 0 else (GearInfo.price[it.tier] * 0.25).roundToInt()

fun shardValue(it: Item): Int = GearInfo.shardVal[it.tier]

fun sellItem(g: GearData, id: Int): Res {
    val it = g.items.firstOrNull { x -> x.id == id } ?: return Res(g, "Предмет не знайдено")
    if (it.eq) return Res(g, "Спершу зніміть предмет")
    if (it.tier >= 4) return Res(g, "Міфічні предмети не продаються")
    return Res(g.copy(gold = g.gold + sellValue(it), items = g.items.filter { x -> x.id != id }))
}

fun dismantleItem(g: GearData, id: Int): Res {
    val it = g.items.firstOrNull { x -> x.id == id } ?: return Res(g, "Предмет не знайдено")
    if (it.eq) return Res(g, "Спершу зніміть предмет")
    return Res(g.copy(shards = g.shards + shardValue(it), items = g.items.filter { x -> x.id != id }))
}

fun equipItem(g: GearData, id: Int, level: Int): Res {
    val it = g.items.firstOrNull { x -> x.id == id } ?: return Res(g, "Предмет не знайдено")
    val need = GearInfo.minLevel[it.tier]
    if (level < need) return Res(g, "Потрібен ${need}-й рівень")
    return Res(g.copy(items = g.items.map { x ->
        if (x.id == id) x.copy(eq = true) else if (x.slot == it.slot && x.eq) x.copy(eq = false) else x
    }))
}

fun unequipItem(g: GearData, id: Int): Res =
    Res(g.copy(items = g.items.map { x -> if (x.id == id) x.copy(eq = false) else x }))

fun repairCost(it: Item): Int =
    if (it.tier < 1 || it.dur >= 100) 0 else (GearInfo.price[it.tier] * 0.15 * (100 - it.dur) / 100.0).roundToInt()

fun repairItem(g: GearData, id: Int): Res {
    val it = g.items.firstOrNull { x -> x.id == id } ?: return Res(g, "Предмет не знайдено")
    val c = repairCost(it)
    if (c <= 0) return Res(g, "Ремонт не потрібен")
    if (g.gold < c) return Res(g, "Недостатньо золота")
    return Res(g.copy(gold = g.gold - c, items = g.items.map { x -> if (x.id == id) x.copy(dur = 100) else x }))
}

// returns (gold, shards) for the next upgrade level, or null at max
fun upgradeCost(it: Item): Pair<Int, Int>? {
    if (it.upg >= 5) return null
    val gold = (GearInfo.price[it.tier] * GearInfo.upgGold[it.upg]).roundToInt()
    val shards = ceil(GearInfo.shardVal[it.tier] * GearInfo.upgShards[it.upg]).toInt()
    return Pair(gold, shards)
}

fun upgradeItem(g: GearData, id: Int): Res {
    val it = g.items.firstOrNull { x -> x.id == id } ?: return Res(g, "Предмет не знайдено")
    val c = upgradeCost(it) ?: return Res(g, "Максимальне покращення")
    if (g.gold < c.first) return Res(g, "Недостатньо золота")
    if (g.shards < c.second) return Res(g, "Недостатньо уламків")
    return Res(g.copy(
        gold = g.gold - c.first,
        shards = g.shards - c.second,
        items = g.items.map { x -> if (x.id == id) x.copy(upg = x.upg + 1) else x }
    ))
}

// status: 2 perfect day, 1 partial, 0 nothing done; gapDays: extra fully skipped days
fun applyDay(g: GearData, status: Int, gapDays: Int, durRed: Double): GearData {
    fun loss(base: Int): Int = (base * (1.0 - durRed)).roundToInt()
    var delta = when (status) {
        2 -> 5
        1 -> -loss(2)
        else -> -loss(12)
    }
    delta -= gapDays * loss(12)
    return g.copy(items = g.items.map {
        if (it.eq && it.tier >= 1) it.copy(dur = (it.dur + delta).coerceIn(0, 100)) else it
    })
}

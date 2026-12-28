package com.example.sololeveling

import java.util.Random
import org.json.JSONArray
import org.json.JSONObject

internal val Rift.isDepths get() = type == RiftType.DUNGEON && !vault && trial == null

internal enum class Descent(
    val title: String, val hall: String, val gate: String, val material: MaterialDrop,
    val guard: List<EnemyRole>, val keepers: List<EnemyRole>
) {
    TIDE("Підземна ріка", "Затонулий хор", "Брама припливу", MaterialDrop.ESSENCE,
        listOf(EnemyRole.FROST), listOf(EnemyRole.TANK, EnemyRole.MAGE)),
    FORGE("Забута кузня", "Терези коваля", "Зала горнів", MaterialDrop.PLATE,
        listOf(EnemyRole.GRUNT, EnemyRole.TANK), listOf(EnemyRole.EMBER, EnemyRole.BERSERK)),
    VEIL("Стежка тіней", "Три свідки", "Сліпий дозор", MaterialDrop.FANG,
        listOf(EnemyRole.ASSASSIN, EnemyRole.GRUNT), listOf(EnemyRole.ASSASSIN, EnemyRole.MAGE));

    fun puzzle(r: Rift): SealPuzzle {
        val rng = Random(r.seed xor (r.attempts * 7919L) xor (ordinal * 31337L))
        val order = (0..3).shuffled(rng)
        val (a,b,c,d) = order
        return when (this) {
            TIDE -> {
                val runes = listOf("Місяць","Хвиля","Якір","Зірка")
                SealPuzzle("Торкнися чотирьох рун у правильному порядку.",
                    listOf("«${runes[c]}» звучить одразу після «${runes[b]}».",
                        "«${runes[d]}» лунає останньою.",
                        "«${runes[a]}» звучить раніше за «${runes[b]}»."),
                    runes, order, "Почни з руни «${runes[a]}». Далі шукай пару, яка звучить поспіль.")
            }
            FORGE -> {
                // Distinct pair sums keep the answer unique even when the plates move.
                val offset = rng.nextInt(6)
                val weights = listOf(2,3,5,9).map { it + offset }.shuffled(rng)
                val total = weights[a] + weights[b]
                val counter = 2 + rng.nextInt(5)
                SealPuzzle("Поклади дві гирі на праву шальку, щоб урівноважити терези.",
                    listOf("На лівій шальці лежить злиток вагою ${total+counter} кг.",
                        "На правій уже є молот вагою $counter кг."),
                    weights.map { "$it кг" }, listOf(a,b), "Бракує $total кг. Порядок гир не має значення.", true)
            }
            VEIL -> {
                val doors = listOf("Мідь","Срібло","Золото")
                val (x,y,z) = order.filter { it < 3 }
                // x gives one true statement, y gives three, z gives two.
                SealPuzzle("Лише один свідок каже правду. За якими дверима печатка?",
                    listOf("Вартовий каже «За дверима з написом “${doors[y]}”».",
                        "Жрець каже «Точно не за дверима “${doors[x]}”».",
                        "Коваль каже «Не за дверима “${doors[z]}”».").shuffled(rng),
                    doors, listOf(x), "Підстав кожні двері в усі три свідчення. Правдивим має лишитися одне.")
            }
        }
    }
}

internal data class SealPuzzle(
    val task: String, val clues: List<String>, val options: List<String>,
    val answer: List<Int>, val hint: String, val unordered: Boolean = false
) {
    fun accepts(input: List<Int>) = if (unordered) input.sorted() == answer.sorted() else input == answer
}

internal enum class SealState { LOCKED, SOLVED, BYPASSED }
internal enum class Chamber(val title: String) {
    SPRING("Живе джерело"), FIRE("Вічне полум’я"), MINE("Срібна жила")
}

internal data class Depths(
    val path: Descent, val input: List<Int> = emptyList(),
    val seal: SealState = SealState.LOCKED, val room: Chamber? = null
) {
    fun step(wave: Int) = when {
        wave == 1 -> 1
        seal == SealState.LOCKED -> 2
        room == null -> 3
        else -> 4
    }

    fun encode() = JSONObject().put("path",path.name).put("seal",seal.name)
        .put("input",JSONArray(input)).put("room",room?.name.orEmpty())

    companion object {
        fun read(o: JSONObject): Depths? {
            if (o.isNull("depthsV1")) return null
            val data = o.getJSONObject("depthsV1")
            val input = data.getJSONArray("input")
            require(input.length() <= 4)
            return Depths(Descent.valueOf(data.getString("path")), List(input.length()) { input.getInt(it) },
                SealState.valueOf(data.getString("seal")), data.getString("room").takeIf { it.isNotEmpty() }?.let { Chamber.valueOf(it) })
        }
    }
}

internal val Fight.inChamber get() = depths != null && wave == 2 && depths.room == null

internal fun Fight.checkDepths() {
    val run = depths ?: return
    require(rift.isDepths && wave in 1..2 && status == FightStatus.ACTIVE && hero.alive)
    require(inChamber == current.isEmpty())
    if (wave == 1) require(run == Depths(run.path))
    val puzzle = run.path.puzzle(rift)
    require(run.input.distinct() == run.input && run.input.all { it in puzzle.options.indices })
    require(run.input.size <= puzzle.answer.size && (run.seal == SealState.SOLVED) == puzzle.accepts(run.input))
    if (run.seal == SealState.LOCKED) require(run.room == null)
    if (run.seal == SealState.BYPASSED) require(run.input.isEmpty())
}

internal sealed class DepthAction {
    data class Pick(val index: Int): DepthAction()
    object Reset: DepthAction()
    object Pass: DepthAction()
    data class Enter(val room: Chamber): DepthAction()
}

internal fun Fight.explore(action: DepthAction): Fight {
    val run = depths ?: return this
    if (!inChamber || status != FightStatus.ACTIVE) return this
    if (action is DepthAction.Enter) {
        if (run.seal == SealState.LOCKED) return this
        val guard = if (run.seal == SealState.SOLVED) hero.maxHp / 5 else 0
        val rest = action.room == Chamber.SPRING
        val updated = hero.copy(shield=hero.shield + guard,
            hp=if (rest) minOf(hero.maxHp, hero.hp + hero.maxHp/4) else hero.hp,
            mp=if (rest) minOf(hero.maxMp, hero.mp + hero.maxMp/4) else hero.mp)
        val charge = if (action.room == Chamber.FIRE) minOf(100,energy + 40) else energy
        val notice = action.room.title + if (guard > 0) " · Щит +$guard" else ""
        return BattleEngine.resumeDepths(copy(depths=run.copy(room=action.room), units=listOf(updated)+foes,
            energy=charge, log=(log + notice).takeLast(18)))
    }
    if (run.seal != SealState.LOCKED) return this
    val next = when (action) {
        DepthAction.Pass -> run.copy(input=emptyList(),seal=SealState.BYPASSED)
        DepthAction.Reset -> run.copy(input=emptyList())
        is DepthAction.Pick -> {
            val puzzle = run.path.puzzle(rift)
            if (action.index !in puzzle.options.indices || action.index in run.input ||
                run.input.size >= puzzle.answer.size) return this
            val input = run.input + action.index
            run.copy(input=input,seal=if (puzzle.accepts(input)) SealState.SOLVED else SealState.LOCKED)
        }
        is DepthAction.Enter -> return this
    }
    return copy(depths=next)
}

internal fun Loot.withDepthsBonus(f: Fight): Loot {
    val run = f.depths ?: return this
    if (f.status != FightStatus.WON || run.room == null || !f.rift.isDepths) return this
    return copy(materials=materials.mergeLoot(mapOf(run.path.material.name to 2)),
        shards=shards + if (run.room == Chamber.MINE) 3 else 0)
}

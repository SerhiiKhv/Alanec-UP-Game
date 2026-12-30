package com.example.sololeveling

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate
import java.time.temporal.IsoFields
import java.util.Random
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class Quest(val id: String, val title: String, val stat: String, val xp: Int)
enum class ExamResult { PASSED, FAILED }
class Tpl(val title: String, val stat: String, val base: Int)
class Boss(val name: String, val desc: String, val tasks: List<Tpl>)

// key, title ({n} = value), stat, group (muscle group or language skill), values for levels 1..5
class Ex(
    val key: String, val title: String, val stat: String, val group: String, val vals: IntArray,
    val equipment: ExerciseEquipment = ExerciseEquipment.NONE
)

val strPool = listOf(
    Ex("S0", "Goblet-присідання: {n} повторень", "STR", "LEGS", intArrayOf(20, 25, 30, 35, 40), ExerciseEquipment.KETTLEBELL),
    Ex("S2", "Жим гирі стоячи: {n} повторень на руку", "STR", "PUSH", intArrayOf(8, 10, 12, 14, 16), ExerciseEquipment.KETTLEBELL),
    Ex("S3", "Віджимання: {n} повторень", "STR", "PUSH", intArrayOf(15, 18, 22, 26, 30)),
    Ex("S4", "Тяга гирі до пояса: {n} повторень на руку", "STR", "PULL", intArrayOf(10, 12, 14, 16, 20), ExerciseEquipment.KETTLEBELL),
    Ex("S7", "Румунська тяга з гирею: {n} повторень", "STR", "LEGS", intArrayOf(15, 18, 20, 25, 30), ExerciseEquipment.KETTLEBELL),
    Ex("S10", "Згинання рук на біцепс з гирею: {n} повторень", "STR", "PULL", intArrayOf(8, 10, 12, 15, 18), ExerciseEquipment.KETTLEBELL),
    Ex("S11", "Віджимання вузьким хватом: {n} повторень", "STR", "PUSH", intArrayOf(5, 8, 10, 12, 15)),
    Ex("S12", "Присідання без ваги: {n} повторень", "STR", "LEGS", intArrayOf(20, 25, 30, 40, 50)),
    Ex("S13", "Підйом гирі до грудей (goblet hold squat): {n} повторень", "STR", "LEGS", intArrayOf(10, 12, 15, 18, 20), ExerciseEquipment.KETTLEBELL),
    Ex("S14", "Віджимання з колін: {n} повторень", "STR", "PUSH", intArrayOf(10, 12, 15, 18, 20)),
    Ex("S15", "Підйом таза лежачи (glute bridge): {n} повторень", "STR", "LEGS", intArrayOf(15, 20, 25, 30, 40)),
    Ex("S16", "Підйом на носки: {n} повторень", "STR", "LEGS", intArrayOf(20, 25, 30, 40, 50)),
    Ex("S17", "Жим гирі лежачи на підлозі: {n} повторень на руку", "STR", "PUSH", intArrayOf(8, 10, 12, 14, 16), ExerciseEquipment.KETTLEBELL),
    Ex("S18", "Підйом корпусу з положення лежачи: {n} повторень", "STR", "CORE", intArrayOf(10, 12, 15, 18, 20)),
    Ex("S19", "Віджимання від стіни: {n} повторень", "STR", "PUSH", intArrayOf(15, 20, 25, 30, 35)),
    Ex("S20", "Нахили з прямою спиною без ваги: {n} повторень", "STR", "LEGS", intArrayOf(12, 15, 18, 20, 25)),
    Ex("S21", "Підйом рук у формі W лежачи на животі: {n} повторень", "STR", "PULL", intArrayOf(8, 10, 12, 14, 16)),
    Ex("S22", "Зворотні махи руками лежачи на животі: {n} повторень", "STR", "PULL", intArrayOf(8, 10, 12, 14, 16)),
    Ex("S23", "Згинання руки з гантеллю на біцепс: {n} повторень на кожну руку", "STR", "PULL", intArrayOf(8, 10, 12, 14, 16), ExerciseEquipment.DUMBBELL),
    Ex("S24", "Жим гантелі стоячи однією рукою: {n} повторень на кожну руку", "STR", "PUSH", intArrayOf(6, 8, 10, 12, 14), ExerciseEquipment.DUMBBELL),
    Ex("S25", "Тяга гантелі до пояса в нахилі: {n} повторень на кожну руку", "STR", "PULL", intArrayOf(8, 10, 12, 15, 18), ExerciseEquipment.DUMBBELL),
    Ex("S26", "Присідання з гантеллю біля грудей: {n} повторень", "STR", "LEGS", intArrayOf(10, 12, 15, 18, 20), ExerciseEquipment.DUMBBELL),
    Ex("S27", "Жим гантелі лежачи на підлозі: {n} повторень на кожну руку", "STR", "PUSH", intArrayOf(8, 10, 12, 14, 16), ExerciseEquipment.DUMBBELL),
    Ex("S28", "Розгинання рук з однією гантеллю з-за голови: {n} повторень", "STR", "PUSH", intArrayOf(8, 10, 12, 14, 16), ExerciseEquipment.DUMBBELL),
    Ex("S29", "Стискання кистьового еспандера: {n} разів на кожну руку за кілька підходів", "STR", "GRIP", intArrayOf(50, 50, 55, 60, 65), ExerciseEquipment.GRIPPER)
)

val endPool = listOf(
    Ex("E1", "Махи гирею: {n} повторень", "END", "CARDIO", intArrayOf(30, 35, 40, 45, 50), ExerciseEquipment.KETTLEBELL),
    Ex("E5", "Скручування на прес: {n} повторень", "END", "CORE", intArrayOf(20, 25, 30, 35, 40)),
    Ex("E6", "Планка: {n} секунд", "END", "CORE", intArrayOf(40, 50, 60, 75, 90)),
    Ex("E8", "Випади з гирею: {n} повторень на ногу", "END", "LEGS", intArrayOf(8, 10, 12, 14, 16), ExerciseEquipment.KETTLEBELL),
    Ex("E9", "Біг або ходьба на місці: {n} хвилин", "END", "CARDIO", intArrayOf(5, 7, 10, 12, 15)),
    Ex("E19", "Jumping Jacks: {n} повторень", "END", "CARDIO", intArrayOf(20, 30, 40, 50, 60)),
    Ex("E20", "Альпініст (mountain climbers): {n} повторень", "END", "CARDIO", intArrayOf(20, 30, 40, 50, 60)),
    Ex("E21", "Бічна планка: {n} секунд на бік", "END", "CORE", intArrayOf(15, 20, 30, 40, 50)),
    Ex("E22", "Велосипед на прес: {n} повторень", "END", "CORE", intArrayOf(20, 25, 30, 40, 50)),
    Ex("E23", "Підйом колін до грудей стоячи: {n} повторень", "END", "CARDIO", intArrayOf(30, 40, 50, 60, 80)),
    Ex("E24", "Прогулянка у зручному темпі: {n} хвилин", "END", "CARDIO", intArrayOf(10, 12, 15, 18, 20)),
    Ex("E25", "Випади назад без ваги: {n} повторень на ногу", "END", "LEGS", intArrayOf(8, 10, 12, 14, 16)),
    Ex("E26", "Кроки вбік без стрибків: {n} хвилин", "END", "CARDIO", intArrayOf(3, 4, 5, 6, 8)),
    Ex("E27", "Ходьба на місці з гантеллю в одній руці: {n} секунд на кожну руку", "END", "CARDIO", intArrayOf(20, 25, 30, 35, 40), ExerciseEquipment.DUMBBELL),
    Ex("E28", "Утримання стиснутого кистьового еспандера: {n} секунд на кожну руку", "END", "GRIP", intArrayOf(10, 12, 15, 18, 20), ExerciseEquipment.GRIPPER)
)

val engPool = listOf(
    Ex("L0", "Вивчи нових слів: {n}", "INT", "Vocabulary", intArrayOf(8, 10, 15, 20, 25)),
    Ex("L1", "Слухай англійською: {n} хв", "INT", "Listening", intArrayOf(15, 20, 25, 30, 40)),
    Ex("L2", "Напиши англійською речень: {n}", "INT", "Writing", intArrayOf(5, 7, 10, 12, 15)),
    Ex("L3", "Читай англійською: {n} хв", "INT", "Reading", intArrayOf(10, 15, 20, 25, 30)),
    Ex("L4", "Повтори вивчені слова: {n}", "INT", "Vocabulary", intArrayOf(10, 15, 20, 25, 30)),
    Ex("L5", "Говори вголос англійською: {n} хв", "INT", "Speaking", intArrayOf(5, 7, 10, 12, 15)),
    Ex("L6", "Склади речення з новими словами: {n}", "INT", "Writing", intArrayOf(3, 5, 7, 10, 12)),
    Ex("L7", "Переклади речення англійською: {n}", "INT", "Grammar", intArrayOf(5, 7, 10, 12, 15)),
    Ex("L8", "Переглянь відео англійською: {n} хв", "INT", "Listening", intArrayOf(5, 10, 15, 20, 25)),
    Ex("L9", "Прочитай англійські діалоги: {n}", "INT", "Reading", intArrayOf(1, 2, 3, 4, 5)),
    Ex("L10", "Опиши свій день англійською: {n} речень", "INT", "Writing", intArrayOf(3, 5, 7, 10, 12)),
    Ex("L11", "Вивчи нових граматичних тем: {n}", "INT", "Grammar", intArrayOf(1, 1, 2, 2, 3)),
    Ex("L12", "Прослухай аудіо та зрозумій зміст: {n} хв", "INT", "Listening", intArrayOf(3, 5, 7, 10, 15)),
    Ex("L13", "Назви предмети навколо себе англійською: {n}", "INT", "Vocabulary", intArrayOf(5, 8, 10, 15, 20)),
    Ex("L14", "Розкажи про себе англійською: {n} речень", "INT", "Speaking", intArrayOf(3, 5, 7, 10, 15)),
    Ex("L15", "Напиши короткий текст англійською: {n} слів", "INT", "Writing", intArrayOf(30, 40, 60, 80, 100)),
    Ex("L16", "Відповідай на питання англійською: {n}", "INT", "Speaking", intArrayOf(3, 5, 7, 10, 12)),
    Ex("L17", "Знайди та виправ помилки в реченнях: {n}", "INT", "Grammar", intArrayOf(3, 5, 7, 10, 12)),
    Ex("L18", "Склади власні питання англійською: {n}", "INT", "Grammar", intArrayOf(3, 5, 7, 10, 12)),
    Ex("L19", "Повтори фрази за носієм мови: {n} хв", "INT", "Speaking", intArrayOf(3, 5, 7, 10, 12))
)

val allEx: Map<String, Ex> = (strPool + endPool + engPool).associateBy { it.key }

val bossPool = listOf(
    Boss(
        "Страж Гирі", "Тиждень сили й техніки",
        listOf(
            Tpl("Махи гирею за день (будь-якими підходами): {n}", "END", 150),
            Tpl("Goblet-присідання за день: {n}", "STR", 80),
            Tpl("Згадай слова тижня без підказок: {n} слів", "INT", 25)
        )
    ),
    Boss(
        "Король Витривалості", "Тиждень стійкості",
        listOf(
            Tpl("Планка сумарно за день: {n} секунд", "END", 240),
            Tpl("Скручування на прес за день: {n}", "END", 100),
            Tpl("Напиши англійською речень про свій тиждень: {n}", "INT", 12)
        )
    ),
    Boss(
        "Тінь Мовного Підземелля", "Тиждень англійської",
        listOf(
            Tpl("Віджимання за день: {n}", "STR", 60),
            Tpl("Говори вголос англійською сумарно: {n} хв", "INT", 30),
            Tpl("Слухай англійською без субтитрів: {n} хв", "INT", 40)
        )
    ),
    Boss(
        "Лицар Гантельної Зали", "Тиждень сили ніг і спини",
        listOf(
            Tpl("Румунська тяга з гирею за день: {n}", "STR", 100),
            Tpl("Тяга гирі до пояса за день: {n} на руку", "STR", 60),
            Tpl("Повтори й обери найважчі слова: {n}", "INT", 30)
        )
    )
)

fun scaled(base: Int, level: Int): Int {
    val v = base * (1.0 + 0.15 * (level - 1).coerceAtMost(20))
    return if (v >= 20) ((v / 5).roundToInt() * 5) else max(1, v.roundToInt())
}

// "level" here is the difficulty tier (1..5 = tables; above 5 grows 6% of the tier-5 value per tier).
fun valueAt(vals: IntArray, level: Int): Int {
    if (level <= 5) return vals[(level - 1).coerceIn(0, 4)]
    val v = vals[4] * (1.0 + 0.06 * (level - 5).coerceAtMost(15))
    val r = if (v >= 20) ((v / 5).roundToInt() * 5) else v.roundToInt()
    return max(vals[4], r)
}

fun questOf(key: String, level: Int, vol: Double = 1.0): Quest {
    val e = allEx.getValue(key)
    val xp = if (e.stat == "INT") 15 else 20
    return Quest(key, e.title.replace("{n}", volScale(valueAt(e.vals, level), vol).toString()), e.stat, xp)
}

private fun tryPick(rng: Random, recent: Set<String>): List<String>? {
    val nStr = if (rng.nextBoolean()) 2 else 1
    val nEnd = 3 - nStr
    val usedGroups = mutableSetOf<String>()
    val out = mutableListOf<String>()

    fun take(pool: List<Ex>, n: Int): Boolean {
        val cand = pool.filter { it.key !in recent }.shuffled(rng)
        var c = 0
        for (e in cand) {
            if (c == n) break
            if (e.group in usedGroups) continue
            usedGroups.add(e.group)
            out.add(e.key)
            c++
        }
        return c == n
    }

    if (!take(strPool, nStr)) return null
    if (!take(endPool, nEnd)) return null

    val skills = mutableSetOf<String>()
    var c = 0
    for (e in engPool.filter { it.key !in recent }.shuffled(rng)) {
        if (c == 2) break
        if (e.group in skills) continue
        skills.add(e.group)
        out.add(e.key)
        c++
    }
    if (c < 2) return null
    return out
}

// hist: previous days' quest keys, newest first. Avoids repeats from the last 3 days when possible;
// exercises the player switched off are never used.
fun generateKeys(seed: Long, hist: List<Set<String>>, disabled: Set<String> = emptySet()): List<String> {
    val rng = Random(seed)
    for (avoid in 3 downTo 0) {
        val recent = hist.take(avoid).flatten().toSet() + disabled
        for (attempt in 0 until 40) {
            val r = tryPick(rng, recent)
            if (r != null) return r
        }
    }
    val s = strPool.filter { it.key !in disabled }.map { it.key }
    val e = endPool.filter { it.key !in disabled }.map { it.key }
    val l = engPool.filter { it.key !in disabled }.map { it.key }
    val out = s.take(2) + e.take(1) + l.take(2)
    return if (out.size == 5) out else listOf("S0", "S3", "E1", "L0", "L1")
}

// Difficulty tier: the same quest values for the whole rank band
fun tierOf(level: Int): Int = when {
    level <= 15 -> 1
    level <= 24 -> 2
    level <= 44 -> 3
    level <= 69 -> 4
    level <= 99 -> 5
    else -> 6 + (level - 100) / 10
}

class Game(ctx: Context, private val clock: () -> LocalDate = { LocalDate.now() }) {
    internal val audio=GameAudio(ctx)
    private val sp = ctx.getSharedPreferences("sl", Context.MODE_PRIVATE)
    private var frozen = false
    internal val backups=ProgressFiles(ctx.applicationContext)

    private fun loadSet(key: String): Set<String> =
        (sp.getString(key, "") ?: "").split(",").filter { it.isNotEmpty() }.toSet()

    private fun loadHist(): List<Set<String>> =
        (sp.getString("hist", "") ?: "").split("|").filter { it.isNotEmpty() }
            .map { d -> d.split(",").filter { it.isNotEmpty() }.toSet() }

    private fun loadGrants(key: String): Map<String, Pair<Int, Int>> =
        (sp.getString(key, "") ?: "").split(";").filter { it.contains("=") }.associate { e ->
            val kv = e.split("=")
            val p = kv[1].split(":")
            kv[0] to Pair((p.getOrNull(0)?.toIntOrNull() ?: 0).coerceAtLeast(0), (p.getOrNull(1)?.toIntOrNull() ?: 0).coerceAtLeast(0))
        }

    private fun encGrants(m: Map<String, Pair<Int, Int>>): String =
        m.entries.joinToString(";") { "${it.key}=${it.value.first}:${it.value.second}" }

    private var realLife by mutableStateOf(
        RealLifeProgress(
            xp = sp.getInt("xp", 0).coerceAtLeast(0),
            strength = sp.getInt("cStr", 0).coerceAtLeast(0),
            endurance = sp.getInt("cEnd", 0).coerceAtLeast(0),
            intellect = sp.getInt("cInt", 0).coerceAtLeast(0),
            discipline = sp.getInt("cDisc", 0).coerceAtLeast(0),
            examIndex = sp.getInt("examIdx", -1)
        )
    )
    private var combatProgress by mutableStateOf(CombatProgress(sp.getInt("combatXp", 0).coerceAtLeast(0)))
    internal var battleWorld by mutableStateOf(BattleStorage.decode(sp.getString("battleWorldV1", "") ?: ""))
        private set
    // Animation state never enters BattleStorage. A restart resumes the committed turn.
    internal var arenaPlayback by mutableStateOf<ArenaCommand?>(null)
        private set
    internal val arenaWorld: BattleWorld get() =
        arenaPlayback?.let { battleWorld.copy(battle=it.before,result=null) } ?: battleWorld
    val combatLevel: Int get() = combatProgress.level
    val combatXpNeed: Int get() = combatProgress.xpNeed
    val combatXpInLevel: Int get() = combatProgress.xpInLevel
    val xp: Int get() = realLife.xp
    val cStr: Int get() = realLife.strength
    val cEnd: Int get() = realLife.endurance
    val cInt: Int get() = realLife.intellect
    val cDisc: Int get() = realLife.discipline
    val combatXp: Int get() = combatProgress.xp
    var prevBest by mutableIntStateOf(sp.getInt("prevBest", 0))
        private set
    var streak by mutableIntStateOf(sp.getInt("streak", 0))
        private set
    var bestStreak by mutableIntStateOf(sp.getInt("bestStreak", 0))
        private set
    var questsDone by mutableIntStateOf(sp.getInt("questsDone", 0))
        private set
    var physDone by mutableIntStateOf(sp.getInt("physDone", 0))
        private set
    var engDone by mutableIntStateOf(sp.getInt("engDone", 0))
        private set
    var perfectDays by mutableIntStateOf(sp.getInt("perfectDays", 0))
        private set
    var bossWins by mutableIntStateOf(sp.getInt("bossWins", 0))
        private set
    var dayLevel by mutableIntStateOf(sp.getInt("dayLevel", 1))
        private set
    var weekLevel by mutableIntStateOf(sp.getInt("weekLevel", 1))
        private set
    var lastFull by mutableStateOf(sp.getString("lastFull", "") ?: "")
        private set
    var day by mutableStateOf(sp.getString("day", "") ?: "")
        private set
    var week by mutableStateOf(sp.getString("week", "") ?: "")
        private set
    var penalty by mutableStateOf(sp.getBoolean("penalty", false))
        private set
    var todayKeys by mutableStateOf(sp.getString("todayKeys", "") ?: "")
        private set
    var hist by mutableStateOf(loadHist())
        private set
    var done by mutableStateOf(loadSet("done"))
        private set
    var bossDone by mutableStateOf(loadSet("bossDone"))
        private set
    var gear by mutableStateOf(GearData.decode(sp.getString("gear", "") ?: ""))
        private set
    internal var armory by mutableStateOf(Armory.read(sp.getString("armoryV1",null),gear))
        private set
    var grants by mutableStateOf(loadGrants("grants"))
        private set
    var bossGrants by mutableStateOf(loadGrants("bossGrants"))
        private set
    var banner by mutableStateOf<String?>(null)
    internal var receipt by mutableStateOf<RewardReceipt?>(null)
        private set
    internal var award by mutableStateOf<Award?>(null)
        private set
    internal var awardItems by mutableStateOf(emptyList<Item>())
        private set
    private fun rewardBalance()=RewardBalance(xp,gear.gold,gear.shards,will.balance,level)
    private fun showReceipt(start:RewardBalance){receipt=start.changeTo(rewardBalance())}
    internal fun clearReceipt(shown:RewardReceipt){if(receipt===shown)receipt=null}
    var examBannerResult by mutableStateOf<ExamResult?>(null)
        private set
    private var selectedGearFocus by mutableIntStateOf(sp.getInt("gearFocus", GearCatalog.ANY))
    var playerName by mutableStateOf(sp.getString("playerName", "") ?: "")

    // rank exams
    val examIdx: Int get() = realLife.examIndex
    var examDay by mutableStateOf(sp.getString("examDay", "") ?: "")
        private set
    var examDone by mutableStateOf(loadSet("examDone"))
        private set

    // difficulty, switched-off exercises, custom quests
    var difficulty by mutableIntStateOf(sp.getInt("diff", 1))
        private set
    var dayDiff by mutableIntStateOf(sp.getInt("dayDiff", 1))
        private set
    var weekDiff by mutableIntStateOf(sp.getInt("weekDiff", 1))
        private set
    var disabled by mutableStateOf(loadSet("disabled"))
        private set
    var customs by mutableStateOf(decCustoms(sp.getString("customs", "") ?: ""))
        private set
    var customSeq by mutableIntStateOf(sp.getInt("customSeq", 1))
        private set

    // weekly report
    var wkXp by mutableIntStateOf(sp.getInt("wkXp", 0))
        private set
    var wkGold by mutableIntStateOf(sp.getInt("wkGold", 0))
        private set
    var wkQuests by mutableIntStateOf(sp.getInt("wkQuests", 0))
        private set
    var lastReport by mutableStateOf(WeekReport.dec(sp.getString("lastReport", "") ?: ""))
        private set
    var reportPending by mutableStateOf(sp.getBoolean("reportPending", false))

    // body journal
    var journal by mutableStateOf(decJournal(sp.getString("journal", "") ?: ""))

    // reminders (read by the alarm receiver straight from the same preferences)
    var remMOn by mutableStateOf(sp.getBoolean("remMOn", true))
    var remMMin by mutableIntStateOf(sp.getInt("remMMin", 540))
    var remEOn by mutableStateOf(sp.getBoolean("remEOn", true))
    var remEMin by mutableIntStateOf(sp.getInt("remEMin", 1200))
    var remBossOn by mutableStateOf(sp.getBoolean("remBossOn", true))
    var remWOn by mutableStateOf(sp.getBoolean("remWOn", true))

    // Snapshot unlocked families at restock. Learning a class cannot reroll the current stock.
    private var marketDaily = sp.getString("marketDaily","").orEmpty()
    private var marketWeekly = sp.getString("marketWeekly","").orEmpty()
    internal var life by mutableStateOf(LifeCodec.read(sp.getString("lifeV1",null)))
        private set
    internal fun changeLife(expectedDay:String, next:Life) {
        if(!currentDay() || expectedDay!=day || life==next || frozen)return
        life=next.copy(path=life.path)
        save()
    }
    private fun storePath(next:PersonalPath,shards:Int=0){
        life=life.copy(path=next)
        if(shards>0)gear=gear.copy(shards=gear.shards.plusSafe(shards.toLong()))
        save(sync=true)
    }
    internal fun logExtraStudy(expectedDay:String){
        if(!frozen && currentDay() && expectedDay==day && life.path.extraStudy!=epoch)
            storePath(life.path.copy(extraStudy=epoch))
    }
    internal fun planWeek(gym:Int,study:Int){
        if(!frozen && currentDay() && gym in 1..7 && study in 1..7)
            storePath(life.path.copy(gymPlan=gym,studyPlan=study))
    }
    internal fun setGoal(aim:Aim,key:String,target:Int):Boolean{
        if(frozen || !currentDay() || !aim.accepts(key))return false
        val p=life.path
        val start=aim.value(key,life.practice(epoch,epoch,done),life.masteredWords)
        val goal=PersonalGoal(aim,key,start,target,epoch)
        if(!p.canStart(goal))return false
        storePath(p.copy(active=p.active+goal))
        return true
    }
    internal fun retireGoal(goal:PersonalGoal,claim:Boolean){
        if(frozen || !currentDay())return
        val p=life.path
        if(goal !in p.active)return
        if(!claim){
            storePath(p.copy(active=p.active-goal))
            return
        }
        val value=goal.aim.value(goal.key,life.practice(epoch,epoch,done),life.masteredWords)
        val next=p.finish(goal,value,epoch)
        if(next==p)return
        val first=p.medals.size<next.medals.size
        val bonus=will.goalBonus(goal)
        if(bonus>0)battleWorld=battleWorld.copy(will=will.copy(net=will.net+bonus,goalPaid=will.goalPaid+bonus))
        storePath(next,if(first)1 else 0)
        note((if(first)"Першу ціль досягнуто! +1 уламок" else "Новий особистий рубіж!")+
            (if(bonus>0)"\nЕсенція волі +$bonus" else ""),awardType=Award.GOAL)
    }
    internal fun takePersonalPrize(index:Int){
        if(frozen || !currentDay() || index in life.path.prizes)return
        val prize=personalPrizes.getOrNull(index)?:return
        if(prize.score(life.practice(epoch,epoch,done),life.masteredWords)<prize.target)return
        storePath(life.path.copy(prizes=life.path.prizes+index),prize.shards)
        note("Трофей «${prize.title}» · +${prize.shards} уламків",awardType=Award.GOAL)
    }
    internal fun wearBadge(index:Int){
        if(!frozen && currentDay() && (index==-1 || index in life.path.prizes))
            storePath(life.path.copy(badge=index))
    }

    internal fun startTraining(expectedDay:String,plan:Program?) {
        if(!currentDay() || expectedDay!=day || frozen)return
        val next=life.begin(epoch,System.currentTimeMillis(),plan,todayKeys.split(","))
        if(next==life)return
        life=next
        save(sync=true)
    }
    internal fun endTraining(id:Long):WorkoutResult? {
        if(!currentDay() || frozen || life.book.run?.id!=id)return null
        val before=level
        life=life.finish(id,System.currentTimeMillis()){bonusThreshold(it)}
        val result=life.book.reports.lastOrNull()?.takeIf { it.id==id }
        if(result!=null && result.xp>0){
            val start=rewardBalance()
            earnReal(result.xp)
            addWeek(result.xp,0,0)
            checkLevel(before)
            processLevel()
            showReceipt(start)
        }
        save(sync=true)
        return result
    }
    internal fun restToday(expectedDay:String) {
        if(!currentDay() || expectedDay!=day)return
        val started=lastFull==day || done.any { it=="x" || allEx[it]?.physical==true }
        changeLife(day,life.toggleRest(epoch,started))
    }
    private fun growth()=HeroGrowth(level,combatLevel,battleWorld.build,battleWorld.records,battleWorld.artisan.form,armory.catalog)
    private var lastGrowth=growth()
    internal var moments by mutableStateOf(emptyList<HeroMoment>())
        private set

    init { roll() }

    val displayName: String get() = if (playerName.isBlank()) "Мисливець" else playerName

    fun setName(n: String) {
        playerName = n.filter { !it.isISOControl() }.trim().take(20)
        save()
    }

    // ---- level (capped until the rank exam is passed) ----

    val rawLevel: Int get() = realLife.rawLevel
    val level: Int get() = realLife.level
    val levelCapped: Boolean get() = realLife.levelCapped
    val xpInLevel: Int get() = realLife.xpInLevel
    val xpNeed: Int get() = realLife.xpNeed
    val rank: String get() = realLife.rank
    val nextRankLevel: Int? get() = realLife.nextRankLevel
    val title: String get() = personalPrizes.getOrNull(life.path.badge)?.title ?: HeroTitle.describe(cStr, cEnd, cInt, cDisc, streak)

    fun bonuses(): Bonuses = computeBonuses(gear.items, streak)

    private fun weekIdOf(d: LocalDate): Int =
        d.get(IsoFields.WEEK_BASED_YEAR) * 100 + d.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)

    private fun initGear() {
        val lv = level
        var rm = 0
        for (t in listOf(16, 25, 45, 70, 100)) if (lv >= t) rm = t
        var g2 = gear.copy(inited = true, levelMark = lv, rankMark = rm, qMark = questsDone - questsDone % 25)
        if (g2.items.isEmpty()) {
            g2 = g2.copy(items = listOf(Item(1, 0, 0, 100, 0, 100, true)), nextId = 2)
        }
        gear = g2
    }

    private fun initExam() {
        realLife = realLife.initializeLegacyExam()
    }

    // If a confirmation arrives after midnight, regenerate the list and reject the stale tap.
    private fun currentDay(): Boolean {
        if (day == clock().toString()) return true
        roll()
        return false
    }

    fun roll() {
        val today = clock()
        val ts = today.toString()
        val seed = today.toEpochDay() * 31 + 7
        if (!gear.inited) initGear()
        gear.convertLegacy()?.let { (updated,loot) ->
            gear=updated
            battleWorld=battleWorld.copy(materials=battleWorld.materials.mergeLoot(loot.materials))
            note("Старі скрині й прогрес гарантій обміняно.\n"+loot.summary())
        }
        if (examIdx < 0) initExam()
        life=life.archivePractice(today.toEpochDay(),if(day.isEmpty())0L else epoch,done)
        if (day != ts) {
            life.book.run?.let { session ->
                val midnight=LocalDate.ofEpochDay(session.day+1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                life=life.finish(session.id,midnight,expired=true){Int.MAX_VALUE}
            }
            val y = today.minusDays(1).toString()
            val first = day.isEmpty()
            if (!first) {
                val prevDate = LocalDate.parse(day)
                val gap = max(0, (today.toEpochDay() - prevDate.toEpochDay() - 1).toInt())
                val status = if (lastFull == day) 2 else if (done.isNotEmpty()) 1 else 0
                if(!resting) gear = applyDay(gear, status, gap, bonuses().durRed)
                else if(gap>0) gear=applyDay(gear,0,gap-1,bonuses().durRed)
            }
            val restedYesterday=day==y && resting
            if (lastFull != y && lastFull != ts && !restedYesterday) streak = 0
            penalty = !first && lastFull != y && !restedYesterday
            if (todayKeys.isNotEmpty()) {
                val prev = todayKeys.split(",").filter { it.isNotEmpty() }.toSet()
                hist = (listOf(prev) + hist).take(3)
            }
            if (examDay.isNotEmpty() && examDay != ts) {
                examDay = ""
                examDone = emptySet()
                note("Спробу іспиту не завершено вчасно. Можна спробувати знову.", ExamResult.FAILED)
            }
            day = ts
            if(life.book.date!=0L)life=life.copy(book=life.book.reserve(today.toEpochDay(),emptyList()))
            done = emptySet()
            grants = emptyMap()
            dayDiff = difficulty
            dayLevel = tierOf(level)
            todayKeys = generateKeys(seed, hist, disabled).joinToString(",")
        } else if (todayKeys.isEmpty()) {
            todayKeys = generateKeys(seed, hist, disabled).joinToString(",")
            done = emptySet()
        }
        val wk = "${today.get(IsoFields.WEEK_BASED_YEAR)}-${today.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}"
        if (week != wk) {
            var g2 = gear
            if (week.isNotEmpty()) {
                val b = bonuses()
                lastReport = WeekReport(week, wkXp, wkGold, wkQuests, g2.weekPerfect,
                    bossDone.size, bossDone.size >= 3, streak, level)
                reportPending = true
                if (b.weeklyCommon) g2 = grantLoot(g2, 0)
                if (b.weeklyRareIfPerfect5 && g2.weekPerfect >= 5) g2 = grantLoot(g2, 1)
                if (b.weeklyEpic) g2 = grantLoot(g2, 3)
            }
            gear = g2.copy(weekPerfect = 0)
            wkXp = 0
            wkGold = 0
            wkQuests = 0
            week = wk
            bossDone = emptySet()
            bossGrants = emptyMap()
            weekDiff = difficulty
            weekLevel = tierOf(level)
        }
        syncWill()
        val dayKey = today.toEpochDay().toString()
        val weekKey = weekIdOf(today).toString()
        if (marketDaily.substringBefore(':') != dayKey)
            marketDaily = dayKey + ":" + availableGearFamilies().joinToString(",")
        if (marketWeekly.substringBefore(':') != weekKey)
            marketWeekly = weekKey + ":" + availableGearFamilies().joinToString(",")
        val visitor=caravanOffers(worldCycle(System.currentTimeMillis()),level).map { it.key }.toSet()
        val keep=gear.shopBought.intersect(visitor)
        val stock=pruneShop(gear.copy(shopBought=gear.shopBought.filterNot { it.startsWith("caravan_") }.toSet()), today.toEpochDay(), weekIdOf(today))
        gear=stock.copy(shopBought=stock.shopBought+keep)
        battleWorld = System.currentTimeMillis().let { battleWorld.refresh(it,level).withGuild(it,level) }
        save()
    }

    fun quests(): List<Quest> {
        val vol = volMult(dayDiff)
        val out = todayKeys.split(",")
            .filter { it.isNotEmpty() && allEx.containsKey(it) }
            .filterNot { resting && allEx.getValue(it).physical }
            .map { dailyQuest(it) }
            .toMutableList()
        if (penalty && !resting) {
            out.add(Quest("x", "ШТРАФНА ЗОНА: ${volScale(scaled(20, dayLevel), vol)} присідань без гирі", "DISC", 30))
        }
        return out
    }

    fun questAlternatives(id: String): List<Quest> {
        val keys = todayKeys.split(",").filter { it.isNotEmpty() }
        return alternativeKeys(id, keys, done, grants.keys, disabled+life.book.paid)
            .map { dailyQuest(it) }
    }

    fun replaceQuest(id: String, replacement: String): Boolean {
        if (!currentDay()) return false
        val keys = todayKeys.split(",").filter { it.isNotEmpty() }
        val next = replaceDailyKey(id, replacement, keys, done, grants.keys, disabled+life.book.paid) ?: return false
        life=life.copy(book=life.book.reserve(epoch,keys+next))
        todayKeys = next.joinToString(",")
        save(sync = true)
        return true
    }

    fun bossIndex(): Int {
        val w = LocalDate.parse(day).get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
        return w % bossPool.size
    }

    fun boss(): Boss = bossPool[bossIndex()]

    fun bossTasks(): List<Quest> = boss().tasks.mapIndexed { i, t ->
        val n = volScale(scaled(t.base, weekLevel), volMult(weekDiff))
        Quest("b$i", t.title.replace("{n}", n.toString()), t.stat, 30)
    }

    private fun note(s:String,examResult:ExamResult?=null,awardType:Award?=null,item:Item?=null) {
        if(banner==null)receipt=null
        if(awardType!=null && (award==null || awardType!=Award.LOOT))award=awardType
        if(item!=null)awardItems=awardItems+item
        if (examResult != null) examBannerResult = examResult
        banner = banner?.let { "$it\n$s" } ?: s
    }

    fun dismissBanner() {
        moments=emptyList()
        banner = null
        examBannerResult = null
        receipt=null
        award=null
        awardItems=emptyList()
    }

    private fun grantLoot(g:GearData,grade:Int,difficultyAtStart:Int=1):GearData {
        val loot=workLoot(g,level,grade,Random(),gearFocus,availableGearFamilies(),difficultyAtStart)
        battleWorld=battleWorld.copy(materials=battleWorld.materials.mergeLoot(loot.materials))
        note(loot.summary(),awardType=Award.LOOT,item=loot.item)
        return loot.applyTo(g)
    }

    // Only the validated real-activity completion/undo paths below call these methods.
    private fun earnReal(xp: Int, stat: RealStat? = null, points: Int = if (stat == null) 0 else 1) {
        realLife = realLife.earn(RealActivityReward(xp, stat, points))
    }

    private fun reverseReal(xp: Int, stat: RealStat? = null, points: Int = if (stat == null) 0 else 1) {
        realLife = realLife.reverse(RealActivityReward(xp, stat, points))
    }

    private fun realStat(q: Quest): RealStat = requireNotNull(RealStat.fromCode(q.stat))

    // ---- Independent combat module: never writes realLife or invokes rewards for real activities. ----
    internal fun battleHero(type: RiftType = RiftType.NORMAL): HeroSource {
        val b = bonuses()
        return HeroSource(level,cStr,cEnd,cInt,cDisc,b.combat,combatLevel,rank,b.combatXpBonus(type.boss),
            b.luck,b.gold,engDone,physDone,perfectDays,combatSetTalents(gear.items,battleWorld.build))
    }

    internal fun refreshBattles(now: Long = System.currentTimeMillis()) {
        if (frozen) return
        val updated = battleWorld.refresh(now,level).withGuild(now,level)
        if (updated != battleWorld) { battleWorld = updated; save(sync = true) }
    }

    internal fun learnSkill(id: String) {
        if (frozen || battleWorld.battle != null) return
        battleWorld = battleWorld.copy(build=battleWorld.build.learn(id,battleHero()))
        save(sync = true)
    }

    internal fun equipSkill(id: String) {
        if (frozen || battleWorld.battle != null) return
        battleWorld = battleWorld.copy(build=battleWorld.build.equip(id))
        save(sync = true)
    }

    internal fun upgradeHome(expected:HomeTier) {
        if(frozen)return
        val purchase=battleWorld.renovate(gear,expected) ?: return
        gear=purchase.first
        battleWorld=purchase.second
        save(sync=true)
    }

    private fun changeHome(e:Estate) {
        if(frozen || e==battleWorld.estate)return
        battleWorld=battleWorld.copy(estate=e)
        save(sync=true)
    }
    internal fun selectPet(p:Familiar) = changeHome(battleWorld.estate.choose(p))
    internal fun exhibit(i:Int?) = changeHome(battleWorld.estate.exhibit(i,battleWorld.records))
    internal fun dispatch(p:Familiar,r:Route) = changeHome(battleWorld.estate.dispatch(p,r,System.currentTimeMillis()))
    internal fun collectTrip() {
        if(frozen)return
        val reward=battleWorld.collect(System.currentTimeMillis()) ?: return
        val first=battleWorld.estate.trips==0
        gear=reward.loot.applyTo(gear)
        battleWorld=reward.world
        save(sync=true)
        note(listOfNotNull("Експедицію завершено",reward.loot.summary(),
            reward.relic?.let { "До колекції · "+keepsakeNames[it] },
            if(reward.completed)"Набір зібрано! +5 уламків уже враховано." else null,
            if(first)"До тебе приєднався Орін!" else null).joinToString("\n"),awardType=Award.JOURNEY,item=reward.loot.item)
    }

    internal fun collectContract(contract:Contract) {
        if(frozen)return
        val paid=battleWorld.claimContract(contract,gear,level,gearFocus,availableGearFamilies()) ?: return
        gear=paid.gear
        battleWorld=paid.world
        save(sync=true)
        note(paid.message,awardType=Award.CONTRACT)
    }

    internal fun tradeDust(formula:Formula) {
        if(frozen)return
        battleWorld=battleWorld.exchangeDust(formula) ?: return
        save(sync=true)
        note(formula.title+"  +1")
    }

    internal val cityDay get()=clock().toEpochDay()

    internal fun talk(expected:KingdomPeople,reply:TownReply):Boolean{
        if(frozen)return false
        val next=battleWorld.saveReply(expected,reply,cityDay)
        if(next==battleWorld)return false
        battleWorld=next
        save(sync=true)
        return true
    }

    internal fun cityAction(expected:DistrictState, order:CityOrder) {
        if(frozen || expected!=battleWorld.district)return
        val tx=battleWorld.transact(gear,level,clock().toEpochDay(),System.currentTimeMillis(),order)
        if(tx==null){note("Перевір умови й доступні ресурси.");return}
        gear=tx.gear
        battleWorld=tx.world
        save(sync=true)
        if(tx.message.isNotEmpty())note(tx.message)
    }

    internal val will get()=battleWorld.will
    private fun syncWill(){
        val n=quests().count{it.id in allEx && it.id in done}
        val updated=will.sync(epoch,n,lastFull==day,bossTasks().all{it.id in bossDone})
        if(updated!=will)battleWorld=battleWorld.copy(will=updated)
    }
    private fun updateWill(change:(BattleWorld,Long)->BattleWorld?):Boolean{
        if(frozen || !currentDay())return false
        val world=change(battleWorld,System.currentTimeMillis())?:return false
        battleWorld=world
        save(sync=true)
        return true
    }
    internal fun summonVault()=updateWill { w,now->w.openVault(epoch,now,level) }
    internal fun lightAltar(s:Shrine)=updateWill { w,_->w.will.light(s)?.let{w.copy(will=it)} }
    internal fun scoutLand(land:SecretLand)=updateWill { w,_->w.will.discover(land)?.let{w.copy(will=it)} }
    internal fun gatherLand(land:SecretLand)=updateWill { w,_->w.harvest(land,epoch) }
    internal fun sendEcho(r:Route)=updateWill { w,now->w.will.send(r,now)?.let{w.copy(will=it)} }
    internal fun returnEcho()=updateWill { w,now->w.collectEcho(now) }

    internal fun storyTest(start: Boolean) {
        if (frozen) return
        val next = battleWorld.switchStoryTest(start)
        if (next == battleWorld) return
        battleWorld = next
        save(sync = true)
    }

    internal fun turnPage(expected: Chronicle, witness: Witness? = null, knot: Knot? = null) {
        if (frozen || expected != battleWorld.story || battleWorld.battle?.rift?.onBridge == true) return
        val next = when {
            witness != null -> expected.ask(witness)
            knot != null -> expected.confirm(knot)
            else -> expected.advance()
        }
        if (next == expected) return
        battleWorld = battleWorld.writeStory(next)
        if(battleWorld.storyTest==null && expected.knot==null && next.knot!=null)
            battleWorld=battleWorld.copy(people=battleWorld.people.freshNews(cityDay))
        save(sync = true)
    }

    internal fun fightGhost() {
        if (frozen) return
        val w = battleWorld
        val armed = gear.items.any { it.slot == 0 && it.eq && !it.broken }
        val kit = w.artisan.loadout(RiftType.TRAINING, armed, w.build, w.records).withPet(w.estate)
            .let { armory.snapshot(it,gear.items) }
        val started = w.beginBridge(battleHero(RiftType.TRAINING), kit, System.currentTimeMillis())
        if (started == w) return
        battleWorld = started
        save(sync = true)
    }

    internal fun exploreDepths(expected: Fight, action: DepthAction) {
        if (frozen || battleWorld.battle != expected) return
        acceptFight(expected.explore(action))
    }

    internal fun startBattle(id: String, trial:Trial?=null, path:Descent?=null) {
        if(frozen)return
        if(battleWorld.battle!=null || battleWorld.result!=null) {
            note(if(battleWorld.battle?.rift?.onBridge == true) "Заверши бій на Першому мосту в Столиці." else if(battleWorld.inCity) "Заверши бій у Колізеї столиці." else "Заверши бій у Локаціях.")
            return
        }
        val now = System.currentTimeMillis()
        refreshBattles(now)
        val estate=battleWorld.estate
        val dayKey=clock().toEpochDay()
        val next=if(trial!=null)estate.enter(trial,dayKey) ?: return else estate
        val r = if (trial!=null)trial.rift(now,estate.remaining(dayKey)) else if(id=="coliseum")battleWorld.district.challenge(dayKey,level,now)?:return
            else if (id == "training") Rift("training",RiftType.TRAINING,level.coerceIn(1,100),now,Long.MAX_VALUE,now)
            else battleWorld.events.firstOrNull { it.id == id && it.born <= now && it.ends > now && it.attempts > 0 } ?: return
        if (r.isDepths != (path != null)) return
        val kit=battleWorld.artisan.loadout(r.type,gear.items.any { it.slot==0 && it.eq && !it.broken },battleWorld.build,battleWorld.records).withPet(estate)
            .let { armory.snapshot(it,gear.items) }
        val active=will.shrine.takeIf{r.type!=RiftType.TRAINING}
        val fight=BattleEngine.start(r,battleHero(r.type),battleWorld.build,worldCycle(now).event,battleWorld.bestiary,kit,path).withCityRules(battleWorld.district).withShrine(active)
        battleWorld = battleWorld.copy(battle=fight,will=if(active==null)will else will.copy(shrine=null),district=battleWorld.district.spend(r),estate=next,artisan=battleWorld.artisan.consume(kit.potion),bestiary=battleWorld.bestiary.observe(fight))
        save(sync = true)
    }

    internal fun combatAction(action: String, target: String = "") {
        if (frozen || arenaPlayback != null) return
        val current = battleWorld.battle ?: return
        acceptFight(BattleEngine.action(current,action,target))
    }

    internal fun playTurn(expected: Fight, action: String, target: String, look: SetLook) {
        if (frozen || arenaPlayback != null || battleWorld.battle !== expected) return
        val command = commandFor(expected,action,target,look) ?: return
        val result = command.resultFor(battleWorld.battle) ?: return
        acceptFight(result)
        if (battleWorld.battle !== expected) arenaPlayback = command
    }

    internal fun finishPlayback(command: ArenaCommand) {
        if (arenaPlayback === command) arenaPlayback = null
    }

    private fun acceptFight(f: Fight) {
        val current = battleWorld.battle ?: return
        if (current == f || current.rift.id != f.rift.id) return
        if (f.rift.onBridge) {
            battleWorld = battleWorld.resolveBridge(f)
            save()
            return
        }
        if (f.status == FightStatus.ACTIVE) { battleWorld = battleWorld.copy(battle=f,bestiary=battleWorld.bestiary.observe(f)); save(); return }
        val now=System.currentTimeMillis()
        val today=clock().toEpochDay()
        if(f.rift.colRound>0) {
            val updated=battleWorld.settleRound(f,today)?:return
            val award=updated.result?:return
            gear=gear.copy(gold=gear.gold.plusSafe(award.gold.toLong()),shards=gear.shards.plusSafe(award.shards.toLong()))
            battleWorld=updated.hearVictory(f.rift,today)
            save()
            return
        }
        if(f.rift.type!=RiftType.TRAINING && f.status==FightStatus.WON)
            battleWorld=battleWorld.copy(district=battleWorld.district.report(today,Errand.FIELD))
        if(f.rift.incident!=null) {
            val settled=battleWorld.finishPatrol(f,rank,now) ?: return
            val paid=settled.result ?: return
            gear=gear.copy(gold=gear.gold.plusSafe(paid.gold.toLong()),shards=gear.shards.plusSafe(paid.shards.toLong()))
            battleWorld=settled.hearVictory(f.rift,today)
            save()
            return
        }
        if (f.rift.type == RiftType.INVASION) {
            val resolved=battleWorld.finishInvasion(f,System.currentTimeMillis())
            if(resolved.battle!=null)return
            gear=gear.copy(shards=gear.shards.plusSafe((resolved.result?.shards ?: 0).toLong()))
            battleWorld=resolved.report(f,rank,now).hearVictory(f.rift,today)
            save()
            return
        }
        val training = f.rift.type == RiftType.TRAINING
        val won = f.status == FightStatus.WON
        val trial=f.rift.trial
        val rift = if(trial!=null)f.rift.takeIf { it==current.rift && battleWorld.estate.next(trial.trail)==trial }
            else battleWorld.rifts.firstOrNull { it.id == f.rift.id }
        var result = BattleResult(won,training,turns=f.heroTurns,dealt=f.dealt,taken=f.taken)
        var world = battleWorld.copy(battle=null)
        if (!training && rift != null) {
            world=world.copy(bestiary=world.bestiary.observe(f))
            result=result.copy(eventName=f.depths?.let { run ->
                listOfNotNull(run.path.title,run.room?.title,f.omen?.title).joinToString(" · ")
            } ?: if(rift.vault)VAULT else trial?.title ?: f.omen?.title.orEmpty())
            if (won) {
                val reward = rewardFor(f,world.records)
                val before = combatXp
                // Snapshot of equipment bonus taken at battle start, not at finishing blow.
                combatProgress = combatProgress.earnBattleXp(reward.baseXp,Bonuses(combatXpGlobal=f.xpBonus),false)
                gear = gear.copy(gold=(gear.gold.toLong()+reward.gold).coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
                val loot=if(trial!=null)f.pathLoot(gear,level,gearFocus,availableGearFamilies())
                    else f.victoryLoot(gear,level,gearFocus,availableGearFamilies(),reward.artifact).withVaultBonus(rift).withDepthsBonus(f)
                gear=loot.applyTo(gear)
                world=world.copy(materials=world.materials.mergeLoot(loot.materials))
                if(trial!=null){
                    world=world.copy(estate=world.estate.advance(trial))
                    trial.unlock?.let { result=result.copy(eventName=trial.title+"\n"+it) }
                }
                world=world.copy(records=reward.records,rifts=world.rifts.filterNot { it.id==rift.id })
                result=result.copy(xp=combatXp-before,gold=reward.gold,materials=loot.materials,shards=loot.shards,artifact=loot.item,droppedHint=reward.hint)
            } else if(trial!=null) {
                result=result.copy(attempts=world.estate.remaining(clock().toEpochDay()))
            } else {
                val tries=(rift.attempts-1).coerceAtLeast(0)
                world=world.copy(rifts=world.rifts.map { if(it.id==rift.id) it.copy(attempts=tries) else it }
                    .filter { it.attempts>0 && it.ends>System.currentTimeMillis() })
                result=result.copy(attempts=if(rift.ends>System.currentTimeMillis()) tries else 0)
            }
        }
        // Remove/consume the rift, award XP and gear, and persist result in one preferences transaction.
        battleWorld=world.copy(result=result).report(f,rank,now)
        if(rift!=null && won && !training)battleWorld=battleWorld.hearVictory(rift,today)
        save()
    }

    internal fun makeFormula(f:Formula) {
        if(frozen)return
        val (next,w)=battleWorld.make(gear,f) ?: return
        gear=next
        battleWorld=w
        save(sync=true)
    }
    internal fun toggleFormula(f:Formula) {
        if(frozen || battleWorld.battle!=null)return
        battleWorld=battleWorld.copy(artisan=battleWorld.artisan.toggle(f))
        save(sync=true)
    }
    internal fun chooseForm(form:PathForm?) {
        if(frozen || battleWorld.battle!=null)return
        if(form!=null && form.stage(battleWorld.build,battleWorld.records)==0)return
        battleWorld=battleWorld.copy(artisan=battleWorld.artisan.copy(form=form))
        save(sync=true)
    }
    internal fun useRecipe(request: ForgeRecipe,infuse:Boolean=false) {
        if (frozen) return
        val made = forge(gear,level,battleWorld.materials,request,availableGearFamilies()) ?: return
        if(infuse){
            if(request.upgrade || request.item.tier!=3)return
            val paid=will.pay(WILL_FORGE)?:return
            gear=made.first.copy(items=made.first.items.map{if(it.id==request.item.id)it.copy(quality=120) else it})
            battleWorld=battleWorld.copy(materials=made.second,will=paid)
        }else{
            gear = made.first
            battleWorld = battleWorld.copy(materials=made.second)
        }
        save(sync = true)
        if (request.upgrade) note("Покращено до +${request.item.upg + 1} · ${request.item.name}",awardType=Award.EQUIPMENT)
        else note("Створено · ${request.item.name}\nПредмет у сумці.",awardType=Award.EQUIPMENT,item=request.item)
    }

    internal fun dismissBattleResult() {
        if (frozen) return
        battleWorld=battleWorld.copy(result=null)
        save(sync = true)
    }

    private fun addWeek(x: Int, g: Int, q: Int) {
        wkXp = max(0, wkXp + x)
        wkGold = max(0, wkGold + g)
        wkQuests = max(0, wkQuests + q)
    }

    private fun checkLevel(before: Int) {
        if(level>before) note(when {
            levelCapped -> "Пройди іспит, щоб відкрити наступний ранг."
            else -> "До рівня ${level+1} залишилося ${(xpNeed-xpInLevel).coerceAtLeast(0)} XP."
        })
    }

    // gold for new levels and loot for new ranks (marks only move forward)
    private fun processLevel() {
        var g2 = gear
        val lv = level
        if (lv > g2.levelMark) {
            for (l in (g2.levelMark + 1)..lv) g2 = g2.copy(gold = g2.gold + levelGold(l))
            g2 = g2.copy(levelMark = lv)
        }
        for (t in listOf(16, 25, 45, 70, 100)) {
            if (lv >= t && t > g2.rankMark) {
                val ct = when (t) {
                    70 -> 3
                    100 -> 4
                    else -> 2
                }
                g2 = grantLoot(g2, ct).copy(rankMark = t)
            }
        }
        gear = g2
    }

    private fun baseGold(q: Quest, boss: Boolean): Int =
        if (boss) 15 else when (q.stat) {
            "INT" -> 6
            "DISC" -> 10
            else -> 8
        }

    fun previewXp(q: Quest, boss: Boolean = false): Int {
        // Old, already completed quests retain the exact grant shown in their saved history.
        val recorded = if (boss) bossGrants[q.id] else grants[q.id]
        if (recorded != null) return recorded.first
        return RealLifeProgress.xpForActivity(q.xp, if (boss) weekDiff else dayDiff)
    }

    fun previewGold(q: Quest, boss: Boolean = false): Int {
        val recorded = if (boss) bossGrants[q.id] else grants[q.id]
        if (recorded != null) return recorded.second
        val b = bonuses()
        val m = xpMult(if (boss) weekDiff else dayDiff)
        return (baseGold(q, boss) * (1.0 + b.gold + (if (boss) b.challengeGoldBonus else 0.0)) * m).roundToInt()
    }

    fun complete(requested: Quest) {
        if (!currentDay()) return
        val q = quests().firstOrNull { it.id == requested.id } ?: return
        if (q.id in done) return
        val start=rewardBalance()
        val before = level
        val b = bonuses()
        val xpG = RealLifeProgress.xpForActivity(q.xp, dayDiff)
        val goldG = previewGold(q)
        done = done + q.id
        earnReal(xpG, realStat(q))
        var g2 = gear.copy(gold = gear.gold + goldG)
        grants = grants + (q.id to Pair(xpG, goldG))
        addWeek(xpG, goldG, 1)
        questsDone += 1
        when (q.stat) {
            "INT" -> { engDone += 1 }
            "DISC" -> { }
            else -> { physDone += 1 }
        }
        while (questsDone >= g2.qMark + 25) {
            g2 = grantLoot(g2.copy(qMark = g2.qMark + 25), 0)
            if (g2.qMark % 100 == 0) {
                g2 = grantLoot(g2, 1)
            }
        }
        if (!resting && quests().all { it.id in done } && lastFull != day) {
            prevBest = bestStreak
            perfectDays += 1
            streak += 1
            bestStreak = max(bestStreak, streak)
            lastFull = day
            val mult = xpMult(dayDiff)
            var perfGold = (20 * mult).roundToInt()
            if (g2.dailyDay != day) {
                val rng = Random(LocalDate.parse(day).toEpochDay() * 104729L + 7)
                val dayGold = grants.filter { it.key != "perf" }.values.sumOf { it.second }
                if (rng.nextDouble() < b.crit) {
                    perfGold += dayGold
                    note("Критичний день! Золото за день подвоєно")
                }
                if (b.perfGoldBonus) perfGold += dayGold / 2
                g2 = grantLoot(g2, 0, dayDiff).copy(dailyDay = day)
            }
            val perfXp = RealLifeProgress.xpForActivity(25, dayDiff)
            earnReal(perfXp, RealStat.DISC)
            addWeek(perfXp, perfGold, 0)
            g2 = g2.copy(gold = g2.gold + perfGold, weekPerfect = g2.weekPerfect + 1)
            grants = grants + ("perf" to Pair(perfXp, perfGold))
            val key = "$day:$streak"
            if ((streak == 7 || streak == 30 || streak == 100) && g2.streakKey != key) {
                val goldS = when (streak) {
                    7 -> 100
                    30 -> 400
                    else -> 1500
                }
                val ct = when (streak) {
                    7 -> 0
                    30 -> 1
                    else -> 3
                }
                g2 = grantLoot(g2, ct).copy(gold = g2.gold + goldS, streakKey = key)
                note("Серія $streak днів! +$goldS золота")
            }
            if (g2.weekPerfect >= 7 && g2.perfWeekChest != week) {
                g2 = grantLoot(g2, 1).copy(perfWeekChest = week)
            }
            note("Усі квести дня виконано. Серія · $streak дн.",awardType=Award.DAY)
        }
        gear = g2
        checkLevel(before)
        processLevel()
        syncWill()
        save(sync=true)
        showReceipt(start)
    }

    fun undo(requested: Quest) {
        if (!currentDay()) return
        val q = quests().firstOrNull { it.id == requested.id } ?: return
        if (q.id !in done) return
        receipt=null
        var g2 = gear
        if (lastFull == day) {
            val pg = grants["perf"]
            perfectDays = max(0, perfectDays - 1)
            streak = max(0, streak - 1)
            bestStreak = prevBest
            lastFull = if (streak > 0) LocalDate.parse(day).minusDays(1).toString() else ""
            reverseReal(pg?.first ?: 25, RealStat.DISC)
            addWeek(-(pg?.first ?: 25), -(pg?.second ?: 20), 0)
            g2 = g2.copy(
                gold = max(0, g2.gold - (pg?.second ?: 20)),
                weekPerfect = max(0, g2.weekPerfect - 1)
            )
            grants = grants - "perf"
        }
        val gr = grants[q.id]
        done = done - q.id
        reverseReal(gr?.first ?: q.xp, realStat(q))
        g2 = g2.copy(gold = max(0, g2.gold - (gr?.second ?: 0)))
        addWeek(-(gr?.first ?: q.xp), -(gr?.second ?: 0), -1)
        grants = grants - q.id
        questsDone = max(0, questsDone - 1)
        when (q.stat) {
            "INT" -> { engDone = max(0, engDone - 1) }
            "DISC" -> { }
            else -> { physDone = max(0, physDone - 1) }
        }
        gear = g2
        syncWill()
        save(sync=true)
    }

    fun completeBoss(requested: Quest) {
        if (!currentDay()) return
        // Weekly "boss" is a set of real-life activities, not an in-game battle.
        val q = bossTasks().firstOrNull { it.id == requested.id } ?: return
        if (q.id in bossDone) return
        val start=rewardBalance()
        val before = level
        val b = bonuses()
        val xpG = RealLifeProgress.xpForActivity(q.xp, weekDiff)
        val goldG = previewGold(q, true)
        bossDone = bossDone + q.id
        earnReal(xpG, realStat(q))
        var g2 = gear.copy(gold = gear.gold + goldG)
        bossGrants = bossGrants + (q.id to Pair(xpG, goldG))
        addWeek(xpG, goldG, 0)
        if (bossTasks().all { it.id in bossDone }) {
            bossWins += 1
            // Real-life weekly milestone: reward XP, not unrelated permanent attributes.
            val win = RealChallengeGrant.newGrant
            earnReal(win.xp)
            g2 = g2.copy(gold = g2.gold + win.gold)
            addWeek(win.xp, win.gold, 0)
            // Distinct marker: old saves used "bwin" and awarded +2 to every real stat.
            bossGrants = bossGrants + (RealChallengeGrant.KEY to Pair(win.xp, win.gold))
            if (g2.bossChestWeek != week) {
                g2 = grantLoot(g2, 2, weekDiff).copy(bossChestWeek = week)
                if (b.bossExtraRare) {
                    g2 = grantLoot(g2, 1, weekDiff)
                }
            }
            note("Перемога над босом «${boss().name}»",awardType=Award.WEEK)
        }
        gear = g2
        checkLevel(before)
        processLevel()
        syncWill()
        save(sync=true)
        showReceipt(start)
    }

    fun undoBoss(requested: Quest) {
        if (!currentDay()) return
        val q = bossTasks().firstOrNull { it.id == requested.id } ?: return
        if (q.id !in bossDone) return
        receipt=null
        var g2 = gear
        if (bossTasks().all { it.id in bossDone }) {
            val win = RealChallengeGrant.fromSaved(bossGrants)
            bossWins = max(0, bossWins - 1)
            // Old +2 stat bonuses are reversed only if the player explicitly undoes that old grant.
            realLife = win.reverseFrom(realLife)
            addWeek(-win.xp, -win.gold, 0)
            g2 = g2.copy(gold = max(0, g2.gold - win.gold))
            bossGrants = bossGrants - RealChallengeGrant.LEGACY_KEY - RealChallengeGrant.KEY
        }
        val gr = bossGrants[q.id]
        bossDone = bossDone - q.id
        reverseReal(gr?.first ?: q.xp, realStat(q))
        g2 = g2.copy(gold = max(0, g2.gold - (gr?.second ?: 0)))
        addWeek(-(gr?.first ?: q.xp), -(gr?.second ?: 0), 0)
        bossGrants = bossGrants - q.id
        gear = g2
        syncWill()
        save(sync=true)
    }

    // ---- rank exam ----

    val examAvailable: Boolean get() = realLife.examAvailable
    val examActive: Boolean get() = examDay.isNotEmpty() && examDay == day
    val examTarget: String get() = realLife.examTarget

    fun examTasks(): List<Quest> {
        if (examIdx !in 0..4) return emptyList()
        val tier = examIdx + 2
        return EXAM_KEYS.map { k ->
            val e = allEx.getValue(k)
            val raw = valueAt(e.vals, tier) * 1.5
            val v = if (raw >= 20) ((raw / 5).roundToInt() * 5) else max(1, raw.roundToInt())
            Quest("ex_$k", e.title.replace("{n}", v.toString()), e.stat, 0)
        }
    }

    fun startExam() {
        if (!currentDay() || !examAvailable || examActive) return
        examDay = day
        examDone = emptySet()
        save()
    }

    fun completeExamTask(requested: Quest) {
        if (!currentDay() || !examActive) return
        val q = examTasks().firstOrNull { it.id == requested.id } ?: return
        if (q.id in examDone) return
        examDone = examDone + q.id
        if (examTasks().all { it.id in examDone }) passExam()
        save()
    }

    fun undoExamTask(requested: Quest) {
        if (!currentDay() || !examActive) return
        val q = examTasks().firstOrNull { it.id == requested.id } ?: return
        if (q.id !in examDone) return
        examDone = examDone - q.id
        save()
    }

    private fun passExam() {
        val before = level
        val target = examIdx
        if (!examAvailable || !examTasks().all { it.id in examDone }) return
        val start=rewardBalance()
        val reward = 150 * (target + 1)
        realLife = realLife.passRankExam()
        examDay = ""
        examDone = emptySet()
        gear = gear.copy(gold = gear.gold + reward)
        note("Іспит складено. Доступні нові випробування.",ExamResult.PASSED)
        checkLevel(before)
        processLevel()
        showReceipt(start)
    }

    // ---- difficulty and exercise selection ----

    fun changeDifficulty(d: Int) {
        difficulty = d.coerceIn(0, 2)
        if (done.isEmpty() && grants.isEmpty() && life.sets.none { it.date==epoch }) dayDiff = difficulty
        if (bossDone.isEmpty()) weekDiff = difficulty
        save()
    }

    private fun rerollToday() {
        val keys = todayKeys.split(",").filter { it.isNotEmpty() }.toMutableList()
        val rng = Random(clock().toEpochDay() * 7 + disabled.size)
        val recent = hist.flatten().toSet()
        var changed = false
        for (i in keys.indices) {
            val k = keys[i]
            if (k !in disabled || k in done) continue
            val pool = when (k[0]) {
                'S' -> strPool
                'E' -> endPool
                else -> engPool
            }
            val used = keys.filter { it != k }.mapNotNull { allEx[it]?.group }.toSet()
            var cand = pool.filter { it.key !in disabled && it.key !in life.book.paid && it.key !in keys && it.key !in recent && it.group !in used }
            if (cand.isEmpty()) cand = pool.filter { it.key !in disabled && it.key !in life.book.paid && it.key !in keys && it.group !in used }
            if (cand.isEmpty()) cand = pool.filter { it.key !in disabled && it.key !in life.book.paid && it.key !in keys }
            if (cand.isNotEmpty()) {
                keys[i] = cand[rng.nextInt(cand.size)].key
                changed = true
            }
        }
        if (changed) {
            life=life.copy(book=life.book.reserve(epoch,todayKeys.split(",")+keys))
            todayKeys = keys.joinToString(",")
        }
    }

    // Validate the entire subgroup before updating the daily selection once.
    fun toggleExercises(keys: Set<String>, enable: Boolean): String? {
        val next = if (enable) disabled - keys else disabled + keys
        if (next == disabled) return null
        if (!enable) exerciseSelectionError(next)?.let { return it }
        disabled = next
        if (!enable) rerollToday()
        save()
        return null
    }

    // ---- custom quests ----

    fun addCustom(title: String, stat: String, diff: Int, realActionConfirmed: Boolean): String? {
        if (!realActionConfirmed) return "Підтвердіть, що квест виконується в реальному житті"
        if (RealStat.fromCode(stat) == null) return "Оберіть реальну характеристику"
        val t = Custom.clean(title)
        if (t.isEmpty()) return "Введіть назву квесту"
        if (customs.size >= MAX_CUSTOM) return "Максимум $MAX_CUSTOM власних квестів"
        customs = customs + Custom(customSeq, stat, diff.coerceIn(0, 2), true, t)
        customSeq += 1
        save()
        return null
    }

    fun removeCustom(id: Int) {
        customs = customs.filter { it.id != id }
        save()
    }

    fun setCustomOn(id: Int, on: Boolean) {
        customs = customs.map { if (it.id == id) it.copy(on = on) else it }
        save()
    }

    fun customQuests(): List<Quest> =
        customs.filter { it.on }.map { Quest("c${it.id}", it.title, it.stat, it.xp) }

    fun customRewardsToday(): Int = grants.count { it.key.startsWith("c") && it.value.first > 0 }

    fun previewCustomXp(q: Quest): Int {
        grants[q.id]?.let { return it.first }
        if (customRewardsToday() >= 3) return 0
        val c = customs.firstOrNull { it.on && "c${it.id}" == q.id } ?: return 0
        return RealLifeProgress.xpForActivity(c.xp, dayDiff)
    }

    fun completeCustom(requested: Quest) {
        if (!currentDay()) return
        val c = customs.firstOrNull { it.on && "c${it.id}" == requested.id } ?: return
        val q = Quest("c${c.id}", c.title, c.stat, c.xp)
        val stat = RealStat.fromCode(c.stat) ?: return
        if (q.id in done) return
        done = done + q.id
        if (customRewardsToday() < 3) {
            val start=rewardBalance()
            val before = level
            val b = bonuses()
            val m = xpMult(dayDiff)
            val xpG = RealLifeProgress.xpForActivity(c.xp, dayDiff)
            val goldG = (c.gold * (1.0 + b.gold) * m).roundToInt()
            earnReal(xpG, stat)
            gear = gear.copy(gold = gear.gold + goldG)
            grants = grants + (q.id to Pair(xpG, goldG))
            addWeek(xpG, goldG, 0)
            checkLevel(before)
            processLevel()
            showReceipt(start)
        } else {
            grants = grants + (q.id to Pair(0, 0))
            note("Нагорода за власні квести: лише за перші 3 на день")
        }
        save()
    }

    fun undoCustom(requested: Quest) {
        if (!currentDay()) return
        val c = customs.firstOrNull { "c${it.id}" == requested.id } ?: return
        val q = Quest("c${c.id}", c.title, c.stat, c.xp)
        val stat = RealStat.fromCode(c.stat) ?: return
        if (q.id !in done) return
        receipt=null
        val gr = grants[q.id]
        if (gr != null && gr.first > 0) {
            reverseReal(gr.first, stat)
            gear = gear.copy(gold = max(0, gear.gold - gr.second))
            addWeek(-gr.first, -gr.second, 0)
        }
        grants = grants - q.id
        done = done - q.id
        save()
    }

    // ---- weekly report ----

    fun currentWeek(): WeekReport =
        WeekReport(week, wkXp, wkGold, wkQuests, gear.weekPerfect, bossDone.size, bossDone.size >= 3, streak, level)

    // ---- body journal ----

    fun addJournal(e: JournalEntry) {
        journal = (journal.filter { it.date != e.date } + e).sortedBy { it.date }
        save()
    }

    fun removeJournal(date: String) {
        journal = journal.filter { it.date != date }
        save()
    }

    fun exportBackup():String {
        save(sync=true)
        return ProgressCodec.encode(requireNotNull(ProgressCodec.checked(sp.all)))
    }
    fun validBackup(text:String)=ProgressCodec.parse(text)!=null
    fun importBackup(text:String):Boolean {
        if(frozen || !backups.restore(text))return false
        frozen=true
        return true
    }

    // ---- gear actions (called from the UI) ----

    private fun applyRes(r: Res) {
        if (r.msg != null) {
            note(r.msg)
        } else {
            gear = r.g
            save()
        }
    }

    fun availableGearFamilies(): IntArray = GearCatalog.BRANCH_KEYS.mapIndexedNotNull { i,key ->
        val b = Branch.values().firstOrNull { it.name == key }
        if (b != null && (!b.hidden || b in battleWorld.build.branches)) i+2 else null
    }.toIntArray()

    val gearFocus: Int get() = selectedGearFocus.takeIf {
        it in GearCatalog.ANY..GearCatalog.UNIVERSAL || GearCatalog.universalFocus(it) || it in availableGearFamilies()
    } ?: GearCatalog.ANY

    fun selectGearFocus(family: Int) {
        if (family !in GearCatalog.ANY..GearCatalog.UNIVERSAL && !GearCatalog.universalFocus(family) && family !in availableGearFamilies()) return
        selectedGearFocus = family
        save()
    }

    fun refreshMarketDay() {
        if (!frozen && day != clock().toString()) roll()
    }

    fun shopOffersNow(now:Long=System.currentTimeMillis()): List<Offer> {
        val d = LocalDate.parse(day)
        fun pool(snapshot: String) = snapshot.substringAfter(':').split(",")
            .mapNotNull { it.toIntOrNull() }.toIntArray()
        return shopOffers(d.toEpochDay(), weekIdOf(d), pool(marketDaily), pool(marketWeekly))+caravanOffers(worldCycle(now),level)
    }

    fun buy(o: Offer,quotedPrice:Int?=null) {
        if (!currentDay()) return
        val now=System.currentTimeMillis()
        val current = shopOffersNow(now).firstOrNull { it == o } ?: run {
            note("Асортимент оновився. Обери товар ще раз.")
            return
        }
        val discount=saleDiscount(now)
        if(quotedPrice!=null && quotedPrice!=offerPrice(current,discount)) {
            note("Ціна змінилася. Переглянь товар ще раз.")
            return
        }
        val result = buyOffer(gear,current,discount,level)
        applyRes(result)
        if (result.item != null) note("У сумці · ${current.name}",awardType=Award.EQUIPMENT,item=result.item)
    }

    fun sell(id:Int) {
        if(armory.protected(id))note("Річ захищена") else applyRes(sellItem(gear,id))
    }
    fun dismantle(id:Int) {
        if(armory.protected(id))note("Річ захищена") else applyRes(dismantleItem(gear,id))
    }
    internal fun updateArmory(new:Armory) {
        if(frozen || new==armory || new.skin?.let { !armory.complete(it) }==true)return
        armory=new
        save()
    }
    internal fun inspect(id:Int) {
        if(id in armory.fresh)updateArmory(armory.copy(fresh=armory.fresh-id))
    }
    internal fun applyKit(i:Int) {
        if(battleWorld.battle!=null){ note("Зміни набір після бою");return }
        val r=armory.applyKit(i,gear,level)
        applyRes(r)
    }
    internal fun dismantleMany(ids:Set<Int>) {
        if(frozen)return
        val result=armory.bulk(gear,ids)
        if(result.msg!=null){note(result.msg);return}
        if(!backups.checkpoint("bulk")) { note("Не вдалося зберегти копію. Речі залишилися в сумці.");return }
        val shards=result.g.shards-gear.shards
        gear=result.g
        save(sync=true)
        note("Розібрано ${ids.size} речей · +$shards уламків")
    }
    fun equip(id: Int) = applyRes(equipItem(gear, id, level))
    fun unequip(id: Int) = applyRes(unequipItem(gear, id))
    fun repair(id: Int) = applyRes(repairItem(gear, id))
    fun upgrade(id: Int) = applyRes(upgradeItem(gear, id))

    fun achievements(): List<Triple<String, String, Boolean>> = listOf(
        Triple("Пробудження", "Виконай перший квест", questsDone >= 1),
        Triple("Ідеальний день", "Виконай усі квести за день", perfectDays >= 1),
        Triple("Залізна воля", "Серія 7 днів поспіль", bestStreak >= 7),
        Triple("Місяць дисципліни", "Серія 30 днів поспіль", bestStreak >= 30),
        Triple("Мовний новачок", "20 англійських квестів", engDone >= 20),
        Triple("Знавець слів", "100 англійських квестів", engDone >= 100),
        Triple("Гиревик", "50 фізичних квестів", physDone >= 50),
        Triple("Залізний атлет", "200 фізичних квестів", physDone >= 200),
        Triple("Мисливець на босів", "Здолай першого боса", bossWins >= 1),
        Triple("Ранг D", "Досягни 16 рівня", level >= 16),
        Triple("Ранг C", "Досягни 25 рівня", level >= 25),
        Triple("Ранг B", "Досягни 45 рівня", level >= 45),
        Triple("Ранг A", "Досягни 70 рівня", level >= 70),
        Triple("Ранг S", "Досягни 100 рівня", level >= 100)
    )

    fun save(sync: Boolean = false) {
        if (frozen) return
        val discovered = battleWorld.build.discover(battleHero(),battleWorld.records)
        if (discovered != battleWorld.build) {
            val newly = (discovered.revealed - battleWorld.build.revealed).mapNotNull { SkillBook.byId[it]?.name } +
                (discovered.branches - battleWorld.build.branches).map { it.label }
            battleWorld = battleWorld.copy(build=discovered)
            if (newly.isNotEmpty() && banner == null) note("Відкрито новий шлях: " + newly.joinToString(", "),awardType=Award.DISCOVERY)
        }
        armory=armory.scan(gear)
        val currentGrowth=growth()
        val changes=lastGrowth.changes(currentGrowth)
        if(changes.isNotEmpty())moments=moments+changes
        lastGrowth=currentGrowth
        // Capture immutable model versions here. The worker must never read live Compose state.
        val savedWorld=battleWorld
        val savedGear=gear
        val savedArmory=armory
        val savedLife=life
        val savedJournal=journal
        val edit = ProgressValues()
            .putInt("xp", xp).putInt("combatXp", combatXp).putInt("cStr", cStr).putInt("cEnd", cEnd)
            .putInt("cInt", cInt).putInt("cDisc", cDisc).putInt("prevBest", prevBest)
            .putInt("streak", streak).putInt("bestStreak", bestStreak)
            .putInt("questsDone", questsDone).putInt("physDone", physDone)
            .putInt("engDone", engDone).putInt("perfectDays", perfectDays)
            .putInt("bossWins", bossWins).putInt("dayLevel", dayLevel)
            .putInt("weekLevel", weekLevel)
            .putString("lastFull", lastFull).putString("day", day)
            .putString("week", week).putBoolean("penalty", penalty)
            .putString("todayKeys", todayKeys)
            .putString("hist", hist.joinToString("|") { it.joinToString(",") })
            .putString("done", done.joinToString(","))
            .putString("bossDone", bossDone.joinToString(","))
            .putString("playerName", playerName)
            .putInt("gearFocus", gearFocus)
            .putString("marketDaily", marketDaily).putString("marketWeekly", marketWeekly)
            .putString("grants", encGrants(grants))
            .putString("bossGrants", encGrants(bossGrants))
            .putInt("examIdx", examIdx).putString("examDay", examDay)
            .putString("examDone", examDone.joinToString(","))
            .putInt("diff", difficulty).putInt("dayDiff", dayDiff).putInt("weekDiff", weekDiff)
            .putString("disabled", disabled.joinToString(","))
            .putString("customs", encCustoms(customs)).putInt("customSeq", customSeq)
            .putInt("wkXp", wkXp).putInt("wkGold", wkGold).putInt("wkQuests", wkQuests)
            .putString("lastReport", lastReport?.enc() ?: "")
            .putBoolean("reportPending", reportPending)
            .putBoolean("remMOn", remMOn).putInt("remMMin", remMMin)
            .putBoolean("remEOn", remEOn).putInt("remEMin", remEMin)
            .putBoolean("remBossOn", remBossOn).putBoolean("remWOn", remWOn)
        backups.persist(sync) {
            edit.putString("armoryV1",savedArmory.encode())
                .putString("lifeV1",savedLife.encoded)
                .putString("gear", savedGear.encode())
                .putString("journal", encJournal(savedJournal))
                .putString("battleWorldV1", BattleStorage.encode(savedWorld))
                .fields
        }
    }
}

const val BACKUP_HEADER = "ALANEC_LIFE_UP_BACKUP_V1"

fun escBackup(v: String): String =
    v.replace("\\", "\\\\").replace("\n", "\\n").replace("\t", "\\t")

fun unescBackup(v: String): String {
    val sb = StringBuilder()
    var i = 0
    while (i < v.length) {
        val c = v[i]
        if (c == '\\' && i + 1 < v.length) {
            when (v[i + 1]) {
                'n' -> sb.append('\n')
                't' -> sb.append('\t')
                'r' -> sb.append('\r')
                else -> sb.append(v[i + 1])
            }
            i += 2
        } else {
            sb.append(c)
            i++
        }
    }
    return sb.toString()
}

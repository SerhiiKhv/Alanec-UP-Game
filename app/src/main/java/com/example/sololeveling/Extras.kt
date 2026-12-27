package com.example.sololeveling

import kotlin.math.roundToInt

const val MAX_CUSTOM = 8

data class Custom(val id: Int, val stat: String, val diff: Int, val on: Boolean, val title: String) {
    val xp: Int get() = intArrayOf(5, 10, 15)[diff.coerceIn(0, 2)]
    val gold: Int get() = intArrayOf(3, 5, 8)[diff.coerceIn(0, 2)]
    fun enc(): String = "$id~$stat~$diff~${if (on) 1 else 0}~$title"

    companion object {
        fun clean(t: String): String =
            t.filter { !it.isISOControl() }.replace("~", " ").replace(";", " ").replace("|", " ").trim().take(40)

        fun dec(s: String): Custom? {
            val p = s.split("~", limit = 5)
            if (p.size < 5) return null
            val id = p[0].toIntOrNull() ?: return null
            val d = p[2].toIntOrNull() ?: return null
            return Custom(id, p[1], d, p[3] == "1", p[4])
        }
    }
}

fun decCustoms(s: String): List<Custom> = s.split(";").filter { it.isNotEmpty() }.mapNotNull { Custom.dec(it) }
fun encCustoms(l: List<Custom>): String = l.joinToString(";") { it.enc() }

data class WeekReport(
    val week: String,
    val xp: Int,
    val gold: Int,
    val quests: Int,
    val perfect: Int,
    val bossTasks: Int,
    val bossWon: Boolean,
    val streak: Int,
    val level: Int
) {
    fun enc(): String = listOf(week, xp, gold, quests, perfect, bossTasks, if (bossWon) 1 else 0, streak, level).joinToString("~")

    companion object {
        fun dec(s: String): WeekReport? {
            val p = s.split("~")
            if (p.size < 9) return null
            return try {
                WeekReport(p[0], p[1].toInt(), p[2].toInt(), p[3].toInt(), p[4].toInt(), p[5].toInt(), p[6] == "1", p[7].toInt(), p[8].toInt())
            } catch (e: Exception) {
                null
            }
        }
    }
}

data class JournalEntry(
    val date: String,
    val weight: Double?,
    val waist: Double?,
    val chest: Double?,
    val hips: Double?,
    val biceps: Double?,
    val photo: Boolean
) {
    private fun n(v: Double?): String = v?.toString() ?: ""
    fun enc(): String = listOf(date, n(weight), n(waist), n(chest), n(hips), n(biceps), if (photo) "1" else "0").joinToString("~")

    fun value(metric: Int): Double? = when (metric) {
        0 -> weight
        1 -> waist
        2 -> chest
        3 -> hips
        else -> biceps
    }

    companion object {
        val metricNames = listOf("Вага, кг", "Талія, см", "Груди, см", "Стегна, см", "Біцепс, см")

        fun dec(s: String): JournalEntry? {
            val p = s.split("~")
            if (p.size < 7) return null
            return JournalEntry(p[0], p[1].toDoubleOrNull(), p[2].toDoubleOrNull(), p[3].toDoubleOrNull(),
                p[4].toDoubleOrNull(), p[5].toDoubleOrNull(), p[6] == "1")
        }
    }
}

fun decJournal(s: String): List<JournalEntry> =
    s.split(";").filter { it.isNotEmpty() }.mapNotNull { JournalEntry.dec(it) }.sortedBy { it.date }

fun encJournal(l: List<JournalEntry>): String = l.joinToString(";") { it.enc() }

// "40 секунд" -> 40, "5 хвилин" / "15 хв" -> 300 / 900; null when the title has no time
fun parseSeconds(title: String): Int? {
    val m = Regex("(\\d+)\\s*(секунд|хв)").find(title) ?: return null
    val n = m.groupValues[1].toIntOrNull() ?: return null
    return if (m.groupValues[2] == "секунд") n else n * 60
}

fun volMult(d: Int): Double = doubleArrayOf(0.75, 1.0, 1.3)[d.coerceIn(0, 2)]
fun xpMult(d: Int): Double = doubleArrayOf(0.8, 1.0, 1.2)[d.coerceIn(0, 2)]

fun volScale(v: Int, vol: Double): Int {
    if (vol == 1.0) return v
    val x = v * vol
    return if (x >= 20) ((x / 5).roundToInt() * 5) else maxOf(1, x.roundToInt())
}

val RANK_LEVELS = listOf(16, 25, 45, 70, 100)
val RANK_NAMES = listOf("D", "C", "B", "A", "S")
val EXAM_KEYS = listOf("S0", "S3", "E1", "E6", "L0", "L15")

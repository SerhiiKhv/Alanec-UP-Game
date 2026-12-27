package com.example.sololeveling

import kotlin.math.roundToInt

/** Permanent attributes earned from real activities, never from equipment or battles. */
internal enum class RealStat {
    STR, END, INT, DISC;

    companion object {
        fun fromCode(code: String): RealStat? = values().firstOrNull { it.name == code }
    }
}

/** Only actual real-life tasks and real-life milestone completions may supply this reward. */
internal data class RealActivityReward(
    val xp: Int,
    val stat: RealStat? = null,
    val points: Int = if (stat == null) 0 else 1
) {
    init {
        require(xp >= 0 && points >= 0)
        require(stat != null || points == 0)
    }
}

/** Immutable real-life progression. Game owns the only mutable reference to it. */
internal data class RealLifeProgress(
    val xp: Int = 0,
    val strength: Int = 0,
    val endurance: Int = 0,
    val intellect: Int = 0,
    val discipline: Int = 0,
    val examIndex: Int = -1
) {
    val rawLevel: Int
        get() {
            // Binary search using Long math: preserve the original curve without Int overflow.
            var low = 1
            var high = 65536
            while (low < high) {
                val mid = low + (high - low + 1) / 2
                if (cumulativeXp(mid) <= xp.toLong()) low = mid else high = mid - 1
            }
            return low
        }
    val level: Int get() = if (examIndex in RANK_LEVELS.indices)
        rawLevel.coerceAtMost(RANK_LEVELS[examIndex] - 1) else rawLevel
    val levelCapped: Boolean get() = level < rawLevel
    val xpNeed: Int get() = 97 + 3 * level
    val xpInLevel: Int get() = if (levelCapped) xpNeed else (xp.toLong() - cumulativeXp(level)).toInt().coerceAtLeast(0)
    val rank: String get() = RANK_NAMES.getOrNull(RANK_LEVELS.indexOfLast { level >= it }) ?: "E"
    val nextRankLevel: Int? get() = RANK_LEVELS.firstOrNull { level < it }
    val examAvailable: Boolean get() = examIndex in RANK_LEVELS.indices && rawLevel >= RANK_LEVELS[examIndex]
    val examTarget: String get() = RANK_NAMES.getOrNull(examIndex) ?: ""

    /** The existing migration for saves that predate rank exams. */
    fun initializeLegacyExam(): RealLifeProgress =
        if (examIndex < 0) copy(examIndex = RANK_LEVELS.count { rawLevel >= it }) else this

    fun passRankExam(): RealLifeProgress =
        if (examAvailable) copy(examIndex = examIndex + 1) else this

    fun earn(reward: RealActivityReward): RealLifeProgress = adjust(reward, 1)
    fun reverse(reward: RealActivityReward): RealLifeProgress = adjust(reward, -1)

    private fun adjust(reward: RealActivityReward, sign: Int): RealLifeProgress {
        fun changed(value: Int, delta: Int): Int =
            (value.toLong() + sign.toLong() * delta).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        return copy(
            xp = changed(xp, reward.xp),
            strength = if (reward.stat == RealStat.STR) changed(strength, reward.points) else strength,
            endurance = if (reward.stat == RealStat.END) changed(endurance, reward.points) else endurance,
            intellect = if (reward.stat == RealStat.INT) changed(intellect, reward.points) else intellect,
            discipline = if (reward.stat == RealStat.DISC) changed(discipline, reward.points) else discipline
        )
    }

    companion object {
        fun cumulativeXp(level: Int): Long {
            val l = level.toLong().coerceAtLeast(1L)
            return 97L * (l - 1L) + 3L * (l - 1L) * l / 2L
        }

        /** This function deliberately accepts no gear, luck, battle XP or combat stats. */
        fun xpForActivity(baseXp: Int, difficulty: Int): Int =
            (baseXp.coerceAtLeast(0) * xpMult(difficulty)).roundToInt()
    }
}

/** Fixed weekly real-world milestone. Keep the legacy grant readable until it is undone. */
internal data class RealChallengeGrant(
    val xp: Int,
    val gold: Int,
    val legacyAllStatBonus: Boolean = false
) {
    fun reverseFrom(progress: RealLifeProgress): RealLifeProgress {
        var result = progress.reverse(RealActivityReward(xp))
        if (legacyAllStatBonus) {
            for (stat in RealStat.values()) {
                result = result.reverse(RealActivityReward(0, stat, 2))
            }
        }
        return result
    }

    companion object {
        const val KEY = "bwin_real_v2"
        const val LEGACY_KEY = "bwin"
        val newGrant = RealChallengeGrant(150, 150)

        fun fromSaved(grants: Map<String, Pair<Int, Int>>): RealChallengeGrant {
            val current = grants[KEY]
            val saved = current ?: grants[LEGACY_KEY]
            return RealChallengeGrant(
                xp = (saved?.first ?: newGrant.xp).coerceAtLeast(0),
                gold = (saved?.second ?: newGrant.gold).coerceAtLeast(0),
                legacyAllStatBonus = current == null
            )
        }
    }
}

package com.example.sololeveling

// A movement, rather than its muscle group, determines the pose and equipment.
internal fun questIcon(q: Quest, exerciseKey: String = q.id.removePrefix("ex_")): Int =
    when (exerciseKey) {
        "S0" -> R.drawable.quest_pose_s0
        "S2" -> R.drawable.quest_pose_s2
        "S3" -> R.drawable.quest_pose_s3
        "S4" -> R.drawable.quest_pose_s4
        "S7" -> R.drawable.quest_pose_s7
        "S10" -> R.drawable.quest_pose_s10
        "S11" -> R.drawable.quest_pose_s11
        "S12" -> R.drawable.quest_pose_s12
        "S13" -> R.drawable.quest_pose_s13
        "S14" -> R.drawable.quest_pose_s14
        "S15" -> R.drawable.quest_pose_s15
        "S16" -> R.drawable.quest_pose_s16
        "S17" -> R.drawable.quest_pose_s17
        "S18" -> R.drawable.quest_pose_s18
        "S19" -> R.drawable.quest_pose_s19
        "S20" -> R.drawable.quest_pose_s20
        "S21" -> R.drawable.quest_pose_s21
        "S22" -> R.drawable.quest_pose_s22
        "S23" -> R.drawable.quest_pose_s23
        "S24" -> R.drawable.quest_pose_s24
        "S25" -> R.drawable.quest_pose_s25
        "S26" -> R.drawable.quest_pose_s26
        "S27" -> R.drawable.quest_pose_s27
        "S28" -> R.drawable.quest_pose_s28
        "S29" -> R.drawable.quest_pose_s29
        "E1" -> R.drawable.quest_pose_e1
        "E5" -> R.drawable.quest_pose_e5
        "E6" -> R.drawable.quest_pose_e6
        "E8" -> R.drawable.quest_pose_e8
        "E9" -> R.drawable.quest_pose_e9
        "E19" -> R.drawable.quest_pose_e19
        "E20" -> R.drawable.quest_pose_e20
        "E21" -> R.drawable.quest_pose_e21
        "E22" -> R.drawable.quest_pose_e22
        "E23" -> R.drawable.quest_pose_e23
        "E24" -> R.drawable.quest_pose_e24
        "E25" -> R.drawable.quest_pose_e25
        "E26" -> R.drawable.quest_pose_e26
        "E27" -> R.drawable.quest_pose_e27
        "E28" -> R.drawable.quest_pose_e28
        "L0" -> R.drawable.eng_vocab
        "L1" -> R.drawable.eng_listening
        "L2" -> R.drawable.eng_writing
        "L3" -> R.drawable.eng_reading
        "L4" -> R.drawable.quest_pose_l4
        "L5" -> R.drawable.eng_speaking
        "L6" -> R.drawable.eng_writing
        "L7" -> R.drawable.quest_pose_l7
        "L8" -> R.drawable.quest_pose_l8
        "L9" -> R.drawable.quest_pose_l9
        "L10" -> R.drawable.quest_pose_l10
        "L11" -> R.drawable.eng_grammar
        "L12" -> R.drawable.eng_listening
        "L13" -> R.drawable.quest_pose_l13
        "L14" -> R.drawable.eng_speaking
        "L15" -> R.drawable.eng_writing
        "L16" -> R.drawable.quest_pose_l16
        "L17" -> R.drawable.quest_pose_l17
        "L18" -> R.drawable.quest_pose_l18
        "L19" -> R.drawable.eng_speaking
        "x" -> R.drawable.quest_pose_s12
        else -> when (q.stat) {
            "STR" -> R.drawable.stat_str
            "END" -> R.drawable.stat_end
            "INT" -> R.drawable.stat_int
            else -> R.drawable.stat_disc
        }
    }

// Boss tasks reuse b0, b1 and b2 across weeks. Resolve them in bossPool order.
private val weeklyExercises = listOf(
    listOf("E1", "S0", "L4"),
    listOf("E6", "E5", "L10"),
    listOf("S3", "L5", "L1"),
    listOf("S7", "S4", "L4")
)

internal fun weeklyQuestIcon(q: Quest, boss: Int, task: Int): Int =
    questIcon(q, weeklyExercises.getOrNull(boss)?.getOrNull(task) ?: q.id)

package com.example.sololeveling

enum class ExerciseEquipment(val label: String) {
    KETTLEBELL("З гирею"),
    DUMBBELL("З однією гантеллю"),
    GRIPPER("З кистьовим еспандером"),
    NONE("Без інвентарю")
}

internal data class ExerciseSection(val label: String, val exercises: List<Ex>) {
    val keys = exercises.map { it.key }.toSet()
}

internal data class ExerciseCategory(
    val label: String, val minimum: Int, val pool: List<Ex>, val sections: List<ExerciseSection>
)

private fun physicalSections(pool: List<Ex>) = ExerciseEquipment.values().mapNotNull { item ->
    val exercises = pool.filter { it.equipment == item }
    if (exercises.isEmpty()) null else ExerciseSection(item.label, exercises)
}

// The daily generator still uses muscle groups. Equipment only controls the picker.
internal val exerciseCategories by lazy {
    val languageNames = mapOf(
        "Vocabulary" to "Словниковий запас", "Listening" to "Аудіювання",
        "Writing" to "Письмо", "Reading" to "Читання",
        "Speaking" to "Говоріння", "Grammar" to "Граматика"
    )
    listOf(
        ExerciseCategory("Сила", 5, strPool, physicalSections(strPool)),
        ExerciseCategory("Витривалість", 4, endPool, physicalSections(endPool)),
        ExerciseCategory("Англійська", 6, engPool, engPool.groupBy { it.group }.map { (skill, exercises) ->
            ExerciseSection(languageNames.getValue(skill), exercises)
        })
    )
}

internal fun exerciseSelectionError(disabled: Set<String>): String? {
    for (category in exerciseCategories) {
        if (category.pool.count { it.key !in disabled } < category.minimum) {
            return "Залиште щонайменше ${category.minimum} завдань у розділі «${category.label}»."
        }
    }
    return null
}

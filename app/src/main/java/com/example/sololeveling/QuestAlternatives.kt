package com.example.sololeveling

/** Same-stat alternatives for a single unfinished daily slot. No rewards are granted here. */
internal fun alternativeKeys(
    current: String,
    keys: List<String>,
    done: Set<String>,
    granted: Set<String>,
    disabled: Set<String>
): List<String> {
    val original = allEx[current] ?: return emptyList()
    if (current !in keys || current in done || current in granted) return emptyList()
    val otherGroups = keys.filter { it != current }.mapNotNull { allEx[it]?.group }.toSet()
    return allEx.values.filter {
        it.stat == original.stat && it.key !in keys && it.key !in done &&
            it.key !in granted && it.key !in disabled
    }.sortedWith(compareBy<Ex> { it.key in equipmentExercises }
        .thenBy { it.group in otherGroups }
        .thenBy { it.group != original.group }
        .thenBy { it.key }).map { it.key }
}

internal val equipmentExercises = allEx.values.filter { it.equipment != ExerciseEquipment.NONE }.map { it.key }.toSet()

internal fun replaceDailyKey(
    current: String, replacement: String, keys: List<String>,
    done: Set<String>, granted: Set<String>, disabled: Set<String>
): List<String>? {
    if (replacement !in alternativeKeys(current, keys, done, granted, disabled)) return null
    return keys.map { if (it == current) replacement else it }
}

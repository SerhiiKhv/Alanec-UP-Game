package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class ExercisePickerTest {
    @Test fun eachExerciseAppearsExactlyOnce() {
        val sections = exerciseCategories.flatMap { it.sections }
        val keys = sections.flatMap { it.keys }
        assertEquals(allEx.keys, keys.toSet())
        assertEquals(keys.size, keys.distinct().size)
        for (category in exerciseCategories) {
            assertEquals(category.pool.map { it.key }.toSet(), category.sections.flatMap { it.keys }.toSet())
            assertTrue(category.sections.none { it.keys.isEmpty() })
        }
        assertEquals(listOf(4, 4, 6), exerciseCategories.map { it.sections.size })
        assertEquals(7, allEx.values.count { it.equipment == ExerciseEquipment.DUMBBELL })
        assertEquals(2, allEx.values.count { it.equipment == ExerciseEquipment.GRIPPER })
        assertEquals(ExerciseEquipment.NONE, allEx.getValue("S15").equipment)
    }

    @Test fun oneHandTargetsAndTimers() {
        for (level in 1..24) {
            val q = questOf("S29", tierOf(level))
            assertTrue(q.title.contains("50 разів на кожну руку"))
            assertNull(parseSeconds(q.title))
            assertEquals("STR", q.stat)
            assertEquals(20, q.xp)
        }
        assertEquals(20, parseSeconds(questOf("E27", 1).title))
        assertEquals(10, parseSeconds(questOf("E28", 1).title))
        assertEquals("END", questOf("E28", 1).stat)
    }

    @Test fun disablingAllEquipmentKeepsFiveDailyTasks() {
        assertNull(exerciseSelectionError(equipmentExercises))
        for (seed in 0L..200L) {
            val keys = generateKeys(seed, emptyList(), equipmentExercises)
            assertEquals(5, keys.distinct().size)
            assertEquals(2, keys.count { it.startsWith("L") })
            assertTrue(keys.none { it in equipmentExercises })
            for (id in keys) {
                val choices = alternativeKeys(id, keys, emptySet(), emptySet(), equipmentExercises)
                assertTrue(choices.isNotEmpty())
                assertTrue(choices.none { it in equipmentExercises })
            }
        }
    }

    @Test fun minimumsAreCheckedBeforeApplyingASection() {
        for (category in exerciseCategories) {
            val off = category.pool.drop(category.minimum).map { it.key }.toSet()
            assertNull(exerciseSelectionError(off))
            assertNotNull(exerciseSelectionError(off + category.pool.first().key))
        }
    }

    @Test fun replacementsStayWithinStat() {
        val keys = listOf("S3", "S12", "E9", "L1", "L3")
        val choices = alternativeKeys("S3", keys, emptySet(), emptySet(), emptySet())
        assertTrue("S23" in choices && "S29" in choices)
        assertTrue("E27" !in choices && "E28" !in choices)
        val off = setOf("S23", "S29")
        assertNull(replaceDailyKey("S3", "S29", keys, emptySet(), emptySet(), off))
    }
}

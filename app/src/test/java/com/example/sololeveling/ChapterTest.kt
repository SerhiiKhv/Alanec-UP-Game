package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class ChapterTest {
    @Test fun achievementsRetainTheirIllustrationIndexesAndOrder() {
        val awards=listOf(false,true,false,false,true).mapIndexed { i,earned -> Triple("$i","",earned) }
        fun indexes(filter:CompletionFilter)=filter.achievements(awards).map { it.index }
        assertEquals(awards.indices.toList(),indexes(CompletionFilter.ALL))
        assertEquals(listOf(1,4),indexes(CompletionFilter.DONE))
        assertEquals(listOf(0,2,3),indexes(CompletionFilter.PENDING))
        assertTrue(CompletionFilter.PENDING.achievements(awards.filter { it.third }).isEmpty())
    }

    @Test fun dailyFiltersReflectCompletionAndUndoForCustomAndRegularTasks() {
        val ids=listOf("L0","c3","x")
        val done=mutableSetOf("L0")
        fun visible(mode:CompletionFilter)=ids.filter { mode.matches(it in done) }
        assertEquals(listOf("c3","x"),visible(CompletionFilter.PENDING))
        done.add("c3")
        assertEquals(listOf("L0","c3"),visible(CompletionFilter.DONE))
        done.remove("c3")
        assertEquals(listOf("c3","x"),visible(CompletionFilter.PENDING))
        assertEquals(ids,visible(CompletionFilter.ALL))
    }

    @Test fun equippedSkillSummaryAgreesWithBattleLimits() {
        val ids=SkillBook.skills.map { it.id }
        var build=CombatBuild(learned=ids.associateWith { 1 },revealed=ids.toSet(),branches=Branch.values().toSet())
        for(id in ids)build=build.equip(id)
        val limits=mapOf(SkillKind.ACTIVE to 4,SkillKind.PASSIVE to 2,SkillKind.ULTIMATE to 1)
        for((kind,limit) in limits){
            assertEquals(limit,kind.capacity)
            assertEquals(limit,build.equipped.count { SkillBook.byId.getValue(it).kind==kind })
        }
        val id=build.equipped.first()
        assertEquals(6,build.equip(id).equipped.size)
        assertEquals(7,build.equip(id).equip(id).equipped.size)
    }
}

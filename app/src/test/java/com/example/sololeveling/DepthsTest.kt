package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class DepthsTest {
    private val r = Rift("w25_DUNGEON",RiftType.DUNGEON,4,0,WEEK_MS,87)
    private val hero = HeroSource(4,0,0,0,0,CombatAttributes(attack=200.0,defense=20.0),1,"E")

    private fun advance(start: Fight, stopAtGate: Boolean = true): Fight {
        var f = start
        repeat(100) {
            if (f.status != FightStatus.ACTIVE || (stopAtGate && f.wave == 2)) return f
            f = if (f.heroTurn) BattleEngine.action(f,"attack") else BattleEngine.enemy(f)
        }
        error("No progress")
    }
    private fun enter(path: Descent) = advance(BattleEngine.start(r,hero,CombatBuild(),path=path))
    private fun solve(f: Fight) = f.depths!!.path.puzzle(r).answer.fold(f) { state,i ->
        state.explore(DepthAction.Pick(i))
    }

    @Test fun routesReachBothFightsAndPayOnlyAtTheEnd() {
        for (path in Descent.values()) {
            val first = BattleEngine.start(r,hero,CombatBuild(),path=path)
            assertEquals(path.guard,first.foes.map { it.role })
            assertEquals(first,first.explore(DepthAction.Pass))
            val gate = advance(first)
            assertTrue(gate.inChamber)
            assertEquals(path.keepers,gate.foes.map { it.role })
            assertEquals(gate,BattleEngine.action(gate,"attack"))
            assertEquals(gate,BattleEngine.enemy(gate))
            assertEquals(gate,gate.explore(DepthAction.Enter(Chamber.MINE)))
            assertEquals(FightStatus.RETREATED,BattleEngine.action(gate,"retreat").status)
            val open = solve(gate)
            assertEquals(SealState.SOLVED,open.depths!!.seal)
            assertEquals(open,open.explore(DepthAction.Pass))
            val next = open.explore(DepthAction.Enter(Chamber.MINE))
            assertEquals(gate.hero.maxHp/5,next.hero.shield)
            assertEquals(next,next.explore(DepthAction.Enter(Chamber.SPRING)))
            assertEquals(Loot(),Loot().withDepthsBonus(next))
            val win = advance(next,false)
            assertEquals(FightStatus.WON,win.status)
            assertEquals(Loot(mapOf(path.material.name to 2),3),Loot().withDepthsBonus(win))
            assertEquals(Loot(),Loot().withDepthsBonus(BattleEngine.action(next,"retreat")))
            assertEquals(1,rewardFor(win,CombatRecords()).records.wins)
        }
    }

    @Test fun failedPuzzleCanResetOrPassWithoutLosingAttempt() {
        val gate = enter(Descent.TIDE)
        val answer = Descent.TIDE.puzzle(r).answer
        val wrong = answer.reversed().fold(gate) { f,i -> f.explore(DepthAction.Pick(i)) }
        assertEquals(SealState.LOCKED,wrong.depths!!.seal)
        assertEquals(gate,wrong.explore(DepthAction.Reset))
        val passed = wrong.explore(DepthAction.Pass)
        assertEquals(passed,passed.explore(DepthAction.Pick(0)))
        val fire = passed.explore(DepthAction.Enter(Chamber.FIRE))
        assertEquals(0,fire.hero.shield)
        assertEquals(minOf(100,gate.energy+40),fire.energy)
        assertEquals(gate.rift,fire.rift)
        assertEquals(0,Loot().withDepthsBonus(advance(fire,false)).shards)
    }

    @Test fun springRestoresOnlyOnceAndCapsResources() {
        val gate = enter(Descent.FORGE)
        val hurt = gate.copy(units=listOf(gate.hero.copy(hp=1,mp=gate.hero.maxMp-1))+gate.foes)
        val rested = solve(hurt).explore(DepthAction.Enter(Chamber.SPRING))
        assertEquals(1+hurt.hero.maxHp/4,rested.hero.hp)
        assertEquals(hurt.hero.maxMp,rested.hero.mp)
        assertEquals(rested,rested.explore(DepthAction.Enter(Chamber.SPRING)))
    }

    @Test fun uniqueScalesAndStablePuzzleAcrossRetriesAndReloads() {
        for (seed in -100L..100L) for (tries in 1..3) {
            val run = r.copy(seed=seed,attempts=tries)
            for (path in Descent.values()) {
                val puzzle = path.puzzle(run)
                assertEquals(puzzle,path.puzzle(run.copy()))
                assertTrue(puzzle.accepts(puzzle.answer))
                assertTrue(puzzle.answer.all { it in puzzle.options.indices })
                assertEquals(puzzle.answer.distinct(),puzzle.answer)
            }
            val puzzle = Descent.FORGE.puzzle(run)
            assertTrue(puzzle.accepts(puzzle.answer.reversed()))
            val weights = puzzle.options.map { it.substringBefore(" ").toInt() }
            val sums = weights.indices.flatMap { a -> (0 until a).map { b -> weights[a]+weights[b] } }
            assertEquals(6,sums.toSet().size)
        }
    }

    @Test fun oldDungeonAndWillVaultNeverPauseOrAwardRouteLoot() {
        for (rift in listOf(r,r.copy(id="will:123"))) {
            val second = advance(BattleEngine.start(rift,hero,CombatBuild()))
            assertFalse(second.inChamber)
            assertTrue(second.current.isNotEmpty())
            val win = advance(second,false)
            assertEquals(FightStatus.WON,win.status)
            assertEquals(Loot(),Loot().withDepthsBonus(win))
        }
        assertFalse(r.copy(id="will:123").isDepths)
        assertFalse(r.copy(type=RiftType.NORMAL).isDepths)
    }

    @Test fun runningChamberSurvivesWeeklyRollover() {
        val w = BattleWorld().refresh(100L,4)
        val live = w.rifts.single { it.isDepths }
        val gate = advance(BattleEngine.start(live,hero,CombatBuild(),path=Descent.VEIL))
        val next = w.copy(battle=gate).refresh(live.ends,4)
        assertEquals(gate,next.battle)
        assertEquals(2,next.rifts.count { it.isDepths })
        assertEquals(1,next.copy(battle=null).refresh(live.ends,4).rifts.count { it.isDepths })
    }
}

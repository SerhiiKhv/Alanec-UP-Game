package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class ArenaCommandTest {
    // Reproduce the sixth turn of training, including a dead first enemy.
    private fun training(): Fight {
        val r=Rift("training",RiftType.TRAINING,5,0L,Long.MAX_VALUE,42L)
        val hero=Fighter("hero",EnemyRole.HERO,387,305,144,83,atk=42.0,magic=20.0,
            defense=14.0,resist=12.0,speed=122.0,accuracy=1.0,crit=0.0)
        val tank=Fighter("e1_1",EnemyRole.TANK,251,94,atk=18.0,magic=12.0,
            defense=3.0,resist=7.0,speed=68.0,dodge=0.0)
        return Fight(r,listOf(hero,tank.copy(id="e1_0",role=EnemyRole.GRUNT,hp=0),tank),
            mapOf("world_echo" to 1),current="hero",sequence=17,heroTurns=6,energy=100)
    }

    @Test fun attackCommitsOneRollAndDoesNotRestoreTheGolem() {
        val before=training()
        val command=commandFor(before,"attack","e1_1")!!
        val after=command.resultFor(before)!!
        val hp=after.foes.last().hp
        assertTrue(hp in 1..93)
        assertEquals(hp,command.cue.afterHp["e1_1"])
        assertEquals(94-hp,after.dealt)
        assertTrue(after.sequence>before.sequence)
        assertNull(command.resultFor(after))
        assertNull(command.resultFor(before.copy(rift=before.rift.copy(seed=25L))))
        assertNull(command.resultFor(null))
        val next=if(after.heroTurn)after else commandFor(after,"enemy","e1_1")!!.after
        assertEquals(hp,next.foes.last().hp)
    }

    @Test fun titanConsumesChargeOnceEvenWhenTheHeroKeepsTheTurn() {
        val before=training()
        val command=commandFor(before,"ultimate","e1_1")!!
        val after=command.resultFor(before)!!
        assertEquals("Відлуння титана",command.cue.title)
        assertTrue(after.foes.last().hp<94)
        assertEquals(after.foes.last().hp,command.cue.afterHp["e1_1"])
        assertTrue(after.hero.shield>0)
        assertTrue(after.energy<100)
        assertEquals(after.energy,command.cue.afterEnergy)
        assertEquals(6,after.ultimateUsedAt)
        assertNull(command.resultFor(after))
        assertNull(commandFor(after,"ultimate","e1_1"))
        assertNull(commandFor(before.copy(energy=99),"ultimate","e1_1"))
    }

    @Test fun lethalAttackSettlesOnceAndTheOldActorCannotReappear() {
        val a=training()
        val f=a.copy(units=a.units.map { if(it.id=="e1_1")it.copy(hp=1) else it })
        val command=commandFor(f,"attack","e1_1")!!
        assertEquals(FightStatus.WON,command.after.status)
        assertEquals(0,command.cue.afterHp["e1_1"])
        assertNull(command.resultFor(command.after))
    }

    @Test fun repeatedHitsAlwaysUseLatestTurnAndMatchPreview() {
        var f=training()
        repeat(30) {
            if(f.status==FightStatus.ACTIVE) {
                val c=commandFor(f,if(f.heroTurn)"attack" else "enemy","e1_1")!!
                f=c.resultFor(f)!!
                assertEquals(f.foes.last().hp,c.cue.afterHp["e1_1"])
                assertNull(c.resultFor(f))
            }
        }
        assertEquals(FightStatus.WON,f.status)
    }
}

package com.example.sololeveling

import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class GuildBoardTest {
    @Test fun wallKeepsAllNineTapTargetsSeparateAndClearOfLamp(){
        val wall=Guild(week=2,pending=mapOf("RESCUE" to 1)).notices()
        assertEquals(Contract.values().toList(),wall.map { it.contract })
        for((i,a) in wall.withIndex()){
            val left=a.x-a.width/2
            val right=a.x+a.width/2
            val top=a.y-a.height/2
            assertTrue(left>.018f && right<.29f)
            assertTrue(top>.125f+.46f*right && a.y+a.height/2<.69f)
            if(a.y>.55f)assertTrue(right<.26f)
            for(b in wall.drop(i+1)){
                assertTrue(abs(a.x-b.x)>=(a.width+b.width)/2 || abs(a.y-b.y)>=(a.height+b.height)/2)
            }
        }
    }

    @Test fun oldBillSurvivesRotationUntilLastRewardAndOthersStayPinned(){
        for(week in 2L..3L){
            val initial=Guild(week=week)
            assertEquals(8,initial.notices().size)
            val old=initial.notices().single { it.contract.reputation>0 }
            val next=initial.copy(week=week+1,pending=mapOf(old.contract.name to 2))
            assertEquals(9,next.notices().size)
            assertTrue(next.notices().containsAll(initial.notices()))
            assertEquals(Seal.REWARD,next.seal(old.contract,"E"))
            assertTrue(old in next.copy(pending=mapOf(old.contract.name to 1)).notices())
            assertFalse(old in next.copy(pending=emptyMap()).notices())
        }
    }

    @Test fun badgeShowsAvailabilityProgressAndUnclaimedRewards(){
        val board=Guild(week=2,rep=19,progress=mapOf("GHOST" to 2,"PATROL" to 1))
        assertEquals(Seal.LOCKED,board.seal(Contract.WATCH,"E"))
        assertEquals(Seal.OPEN,board.copy(rep=20).seal(Contract.WATCH,"E"))
        assertEquals(Seal.LOCKED,board.seal(Contract.PURE,"D"))
        assertEquals("Виконано 2 з 5",board.noticeStatus(Contract.GHOST,"E"))
        assertEquals(Seal.COMPLETE,board.seal(Contract.PATROL,"E"))
        assertEquals(Seal.REWARD,board.copy(pending=mapOf("PATROL" to 1)).seal(Contract.PATROL,"E"))
    }
}

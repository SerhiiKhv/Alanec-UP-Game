package com.example.sololeveling

import java.util.Random
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class TerraceMotionTest {
    @Test fun draggingAndPinchingNeverUncoverTheBackground(){
        val rng=Random(371)
        var lens=TerraceLens.overlook
        repeat(5000){
            lens=lens.move(rng.nextFloat(),rng.nextFloat(),rng.nextFloat()-.5f,rng.nextFloat()-.5f,
                rng.nextFloat()*1.6f+.2f)
            assertTrue(lens.zoom in 1f..2.5f)
            assertTrue(abs(lens.x)+.5f<=lens.zoom*.5f+.0001f)
            assertTrue(abs(lens.y)+.5f<=lens.zoom*.5f+.0001f)
        }
        assertEquals(TerraceLens(),lens.move(.2f,.8f,.1f,.3f,.01f))
    }

    @Test fun telescopeIncludesTheSpireAndTheBridge(){
        val lens=TerraceLens.castle
        for((x,y) in listOf(.854f to .068f,.639f to .484f,.902f to .37f)){
            assertTrue((x-.5f)*lens.zoom+.5f+lens.x in 0f..1f)
            assertTrue((y-.5f)*lens.zoom+.5f+lens.y in 0f..1f)
        }
    }

    @Test fun cameraZoomStaysOnTheChosenLandmark(){
        val lens=TerraceLens().move(.8f,.3f,0f,0f,1.9f)
        assertEquals(.8f,.5f+.3f*lens.zoom+lens.x,.0001f)
        assertEquals(.3f,.5f-.2f*lens.zoom+lens.y,.0001f)
    }

    @Test fun capeFollowsGustsWithoutJumpingOnResume(){
        val cloth=Mantle()
        for(i in 0..120){
            cloth.advance(i/30f,1.5f)
            assertEquals(0f,cloth.bend(0f),0f)
        }
        val before=cloth.bend(1f)
        assertTrue(before>cloth.bend(.3f))
        cloth.advance(10000f,.15f)
        assertTrue(abs(before-cloth.bend(1f))<.08f)
        for(i in 1..150)cloth.advance(10000f+i/30f,0f)
        assertTrue(abs(cloth.bend(1f))<.001f)
    }

    @Test fun plantedFeetAndNoFoldoversInAllWeather(){
        val cols=TerracePose.COLS
        val rows=TerracePose.ROWS
        val step=2*(cols+1)
        for(aspect in listOf(.28f,.36f,.51f,2f/3f)){
            val pose=TerracePose(aspect,aspect>.6f)
            val v=pose.points
            for(i in 0..599){
                val t=i/30f
                pose.update(t,breeze(t,Sky.values()[i/120]))
                for(x in 0..cols){
                    val foot=step*rows+x*2
                    assertEquals((x.toFloat()/cols-.5f)*aspect,v[foot],.00001f)
                    assertEquals(1f,v[foot+1],.00001f)
                }
                fun area(a:Int,b:Int,c:Int)=(v[b]-v[a])*(v[c+1]-v[a+1])-(v[b+1]-v[a+1])*(v[c]-v[a])
                for(y in 0 until rows)for(x in 0 until cols){
                    val a=y*step+x*2
                    assertTrue(area(a,a+2,a+step)>0f)
                    assertTrue(area(a+step+2,a+step,a+2)>0f)
                }
            }
        }
    }
}

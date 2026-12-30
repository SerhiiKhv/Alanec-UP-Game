package com.example.sololeveling

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test

class OptimizationTest {
    @Test fun mi9TProCrops45PixelsAtEachEdge(){
        val v=TerraceViewport(2340f,1080f)
        assertEquals(0f,v.x(0f),.001f)
        assertEquals(-45f,v.y(0f),.001f)
        assertEquals(1125f,v.y(1f),.001f)
        assertEquals(540f,v.y(.5f),.001f)
        assertEquals(1170f,v.x(.5f),.001f)
    }

    @Test fun croppedTargetsStayAlignedAndReachable(){
        for(width in listOf(524f,698f,786f,851f,873f,952f)){
            val v=TerraceViewport(width,393f)
            assertEquals(v.width,2*v.height,0f)
            assertTrue(v.width>=width && v.height>=393)
            for((x,y,w,h) in listOf(
                listOf(.25f,.13f,.23f,.77f),listOf(.02f,.49f,.19f,.20f),
                listOf(.01f,.33f,.12f,.16f),listOf(.14f,.22f,.09f,.23f),
                listOf(.67f,.73f,.25f,.26f),listOf(.71f,.16f,.19f,.33f),
                listOf(.531f,.369f,.09f,.198f),listOf(.82f,.57f,.068f,.16f),
                listOf(.484f,.568f,.124f,.15f),listOf(.683f,.647f,.074f,.14f))){
                val (left,top,sw,sh)=v.touch(x,y,w,h)
                assertTrue(sw>=44 && sh>=44)
                assertTrue(left>=0 && top>=0 && left+sw<=width+.001f && top+sh<=393.001f)
                assertTrue(v.x(x+w/2).coerceIn(0f,width) in left..(left+sw+.001f))
                assertTrue(v.y(y+h/2).coerceIn(0f,393f) in top..(top+sh+.001f))
            }
        }
    }

    @Test(timeout=5000) fun turnsNeverBlockOnDiskAndExportWaitsForPriorWrites(){
        val worker=Executors.newSingleThreadExecutor()
        val queue=SaveQueue(worker)
        val gate=CountDownLatch(1)
        val started=CountDownLatch(1)
        try {
            val turns=mutableListOf<Int>()
            queue.enqueue { started.countDown();gate.await() }
            assertTrue(started.await(2,TimeUnit.SECONDS))
            repeat(100){ i->queue.enqueue { turns.add(i) } }
            assertTrue(turns.isEmpty())
            gate.countDown()
            assertEquals((0..99).toList(),queue.serial { turns.toList() })
            queue.serial { turns.clear() }
            queue.enqueue { turns.add(101) }
            queue.drain()
            assertEquals(listOf(101),turns)
        } finally {
            gate.countDown()
            worker.shutdownNow()
        }
    }
}

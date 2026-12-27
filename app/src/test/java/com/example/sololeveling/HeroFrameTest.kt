package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class HeroFrameTest {
    @Test fun terraceReachesEveryEdgeAndFeetStayOnRune(){
        for(width in listOf(280,320,360,393,411,600,840))
            for(height in listOf(280,460,550,620,720,810,990))
                for(stats in listOf(72,122,165))
                    for(controls in listOf(140,175,222))
                        for(title in listOf(0,34,60)){
                            val frame=HeroFrame(width,height,stats,controls,title,8,230)
                            assertTrue(frame.height>=height)
                            assertTrue(frame.artX<=0 && frame.artX+frame.artWidth>=width)
                            assertTrue(frame.artY<=0 && frame.artY+frame.artHeight>=frame.height)
                            assertTrue(abs(frame.artY+frame.artHeight*.685-frame.feet)<=.501)
                            assertTrue(frame.figureHeight>=230 && frame.figureY>stats)
                            assertTrue(frame.feet<frame.titleY)
                            assertEquals(frame.controlsY,frame.titleY+title)
                            assertEquals(frame.height,frame.controlsY+controls)
                        }
    }
    @Test fun standardViewportKeepsEverythingInView(){
        val frame=HeroFrame(393,620,74,140,36,8,245)
        assertEquals(620,frame.height)
        assertTrue(frame.figureHeight>345)
        assertTrue(frame.artX>=-24)
    }
    @Test fun smallDisplayCanScrollWhenLabelsWrap(){
        val frame=HeroFrame(300,450,146,192,55,8,240)
        assertTrue(frame.height>450)
        assertEquals(240,frame.figureHeight)
    }
    @Test fun mapPassageRemainsOnScreen(){
        for(w in listOf(280f,320f,393f,600f))
            for(h in listOf(400f,550f,685f,890f)){
                val map=MapFrame(w,h)
                assertTrue(map.left(.23f)>=0f && map.left(.23f)+map.markerWidth<=w)
                assertTrue(map.bottom(.102f) in 48f..map.height)
            }
    }
}

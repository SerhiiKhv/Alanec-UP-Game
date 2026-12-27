package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class IllustratedMapTest {
    @Test fun artworkCoversViewportAndKeepsLabelsInside() {
        for(width in listOf(280f,320f,360f,393f,411f,480f,600f,840f))
            for(ratio in listOf(.63f,1.0f,1.25f,1.4f,1.59f,1.7f,1.8f,2.0f,2.2f)) {
                val map=MapFrame(width,width*ratio)
                assertTrue(map.height>=width*ratio)
                assertTrue(map.artWidth>=width-.01f)
                assertTrue(map.artHeight>=map.height-.01f)
                assertEquals(941f/1672f,map.artWidth/map.artHeight,.0001f)
                val towns=ShopSite.values().map { it.x to it.y }
                val zones=Region.values().map { it.x to it.y }
                for(points in listOf(towns,zones)) {
                    for((x,y) in points) {
                        assertTrue(map.left(x)>=0f)
                        assertTrue(map.left(x)+map.markerWidth<=width+.01f)
                        assertTrue(map.bottom(y) in 75f..map.height)
                    }
                    for((x,y) in points) for((xx,yy) in points) if(x!=xx || y!=yy) {
                        val vertical=if(points==towns) .245f else .16f
                        assertTrue(kotlin.math.abs(map.left(x)-map.left(xx))>=map.markerWidth ||
                            kotlin.math.abs(y-yy)>=vertical)
                    }
                }
            }
    }

    @Test fun allFourActualDoorwaysLeadToTheRightShopOnTallAndShortPhones() {
        val entrances=listOf(272 to 508,716 to 488,231 to 1066,759 to 1062)
        assertEquals(entrances.size,ShopSite.values().size)
        for(height in listOf(440f,573f,640f,690f,756f)) {
            val frame=MapFrame(360f,height)
            entrances.forEachIndexed { index,(x,y) ->
                val px=(frame.width-frame.artWidth)/2+frame.artWidth*x/941f
                val py=frame.artHeight*y/1672f
                val matches=ShopSite.values().filter { site ->
                    px in frame.left(site.x)..(frame.left(site.x)+frame.markerWidth) &&
                        py in (frame.bottom(site.y)-frame.artHeight*.245f)..frame.bottom(site.y)
                }
                assertEquals(listOf(ShopSite.values()[index]),matches)
            }
        }
    }
}

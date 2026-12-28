package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class WideWorldTest {
    // Content bounds after the navigation rail, title and device insets.
    private val screens=listOf(462 to 189, 560 to 221, 652 to 269, 692 to 304,
        745 to 333, 824 to 335, 930 to 368, 1160 to 668)

    @Test fun everyCapitalEntranceCanBeReachedWithoutClipping() {
        for ((w,h) in screens) {
            val plan=CapitalPlan(w.toFloat(),h.toFloat())
            assertTrue(plan.wide)
            assertEquals(2f,plan.width/plan.height,.001f)
            assertEquals(capitalSites.map{it.id}.toSet(),plan.sites.map{it.id}.toSet())
            for(site in plan.sites){
                val start=plan.point(CityCamera(),site.x,site.y)
                val view=plan.gesture(CityCamera(),0f,0f,w/2f-start.x,h/2f-start.y,1f)
                val at=plan.point(view,site.x,site.y)
                val cy=at.y-if(site.label)16 else 0
                assertTrue(site.title,at.x in 30f..(w-30f) && cy in 24f..(h-24f))
                val top=plan.point(view,0f,0f)
                val bottom=plan.point(view,1f,1f)
                assertTrue(top.x<=.01f && top.y<=.01f && bottom.x>=w-.01f && bottom.y>=h-.01f)
            }
        }
    }

    @Test fun fourStallsRemainDistinctAndVisibleAfterPanning() {
        for ((w,h) in screens) {
            val plan=CapitalPlan(w.toFloat(),h.toFloat())
            assertEquals(stallSites.map{it.id},plan.shops.map{it.id})
            val camera=plan.market(plan.clamp(CityCamera(3f,123f,-241f)))
            val pins=plan.shops.map{plan.point(camera,it.x,it.y)}
            pins.forEachIndexed { i,p ->
                assertTrue("stall $i at $p",p.x in 52f..(w-52f) && p.y in 24f..(h-46f))
                pins.drop(i+1).forEach{q-> assertTrue(abs(p.x-q.x)>=104f || abs(p.y-q.y)>=70f)}
            }
        }
    }

    @Test fun mapAndAnchorsHaveTheSameAspectRatio() {
        for ((w,h) in screens) {
            val f=MapFrame(maxOf(580,w,2*h).toFloat(),h.toFloat(),true)
            assertEquals(f.artWidth/2,f.height,.001f)
            for(x in listOf(.17f,.18f,.51f,.847f,.852f)){
                assertEquals(f.artWidth*x,f.left(x)+f.markerWidth/2,.01f)
            }
            assertTrue(f.bottom(.335f)>=94f && f.bottom(.96f)<=f.height)
        }
    }
}

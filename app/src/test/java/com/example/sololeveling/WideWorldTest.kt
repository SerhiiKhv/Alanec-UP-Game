package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class WideWorldTest {
    // Content bounds after the navigation rail, title and device insets.
    private val screens=listOf(462 to 189, 560 to 221, 652 to 269, 692 to 304,
        745 to 333, 824 to 335, 930 to 368, 1160 to 668)

    @Test fun rightRailKeepsDirectAndReturnDestinationsVisible() {
        for((_,height) in screens)for(cell in listOf(48,58,79)){
            var offset=0
            for(tab in listOf(4,2,3,0,1,4,0)){
                val top=8+tab*cell
                val visible=top>=offset && top+cell<=offset+height
                val target=railScrollTarget(offset,tab,cell,height,8)
                if(visible)assertEquals(offset,target)
                assertTrue(target in 0..maxOf(0,16+5*cell-height))
                assertTrue(top-target>=0 && top+cell-target<=height)
                offset=target
            }
        }
    }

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

    @Test fun onlyZoomingNearTheSquareRevealsTheStalls() {
        for ((w,h) in screens) {
            val plan=CapitalPlan(w.toFloat(),h.toFloat())
            val overview=plan.clamp(CityCamera(.5f))
            assertEquals(CityCamera(),overview)
            assertTrue(plan.width<maxOf(880f,w*1.38f,h*2f) || plan.width==h*2f)
            val fountain=plan.point(overview,.307f,.469f)
            assertFalse(plan.reachesMarket(overview,fountain))
            val near=plan.gesture(overview,fountain.x,fountain.y,0f,0f,1.5f)
            assertTrue(plan.reachesMarket(near,fountain))
            val far=plan.gesture(overview,w*.75f,h*.5f,0f,0f,1.5f)
            assertFalse(plan.reachesMarket(far,CityPoint(w*.75f,h*.5f)))
            assertTrue(plan.reachesMarket(plan.market(overview)))
            assertEquals(1f,plan.gesture(near,fountain.x,fountain.y,0f,0f,.2f).scale,.001f)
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

    @Test fun shelfFollowsThePaintedCounterAndLeavesSpaceForPriceTags() {
        // Distances from the lower edge of each original shop painting.
        val apron=listOf(130,133,141,138)
        for((w,h) in screens+listOf(765 to 394,1148 to 591,960 to 540,560 to 270)){
            for(vendor in apron.indices){
                val shelf=ShopLayout(w.toFloat(),h.toFloat(),vendor)
                val scale=maxOf(w/1254f,h/623f)
                val expected=h-apron[vendor]*scale
                assertEquals(expected,shelf.top+shelf.icon,scale*1.1f)
                assertTrue(shelf.top>=90f)
                assertTrue(shelf.icon in 36f..82f)
                assertTrue(shelf.contact+shelf.labelGap+33f<=h)
            }
        }
    }

    @Test fun oneCounterKeepsEveryVendorLotAndItsOwnRestockCycle() {
        val day=java.time.LocalDate.of(2026,12,29)
        val open=intArrayOf(2,3,4,5,6,7)
        val offers=shopOffers(day.toEpochDay(),202653,open,open)
        val tomorrow=shopOffers(day.toEpochDay()+1,202653,open,open)
        for(vendor in 0..3){
            val group=counterOffers(offers,vendor)
            assertEquals(5,group.size)
            assertEquals(5,group.map{it.key}.distinct().size)
            assertEquals(offers.filter{it.vendor==vendor}.toSet(),group.toSet())
            assertTrue(group.take(4).all{it.key.startsWith("md")})
            assertTrue(group.last().key.startsWith("mw"))
            assertEquals(listOf(group.last()),group.filter{it in tomorrow})
        }
        val monday=java.time.LocalDate.of(2027,1,4)
        assertEquals(day.plusDays(1),restockDate(day,false))
        assertEquals(monday,restockDate(day,true))
        assertEquals(monday,restockDate(monday.minusDays(1),false))
        assertEquals(monday.plusWeeks(1),restockDate(monday,true))
    }
}

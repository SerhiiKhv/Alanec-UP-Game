package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class CapitalPlanTest {
    private val phones=listOf(320 to 506,360 to 548,393 to 634,411 to 712,432 to 820,600 to 850)
    @Test fun overviewFitsAndLeavesRoomForPalace(){
        assertEquals(12,capitalSites.map{it.id}.distinct().size)
        assertEquals(6,capitalSites.count{it.label})
        for((w,h) in phones){
            val plan=CapitalPlan(w.toFloat(),h.toFloat())
            val sites=capitalSites.map{site->
                val at=plan.point(CityCamera(),site.x,site.y)
                val cy=at.y-if(site.label)16 else 0
                assertTrue(site.id,at.x in 24f..(w-24f) && cy in 20f..(h-24f))
                CityPoint(at.x,cy)
            }
            sites.forEachIndexed{i,a->sites.drop(i+1).forEach{b->
                assertTrue("points $a and $b",abs(a.x-b.x)>=48 || abs(a.y-b.y)>=48)
            }}
            for(b in cityBuildings){
                val at=plan.point(CityCamera(),b.x-b.width/2,b.bottom)
                assertTrue(b.id,at.x>=0 && at.x+b.width*plan.width<=w && at.y<=h)
            }
        }
    }
    @Test fun districtZoomKeepsAllFourShopsUsable(){
        assertEquals(listOf("stall0","stall1","stall2","stall3"),stallSites.map {it.id})
        for((w,h) in phones){
            val plan=CapitalPlan(w.toFloat(),h.toFloat())
            for(c in listOf(CityCamera(),CityCamera(3.4f,100f,-90f))){
                val end=plan.market(c)
                assertTrue(end.scale>=2.5f)
                assertEquals(end.scale,c.towards(end,1f).scale,.001f)
                for(s in stallSites){
                    val p=plan.point(end,s.x,s.y)
                    assertTrue(s.title,p.x in 49f..(w-49f) && p.y in 80f..(h-104f))
                }
            }
        }
    }
    @Test fun pinchAndPanDoNotDetachLandmarks(){
        val plan=CapitalPlan(393f,634f)
        val point=plan.point(CityCamera(),.754f,.514f)
        val cam=plan.gesture(CityCamera(),point.x,point.y,0f,0f,1.9f)
        val bank=plan.point(cam,.754f,.514f)
        assertEquals(point.x,bank.x,.01f)
        assertEquals(point.y,bank.y,.01f)
        for(dx in listOf(-5000f,5000f)){
            val far=plan.clamp(CityCamera(12f,dx,dx))
            assertEquals(3.4f,far.scale,.001f)
            val corner=plan.point(far,0f,0f)
            val bottom=plan.point(far,1f,1f)
            assertTrue(corner.x<=.01f && corner.y<=plan.sky*far.scale+.01f)
            assertTrue(bottom.x>=392.99f && bottom.y>=633.99f)
        }
    }
    @Test fun potionOnlyHarvestsRipeBedsOnceAndCountsForTavern(){
        val day=20732L
        val s=DistrictState(beds=listOf(Bed(Crop.MOON,999),Bed(Crop.THORN,1000),Bed(Crop.BARK,1001)),jobDay=day,job=Errand.GARDEN)
        val w=BattleWorld(district=s,materials=allMaterials(1))
        val gear=GearData(gold=15)
        val action=CityOrder(Service.HARVEST_READY)
        val receipt=w.transact(gear,7,day,1000,action)!!
        assertEquals(gear,receipt.gear)
        val after=receipt.world
        assertEquals(listOf(null,null,s.beds[2]),after.district.beds)
        assertEquals(4,after.materials.countOf(MaterialDrop.ESSENCE))
        assertEquals(4,after.materials.countOf(MaterialDrop.FANG))
        assertEquals(1,after.materials.countOf(MaterialDrop.PLATE))
        assertTrue(after.district.done)
        assertNull(after.transact(gear,7,day,1000,action))
        assertNotNull(after.transact(gear,7,day,1001,action))
    }
}

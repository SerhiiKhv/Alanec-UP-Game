package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class CapitalLifeTest {
    @Test fun guardPostsAndWalkingLanesStayOffTheCounters(){
        // Limits read from the 1774 × 887 panorama, including the canopies.
        val stalls=listOf(
            listOf(360,321,505,412),listOf(574,321,712,414),
            listOf(355,425,506,519),listOf(594,425,741,519))
        fun checkPaving(x:Float,y:Float,radius:Float){
            for((left,top,right,bottom) in stalls){
                assertTrue("Feet at $x,$y overlap a stall",
                    y<top || y>bottom || x+radius<left || x-radius>right)
            }
        }
        assertEquals(2,wideMarket.posts.size)
        for(post in wideMarket.posts){
            assertTrue(post.x in 522f..571f && post.y in 520f..529f)
            for(i in 0..35)checkPaving(post.x,post.y-i,9f)
        }
        for(ground in listOf(wideMarket,tallMarket)){
            assertEquals(9,ground.lanes.size)
            for(lane in ground.lanes)for(step in 0..360){
                val angle=Math.toRadians(step.toDouble())
                val x=lane.x+lane.across*kotlin.math.sin(angle).toFloat()
                val y=lane.y+lane.depth*kotlin.math.cos(angle).toFloat()
                if(ground==wideMarket)checkPaving(x,y,9f)
                for(post in ground.posts){
                    assertTrue(kotlin.math.abs(post.x-x)>16f || kotlin.math.abs(post.y-y)>22f)
                }
            }
        }
    }

    private val screens=listOf(462 to 189,560 to 221,652 to 269,824 to 335,930 to 368,
        1160 to 668,320 to 506,393 to 634)

    @Test fun activityFollowsLightAndWeather(){
        val now=climate(1700000000000L)
        fun activity(sun:Sun,sky:Sky=Sky.CLEAR)=streetActivity(now.preview(sun,sky,null))
        val morning=activity(Sun.MORNING)
        val evening=activity(Sun.EVENING)
        assertTrue(morning.walkers>evening.walkers)
        assertTrue(morning.birds>evening.birds)
        assertTrue(morning.lamps<evening.lamps)
        assertTrue(activity(Sun.MORNING,Sky.RAIN).walkers<morning.walkers)
        assertEquals(0,activity(Sun.NIGHT).birds)
        for(sun in Sun.values())for(sky in Sky.values()){
            val a=activity(sun,sky)
            assertTrue(a.lamps in 0f..1f && a.walkers in 1..9 && a.birds in 0..6)
        }
    }

    @Test fun everyDoorCanBeVisitedFromMapOrSquareAndCameraReturns(){
        for((w,h) in screens){
            val plan=CapitalPlan(w.toFloat(),h.toFloat())
            val view=plan.clamp(CityCamera(1.92f,136f,-253f))
            assertFalse(plan.namesAt(1f))
            assertTrue(plan.namesAt(view.scale))
            val all=(plan.sites+plan.shops).map { it.id }+"caravan"
            for(id in all)for(start in listOf(CityCamera(),view,plan.market(view),plan.clamp(CityCamera(3.4f,-432f,121f)))){
                val end=plan.approach(start,id)
                val door=plan.entrance(id)
                val at=plan.point(end,door.x,door.y)
                assertTrue("$id in $w × $h at $at",at.x in 0f..plan.w && at.y in 0f..plan.h)
                assertTrue(end.scale in start.scale..3.4f)
                for(i in 0..10){
                    val cam=start.towards(end,i*.1f)
                    val safe=plan.clamp(cam)
                    assertEquals(cam.dx,safe.dx,.001f)
                    assertEquals(cam.dy,safe.dy,.001f)
                }
                assertEquals(start,start.towards(end,0f))
            }
        }
    }

    @Test fun fountainStaysTouchableBetweenStalls(){
        for((w,h) in screens){
            val plan=CapitalPlan(w.toFloat(),h.toFloat())
            val cam=plan.market(CityCamera())
            val door=plan.entrance("market")
            val p=plan.point(cam,door.x,door.y)
            assertTrue(p.y in 55f..h-22f)
            for(stall in plan.shops){
                val pin=plan.point(cam,stall.x,stall.y)
                assertTrue(kotlin.math.abs(pin.x-p.x)>=45f)
            }
        }
    }

    @Test fun inspectionAndGesturesStayAboveTheCounter(){
        assertEquals(5,stallCurios.size)
        for((w,h) in screens.filter{ it.first>it.second })for(vendor in 0..4){
            val layout=ShopLayout(w.toFloat(),h.toFloat(),vendor)
            val objectAt=stallCurios[vendor].first()
            assertTrue(layout.x(objectAt.x*1254f) in w*.27f..w*.73f)
            assertTrue(layout.y(objectAt.y*623f) in 22f..layout.top)
            assertTrue(layout.y(346f)<=layout.top+1f)
            assertEquals(h.toFloat(),layout.y(623f),.001f)
            assertTrue(layout.x(0f)<=.001f && layout.x(1254f)>=w-.001f)
            assertFalse(layout.compactTag(1f))
            for(scale in listOf(1f,1.3f,1.6f,2f)){
                val lines=if(layout.compactTag(scale))14f else 27f
                assertTrue(layout.contact+layout.tagGap(scale)+lines*scale+5f<=h)
            }
        }
    }

    @Test fun handMotionNeverFoldsATriangleOrMovesTheShelf(){
        val cols=MerchantPose.COLS
        val rows=MerchantPose.ROWS
        val stride=(cols+1)*2
        for(vendor in 0..4){
            val layout=ShopLayout(824f,335f,vendor)
            val pose=MerchantPose(layout)
            val p=pose.points
            fun area(a:Int,b:Int,c:Int)=(p[b]-p[a])*(p[c+1]-p[a+1])-(p[b+1]-p[a+1])*(p[c]-p[a])
            pose.update(0f,0f)
            val original=p.copyOf()
            var moved=false
            for(frame in 0..48){
                pose.update(frame*.15f,if(frame%2==0)1f else 0f)
                for(row in 0 until rows)for(col in 0 until cols){
                    val a=row*stride+col*2
                    val d=a+stride+2
                    if(area(a,a+2,a+stride)<=0 || area(d,d-2,d-stride)<=0)
                        fail("Folded mesh at $vendor / $frame / $row / $col")
                    if(p[a]!=original[a] || p[a+1]!=original[a+1]){
                        moved=true
                        assertTrue(p[a+1]<layout.contact)
                        assertTrue(MerchantPose.HEIGHT*row.toFloat()/rows<422f)
                    }
                }
            }
            assertTrue(moved)
        }
    }

    @Test fun maskedSellerLeavesOnlyStationaryWallBehind(){
        val width=17
        val pixels=IntArray(width*14){it+1}
        val mask=IntArray(pixels.size)
        for(y in 0..12)for(x in 2..12){
            if(y in 4..7 && x in 4..6)continue // space between an arm and the body
            val index=y*width+x
            mask[index]=if(x==2)0x02000000 else -1
            pixels[index]=-1
        }
        extendShopWall(pixels,mask,width)
        for(i in pixels.indices){
            if(mask[i]==0)assertEquals(i+1,pixels[i])
            else{
                assertTrue(pixels[i]>0)
                assertEquals(0,mask[pixels[i]-1])
            }
        }
        assertEquals(4*width+5,pixels[4*width+3])
    }
}

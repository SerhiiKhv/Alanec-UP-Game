package com.example.sololeveling

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.*
import kotlin.math.*

internal data class StreetActivity(val walkers:Int,val birds:Int,val pace:Float,val lamps:Float)

// Foot positions on the painted paving, in source pixels. The sentries face
// the entrance to the square, clear of both the awnings and the walking lane.
internal data class MarketLane(val x:Float,val y:Float,val across:Float,val depth:Float)
internal class MarketGround(val fountain:CityPoint,val posts:List<CityPoint>,val lanes:List<MarketLane>)
internal val wideMarket=MarketGround(CityPoint(544f,424f),
    listOf(CityPoint(529f,524f),CityPoint(565f,524f)),listOf(
        MarketLane(546f,481f,24f,3f), MarketLane(438f,418f,32f,2f),
        MarketLane(647f,420f,32f,2f), MarketLane(537f,363f,21f,4f),
        MarketLane(346f,397f,4f,26f), MarketLane(745f,390f,6f,25f),
        MarketLane(546f,466f,19f,2f), MarketLane(339f,474f,5f,18f),
        MarketLane(754f,474f,3f,13f)))
internal val tallMarket=MarketGround(CityPoint(332f,610f),
    listOf(CityPoint(315f,693f),CityPoint(357f,693f)),listOf(
        MarketLane(332f,659f,27f,3f), MarketLane(266f,614f,12f,9f),
        MarketLane(404f,614f,12f,9f), MarketLane(334f,573f,38f,3f),
        MarketLane(282f,585f,15f,4f), MarketLane(393f,587f,19f,5f),
        MarketLane(330f,646f,31f,3f), MarketLane(278f,635f,13f,3f),
        MarketLane(391f,636f,16f,3f)))
internal fun streetActivity(air:Climate):StreetActivity {
    val (people,pigeons)=when(air.sun){
        Sun.DAWN->3 to 3
        Sun.MORNING->7 to 6
        Sun.DAY->9 to 5
        Sun.DUSK->6 to 3
        Sun.EVENING->4 to 1
        Sun.NIGHT->2 to 0
    }
    val wet=air.weight(Sky.RAIN)+air.weight(Sky.THUNDER)+air.weight(Sky.SNOW)*.6f
    return StreetActivity(max(1,people-(wet*3).roundToInt()),max(0,pigeons-(wet*5).roundToInt()),
        .86f+.17f*air.lighting.light+.16f*wet,1f-.88f*air.lighting.light)
}

private val shine=Color(0xffffcf74)
private val edge=Color(0xff27192c)
private val water=Color(0xffb4edff)
private val pennant=Brush.verticalGradient(listOf(Color(0xffffcb66),Color(0xff73328f),Color(0xff451369)),0f,15f)
private fun halo(c:Color)=Brush.radialGradient(listOf(c,c.copy(alpha=.28f),Color.Transparent),Offset.Zero,1f)
private val lamp=halo(shine)
private val spray=halo(water)

internal fun DrawScope.lightPool(brush:Brush,x:Float,y:Float,r:Float,alpha:Float,aspect:Float=1f){
    if(alpha<=0f)return
    translate(x,y){scale(r,r*aspect,Offset.Zero){
        drawCircle(brush,1f,Offset.Zero,alpha=alpha.coerceAtMost(1f))
    }}
}

// Water follows short ballistic arcs into the pool. Ripples flatten into the perspective plane.
private fun DrawScope.fountain(t:Float,night:Float,wide:Boolean){
    val crown=if(wide)-43f else -24f
    lightPool(spray,0f,-6f,52f,.3f+.27f*night,.44f)
    for(i in 0..6){
        val p=(i/7f+t*.7f)%1f
        val r=11f+29f*p
        drawOval(water.copy(.65f*(1f-p)),Offset(-r,-r*.257f),Size(2*r,r*.514f),style=Stroke(1.25f))
    }
    for(i in 0..9){
        val side=if(i%2==0)1f else -1f
        val v=i%5
        val lip=if(v<2)crown else -23f
        val x=side*(if(v<2)9f else 17f)
        val speed=side*(6f+v*2.4f)
        val phase=(t*1.45f+i*.167f)%1f
        val rise=12f+4f*sin(t*2f+i)
        val endY=if(v==4)3f else -2f
        fun drop(p:Float)=Offset(x+speed*p,lip+(endY-lip)*p*p-rise*p*(1f-p))
        drawLine(water.copy(.77f),drop(phase),drop(min(1f,phase+.083f)),1.3f,StrokeCap.Round)
        val splash=drop(1f)
        drawCircle(Color.White.copy(.85f*(1f-phase)),1.2f,splash+Offset(5f*side*phase,14f*phase*(phase-1f)))
    }
    if(wide)repeat(16){i->
        val u=(t*1.08f+i*.067f)%1f
        drawCircle(water.copy((1f-u)*.9f),1.35f,Offset((i%7-3)*u*3f,crown-4f-79f*u*(1f-u)))
    }
}

private fun DrawScope.flag(x:Float,y:Float,t:Float,wind:Float,path:Path){
    translate(x,y){
        val bend=wind*(4f+2f*sin(t*2.8f+x))
        path.reset()
        path.moveTo(0f,0f)
        path.cubicTo(-8f,-3f,-14f,3f,-22f,-bend)
        path.lineTo(-18f,5f-bend)
        path.lineTo(-22f,11f-bend)
        path.quadraticBezierTo(-12f,14f+bend*.45f,0f,11f)
        path.close()
        drawPath(path,pennant)
        drawPath(path,shine,style=Stroke(.85f))
        drawCircle(shine,2f,Offset(-8f,5.5f))
        drawLine(edge,Offset.Zero,Offset(0f,21f),1.6f)
        drawCircle(shine,1.55f,Offset(0f,-1f))
    }
}

// Bounds, hem and joints in the 768 x 512 square_life atlas. The guard keeps
// both boots planted. Walkers lift alternating feet under the moving coat.
private data class Figure(val left:Int,val right:Int,val feet:Int,val hem:Int,
                          val split:Int,val back:Int,val front:Int,val angle:Float)
private val figures=listOf(
    Figure(27,181,251,217,106,67,133,24f),
    Figure(219,364,254,171,291,275,308,22f),
    Figure(393,557,252,201,484,453,515,24f),
    Figure(609,720,255,255,0,0,0,0f)
)
private fun DrawScope.passer(art:ImageBitmap,tint:ColorFilter,x:Float,y:Float,stride:Float,
                             kind:Int,face:Float,height:Float){
    val f=figures[kind]
    val guard=kind==3
    val unit=height/f.feet
    translate(x,y){
        drawOval(Color(0x580f0716),Offset(-height*.34f,-1.8f),Size(height*.64f,3.6f))
        scale(unit*face,unit,Offset.Zero){
            translate(-(f.left+f.right)*.5f,-f.feet.toFloat()){
                fun piece(left:Int,right:Int,top:Int,bottom:Int){
                    val src=IntOffset(left,top)
                    val size=IntSize(right-left,bottom-top)
                    drawImage(art,src,size,src,size,colorFilter=tint,filterQuality=FilterQuality.Medium)
                }
                val step=sin(stride)
                val lift=if(guard)0f else (1f-abs(step))*5f
                if(!guard){
                    for(side in -1..1 step 2){
                        val trailing=side<0
                        val pivot=Offset((if(trailing)f.back else f.front).toFloat(),f.hem.toFloat())
                        val turn=side*f.angle*(1f-step)
                        translate(0f,-max(0f,cos(stride)*side)*9f){
                            rotate(turn,pivot){
                                piece(if(trailing)f.left else f.split,if(trailing)f.split else f.right,
                                    f.hem-6,f.feet)
                            }
                        }
                    }
                }
                rotate(if(guard)step*.64f else step*1.3f,Offset((f.left+f.right)*.5f,f.hem.toFloat())){
                    translate(0f,-lift){
                        piece(f.left,f.right,0,min(f.feet,f.hem+6))
                    }
                }
            }
        }
    }
}

private val birds=listOf(
    IntRect(7,319,168,470),IntRect(195,367,366,462),
    IntRect(392,272,560,480),IntRect(574,337,766,483)
)
private fun DrawScope.pigeon(art:ImageBitmap,tint:ColorFilter,t:Float,i:Int,flight:Float){
    val a=t*.72f+i*4f
    val dir=if(i%2==0)-1f else 1f
    val x=(i%3-1)*23f+cos(a)*7f+dir*flight*53f
    val y=45f+13f*(i/3)+4f*sin(a)
    val pose=when{
        flight>0f->if(sin(t*28f+i)>0f)2 else 3
        sin(a*3f)>.55f->1
        else->0
    }
    val src=birds[pose]
    val size=if(flight>0f)20f else 11.5f
    val unit=size/src.width
    drawOval(Color(0x550d1022),Offset(x-5f,y-1f),Size(10f,2.2f))
    val foot=when(pose){2->.73f;3->.4f;else->.96f}
    translate(x,y-abs(sin(6f*a))*.6f-flight*76f){
        scale(unit*dir,unit,Offset.Zero){
            drawImage(art,src.topLeft,src.size,IntOffset(-src.width/2,-(src.height*foot).roundToInt()),
                src.size,colorFilter=tint,filterQuality=FilterQuality.Medium)
        }
    }
}

private val wideLights=listOf(321f to 367f,754f to 361f,957f to 451f,1145f to 447f,
    1394f to 441f,440f to 582f,519f to 520f,578f to 520f,871f to 842f,1528f to 176f)
private val tallLights=listOf(228f to 553f,381f to 706f,473f to 674f,548f to 1284f,803f to 335f)
private val wideFlags=listOf(244f to 87f,319f to 80f,416f to 82f,486f to 97f,
    775f to 35f,1055f to 34f,488f to 325f,699f to 333f)
private val tallFlags=listOf(245f to 487f,485f to 553f,847f to 282f,624f to 70f)

@Composable
internal fun CapitalLife(plan:CapitalPlan,cam:CityCamera,air:Climate,time:LongState,scatter:Long) {
    val activity=remember(air){streetActivity(air)}
    val art=ImageBitmap.imageResource(R.drawable.square_life)
    val tint=remember(air.lighting.light){
        ColorFilter.tint(lerp(Color(0xffa09aca),Color.White,air.lighting.light),BlendMode.Modulate)
    }
    val cloth=remember { Path() }
    val wide=plan.wide
    val ground=if(wide)wideMarket else tallMarket
    val top=plan.point(cam,0f,0f)
    Canvas(Modifier.fillMaxSize()){
        val t=time.longValue/1000f
        val wind=breeze(t,air)
        translate(top.x*density,top.y*density){
            scale(plan.width*cam.scale*density/(if(wide)1774f else 1122f),
                plan.height*cam.scale*density/(if(wide)887f else 1402f),Offset.Zero){
                for((x,y) in if(wide)wideLights else tallLights){
                    lightPool(lamp,x,y,33f,activity.lamps*(.52f+.09f*sin(4f*t+x)))
                }
                for((x,y) in if(wide)wideFlags else tallFlags)flag(x,y,t,wind,cloth)
                if(wide){
                    // Sentinels flank the guild stairs, with another pair by the southern gate.
                    for(sign in -1..1 step 2){
                        passer(art,tint,957f+sign*42f,480f,t*.9f+sign,3,-sign.toFloat(),33f)
                        passer(art,tint,868f+sign*29f,853f,t+sign,3,-sign.toFloat(),40f)
                    }
                }
                fun walk(i:Int){
                    val lane=ground.lanes[i]
                    val a=t*.52f*activity.pace+i*2.4f
                    val x=lane.x+lane.across*sin(a)
                    val y=lane.y+lane.depth*cos(a)
                    val stride=if(lane.across>=lane.depth)x else y
                    val height=if(y<ground.fountain.y)26f else 31f+i%3
                    passer(art,tint,x,y,stride*.23f+i,i%3,if(cos(a)>=0f)1f else -1f,
                        if(wide)height else height*.66f)
                }
                for(i in 3 until min(6,activity.walkers))walk(i)
                translate(ground.fountain.x,ground.fountain.y){
                    val distance=if(wide)1f else .78f
                    scale(distance,distance,Offset.Zero){
                        fountain(t,activity.lamps,wide)
                        val elapsed=(time.longValue-scatter)/1000f
                        if(elapsed in 0f..1.2f){
                            val p=elapsed/1.2f
                            val r=5f+p*39f
                            drawOval(Color.White.copy(.92f*(1f-p)),Offset(-r,-r*.28f),Size(2*r,r*.56f),style=Stroke(2.7f))
                            lightPool(spray,0f,-4f,52f,.66f*(1f-p),.48f)
                        }
                        repeat(activity.birds){i->
                            val p=((elapsed-i*.1f)/3f).coerceIn(0f,1f)
                            pigeon(art,tint,t,i,if(p>=1f)0f else sin(p*PI.toFloat())*.98f)
                        }
                    }
                }
                for(i in 0 until activity.walkers)if(i !in 3..5)walk(i)
                ground.posts.forEachIndexed { i,p->
                    passer(art,tint,p.x,p.y,t+i,3,if(i==0)1f else -1f,if(wide)35f else 23f)
                }
                plan.shops.forEachIndexed { i,site->
                    val x=site.x*(if(wide)1774f else 1122f)
                    val y=site.y*(if(wide)887f else 1402f)
                    val pulse=.5f+.5f*sin(t*2.3f+i)
                    lightPool(lamp,x,y+20f,47f,(.18f+.11f*pulse)*(.6f+activity.lamps),.49f)
                    for(j in -3..3){
                        val at=Offset(x+j*14f,y-12f+j*(if(i%2==0)-1.3f else 1.3f))
                        val end=abs(j)==3
                        val bulb=at+Offset(wind*sin(t*2f+i+j*.16f)*(if(end)4f else 2f),if(end)10f else 5f)
                        drawLine(edge,at,bulb,1f)
                        if(end)drawOval(edge,bulb-Offset(4f,5f),Size(8f,10f))
                        drawCircle(shine,if(end)3.1f else 2.05f,bulb)
                        lightPool(lamp,bulb.x,bulb.y,if(end)21f else 9f,activity.lamps*(.56f+.19f*sin(t*2f+j)))
                    }
                }
            }
        }
    }
}

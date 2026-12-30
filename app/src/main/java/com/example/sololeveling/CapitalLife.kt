package com.example.sololeveling

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*

internal data class StreetActivity(val walkers:Int,val birds:Int,val pace:Float,val lamps:Float)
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
private val steel=Color(0xffadbdd9)
private val water=Color(0xffb4edff)
private val wool=listOf(0xff763261,0xff257573,0xffa74337,0xff3e507f,0xff905b31).map { Color(it) }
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

// Units in the town illustration. Each stride has a planted foot, a bent knee and a swinging arm.
private fun DrawScope.passer(x:Float,y:Float,stride:Float,coat:Color,guard:Boolean,face:Float,scale:Float){
    translate(x,y){
        scale(scale*face,scale,Offset.Zero){
            drawOval(Color(0x660f0716),Offset(-7f,-1.65f),Size(14f,3.1f))
            val bob=abs(sin(stride))*.8f
            val hip=Offset(0f,-8f-bob)
            for(d in -1..1 step 2){
                val step=sin(stride)*d
                val lift=max(0f,cos(stride)*d)
                val knee=hip+Offset(step*1.95f+lift*1.6f,4f)
                val foot=Offset(3.65f*step,-1.6f*lift)
                drawLine(edge,hip,knee,2.35f)
                drawLine(edge,knee,foot,1.8f)
                drawLine(edge,foot,foot+Offset(1.6f,0f),1.6f)
            }
            translate(0f,-bob){
                val swing=sin(stride)
                drawLine(edge,Offset(-2f,-15f),Offset(-3.4f-swing,-5f),7.5f)
                drawLine(coat,Offset(-2f,-15f),Offset(-3.4f-swing,-5f),5.8f)
                drawOval(edge,Offset(-4.5f,-18.5f),Size(9f,12f))
                drawOval(if(guard)steel else coat,Offset(-3.6f,-18f),Size(7f,10f))
                drawLine(shine,Offset(-3.4f,-10f),Offset(3f,-10f),1.1f)
                drawCircle(edge,3.7f,Offset(0f,-20f))
                drawCircle(Color(0xfff5b783),2.8f,Offset(.6f,-20f))
                drawOval(if(guard)steel else Color(0xff56311d),Offset(-3.4f,-24f),Size(6.9f,5.2f))
                drawLine(shine,Offset(-2f,-23f),Offset(.5f,-23.4f),.8f)
                val hand=Offset(if(guard)5f else -swing*4.7f,-10.5f-abs(swing))
                drawLine(edge,Offset(-1f,-16f),hand,3.6f,StrokeCap.Round)
                drawLine(coat,Offset(-1f,-16f),hand,2.4f)
                drawCircle(shine,1.25f,hand)
                if(guard){
                    drawLine(edge,Offset(5f,-1f),Offset(6.5f,-29f),1.6f)
                    drawLine(steel,Offset(6.5f,-27f),Offset(6.8f,-31f),2.4f)
                    drawLine(shine,Offset(4f,-26f),Offset(8.5f,-26f),1.4f)
                    drawCircle(Color(0xff912348),2f,Offset(-2f,-24.5f))
                }
            }
        }
    }
}

private fun DrawScope.pigeon(t:Float,i:Int,flight:Float){
    val a=t*.72f+i*4f
    val dx=(if(i%2==0)-1f else 1f)
    val x=(i%3-1)*19f+cos(a)*7f+dx*flight*45f
    val y=56f+11f*(i/3)+4f*sin(a)
    val hop=flight
    drawOval(Color(0x550d1022),Offset(x-4f,y),Size(9f,2.1f))
    translate(x,y-2f-abs(sin(6f*a))*.7f-hop*65f){
        scale(dx,1f,Offset.Zero){
            val peck=if(hop>0f)0f else max(0f,sin(3f*a))
            drawLine(edge,Offset(-6f,-2f),Offset.Zero,2.5f)
            drawOval(steel,Offset(-4.6f,-3.7f),Size(8f,5f))
            drawCircle(Color(0xff334663),2.2f,Offset(3f,-4.2f+peck*4f))
            drawLine(Color(0xffefe6ce),Offset(-3.6f,-2f),Offset(0f,-1f),1.6f)
            if(flight>0f)drawLine(steel,Offset.Zero,Offset(-5f,8f*sin(23f*t)),3.2f,StrokeCap.Round)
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
    val cloth=remember { Path() }
    val wide=plan.wide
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
                        passer(957f+sign*42f,480f,sin(t*.9f)*.1f,wool[3],true,-sign.toFloat(),1.06f)
                        passer(868f+sign*29f,853f,sin(t)*.12f,wool[0],true,-sign.toFloat(),1.2f)
                    }
                }
                translate(if(wide)544f else 332f,if(wide)424f else 610f){
                    val distance=if(wide)1f else .78f
                    scale(distance,distance,Offset.Zero){
                        fun walk(i:Int){
                            val a=t*.32f*activity.pace+i*2.4f
                            val side=if(i%2==0)1f else -1f
                            val x=if(i<3)25f*sin(a) else side*(96f+31f*cos(a))
                            val y=if(i<3)55f+13f*i+6f*cos(a) else if(i<6)-13f+5f*sin(a) else 95f+4f*sin(a)
                            val dir=if(i<3)cos(a) else -side*sin(a)
                            passer(x,y,t*(4f+i*.17f)+i,wool[i%wool.size],false,
                                if(dir>=0f)1f else -1f,if(y<0f).89f else 1.02f)
                        }
                        for(i in 3 until min(6,activity.walkers))walk(i)
                        fountain(t,activity.lamps,wide)
                        val elapsed=(time.longValue-scatter)/1000f
                        if(elapsed in 0f..1.2f){
                            val p=elapsed/1.2f
                            val r=5f+p*39f
                            drawOval(Color.White.copy(.92f*(1f-p)),Offset(-r,-r*.28f),Size(2*r,r*.56f),style=Stroke(2.7f))
                            lightPool(spray,0f,-4f,52f,.66f*(1f-p),.48f)
                        }
                        for(sign in -1..1 step 2){
                            passer(60f*sign,34f,.12f*sin(t+sign),wool[3],true,-sign.toFloat(),1f)
                        }
                        for(i in 0 until activity.walkers)if(i !in 3..5)walk(i)
                        repeat(activity.birds){i->
                            val p=((elapsed-i*.1f)/3f).coerceIn(0f,1f)
                            pigeon(t,i,if(p>=1f)0f else sin(p*PI.toFloat())*.98f)
                        }
                    }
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

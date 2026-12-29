package com.example.sololeveling

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*

// Anchor the light and water to the 1774 x 887 panorama, before camera transforms.
private val windows=listOf(
    Offset(1494f,174f),Offset(1552f,186f),Offset(1521f,142f),Offset(1418f,215f),
    Offset(1595f,226f),Offset(1452f,203f),Offset(1391f,351f),Offset(1558f,329f),
    Offset(1193f,375f),Offset(1220f,377f),Offset(1309f,425f),Offset(1406f,435f),
    Offset(1503f,348f),Offset(1616f,373f),Offset(1068f,358f),Offset(991f,356f))
private val beams=Color(0xFFFFDC8A)
private val moonlight=Color(0xFFC9ECFF)
private val flame=Color(0xFFFFAD40)
private val brass=Color(0xFFEAB861)
private val mist=Color(0xff8cabdc)
private val daySmoke=Color(0xFFF5F2E9)
private val nightSmoke=Color(0xFF9AB8DD)
private val wick=Color(0xFFFFF2BE)
private val halos=listOf(Color.White,beams,moonlight,flame,brass,mist,daySmoke,nightSmoke,wick)
    .associateWith { Brush.radialGradient(listOf(it,it.copy(alpha=0f)),Offset.Zero,1f) }

private fun DrawScope.glow(p:Offset,r:Float,color:Color,alpha:Float=1f,stretch:Float=1f){
    translate(p.x,p.y){
        scale(r,r*stretch,Offset.Zero){
            drawCircle(halos.getValue(color),1f,Offset.Zero,alpha=alpha.coerceIn(0f,1f))
        }
    }
}

private fun DrawScope.birds(t:Float,wing:Path){
    val pass=t%31f
    if(pass>17f)return
    repeat(6){i->
        val travel=(pass-i*.42f)/14f
        if(travel !in 0f..1f)return@repeat
        val spread=if(i%2==0)1 else -1
        val x=747f+614f*travel
        val y=114f-46f*sin(travel*PI.toFloat())+spread*i*6f+sin(t*1.6f+i)*6f
        val phase=t*12f+i*2.4f
        val flap=(.55f+.6f*sin(t*1.84f+i)).coerceIn(0f,1f)
        val a=sin(phase)*flap
        val tip=sin(phase-.83f)*flap
        val wingSpan=(10f-i*.72f)*(1f-travel*.32f)
        val ink=Color(0xFF352C3D).copy(alpha=.78f*min(1f,min(travel,1f-travel)*7f))
        translate(x,y){
            rotate(-13f+26f*travel,Offset.Zero){
                scale(wingSpan,wingSpan,Offset.Zero){
                    drawOval(ink,Offset(-.28f,-.08f),Size(.67f,.17f))
                    for(side in intArrayOf(-1,1)){
                        wing.reset()
                        wing.moveTo(.13f,0f)
                        wing.quadraticBezierTo(.53f*side,-.43f-a*.43f,side*1f,-.2f-tip*.67f)
                        wing.quadraticBezierTo(.55f*side,-.26f-a*.37f,-.15f,.05f)
                        wing.close()
                        drawPath(wing,ink)
                    }
                }
            }
        }
    }
}

private fun DrawScope.chimney(t:Float,x:Float,y:Float,wind:Float,day:Boolean){
    repeat(9){i->
        val p=(t*.16f+i/9f)%1f
        val dx=p*(17f+wind*19f)+sin(7f*p+t)*p*6f
        glow(Offset(x+dx,y-59f*p),4f+13f*p,if(day)daySmoke else nightSmoke,
            .25f*(1-p),1.45f)
    }
}

@Composable
internal fun ValleyAir(air:Climate,time:LongState) {
    val wing=remember { Path() }
    val dusk=remember(air.sun){Brush.verticalGradient(listOf(
        when(air.sun){
            Sun.DAWN->Color(0x32FFA250)
            Sun.DUSK->Color(0x3FE05C72)
            else->Color.Transparent
        },Color.Transparent),0f,550f)}
    Canvas(Modifier.fillMaxSize()){
        val t=time.longValue/1000f
        val wind=breeze(t,air.sky)
        val day=air.daylight
        scale(size.width/1774f,size.height/887f,Offset.Zero){
            if(air.sun==Sun.DAWN || air.sun==Sun.DUSK)drawRect(dusk,size=Size(1774f,887f))
            val clear=air.sky==Sky.CLEAR
            if(clear && day)birds(t,wing)
            clipRect(540f,0f,1774f,148f){
                repeat(4){i->
                    val p=(t*.008f+i*.251f+.18f)%1f
                    val opacity=(min(p,1-p)*6f).coerceAtMost(1f)
                    val x=420f+1510f*p
                    val y=48f+19f*i
                    glow(Offset(x,y),221f,if(day)Color.White else mist,.17f*opacity,.155f)
                    glow(Offset(x+58f,y-12f),118f,if(day)Color.White else mist,.12f*opacity,.31f)
                }
            }
            if(!day){
                glow(Offset(1215f,119f),92f,moonlight,.09f+.03f*sin(t*.87f))
                windows.forEachIndexed { i,p->
                    val f=(.5f+.5f*sin(i*11f+t*(.61f+i*.047f))).pow(3)
                    glow(p,13f,beams,.47f*f,1.23f)
                    drawLine(beams.copy(.86f*f),p-Offset(0f,2.6f),p+Offset(0f,2.6f),2.7f)
                }
            }
            if(air.sky!=Sky.THUNDER){
                chimney(t,1268f,364f,wind,day)
                chimney(t+2.3f,930f,397f,wind,day)
                chimney(t+1.2f,1516f,323f,wind,day)
            }
            // Two channels on either side of the bridge.
            repeat(38){i->
                val p=(i*.618f+t*.29f)%1f
                val x=if(i<18)1038f+(i*29%42) else 1145f+(i*31%88)
                val y=if(i<18)392f+i*19%22 else 461f+i*17%22
                val pos=Offset(x+p*4f,y+p*3f)
                val length=sin(PI.toFloat()*p)
                drawLine((if(day)Color.White else beams).copy(alpha=length*.69f),
                    pos,pos+Offset(1f+length*7f,0f),1.45f)
            }
        }
    }
}

private val bronze=Brush.verticalGradient(listOf(Color(0xFF513115),Color(0xFFFFE1A0),
    Color(0xFFAB6924),Color(0xFF462113),Color(0xFFB87B38)),-11f,11f)
private val umber=Color(0xFF28191A)

private fun DrawScope.telescope(day:Boolean){
    translate(1021f,402f){
        drawOval(Color(0x770D0615),Offset(-45f,76f),Size(98f,11f))
        for(i in -1..1){
            val foot=Offset(37f*i,if(i==0)86f else 78f)
            drawLine(umber,Offset.Zero,foot,7f,StrokeCap.Round)
            drawLine(Color(0xFFB47A3A),Offset(-1f,0f),foot-Offset(1f,0f),2f)
            drawCircle(brass,3f,foot)
        }
        drawCircle(umber,12f,Offset.Zero)
        drawLine(brass,Offset(0f,-9f),Offset(0f,26f),5f)
        rotate(-24f,Offset.Zero){
            drawRoundRect(umber,Offset(-69f,-8f),Size(106f,16f),CornerRadius(4f))
            drawRect(bronze,Offset(-54f,-7f),Size(61f,14f))
            drawRoundRect(umber,Offset(-21f,-13f),Size(94f,26f),CornerRadius(4f))
            drawRect(bronze,Offset(-19f,-11f),Size(88f,22f))
            for(x in listOf(-62f,-48f,-21f,-14f,14f,55f,67f)){
                val r=if(x< -22f)9f else 14f
                drawLine(umber,Offset(x,-r),Offset(x,r),6f)
                drawLine(brass,Offset(x-1,-r),Offset(x-1,r),2f)
            }
            drawOval(brass,Offset(63f,-16f),Size(16f,32f))
            drawOval(Color(0xFF172436),Offset(66f,-14f),Size(13f,28f))
            drawOval(if(day)Color(0xFF97D9F5) else Color(0xFFCBACFF),Offset(68f,-10f),Size(6f,10f))
            drawLine(Ivory.copy(.8f),Offset(18f,-7f),Offset(51f,-7f),1.1f)
        }
        drawCircle(umber,10f,Offset.Zero)
        drawCircle(brass,8f,Offset.Zero)
        drawCircle(Color(0xFF4B275E),5f,Offset.Zero)
        drawCircle(Ivory,1.7f,Offset(-1f,-2f))
    }
}

private fun DrawScope.bough(t:Float,wind:Float,day:Boolean,leaf:Path){
    val top=Offset(852f,1f)
    val sway=sin(1.65f*t)*wind
    var joint=top
    for(i in 0..5){
        val next=joint+Offset(18f+sway*i*.52f,7f+sin(.6f*i+t)*wind*1.9f)
        drawLine(if(day)Color(0xFF64431F) else Color(0xFF40251D),joint,next,3.5f-i*.38f)
        translate(next.x,next.y){
            rotate((if(i%2==0)23f else -47f)+wind*10f*sin(1.9f*t-i*.56f),Offset.Zero){
                val color=if(day)Color(0xFF6A7916) else Color(0xFF353715)
                drawPath(leaf,color)
                drawPath(leaf,if(day)Color(0xFFAC9F2D) else Color(0xFF81561D),style=Stroke(1.2f))
                drawLine(if(day)Color(0xFFDED365) else Color(0xFFA87D29),Offset.Zero,Offset(3f,23f),1.2f)
            }
        }
        joint=next
    }
}

@Composable
internal fun TerraceForeground(air:Climate,time:LongState,trophy:Boolean){
    val leaf=remember { Path().apply {
        moveTo(0f,0f)
        cubicTo(-14f,8f,-4f,19f,4f,26f)
        cubicTo(9f,20f,13f,6f,0f,0f)
        close()
    } }
    Canvas(Modifier.fillMaxSize()){
        val t=time.longValue/1000f
        val day=air.daylight
        scale(size.width/1774f,size.height/887f,Offset.Zero){
            bough(t,breeze(t,air.sky),day,leaf)
            telescope(day)
            val flicker=.79f+.1f*sin(5.3f*t)+.065f*sin(9.7f*t)+.04f*sin(17f*t)
            val fire=Offset(1511f+2f*sin(6f*t),633f-6f*flicker)
            glow(fire,if(day)42f else 137f,flame,(if(day).35f else .47f)*flicker)
            glow(fire,16f,wick,flicker,1.72f)
            if(!day){
                glow(Offset(1502f,703f),203f,flame,.31f*flicker,.36f)
                glow(Offset(169f,510f),180f,flame,.19f*flicker,.67f)
                repeat(13){i->
                    val p=(i*.618f+t*.147f)%1f
                    val x=(if(i%2==0)1515f else 204f)+46f*sin(i*54f+t*.7f)
                    val pos=Offset(x,(if(i%2==0)604f else 491f)-145f*p)
                    val light=sin(p*PI.toFloat())
                    glow(pos,8f,beams,.58f*light)
                    drawCircle(beams.copy(light),1.8f,pos)
                }
            }
            if(trophy){
                drawOval(Color(0x88180C23),Offset(1233f,674f),Size(91f,16f))
                glow(Offset(1276f,647f),67f,brass,.26f)
            }
        }
    }
}

package com.example.sololeveling

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*

internal enum class Pennant(val title:String,val goal:String,val silk:Color) {
    VICTORY("Доблесть","Здобути першу перемогу",Color(0xffa32d55)),
    VOYAGE("Мандри","Завершити експедицію",Color(0xff127374)),
    PERFECT("Гармонія","Завершити ідеальний день",Color(0xff7736af))
}

internal fun earnedPennants(estate:Estate,records:CombatRecords,perfectDays:Int)=buildList {
    if(estate.hasTrophy(0,records))add(Pennant.VICTORY)
    if(estate.hasTrophy(1,records))add(Pennant.VOYAGE)
    if(perfectDays>0)add(Pennant.PERFECT)
}

private val oak=Brush.horizontalGradient(listOf(Color(0xff211320),Color(0xff76412a),
    Color(0xff382030),Color(0xff592e21),Color(0xff1d101c)),151f,243f)
private val rim=Color(0xffffd684)
private val iron=Color(0xff2e1625)

@Composable
private fun ManorDoor(light:Float){
    val door=remember { Path().apply {
        moveTo(151f,277f)
        lineTo(151f,212f)
        cubicTo(151f,183f,176f,162f,197f,148f)
        cubicTo(218f,162f,243f,183f,243f,212f)
        lineTo(243f,277f)
        close()
    } }
    val glow=lerp(Color(0xffffae38),Color(0xffbc8651),light)
    Canvas(Modifier.fillMaxSize()){
        scale(size.width/1774f,size.height/887f,Offset.Zero){
            drawPath(door,iron,style=Stroke(16f))
            drawPath(door,glow,style=Stroke(9f))
            drawPath(door,oak)
            clipPath(door){
                repeat(7){i->
                    val p=Offset(161f+i*12,150f)
                    drawLine(iron,p,p+Offset(0f,130f),3f)
                    drawLine(glow.copy(.43f),p+Offset(2f,0f),p+Offset(2f,130f),1f)
                }
                for(y in 213..265 step 52){
                    val p=Offset(152f,y.toFloat())
                    drawLine(iron,p,p+Offset(31f,0f),8f)
                    drawLine(glow,p,p+Offset(31f,0f),2f)
                    drawCircle(rim,3f,p+Offset(31f,0f))
                }
                drawPath(door,iron,style=Stroke(11f))
                drawPath(door,rim.copy(.78f),style=Stroke(3f))
            }
            val star=Offset(197f,191f)
            drawCircle(iron,21f,star)
            drawCircle(glow,19f,star,style=Stroke(2f))
            repeat(4){i->rotate(i*45f,star){
                val ray=Offset(0f,if(i%2==0)16f else 10f)
                drawLine(glow,star-ray,star+ray,3f)
            }}
            drawCircle(rim,6f,star)
            val pull=Offset(221f,242f)
            drawCircle(iron,12f,pull)
            drawCircle(rim,9f,pull,style=Stroke(3f))
            drawCircle(rim,5f,pull-Offset(0f,9f))
        }
    }
}

private fun DrawScope.emblem(flag:Pennant){
    when(flag){
        Pennant.VICTORY->for(i in -1..1 step 2)rotate(42f*i,Offset.Zero){
            drawLine(rim,Offset(0f,-18f),Offset(0f,17f),3.5f)
            drawLine(rim,Offset(-7f,8f),Offset(7f,8f),3f)
        }
        Pennant.VOYAGE->{
            drawCircle(rim,14f,Offset.Zero,style=Stroke(2f))
            rotate(28f,Offset.Zero){
                drawLine(rim,Offset(0f,-20f),Offset(0f,20f),4f)
                drawLine(rim,Offset(-10f,0f),Offset(10f,0f),2f)
            }
        }
        Pennant.PERFECT->{
            drawCircle(rim,8f,Offset.Zero)
            repeat(8){i->rotate(45f*i,Offset.Zero){
                drawLine(rim,Offset(0f,-12f),Offset(0f,-18f),3f)
            }}
        }
    }
}

@Composable
internal fun TerraceHeraldry(air:Climate,time:LongState,flags:List<Pennant>){
    ManorDoor(air.lighting.light)
    if(flags.isEmpty())return
    val cloth=remember { Path() }
    val silks=remember(flags,air.lighting.light){ flags.map {
        val hue=lerp(iron,it.silk,.62f+.38f*air.lighting.light)
        Brush.horizontalGradient(listOf(iron,hue,lerp(hue,iron,.58f),hue,iron),-31f,26f)
    } }
    Canvas(Modifier.fillMaxSize()){
        val t=time.longValue/1000f
        val wind=breeze(t,air.sky)
        scale(size.width/1774f,size.height/887f,Offset.Zero){
            flags.forEachIndexed { i,flag->
                val dx=(i-(flags.size-1)*.5f)*73f
                translate(968f+dx,506f+.052f*dx){
                    val bend=wind*(5f+3f*sin(2.6f*t-i))
                    val tip=-bend*1.7f
                    cloth.apply {
                        reset()
                        moveTo(-26f,0f)
                        quadraticBezierTo(-26f+bend,47f,-26f+tip,84f)
                        lineTo(tip,104f-bend*.6f)
                        lineTo(26f+tip,84f)
                        quadraticBezierTo(26f+bend,47f,26f,0f)
                        close()
                    }
                    translate(4f,5f){drawPath(cloth,Color(0x7015071c))}
                    drawPath(cloth,silks[i])
                    drawPath(cloth,rim,style=Stroke(2f))
                    drawLine(iron,Offset(-31f,0f),Offset(31f,0f),8f,StrokeCap.Round)
                    drawLine(rim,Offset(-31f,-2f),Offset(31f,-2f),2f)
                    for(sign in -1..1 step 2)drawCircle(rim,4.5f,Offset(31f*sign,0f))
                    translate(.5f*bend+.25f*tip,39f){emblem(flag)}
                    drawCircle(rim,3f,Offset(.65f*tip,79f))
                }
            }
        }
    }
}

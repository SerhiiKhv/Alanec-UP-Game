package com.example.sololeveling

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*

private val spectrum=listOf(0xffff685e,0xffffae64,0xffffec89,0xff94e9b1,0xff71d3ff,0xffaea2ff,0xffd686f7).map { Color(it) }

internal fun DrawScope.passingWonder(event:Wonder,t:Float,wing:Path){
    val w=size.width
    val h=size.height
    when(event){
        Wonder.RAINBOW->{
            val radius=min(w*.275f,h*.56f)
            val center=Offset(w*.665f,h*.065f+radius)
            val band=h*.006f
            spectrum.forEachIndexed { i,color->
                val r=radius-band*i
                val tint=Brush.verticalGradient(listOf(color.copy(.39f),color.copy(0f)),h*.07f,h*.35f)
                drawArc(tint,201f,138f,false,center-Offset(r,r),Size(2*r,2*r),style=Stroke(band*1.2f))
            }
        }
        Wonder.METEORS->repeat(7){i->
            val phase=(t*.16f+i*.143f)%1f
            if(phase<.18f){
                val u=phase/.18f
                val head=Offset(w*(.46f+.077f*i)-h*u*.27f,h*(.03f+u*.24f))
                val tail=head+Offset(.17f*h,-.15f*h)
                val light=Color(0xffd9edff).copy(sin(u*PI.toFloat()).coerceIn(0f,1f))
                drawLine(Brush.linearGradient(listOf(light,Color.Transparent),head,tail),head,tail,h*.003f)
                drawCircle(light,h*.004f,head)
            }
        }
        Wonder.DRAGON->{
            val p=(t/22f+.19f)%1f
            val shadow=Color(0xff221933).copy((min(p,1-p)*7f).coerceAtMost(.81f))
            val flap=sin(t*3.6f)
            translate(w*(.96f-p*.58f),h*(.131f+.031f*sin(t*.44f)-.005f*flap)){
                scale(h*.00105f,Offset.Zero){
                    fun membrane(lift:Float,sweep:Float){
                        wing.reset()
                        wing.moveTo(-9f,1f)
                        wing.quadraticBezierTo(-14f+sweep,lift*.73f,12f+sweep,lift)
                        wing.lineTo(49f+sweep,lift*1.16f)
                        wing.quadraticBezierTo(31f+sweep,lift*.72f,42f+sweep,lift*.54f)
                        wing.quadraticBezierTo(27f+sweep,lift*.58f,30f,lift*.2f)
                        wing.lineTo(6f,4f)
                        wing.close()
                        drawPath(wing,shadow)
                    }
                    membrane(-24f+flap*19f,-15f)
                    wing.reset()
                    wing.moveTo(-44f,-4f)
                    wing.lineTo(-35f,-10f)
                    wing.lineTo(-24f,-15f)
                    wing.lineTo(-29f,-8f)
                    wing.cubicTo(-22f,-5f,-15f,-1f,-6f,-6f)
                    wing.cubicTo(18f,-13f,27f,17f,66f,6f+8f*sin(t*1.8f))
                    wing.cubicTo(30f,24f,14f,4f,4f,6f)
                    wing.quadraticBezierTo(-12f,10f,-30f,-3f)
                    wing.lineTo(-43f,-1f)
                    wing.close()
                    drawPath(wing,shadow)
                    membrane(-14f+flap*30f,3f)
                }
            }
        }
    }
}

package com.example.sololeveling

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.sin

internal enum class Pennant(val title:String,val goal:String,val silk:Color) {
    VICTORY("Доблесть","Здобути першу перемогу",Color(0xff7736af)),
    VOYAGE("Мандри","Завершити експедицію",Color(0xff127374)),
    PERFECT("Гармонія","Завершити ідеальний день",Color(0xffa32d55))
}

internal fun earnedPennants(estate:Estate,records:CombatRecords,perfectDays:Int)=buildList {
    if(estate.hasTrophy(0,records))add(Pennant.VICTORY)
    if(estate.hasTrophy(1,records))add(Pennant.VOYAGE)
    if(perfectDays>0)add(Pennant.PERFECT)
}

private val rods=intArrayOf(6,148,287)

/** Both the rod and the tripod are anchored to the stone rail of the 1774 × 887 terrace. */
@Composable
internal fun TerraceHeraldry(air:Climate,time:LongState,flags:List<Pennant>){
    val art=ImageBitmap.imageResource(R.drawable.terrace_regalia)
    val light=air.lighting.light
    val tint=remember(light){
        ColorFilter.tint(lerp(Color(0xff8884be),Color(0xffffeee0),light),BlendMode.Modulate)
    }
    val shade=remember { ColorFilter.tint(Color(0xff23152f),BlendMode.SrcIn) }
    Canvas(Modifier.fillMaxSize()){
        val t=time.longValue/1000f
        val wind=breeze(t,air)
        scale(size.width/1774f,size.height/887f,Offset.Zero){
            // Small contact shadows on the parapet, underneath the three feet.
            drawOval(Color(0x4521111a),Offset(958f,487f),Size(105f,12f))
            for(x in 0..2){
                drawOval(Color(0x88241822),Offset(969f+x*40f,if(x==1)477f else 493f),Size(15f,5f))
            }
            drawImage(art,IntOffset(444,12),IntSize(324,490),IntOffset(965,333),IntSize(110,166),
                colorFilter=tint,filterQuality=FilterQuality.Medium)
            flags.forEachIndexed { i,flag->
                val dx=(i-(flags.size-1)*.5f)*70f
                val origin=IntOffset(rods[flag.ordinal],54)
                val rect=IntSize(139,407)
                translate(968f+dx,507f+.046f*dx){
                    val sway=wind*(1.2f+1.5f*sin(t*2.3f-i*.61f))
                    rotate(sway,Offset.Zero){
                        drawImage(art,origin,rect,IntOffset(-29,-2),IntSize(65,127),
                            alpha=.41f,colorFilter=shade,filterQuality=FilterQuality.Medium)
                        drawImage(art,origin,rect,IntOffset(-32,-5),IntSize(65,127),
                            colorFilter=tint,filterQuality=FilterQuality.Medium)
                    }
                }
            }
        }
    }
}

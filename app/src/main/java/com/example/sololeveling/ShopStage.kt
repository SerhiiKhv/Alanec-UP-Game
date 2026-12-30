package com.example.sololeveling

import android.graphics.Paint
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlin.math.*

private val lanterns=listOf(
    listOf(330f to 104f,965f to 110f,1160f to 76f),
    listOf(319f to 76f,974f to 68f),
    listOf(430f to 80f,1125f to 90f),
    listOf(335f to 68f,1013f to 74f)
)
private fun glowBrush(color:Color)=Brush.radialGradient(listOf(color,Color.Transparent),Offset.Zero,1f)
private val amberLight=glowBrush(Honey)
private val jewelTones=listOf(Honey,Neon,Frost,MintLeaf,Gold)

@Composable
internal fun ShopStage(art:Int,layout:ShopLayout,air:Climate,paused:Boolean,sold:Int,talk:(()->Unit)?){
    val vendor=layout.vendor
    val bitmap=sceneBitmap(art) ?: return
    val layers=key(bitmap,vendor) {
        produceState<ShopLayers?>(null) {
            value=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { ShopLayers(bitmap,vendor) }
        }.value
    } ?: return
    val projection=remember(layout){RoomProjection(layout)}
    val pose=remember(layout){MerchantPose(layout)}
    val paint=remember { Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG) }
    val time=sceneTime(paused)
    var touch by remember(vendor){mutableLongStateOf(-2000L)}
    var previous by remember(vendor){mutableIntStateOf(sold)}
    LaunchedEffect(sold){
        if(sold>previous)touch=time.longValue
        previous=sold
    }
    val tone=jewelTones[vendor]
    val gleam=remember(tone){glowBrush(tone)}
    val dark=1f-air.lighting.light
    Canvas(Modifier.fillMaxSize().graphicsLayer()){
        drawIntoCanvas { canvas->
            val native=canvas.nativeCanvas
            val saved=native.save()
            native.scale(density,density)
            projection.draw(native,layers.room,paint)
            native.restoreToCount(saved)
        }
    }
    Canvas(Modifier.fillMaxSize()){
        val t=time.longValue/1000f
        val elapsed=(time.longValue-touch)/1300f
        val emphasis=if(elapsed in 0f..1f)sin(PI.toFloat()*elapsed).pow(2) else 0f
        pose.update(t,emphasis)
        drawIntoCanvas { canvas->
            val native=canvas.nativeCanvas
            val saved=native.save()
            native.scale(density,density)
            native.drawBitmapMesh(layers.seller,MerchantPose.COLS,MerchantPose.ROWS,pose.points,0,null,0,paint)
            native.restoreToCount(saved)
        }
        drawRect(Bg2.copy(.16f*dark))
        fun at(x:Float,y:Float)=Offset(layout.x(x)*density,layout.y(y)*density)
        val unit=layout.y(100f)*density/100f
        for((x,y) in lanterns[min(vendor,3)]){
            val p=at(x,y)
            lightPool(amberLight,p.x,p.y,148f*unit,.18f+dark*.26f+.04f*sin(t*5f+x)+.03f*cos(t*8f+y))
        }
        val pulse=.5f+.5f*sin(t*2f)
        val p=when(vendor){
            0->at(166f,252f)
            1->at(432f,145f+4f*sin(t*2.3f)-9f*emphasis)
            2->at(512f+37f*sin(t*1.7f),277f-22f*sin(t*1.7f))
            else->at(549f+sin(t*3.4f)*(.8f+emphasis*4f)-5f*emphasis,258f-3f*emphasis)
        }
        val radius=when(vendor){0->178f;1->105f;else->48f}
        lightPool(gleam,p.x,p.y,radius*unit,.13f+.22f*pulse+.22f*emphasis)
        if(vendor==0 || vendor==1){
            repeat(17){i->
                val f=(i*.671f+t*(.46f+i*.009f))%1f
                val angle=f*2f*PI.toFloat()+i
                val d=if(vendor==0)Offset(53f*sin(i*4f)+sin(angle)*9f,29f-162f*f)
                    else Offset(51f*cos(angle),26f*sin(angle)+i*2.4f-20f)
                drawCircle(tone.copy(.91f*sin(PI.toFloat()*f).coerceAtLeast(0f)),unit*(1f+i%3),p+d*unit)
            }
        }else{
            val strength=max(pulse.pow(6),emphasis)
            val r=unit*(7f+strength*14f)
            for(axis in 0..1){
                val d=if(axis==0)Offset(r,0f) else Offset(0f,r*1.3f)
                drawLine(Color.White.copy(strength*.92f),p-d,p+d,unit*2f,StrokeCap.Round)
            }
        }
    }
    Box(Modifier.offset(layout.x(533f).dp,layout.y(52f).dp)
        .size((layout.x(724f)-layout.x(533f)).dp,(layout.y(346f)-layout.y(52f)).dp)
        .semantics {contentDescription=if(talk==null)"Привітатися з продавцем" else "Поговорити з Браном"}
        .clickable(interactionSource=remember{MutableInteractionSource()},indication=null,role=Role.Button){
            touch=time.longValue
            talk?.invoke()
        })
}

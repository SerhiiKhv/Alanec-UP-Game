package com.example.sololeveling

import android.animation.ValueAnimator
import android.graphics.LightingColorFilter
import android.graphics.Paint
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.isActive
import kotlin.math.min

@Composable
private fun terraceTime(paused:Boolean):LongState {
    val running=LocalMovingSky.current && !paused && ValueAnimator.areAnimatorsEnabled()
    val ticks=remember { mutableLongStateOf(0L) }
    LaunchedEffect(running){
        if(!running)return@LaunchedEffect
        var previous=withFrameNanos { it }
        while(isActive){
            val frame=withFrameNanos { it }
            val delta=frame-previous
            if(delta>=32_000_000L){
                ticks.longValue+=min(delta/1_000_000L,80L)
                previous=frame
            }
        }
    }
    return ticks
}

@Composable
private fun TerraceActor(look:SetLook,form:PathForm?,air:Climate,time:LongState,modifier:Modifier){
    val art=ImageBitmap.imageResource(look.idle).asAndroidBitmap()
    val pose=remember(look){TerracePose(art.width.toFloat()/art.height,look==SetLook.PLAIN)}
    val ink=remember(air.sun){
        Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter=when(air.sun){
                Sun.DAY->null
                Sun.DAWN->LightingColorFilter(0xfff9e7,0x040200)
                Sun.DUSK->LightingColorFilter(0xffdecf,0x060106)
                Sun.NIGHT->LightingColorFilter(0xc2c4ee,0x080315)
            }
        }
    }
    Canvas(modifier.semantics { contentDescription=look.title }){
        val timeS=time.longValue/1000f
        val height=min(size.height,size.width/pose.aspect)
        val floor=Offset(size.width/2,size.height)
        val light=if(air.daylight)-1f else 1f
        val shadow=floor+Offset(-light*.115f*height,-.012f*height)
        scale(1f,.115f,shadow){
            val r=height*.31f
            drawCircle(Brush.radialGradient(listOf(Color(0xAA140B22),Color.Transparent),shadow,r),r,shadow)
        }
        val contact=floor-Offset(0f,.012f*height)
        scale(1f,.1f,contact){
            val r=height*.18f
            drawCircle(Brush.radialGradient(listOf(Color(0xD2090615),Color.Transparent),contact,r),r,contact)
        }
        if(form!=null){
            val r=height*.38f
            val p=floor-Offset(0f,height*.5f)
            drawCircle(Brush.radialGradient(listOf(Color(form.color).copy(.26f),Color.Transparent),p,r),r,p)
        }
        pose.update(timeS,breeze(timeS,air.sky))
        drawIntoCanvas { canvas->
            val native=canvas.nativeCanvas
            val save=native.save()
            native.translate(floor.x,floor.y-height)
            native.scale(height,height)
            native.drawBitmapMesh(art,TerracePose.COLS,TerracePose.ROWS,pose.points,0,null,0,ink)
            native.restoreToCount(save)
        }
    }
}

@Composable
internal fun TerraceScene(air:Climate,look:SetLook,form:PathForm?,display:Int?,paused:Boolean,
                          viewing:Boolean,telescope:Boolean,exitView:()->Unit){
    val time=terraceTime(paused)
    val camera=remember { mutableStateOf(TerraceLens.overlook) }
    val reveal=animateFloatAsState(if(viewing)1f else 0f,tween(280),label="Огляд тераси")
    LaunchedEffect(viewing,telescope){
        if(viewing)camera.value=if(telescope)TerraceLens.castle else TerraceLens.overlook
    }
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()){
        val w=maxWidth
        val h=maxHeight
        Box(Modifier.fillMaxSize().graphicsLayer {
            val lens=camera.value
            val t=reveal.value
            scaleX=1f+(lens.zoom-1f)*t
            scaleY=scaleX
            translationX=lens.x*size.width*t
            translationY=lens.y*size.height*t
        }){
            Image(painterResource(if(air.daylight)R.drawable.alanec_day else R.drawable.alanec_night),
                null,Modifier.matchParentSize(),contentScale=ContentScale.FillBounds)
            ValleyAir(air,time)
            WorldSky(air,Modifier.matchParentSize(),time)
            TerraceActor(look,form,air,time,Modifier.offset(w*.19f,h*.09f).size(w*.36f,h*.82f)
                .graphicsLayer { translationX=camera.value.x*size.width*.065f*reveal.value })
            TerraceForeground(air,time,display!=null)
            if(display!=null){
                Image(painterResource(keepsakes[display]),keepsakeNames[display],
                    Modifier.offset(w*.719f-h*.056f,h*.664f).size(h*.112f),contentScale=ContentScale.Fit)
            }
        }
        if(viewing){
            Box(Modifier.matchParentSize().pointerInput(Unit){
                detectTransformGestures { focus,pan,zoom,_->
                    if(size.width>0 && size.height>0)camera.value=camera.value.move(
                        focus.x/size.width,focus.y/size.height,pan.x/size.width,pan.y/size.height,zoom)
                }
            }.clickable(role=Role.Button,onClickLabel="Повернути інтерфейс",onClick=exitView))
        }
    }
}

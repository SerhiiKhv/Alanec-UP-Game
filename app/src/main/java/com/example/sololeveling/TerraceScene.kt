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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.isActive
import kotlin.math.*

@Composable
internal fun sceneTime(paused:Boolean):LongState {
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
    val face=remember(look){look.landmarks()}
    val pose=remember(look){TerracePose(art.width.toFloat()/art.height,look==SetLook.PLAIN,face)}
    val sun=air.lighting
    val ink=remember(sun){
        Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
            val base=lerp(Color(0xffc2c4ee),Color.White,sun.light)
            val tint=lerp(base,Color(0xffffd6b5),sun.gold*.74f)
            val glow=lerp(Color(0xff080315),Color.Black,sun.light)
            colorFilter=LightingColorFilter(tint.toArgb(),glow.toArgb())
        }
    }
    Canvas(modifier.semantics { contentDescription=look.title }){
        val timeS=time.longValue/1000f
        val height=min(size.height,size.width/pose.aspect)
        val floor=Offset(size.width/2,size.height)
        val shadow=floor+Offset(sun.shadow*height,-.012f*height)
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
        pose.update(timeS,breeze(timeS,air))
        drawIntoCanvas { canvas->
            val native=canvas.nativeCanvas
            val save=native.save()
            native.translate(floor.x,floor.y-height)
            native.scale(height,height)
            native.drawBitmapMesh(art,TerracePose.COLS,TerracePose.ROWS,pose.points,0,null,0,ink)
            native.restoreToCount(save)
        }
        fun anchor(u:Float,v:Float)=floor+Offset(pose.project(u,v,0),pose.project(u,v,1)-1f)*height
        val eye=anchor(face.eyeU,face.eyeV)
        val glance=gaze(timeS+.18f)
        val iris=eye+Offset(-.0016f,.0011f)*(height*glance)
        val blink=(1f-abs((timeS%5.7f)-2.04f)/.105f).coerceAtLeast(0f)
        val r=height*.0025f
        drawCircle(Color(0xbd230f0a),r,iris)
        drawCircle(Color.White.copy((1f-blink)*(.43f+.4f*sun.light)),r*.42f,iris-Offset(r*.4f,r*.4f))
        if(blink>0f){
            drawLine(Color(0xff9f6046).copy(blink),eye-Offset(2.6f*r,0f),eye+Offset(1.7f*r,0f),2.7f*r)
            drawLine(Color(0xff301918).copy(blink),eye+Offset(-2.6f*r,r),eye+Offset(1.7f*r,r),r)
        }
        val phase=(timeS%7.6f-1.65f)/.58f
        if(abs(phase)<1f){
            val center=anchor(face.metalU,face.metalV)+Offset(.006f,-.003f)*(phase*height)
            val shine=lerp(Color(0xffb9dfff),Color(0xffffedb3),sun.light)
            val strength=(1f-phase*phase).pow(3)*(.67f+.33f*sun.light)
            val radius=.032f*height
            drawCircle(Brush.radialGradient(listOf(shine.copy(.6f*strength),Color.Transparent),center,radius),radius,center)
            rotate(-21f,center){
                val ray=Offset(radius*strength,0f)
                drawLine(shine.copy(.84f*strength),center-ray,center+ray,r*.75f)
                drawCircle(Color.White.copy(strength),r*1.7f,center)
            }
        }
    }
}

@Composable
internal fun TerraceScene(air:Climate,look:SetLook,form:PathForm?,display:Int?,flags:List<Pennant>,paused:Boolean,
                          viewing:Boolean,telescope:Boolean,preview:Boolean,exitView:()->Unit){
    val time=sceneTime(paused)
    val camera=remember { mutableStateOf(TerraceLens.overlook) }
    val reveal=animateFloatAsState(if(viewing)1f else 0f,tween(280),label="Огляд тераси")
    val skyView=preview && air.wonder!=null
    LaunchedEffect(viewing,telescope,preview,skyView){
        if(viewing)camera.value=when {
            skyView->TerraceLens(1.32f,-.16f,.16f)
            preview->TerraceLens.portrait
            telescope->TerraceLens.castle
            else->TerraceLens.overlook
        }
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
            val art=ImageBitmap.imageResource(if(air.lighting.dayPainting)R.drawable.alanec_day else R.drawable.alanec_night)
            val tint=remember(air){Skyline.TERRACE.skyFilter(air)}
            Canvas(Modifier.matchParentSize()){
                panorama(art,Skyline.TERRACE,tint,IntOffset.Zero,IntSize(size.width.toInt(),size.height.toInt()))
            }
            ValleyAir(air,time)
            WorldSky(air,Modifier.matchParentSize(),time,onlyWonders=!preview)
            TerraceHeraldry(air,time,flags)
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
            }.clickable(role=Role.Button,onClickLabel=if(preview)"Змінити масштаб" else "Повернути інтерфейс"){
                if(preview)camera.value=if(camera.value.zoom>1.5f)TerraceLens() else TerraceLens.portrait
                else exitView()
            })
        }
    }
}

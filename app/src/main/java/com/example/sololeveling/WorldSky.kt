package com.example.sololeveling

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import kotlin.math.*

internal val LocalWorldTime=compositionLocalOf { System.currentTimeMillis() }

@Composable
internal fun WorldClock(paused:Boolean=false,content:@Composable ()->Unit) {
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var active by remember { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(lifecycle) {
        val listener=LifecycleEventObserver { _,_ ->
            active=lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            if(active) now=System.currentTimeMillis()
        }
        lifecycle.addObserver(listener)
        onDispose { lifecycle.removeObserver(listener) }
    }
    LaunchedEffect(active) {
        while(active) {
            now=System.currentTimeMillis()
            delay(10000L-now%10000L)
        }
    }
    CompositionLocalProvider(LocalWorldTime provides now, LocalMovingSky provides (active && !paused),content=content)
}

internal val LocalMovingSky=compositionLocalOf { true }

@Composable
internal fun Horizon(light:Sunlight,modifier:Modifier){
    if(light.gold==0f && light.violet==0f)return
    val tint=remember(light){
        val glow=if(light.phase==Sun.DAWN || light.phase==Sun.MORNING || light.shadow>0f)Color(0xffffbc67) else Color(0xffff7140)
        Brush.verticalGradient(0f to Color(0xff743ad7).copy(.33f*light.violet),
            .24f to glow.copy(.34f*light.gold),.59f to Color(0xffcb5c93).copy(.11f*light.violet),
            1f to Color.Transparent)
    }
    Canvas(modifier){drawRect(tint)}
}

// Transparent, input-free foreground. Only the canvas reads the animation clock.
@Composable
internal fun WorldSky(weather:Climate,modifier:Modifier=Modifier,sceneTime:LongState?=null) {
    val event=weather.cycle.event
    val still=weather.weight(Sky.CLEAR)==1f && weather.wonder==null && weather.season==0 && event!=Omen.STARS && event!=Omen.FAIR
    @Composable fun amount(value:Float)=animateFloatAsState(value,tween(1800),label="Зміна погоди")
    val storm=amount(weather.weight(Sky.THUNDER))
    val snow=amount(weather.weight(Sky.SNOW))
    val mist=amount(weather.weight(Sky.FOG))
    val rain=amount(weather.weight(Sky.RAIN)+weather.weight(Sky.THUNDER))
    val cover=amount(1f-weather.weight(Sky.CLEAR)-.5f*weather.weight(Sky.FOG))
    val wing=remember { Path() }
    val cloud=remember { Brush.radialGradient(listOf(Color(0xc5424c70),Color(0x8456688a),Color.Transparent),Offset.Zero,1f) }
    val fog=remember { Brush.radialGradient(listOf(Color(0x47d7e6fa),Color.Transparent),Offset.Zero,1f) }
    val moving=sceneTime==null && LocalMovingSky.current && !still && android.animation.ValueAnimator.areAnimatorsEnabled()
    val ticks=remember { mutableLongStateOf(0L) }
    LaunchedEffect(moving) {
        while(moving) {
            ticks.longValue=SystemClock.uptimeMillis()%3600000L
            delay(48)
        }
    }
    val top=when(event) {
        Omen.BLOOD -> Color(0xb5bd1028)
        Omen.STORM -> Color(0x863b2178)
        Omen.STARS -> Color(0x54443797)
        else -> Color.Transparent
    }
    val horizon=remember(top) { Brush.verticalGradient(0f to top,.23f to Color.Transparent) }
    Canvas(modifier) {
        val s=(sceneTime ?: ticks).longValue/1000f
        val w=size.width
        val h=size.height
        drawRect(horizon)
        if(event==Omen.BLOOD)drawRect(Color(0x31aa1022))
        val clouds=cover.value
        if(clouds>0f){
            drawRect(Color(0xff263458).copy(.18f*clouds))
            clipRect(bottom=h*.45f){
                repeat(5){i->
                    val x=w*(1.45f-1.9f*((i*.234f+s*.008f)%1f))
                    val y=h*(.03f+.047f*(i%3))
                    translate(x,y){scale(w*.37f,h*.25f,Offset.Zero){
                        drawCircle(cloud,1f,Offset.Zero,alpha=clouds)
                    }}
                }
            }
        }
        if(mist.value>0f)repeat(7){i->
            val x=w*(.5f+.48f*sin(s*.085f+i*1.9f))
            val y=h*(.28f+.085f*i+.024f*cos(s*.18f+i))
            translate(x,y){scale(w*.41f,h*.126f,Offset.Zero){
                drawCircle(fog,1f,Offset.Zero,alpha=mist.value)
            }}
        }
        if(storm.value>0f){
            val pulse=max(1f-abs(s%14f-4f)*3.2f,.46f-abs(s%14f-4.55f)*3f).coerceAtLeast(0f)
            drawRect(Color(0xffc2cdff).copy(alpha=.17f*pulse*storm.value))
        }
        val drift=.125f+.17f*breeze(s,weather)
        if(rain.value>0f)repeat(98){i->
            val f=(i*37%61)/61f
            val y=(i*.61803f+s*(.54f+.46f*f))%1f
            val x=(2f+i*.4863f-y*drift*h/w.coerceAtLeast(1f))%1f
            val point=Offset(w*x,h*y)
            val length=(5f+7f*f)*density
            drawLine(Color(0xffc1dafa).copy(rain.value*(.19f+.28f*f)),point,
                point+Offset(-drift*length,length),(.4f+.48f*f)*density)
        }
        val seasonal=when(weather.season) {
            1 -> Color(0xc5ffc0e0)
            2 -> Color(0xc2f9df74)
            else -> Color(0xd5ff963e)
        }
        val leaf=(1f-rain.value)*(1f-snow.value)
        if(snow.value>0f || (weather.season!=0 && leaf>0f))repeat(if(snow.value>0f)78 else 14){i->
            val f=(i*37%61)/61f
            val y=(i*.61803f+s*(.033f+.075f*f))%1f
            val x=(1.5f+i*.4863f+.048f*sin(2*i+s*(.36f+f*.44f))-y*.18f)%1f
            val point=Offset(w*x,h*y)
            val r=(.55f+f*1.48f)*density
            if(snow.value>0f)drawCircle(Color(0xffecf6ff).copy(snow.value*(.39f+f*.55f)),r,point)
            if(i<14 && weather.season!=0 && leaf>0f){
                drawCircle(seasonal,r,point,alpha=leaf)
                drawLine(seasonal,point,point+Offset(cos(s+i)*r*2,sin(s+i)*r),r,alpha=leaf)
            }
        }
        weather.wonder?.let { passingWonder(it,s,wing) }
        if(event==Omen.STARS || event==Omen.FAIR) repeat(24) { i ->
            val point=Offset(w*((.786f*i)%1),h*((.37f*i)%1))
            val alpha=(.5f+.46f*sin(s*2+i))
            val light=if(event==Omen.STARS)Color(0xffadf4ff) else Color(0xffffbb43)
            drawCircle(light.copy(alpha=.21f*alpha),5.dp.toPx(),point)
            drawCircle(light.copy(alpha=alpha),1.6.dp.toPx(),point)
        }
        if(event==Omen.STARS && weather.wonder==null) repeat(3) { i ->
            val phase=(s/5f+i*.3333f)%1f
            if(phase<.19f) {
                val u=phase/.19f
                val pos=Offset((.45f+.24f*i-u*.26f)*w,(.01f+.19f*u)*h)
                drawLine(Color.White.copy(alpha=.78f*sin(u*3.14f)),pos,pos+Offset(.072f*w,-.052f*h),1.2.dp.toPx())
            }
        }
    }
}

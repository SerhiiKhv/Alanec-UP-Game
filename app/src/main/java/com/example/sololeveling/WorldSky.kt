package com.example.sololeveling

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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

// No screen-sized colour washes. In town the skyline and local lights carry
// time of day. Keep weather particles on travel maps and in lantern previews.
@Composable
internal fun WorldSky(weather:Climate,modifier:Modifier=Modifier,sceneTime:LongState?=null,
                      onlyWonders:Boolean=false) {
    val event=weather.cycle.event
    val still=if(onlyWonders)weather.wonder==null else
        weather.weight(Sky.CLEAR)==1f && weather.wonder==null && weather.season==0 && event!=Omen.STARS && event!=Omen.FAIR
    @Composable fun amount(value:Float)=animateFloatAsState(if(onlyWonders)0f else value,tween(1800),label="Зміна погоди")
    val snow=amount(weather.weight(Sky.SNOW))
    val rain=amount(weather.weight(Sky.RAIN)+weather.weight(Sky.THUNDER))
    val wing=remember { Path() }
    val moving=sceneTime==null && LocalMovingSky.current && !still && android.animation.ValueAnimator.areAnimatorsEnabled()
    val ticks=remember { mutableLongStateOf(0L) }
    LaunchedEffect(moving) {
        while(moving) {
            ticks.longValue=SystemClock.uptimeMillis()%3600000L
            delay(48)
        }
    }
    Canvas(modifier) {
        if(onlyWonders && weather.wonder==null)return@Canvas
        val s=(sceneTime ?: ticks).longValue/1000f
        val w=size.width
        val h=size.height
        weather.wonder?.let { passingWonder(it,s,wing) }
        if(onlyWonders)return@Canvas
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

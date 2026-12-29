package com.example.sololeveling

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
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
    val still=weather.sky==Sky.CLEAR && weather.season==0 && event!=Omen.STARS && event!=Omen.FAIR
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
        if(weather.sky==Sky.FOG) {
            // Low, thin wisps at the edges leave the middle of each scene clear.
            val tint=if(weather.daylight)Color(0x19E6F7FF) else Color(0x18B3B5EE)
            repeat(4) { i ->
                val edge=if(i%2==0).035f else .965f
                val pos=Offset((edge+.055f*sin(s*.13f+2*i))*w,
                    (.38f+i*.145f+.014f*cos(s*.18f+i))*h)
                val radius=min(w*.29f,h*.34f)
                val mist=Brush.radialGradient(listOf(tint,tint.copy(alpha=0f)),pos,radius)
                scale(1f,.245f,pos){ drawCircle(mist,radius,pos) }
            }
        }
        val wet=weather.sky==Sky.RAIN || weather.sky==Sky.THUNDER
        val drift=.125f+.17f*breeze(s,weather.sky)
        if(wet) drawRect(Color(0x12303c58))
        if(weather.sky==Sky.THUNDER) {
            val pulse=(1f-abs(s%11f-4f)*1.6f).coerceIn(0f,1f)
            drawRect(Color(0xffadabff).copy(alpha=.18f*pulse))
        }
        val snow=weather.sky==Sky.SNOW
        val seasonal=when(weather.season) {
            0 -> Color(0xc4ecf6ff)
            1 -> Color(0xc5ffc0e0)
            2 -> Color(0xc2f9df74)
            else -> Color(0xd5ff963e)
        }
        val count=if(still)0 else if(wet) 84 else if(snow) 65 else 14
        repeat(count) { i ->
            val f=(i*37%61)/61f
            val y=((i*.61803f+s*(.64f+.53f*f)*(if(wet).81f else if(snow).089f else .035f))%1f)
            val x=(1.5f+i*.4863f+(if(wet)-y*drift*h/w.coerceAtLeast(1f) else .052f*sin(2*i+s*.68f)-y*.17f))%1f
            val point=Offset(w*x,h*y)
            if(wet) drawLine(Color(0x6cc1dafa),point,point+Offset(-drift*10.dp.toPx(),10.dp.toPx()),.75.dp.toPx())
            else if(snow || weather.season!=0) {
                val r=(.65f+f*1.2f)*density
                drawCircle(seasonal,r,point)
                if(!snow)drawLine(seasonal,point,point+Offset(cos(s+i)*r*2,sin(s+i)*r),r)
            }
        }
        if(event==Omen.STARS || event==Omen.FAIR) repeat(24) { i ->
            val point=Offset(w*((.786f*i)%1),h*((.37f*i)%1))
            val alpha=(.5f+.46f*sin(s*2+i))
            val light=if(event==Omen.STARS)Color(0xffadf4ff) else Color(0xffffbb43)
            drawCircle(light.copy(alpha=.21f*alpha),5.dp.toPx(),point)
            drawCircle(light.copy(alpha=alpha),1.6.dp.toPx(),point)
        }
        if(event==Omen.STARS) repeat(3) { i ->
            val phase=(s/5f+i*.3333f)%1f
            if(phase<.19f) {
                val u=phase/.19f
                val pos=Offset((.45f+.24f*i-u*.26f)*w,(.01f+.19f*u)*h)
                drawLine(Color.White.copy(alpha=.78f*sin(u*3.14f)),pos,pos+Offset(.072f*w,-.052f*h),1.2.dp.toPx())
            }
        }
    }
}

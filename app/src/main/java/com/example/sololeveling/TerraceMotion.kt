package com.example.sololeveling

import kotlin.math.*

/** The 1774 × 887 painting, decorations and hit targets all use this centre crop. */
internal class TerraceViewport(val screenWidth:Float,val screenHeight:Float){
    val width=max(screenWidth,screenHeight*2f)
    val height=width*.5f
    fun x(u:Float)=(screenWidth-width)*.5f+u*width
    fun y(v:Float)=(screenHeight-height)*.5f+v*height

    // Keep access to edge objects on narrow tablets even when the artwork is clipped.
    fun touch(x:Float,y:Float,w:Float,h:Float):List<Float>{
        fun span(a:Float,b:Float,max:Float):Pair<Float,Float>{
            val minTouch=minOf(44f,max)
            val length=(minOf(max,b)-maxOf(0f,a)).coerceIn(minTouch,max)
            val start=((a+b-length)*.5f).coerceIn(0f,max-length)
            return start to length
        }
        val (l,r)=span(this.x(x),this.x(x+w),screenWidth)
        val (t,b)=span(this.y(y),this.y(y+h),screenHeight)
        return listOf(l,t,r,b)
    }
}

/** Offsets are fractions of the viewport measured from its centre. */
internal data class TerraceLens(val zoom:Float=1f,val x:Float=0f,val y:Float=0f) {
    fun move(focusX:Float,focusY:Float,panX:Float,panY:Float,factor:Float):TerraceLens {
        val z=(zoom*factor).coerceIn(1f,2.5f)
        if(z==1f)return TerraceLens()
        val limit=(z-1f)*.5f
        fun axis(focus:Float,pan:Float,offset:Float)=
            ((focus-.5f)*(1f-z/zoom)+offset*z/zoom+pan).coerceIn(-limit,limit)
        return TerraceLens(z,axis(focusX,panX,x),axis(focusY,panY,y))
    }
    companion object {
        val overlook=TerraceLens(1.12f)
        val castle=TerraceLens(2.2f,-.59f,.50f)
        val portrait=TerraceLens(2.15f,.12f,.575f)
    }
}

internal fun breeze(t:Float,air:Climate):Float {
    val speed=breeze(t,air.sky)
    return if(air.blend==1f)speed else speed*air.blend+breeze(t,air.previous)*(1f-air.blend)
}
internal fun breeze(t:Float,sky:Sky):Float {
    val gust=.54f+.23f*sin(.77f*t)+.16f*sin(1.83f*t+.6f)+.07f*sin(3.71f*t)
    return gust*when(sky){Sky.THUNDER->1.5f;Sky.RAIN->1.17f;Sky.FOG->.55f;else->1f}
}

/**
 * Cloth follows a damped chain hanging from the shoulder. Each section trails
 * the one above it. A long pause cannot add energy to the simulation.
 */
internal class Mantle {
    private val angle=FloatArray(8)
    private val velocity=FloatArray(8)
    private var last=-1f
    fun advance(t:Float,wind:Float) {
        var remaining=if(last<0f)0f else (t-last).coerceIn(0f,.08f)
        last=t
        while(remaining>0f){
            val dt=min(remaining,1f/120)
            for(i in 1..7){
                val goal=.78f*angle[i-1]+wind*(.019f+.003f*i)
                velocity[i]+=((goal-angle[i])*85f-11f*velocity[i])*dt
                angle[i]=(angle[i]+velocity[i]*dt).coerceIn(-.2f,.24f)
            }
            remaining-=dt
        }
    }
    fun bend(fraction:Float):Float {
        val at=fraction.coerceIn(0f,1f)*7f
        val i=at.toInt().coerceAtMost(6)
        return angle[i]+(angle[i+1]-angle[i])*(at-i)
    }
}

/** Positions are in units of figure height. The head moves with the spine,
 * the belt is the pivot, and the right-hand weapon and planted boots stay put. */
internal class TerracePose(val aspect:Float,val plain:Boolean,private val face:FaceLight?=null) {
    companion object { const val COLS=24;const val ROWS=32 }
    val points=FloatArray(2*(COLS+1)*(ROWS+1))
    // Linear interpolation keeps details attached to the original painted surface.
    fun project(u:Float,v:Float,axis:Int):Float {
        val x=u*COLS
        val y=v*ROWS
        val col=x.toInt().coerceIn(0,COLS-1)
        val row=y.toInt().coerceIn(0,ROWS-1)
        val step=2*(COLS+1)
        val a=row*step+col*2+axis
        val top=points[a]+(points[a+2]-points[a])*(x-col)
        val bottom=points[a+step]+(points[a+step+2]-points[a+step])*(x-col)
        return top+(bottom-top)*(y-row)
    }
    private val mantle=Mantle()
    private fun smooth(a:Float,b:Float,x:Float):Float {
        val t=((x-a)/(b-a)).coerceIn(0f,1f)
        return t*t*(3f-2f*t)
    }
    fun update(t:Float,wind:Float,mastery:Int=0){
        mantle.advance(t,wind)
        val breath=.5f-.5f*cos(t*1.53f+.12f*sin(t*.87f))
        val stance=mastery.coerceIn(0,3)/3f
        val lean=(.006f*sin(t*.72f)+.002f*sin(t*1.17f))*(1f-.42f*stance)+.026f*stance
        val hair=sin(t*3.7f)*wind*.002f
        val tilt=gaze(t)*.055f
        val neckY=(face?.eyeV ?: .058f)+.063f
        val neckX=((face?.eyeU ?: .60f)-.5f)*aspect-.034f
        val left=if(plain).39f else .28f
        val right=if(plain).635f else .69f
        var index=0
        for(row in 0..ROWS){
            val y=row.toFloat()/ROWS
            val spine=1f-smooth(.22f,.47f,y)
            val pitch=tilt*(1f-smooth(neckY-.03f,neckY+.025f,y))
            val length=smooth(.38f,.86f,y)*(1f-smooth(.87f,.97f,y))
            val angle=mantle.bend(length)
            val swing=length*sin(angle)*.11f
            val lift=length*(1f-cos(angle))*.34f
            val depth=length*sin(angle)*.075f
            for(col in 0..COLS){
                val u=col.toFloat()/COLS
                val x=(u-.5f)*aspect
                val turn=pitch*(1f-smooth(.061f,.091f,abs(x-neckX)))
                val body=spine*(1f-smooth(right,right+.11f,u))
                val cloth=(1f-smooth(left-.16f,left,u))*(1f-.25f*stance)
                val locks=(1f-smooth(.05f,.13f,y))*(1f-smooth(.34f,.48f,u))
                val z=depth*cloth+.007f*breath*body*smooth(.12f,.2f,y)
                val perspective=3f/(3f-z)
                points[index++]=(x+(y-.39f)*lean*body-swing*cloth+hair*locks-(y-neckY)*turn)*perspective
                points[index++]=.39f+(y-.39f-(.0045f*breath+.009f*stance+x*lean)*body-lift*cloth+(x-neckX)*turn)*perspective
            }
        }
    }
}

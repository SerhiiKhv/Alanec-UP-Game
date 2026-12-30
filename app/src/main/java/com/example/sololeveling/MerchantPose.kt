package com.example.sololeveling

import kotlin.math.*

/** Pose in the 1254 × 623 counter illustrations. An arm turns around its painted
 * elbow. Secondary motion follows the hand, not the walls or the merchandise. */
internal class MerchantPose(private val layout:ShopLayout){
    companion object {
        const val LEFT=320
        const val WIDTH=576
        const val HEIGHT=448
        const val COLS=48
        const val ROWS=36
    }
    private val vendor=layout.vendor
    private val count=(COLS+1)*(ROWS+1)
    private val head=FloatArray(count)
    private val grip=FloatArray(count)
    private val tool=FloatArray(count)
    private val chest=FloatArray(count)
    val points=FloatArray(2*count)
    private val elbowX=when(vendor){0->737f;1->468f;2->705f;else->465f}
    private val elbowY=when(vendor){0->354f;1->306f;2->378f;else->310f}
    private val neckY=when(vendor){0->228f;1->197f;2->225f;else->188f}

    private fun falloff(distance:Float):Float{
        val u=((1f-distance)*1.38f).coerceIn(0f,1f)
        return u*u*(3-2*u)
    }
    init {
        for(i in 0 until count){
            val x=LEFT+WIDTH.toFloat()*(i%(COLS+1))/COLS
            val y=HEIGHT.toFloat()*(i/(COLS+1))/ROWS
            fun weight(cx:Float,cy:Float,rx:Float,ry:Float):Float{
                val dx=(x-cx)/rx
                val dy=(y-cy)/ry
                return falloff(dx*dx+dy*dy)
            }
            head[i]=weight(628f,neckY-70f,129f,144f)*falloff((65f-y)/65f)
            chest[i]=weight(627f,289f,221f,139f)
            grip[i]=when(vendor){
                0->max(weight(676f,278f,97f,119f),weight(732f,191f,77f,85f))
                1->weight(427f,238f,93f,93f)
                2->weight(575f,305f,102f,100f)
                else->weight(495f,171f,80f,97f)
            }
            tool[i]=when(vendor){
                2->weight(544f,331f,49f,88f)
                3,4->weight(549f,248f,53f,65f)
                else->0f
            }
        }
    }

    fun update(t:Float,emphasis:Float){
        val breath=sin(t*1.72f+vendor)*2.2f
        val phase=(t+vendor*.8f)%6.8f
        val gesture=max(emphasis,if(phase<2.4f)sin(phase*PI.toFloat()/2.4f).pow(2) else 0f)
        val nod=(.012f*sin(t*1.35f)+.034f*gesture)*(if(vendor==1)-1f else 1f)
        val angle=when(vendor){
            0->-.041f*gesture
            1->.104f*gesture
            2->.092f*gesture*sin(t*6f)
            else->-.058f*gesture
        }
        val c=cos(angle)-1f
        val s=sin(angle)
        val pendulum=sin(t*3.4f)*(.8f+gesture*4f)
        var at=0
        for(row in 0..ROWS){
            val y=HEIGHT.toFloat()*row/ROWS
            for(col in 0..COLS){
                val x=LEFT+WIDTH.toFloat()*col/COLS
                val dx=x-elbowX
                val dy=y-elbowY
                val u=grip[at]
                val v=tool[at]
                val tilt=head[at]*nod
                var mx=x+u*(c*dx-s*dy)-(y-neckY)*tilt
                var my=y+u*(s*dx+c*dy)+(x-625f)*tilt+breath*max(chest[at],head[at])
                when(vendor){
                    2->my-=v*4f*gesture*sin(t*6f)
                    3,4->{mx+=v*(pendulum-5f*gesture);my-=v*3f*gesture}
                }
                val anchor=((422f-y)/30f).coerceIn(0f,1f)
                points[2*at]=layout.x(x+(mx-x)*anchor)
                points[2*at+1]=layout.y(y+(my-y)*anchor)
                at++
            }
        }
    }
}

// Fill behind the cutout with the closest unobstructed wall colour. Two distance
// sweeps avoid a second copy of the seller appearing when a hand or head moves.
internal fun extendShopWall(pixels:IntArray,mask:IntArray,width:Int){
    val distance=IntArray(mask.size){if(mask[it] ushr 24==0)0 else mask.size}
    fun spread(i:Int,from:Int){
        if(distance[i]>distance[from]+1){
            distance[i]=distance[from]+1
            pixels[i]=pixels[from]
        }
    }
    for(i in pixels.indices)if(distance[i]>0){
        if(i%width!=0)spread(i,i-1)
        if(i>=width)spread(i,i-width)
    }
    for(i in pixels.lastIndex downTo 0)if(distance[i]>0){
        if((i+1)%width!=0)spread(i,i+1)
        if(i+width<pixels.size)spread(i,i+width)
    }
}

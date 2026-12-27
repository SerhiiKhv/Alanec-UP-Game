package com.example.sololeveling

import kotlin.math.ceil
import kotlin.math.roundToInt

/** Pixel layout for the home screen. Keep the painted rune directly under the boots
 * even when an exam, a wrapped label or a larger system font moves the controls. */
internal class HeroFrame(
    val width:Int, available:Int, val top:Int, bottom:Int, title:Int, gap:Int, minFigure:Int
) {
    val height=maxOf(available, top+gap*2+minFigure+title+bottom)
    val controlsY=height-bottom
    val titleY=controlsY-title
    val feet=titleY-gap
    val figureY=top+gap
    val figureHeight=feet-figureY
    // Both paintings share a horizon and the centre of the floor rune at 68.5%.
    private val anchor=.685
    val artHeight=ceil(maxOf(width*1.42,feet/anchor,(height-feet)/(1-anchor))).toInt()
    val artWidth=maxOf(width,(artHeight*720.0/1086).roundToInt())
    val artX=(width-artWidth)/2
    val artY=feet-(artHeight*anchor).roundToInt()
}

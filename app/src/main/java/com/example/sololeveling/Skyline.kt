package com.example.sololeveling

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.PathParser

/** Sky boundaries in painting coordinates. They move with the camera, so a
 * close-up of the square never acquires a strip of sky along the screen edge. */
internal enum class Skyline(val width:Int,val height:Int,private val outline:String){
    TERRACE(1774,887,
        "M545 0 H1774 V170 L1734 163 1685 160 1667 157 1642 143 1604 140 1576 93 1561 119 "+
        "1544 116 1535 84 1527 110 1514 56 1504 114 1493 107 1474 104 1458 139 1445 145 1430 125 "+
        "1422 153 1400 155 1389 179 1358 171 1317 152 1273 164 1225 178 1169 172 1119 149 "+
        "1066 161 1011 154 951 131 914 149 872 139 834 156 783 164 709 146 659 159 598 149 545 163 Z"),
    CAPITAL(1774,887,
        "M0 0 H1774 V36 L1730 24 1667 46 1612 30 1583 40 1559 33 1526 0 1496 35 1480 29 "+
        "1465 6 1453 42 1407 28 1350 43 1272 0 1221 19 1166 29 1124 35 1088 22 1030 43 "+
        "978 56 966 24 945 28 938 0 897 0 878 29 855 6 844 37 773 56 721 57 665 38 "+
        "620 48 546 31 484 45 409 65 328 47 275 59 216 74 118 71 45 77 0 65 Z"),
    TALL_CAPITAL(1122,1402,
        "M0 0 H1122 V82 L1054 62 986 86 903 105 805 91 731 75 651 101 620 50 608 87 "+
        "580 76 564 14 542 79 523 53 504 82 446 70 389 49 338 65 266 36 221 48 160 26 104 56 57 39 0 63 Z");

    val path:Path by lazy { PathParser.createPathFromPathData(outline).asComposePath() }
}

// Colour grading samples the original opaque sky. No translucent colour or
// second exposure is drawn across the trees, buildings, hero or streets.
internal fun Skyline.skyFilter(air:Climate):ColorFilter? {
    val nightPainting=this!=Skyline.CAPITAL && !air.lighting.dayPainting
    val light=air.lighting
    val weather=1f-.12f*air.weight(Sky.RAIN)-.19f*air.weight(Sky.THUNDER)-
        .06f*air.weight(Sky.SNOW)-.09f*air.weight(Sky.CLOUDS)
    val rgb=when(light.phase){
        Sun.DAWN->if(nightPainting)floatArrayOf(1.58f,1.04f,1.04f) else floatArrayOf(1.22f,.90f,.79f)
        Sun.MORNING->floatArrayOf(1.08f,1.02f,.94f)
        Sun.DAY->if(weather==1f)return null else floatArrayOf(1f,1f,1f)
        Sun.DUSK->floatArrayOf(1.23f,.71f,.66f)
        Sun.EVENING->if(nightPainting)floatArrayOf(1.6f,.97f,1.13f) else floatArrayOf(.54f,.42f,.86f)
        Sun.NIGHT->if(nightPainting && weather==1f)return null
            else if(nightPainting)floatArrayOf(1f,1f,1f) else floatArrayOf(.12f,.21f,.47f)
    }
    // Warm cloud edges while retaining the dark silhouette of the mountain ridge.
    val warm=if(nightPainting)0f else light.gold*.24f
    return ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
        rgb[0]*weather,0f,warm,0f,0f,
        0f,rgb[1]*weather,0f,0f,0f,
        0f,0f,rgb[2]*weather,0f,0f,
        0f,0f,0f,1f,0f
    )))
}

internal fun DrawScope.panorama(art:ImageBitmap,sky:Skyline,filter:ColorFilter?,
                                origin:IntOffset,dest:IntSize){
    drawImage(art,dstOffset=origin,dstSize=dest,filterQuality=FilterQuality.Low)
    if(filter==null || origin.y+dest.height*.23f<=0 || dest.height<=0 || dest.width<=0)return
    withTransform({
        translate(origin.x.toFloat(),origin.y.toFloat())
        scale(dest.width.toFloat()/sky.width,dest.height.toFloat()/sky.height,Offset.Zero)
        clipPath(sky.path)
    }){
        drawImage(art,dstSize=IntSize(sky.width,sky.height),colorFilter=filter,filterQuality=FilterQuality.Low)
    }
}

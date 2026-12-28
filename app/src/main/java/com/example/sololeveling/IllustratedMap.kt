package com.example.sololeveling

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The artwork and its interactive anchors always move in the same scroll container. */
internal class MapFrame(val width:Float, availableHeight:Float,val wide:Boolean=false) {
    val height=if(wide)width/2 else maxOf(availableHeight,1.4f*width,400f)
    val artWidth=if(wide)width else maxOf(width,height*941f/1672f)
    val artHeight=if(wide)height else artWidth*1672f/941f
    // The cave sits at x = .852. Keep both edges inside the artwork even at minimum width.
    val markerWidth=if(wide)minOf(width*.29f,188f) else width*.44f
    fun left(x:Float)=((width-markerWidth)/2+(x-.5f)*artWidth).coerceIn(0f,width-markerWidth)
    fun bottom(y:Float)=y*artHeight
}

internal enum class ShopSite(val x:Float,val y:Float) {
    FORGE(.255f,.39f), TOWER(.764f,.396f), ARMORY(.226f,.739f), JEWELER(.785f,.75f)
}

@Composable
internal fun IllustratedMap(
    panorama:Boolean=false,
    painting:@Composable (Modifier)->Unit,
    markers:@Composable MapFrame.()->Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        if(panorama) {
            val width=maxOf(580.dp,maxWidth,maxHeight*2)
            val frame=MapFrame(width.value,maxHeight.value,true)
            val x=with(LocalDensity.current){((width-maxWidth)/2).roundToPx()}
            val y=with(LocalDensity.current){((width/2-maxHeight)/2).roundToPx()}
            val horizontal=rememberScrollState(x)
            val vertical=rememberScrollState(y)
            Box(Modifier.fillMaxSize().horizontalScroll(horizontal).verticalScroll(vertical)) {
                Box(Modifier.size(width,width/2).clipToBounds()) {
                    painting(Modifier.matchParentSize())
                    frame.markers()
                }
            }
            return@BoxWithConstraints
        }
        val frame=MapFrame(maxWidth.value,maxHeight.value)
        // On short landscape screens allow scrolling instead of cutting off the lower entrances.
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().height(frame.height.dp).clipToBounds()) {
                painting(Modifier.matchParentSize().wrapContentSize(Alignment.TopCenter,unbounded=true)
                    .requiredSize(frame.artWidth.dp,frame.artHeight.dp))
                frame.markers()
            }
        }
    }
}

@Composable
internal fun MapFrame.MapSpot(
    x:Float, y:Float, title:String, description:String, action:String, onTap:()->Unit,
    accent:Color=Color(0xFFB7B0C9), count:Int=0, building:Boolean=false,compact:Boolean=false,
    beacon:@Composable RowScope.()->Unit={}
) {
    val bottom=bottom(y)
    val hitHeight=(if(wide && !compact)94f else if(compact)48f else if(building)artHeight*.245f else minOf(artHeight*.16f,112f)).coerceAtMost(bottom)
    val shape=RoundedCornerShape(9.dp)
    Column(Modifier.offset(x=left(x).dp,y=(bottom-hitHeight).dp)
        .size(markerWidth.dp,hitHeight.dp)
        .clickable(role=Role.Button,onClickLabel=action,onClick=onTap)
        .semantics { contentDescription=description },
        verticalArrangement=Arrangement.Bottom,horizontalAlignment=Alignment.CenterHorizontally) {
        if(count>0) Row(Modifier.height(47.dp),verticalAlignment=Alignment.CenterVertically,content=beacon)
        Row(Modifier.background(Color(0xEC110E1C),shape).border(1.dp,accent.copy(alpha=.78f),shape)
            .padding(horizontal=8.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically) {
            Text(title,Modifier.weight(1f,fill=false),color=Color.White,fontFamily=androidx.compose.ui.text.font.FontFamily.Serif,fontSize=13.sp,lineHeight=16.sp,
                textAlign=TextAlign.Center,fontWeight=FontWeight.SemiBold)
            if(count>0) Text("  $count",color=accent,fontSize=13.sp,fontWeight=FontWeight.Bold)
        }
    }
}

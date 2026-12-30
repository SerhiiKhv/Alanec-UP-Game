package com.example.sololeveling

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

@Composable
internal fun ChapterHeading(icon:Int,title:String,suffix:String="") {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(7.dp)){
        Pic(icon,23)
        Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
            Glow(title,17)
            Spacer(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(
                listOf(AntiqueGold,AntiqueGold.copy(alpha=.08f)))))
        }
        if(suffix.isNotBlank())Text(suffix,color=Ivory,fontSize=12.sp,fontWeight=FontWeight.Bold)
    }
}

@Composable
internal fun CountSeal(done:Int,total:Int,diameter:Dp=54.dp) {
    val fraction=(done.toFloat()/total.coerceAtLeast(1)).coerceIn(0f,1f)
    val tone=if(fraction==1f)Gold else AmethystLight
    Box(Modifier.size(diameter).clearAndSetSemantics { contentDescription="Виконано $done з $total" },
        contentAlignment=Alignment.Center) {
        Canvas(Modifier.matchParentSize()){
            val w=4.dp.toPx()
            val r=size.minDimension/2
            drawCircle(Color(0xFF190B2B),r)
            drawCircle(Color(0xFF523565),r-w,style=Stroke(w))
            if(fraction>0)drawArc(Brush.sweepGradient(listOf(tone,Ivory,tone)), -90f,
                fraction*360,false,Offset(w,w),Size(size.width-w*2,size.height-w*2),
                style=Stroke(w,cap=StrokeCap.Round))
        }
        Text("$done/$total",color=Ivory,fontSize=12.sp,fontWeight=FontWeight.Bold,maxLines=1)
    }
}

@Composable
internal fun Milestones(done:Int,total:Int,tone:Color=Gold) {
    if(total<=0)return
    Row(Modifier.fillMaxWidth().height(5.dp).semantics {
        progressBarRangeInfo=ProgressBarRangeInfo(done.coerceIn(0,total).toFloat(),0f..total.toFloat())
    },horizontalArrangement=Arrangement.spacedBy(3.dp)){
        repeat(total){ i->
            Spacer(Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                .background(if(i<done)tone else Color(0xFF503661)))
        }
    }
}

@Composable
internal fun HeroStage(look:SetLook,modifier:Modifier,style:HeroStyle) {
    val air=climate(LocalWorldTime.current)
    Box(modifier.folio()){
        Image(painterResource(if(air.lighting.dayPainting)R.drawable.alanec_day else R.drawable.alanec_night),
            null,Modifier.matchParentSize(),contentScale=ContentScale.Crop)
        Spacer(Modifier.matchParentSize().background(Brush.radialGradient(
            listOf(Color(0x22291147),Color(0xC111061E)))).giltCorners())
        TerraceActor(look,style,air,sceneTime(false),Modifier.fillMaxSize().padding(8.dp))
    }
}

@Composable
internal fun ChoiceStrip(labels:List<String>,selected:Int,choose:(Int)->Unit) {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
        labels.forEachIndexed { i,label ->
            LifeOption(label,i==selected,Modifier.weight(1f).semantics { this.selected=i==selected }){choose(i)}
        }
    }
}

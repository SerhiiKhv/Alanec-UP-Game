package com.example.sololeveling

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*

private val leafEdge=Brush.linearGradient(listOf(Color(0xFFFFE3A8),Color(0xFF926544),Color(0xFFEEC78D)))
private val stoneEdge=Brush.linearGradient(listOf(Color(0xFF947453),Color(0xFF57405D),Color(0xFF786452)))
internal fun gameEdge(active:Boolean)=BorderStroke(1.dp,if(active)leafEdge else stoneEdge)
internal fun Modifier.folio(active:Boolean=false):Modifier {
    val shape=RoundedCornerShape(12.dp)
    return clip(shape).background(Brush.verticalGradient(listOf(
        if(active) Color(0xF958326E) else Color(0xEF30213D),Color(0xF5130E20))))
        .border(gameEdge(active),shape)
}

@Composable
internal fun RealmRail(items:List<Pair<String,Int>>,tab:Int,onTab:(Int)->Unit) {
    BoxWithConstraints(Modifier.fillMaxHeight().width(78.dp).background(Color(0xDC100C19))) {
        val short=maxHeight<315.dp
        val cell=((maxHeight-16.dp)/items.size).coerceIn(48.dp,79.dp)
        Column(Modifier.fillMaxSize().selectableGroup().verticalScroll(rememberScrollState())
            .padding(start=11.dp,end=5.dp,top=8.dp,bottom=8.dp),verticalArrangement=Arrangement.Center) {
            items.forEachIndexed { i,(name,icon) ->
                val active=i==tab
                Box(Modifier.height(cell).fillMaxWidth().padding(vertical=1.dp)
                    .then(if(active)Modifier.folio(true) else Modifier)
                    .selectable(active,role=Role.Tab){onTab(i)},contentAlignment=Alignment.Center) {
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Pic(icon,if(short)24 else 31)
                        Text(name,color=if(active)Gold else NeonSoft,fontSize=11.sp,lineHeight=13.sp,
                            fontFamily=FontFamily.Serif,fontWeight=FontWeight.Bold,maxLines=1)
                    }
                }
            }
        }
        Box(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(1.dp).background(leafEdge))
    }
}

/** Separate scroll owners keep controls visible alongside a long list. */
@Composable
internal fun ReadingPanes(fraction:Float=.4f,scroll:ScrollState=rememberScrollState(),
                          first:@Composable ColumnScope.()->Unit,second:@Composable ColumnScope.()->Unit) {
    val gap=Arrangement.spacedBy(9.dp)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if(maxWidth>=534.dp && maxWidth>maxHeight) {
            Row(Modifier.fillMaxSize(),horizontalArrangement=gap) {
                Column(Modifier.weight(fraction).verticalScroll(rememberScrollState()).padding(vertical=6.dp),
                    verticalArrangement=gap,content=first)
                Column(Modifier.weight(1f-fraction).verticalScroll(scroll).padding(vertical=6.dp),
                    verticalArrangement=gap,content=second)
            }
        } else Column(Modifier.fillMaxWidth().verticalScroll(scroll).padding(vertical=6.dp),verticalArrangement=gap) {
            first();second()
        }
    }
}

/** Fixed close control, with bounded content so each section owns its scroll. */
@Composable
internal fun LandscapeDialog(title:String,close:()->Unit,width:Dp=748.dp,body:@Composable BoxScope.()->Unit){
    androidx.activity.compose.BackHandler(onBack=close)
    Box(Modifier.fillMaxSize().background(Color(0xA0050310))
        .pointerInput(Unit){detectTapGestures { }}.semantics { paneTitle=title }){
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout).imePadding()
            .padding(horizontal=15.dp,vertical=8.dp),contentAlignment=Alignment.Center){
            Column(Modifier.widthIn(max=width).heightIn(max=460.dp).fillMaxSize().folio()
                .padding(horizontal=12.dp).padding(bottom=9.dp)){
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.weight(1f)){Glow(title,17)}
                    androidx.compose.material3.TextButton(onClick=close){Text("Закрити  ×",color=Gold)}
                }
                Box(Modifier.weight(1f).fillMaxWidth(),content=body)
            }
        }
    }
}

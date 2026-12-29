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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*

internal fun railScrollTarget(current:Int,tab:Int,cell:Int,viewport:Int,inset:Int):Int {
    val top=inset+cell*tab
    val minScroll=(top+cell-viewport).coerceIn(0,top)
    return current.coerceIn(minScroll,top)
}

@Composable
internal fun RealmRail(items:List<Pair<String,Int>>,tab:Int,onTab:(Int)->Unit) {
    val density=androidx.compose.ui.platform.LocalDensity.current
    val width=with(density){(16.dp+50.sp.toDp()).coerceIn(78.dp,114.dp)}
    BoxWithConstraints(Modifier.fillMaxHeight().width(width).background(Brush.verticalGradient(listOf(Bg2,Bg1,Bg2)))) {
        val short=maxHeight<315.dp || density.fontScale>1.25f
        val minCell=maxOf(48.dp,with(density){13.sp.toDp()}+32.dp)
        val cell=((maxHeight-16.dp)/items.size).coerceIn(minCell,maxOf(79.dp,minCell))
        val scroll=rememberScrollState()
        val viewport=maxHeight
        LaunchedEffect(tab,viewport,cell,density){
            // The terrace can open the last tab directly, even on very short displays.
            val target=with(density){railScrollTarget(scroll.value,tab,cell.roundToPx(),viewport.roundToPx(),8.dp.roundToPx())}
            if(scroll.value!=target)scroll.scrollTo(target)
        }
        Column(Modifier.fillMaxSize().selectableGroup().verticalScroll(scroll)
            .absolutePadding(left=5.dp,right=11.dp,top=8.dp,bottom=8.dp),verticalArrangement=Arrangement.Center) {
            items.forEachIndexed { i,(name,icon) ->
                val active=i==tab
                val touch=remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                Box(Modifier.height(cell).fillMaxWidth().padding(vertical=1.dp)
                    .pressResponse(touch)
                    .then(if(active)Modifier.folio(true) else Modifier)
                    .selectable(active,interactionSource=touch,indication=LocalIndication.current,role=Role.Tab){onTab(i)},contentAlignment=Alignment.Center) {
                    if(active)Spacer(Modifier.align(AbsoluteAlignment.CenterRight).height(24.dp).width(3.dp)
                        .background(leafEdge,RoundedCornerShape(2.dp)))
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Pic(icon,if(short)24 else 31,Modifier.alpha(if(active)1f else .82f))
                        Text(name,color=if(active)Gold else NeonSoft,fontSize=11.sp,lineHeight=13.sp,
                            fontFamily=FontFamily.Serif,fontWeight=FontWeight.Bold,maxLines=1)
                    }
                }
            }
        }
        Box(Modifier.align(AbsoluteAlignment.CenterLeft).fillMaxHeight().width(1.dp).background(leafEdge))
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
            Column(Modifier.widthIn(max=width).heightIn(max=460.dp).fillMaxSize().windowArrival().folio()
                .padding(horizontal=12.dp).padding(bottom=9.dp)){
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.weight(1f)){Glow(title,17)}
                    androidx.compose.material3.TextButton(onClick=close){Text("Закрити  ×",color=Gold)}
                }
                Spacer(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(
                    listOf(Color.Transparent,AntiqueGold,Color.Transparent))))
                Box(Modifier.weight(1f).fillMaxWidth(),content=body)
            }
        }
    }
}

package com.example.sololeveling

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.launch

private val amber=Color(0xFFFFD997)
private val parchment=Color(0xFFFFF1D7)
private val outline=Color(0xFF745576)
private val rim=Brush.verticalGradient(listOf(amber,Color(0xFFA67547),Color(0xFFE6B578)))
private val shell=RoundedCornerShape(14.dp)
private val tile=RoundedCornerShape(8.dp)

@Composable
private fun MenuLabel(value:String,size:Int,tone:Color=parchment,modifier:Modifier=Modifier) {
    Text(value,modifier,color=tone,fontFamily=FontFamily.Serif,fontWeight=FontWeight.Bold,
        fontSize=size.sp,lineHeight=(size+2).sp,maxLines=1,overflow=TextOverflow.Ellipsis)
}

@Composable
private fun ChoiceCard(c:BattleChoice,chosen:Boolean,slim:Boolean,modifier:Modifier,onSelect:()->Unit) {
    val fill=if(chosen)listOf(Color(0xFF552E70),Color(0xFF261831))
             else listOf(Color(0xFF2F233C),Color(0xFF161020))
    val frame=modifier.clip(tile).background(Brush.verticalGradient(fill))
        .border(if(chosen)1.5.dp else 1.dp,if(chosen)amber else outline,tile)
        .semantics { selected=chosen }.clickable(role=Role.Button,onClick=onSelect)
        .padding(4.dp)
    val cost=if(c.blocked==null)Color(0xFFB9DEFF) else Color(0xFFFFBABA)
    val art=Modifier.alpha(if(c.blocked==null)1f else .5f)
    if(slim){
        Row(frame,verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            Image(painterResource(c.icon),null,art.size(36.dp))
            Column(Modifier.weight(1f)) {
                MenuLabel(c.name,12)
                Text(c.cost,color=cost,fontSize=11.sp,lineHeight=14.sp,maxLines=1)
            }
        }
    }else{
        Column(frame,horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
            Image(painterResource(c.icon),null,art.weight(1f).fillMaxWidth(.82f),contentScale=ContentScale.Fit)
            MenuLabel(c.name,13)
            Text(c.cost,color=cost,fontSize=11.sp,lineHeight=14.sp,maxLines=1)
        }
    }
}

@Composable
private fun MenuControl(label:String,description:String,action:()->Unit) {
    Box(Modifier.height(42.dp).widthIn(min=42.dp)
        .clickable(role=Role.Button,onClickLabel=description,onClick=action)
        .padding(4.dp).background(Color(0xFF21162D),tile).border(1.dp,rim,tile)
        .padding(horizontal=7.dp),contentAlignment=Alignment.Center) {
        MenuLabel(label,if(label=="×")20 else 12,amber)
    }
}

/** In-scene overlay keeps the arena's immersive window and back handling. */
@Composable
internal fun BattleMenu(f:Fight,items:Boolean,target:String,enabled:Boolean,
                        close:()->Unit,applyChoice:(String)->Unit) {
    val context=LocalContext.current
    val prefs=remember(context){context.getSharedPreferences("arena_ui",0)}
    var layout by remember { mutableIntStateOf(prefs.getInt("menu",3).coerceIn(1,3)) }
    val choices=remember(f,items,target){f.battleChoices(items,target)}
    var pick by remember(choices) { mutableIntStateOf(choices.indexOfFirst { it.blocked==null }.coerceAtLeast(0)) }
    val current=choices[pick]
    val ready=enabled && current.blocked==null
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout)) {
        val narrow=maxWidth<480.dp || maxWidth<maxHeight
        val side=layout==2 && !narrow
        val quick=layout==3 && !narrow
        val alignment=when {
            side -> Alignment.CenterEnd
            quick -> Alignment.BottomCenter
            else -> Alignment.Center
        }
        val width=when {
            side -> maxOf(284.dp,maxWidth*.50f)
            quick -> maxWidth-32.dp
            else -> minOf(820.dp,maxWidth*.92f)
        }
        val height=when {
            quick -> (maxHeight*.47f).coerceIn(164.dp,226.dp)
            side -> maxHeight-20.dp
            else -> minOf(440.dp,maxOf(208.dp,maxHeight*.82f))
        }.coerceAtMost(maxHeight-16.dp)
        val grid=side || narrow
        val small=height<260.dp
        val resource=if(!items || current.key=="mana") "${f.hero.mp} / ${f.hero.maxMp} MP"
                     else "${f.hero.hp} / ${f.hero.maxHp} HP"
        Box(Modifier.matchParentSize().background(Color.Black.copy(alpha=if(quick).18f else .42f))
            .clickable(interactionSource=remember{MutableInteractionSource()},indication=null,
                onClickLabel="Закрити",onClick=close))
        Column(Modifier.align(alignment).padding(end=if(side)14.dp else 0.dp,bottom=if(quick)8.dp else 0.dp)
            .size(width,height).clip(shell).background(Brush.verticalGradient(listOf(
                Color(0xFA2E1B3D),Color(0xFC100C19))))
            .border(1.dp,rim,shell)
            .clickable(interactionSource=remember{MutableInteractionSource()},indication=null,onClick={})
            .padding(4.dp).border(.6.dp,Color(0x665D496A),RoundedCornerShape(11.dp))
            .padding(horizontal=9.dp,vertical=2.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                MenuLabel(if(items)"Предмети" else "Навички",if(width<330.dp)15 else 18,amber,Modifier.weight(1f))
                Text(resource,color=Color(0xFFCCE3FF),fontSize=if(width<330.dp)10.sp else 12.sp,maxLines=1)
                if(!narrow)MenuControl("Вигляд $layout","Змінити вигляд меню") {
                    layout=layout%3+1
                    prefs.edit().putInt("menu",layout).apply()
                }
                MenuControl("×","Закрити",close)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(
                listOf(Color.Transparent,amber.copy(alpha=.75f),Color.Transparent))))
            key(layout,narrow) {
                val gap=6.dp
                val optionsHeight=if(quick) maxOf(48.dp,height*.31f) else if(grid) height*.45f else height*.48f
                val scroll=rememberScrollState()
                if(grid) {
                    val perRow=if(items)1 else 2
                    val rows=choices.chunked(perRow)
                    val rowHeight=maxOf(if(items)48.dp else 75.dp,(optionsHeight-gap)/minOf(rows.size,2))
                    Column(Modifier.padding(top=4.dp).height(optionsHeight).verticalScroll(scroll),
                           verticalArrangement=Arrangement.spacedBy(gap)) {
                        rows.forEachIndexed { i,row ->
                            Row(Modifier.fillMaxWidth().height(rowHeight),horizontalArrangement=Arrangement.spacedBy(gap)) {
                                row.forEachIndexed { j,c ->
                                    val index=i*perRow+j
                                    ChoiceCard(c,index==pick,items,Modifier.weight(1f).fillMaxHeight()){pick=index}
                                }
                                if(row.size<perRow)Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }else{
                    val cols=choices.size.coerceAtMost(4)
                    val inner=width-26.dp
                    val cardWidth=maxOf(if(quick)142.dp else 112.dp,(inner-gap*(cols-1))/cols)
                    val flow=rememberCoroutineScope()
                    val density=androidx.compose.ui.platform.LocalDensity.current
                    Box(Modifier.fillMaxWidth().padding(top=4.dp).height(optionsHeight)){
                        Row(Modifier.fillMaxSize().horizontalScroll(scroll),horizontalArrangement=Arrangement.spacedBy(gap)) {
                            choices.forEachIndexed { index,c ->
                                ChoiceCard(c,index==pick,quick,Modifier.width(cardWidth).fillMaxHeight()) { pick=index }
                            }
                        }
                        if(scroll.canScrollForward || scroll.canScrollBackward) {
                            val next=scroll.canScrollForward
                            Box(Modifier.align(Alignment.CenterEnd).width(29.dp).fillMaxHeight().background(
                                Brush.horizontalGradient(listOf(Color.Transparent,Color(0xFB110C1D))))
                                .clickable(onClickLabel=if(next)"Далі" else "На початок") {
                                    flow.launch {
                                        val step=with(density){(cardWidth+gap).roundToPx()}
                                        scroll.animateScrollTo(if(next) minOf(scroll.value+step,scroll.maxValue) else 0)
                                    }
                                },contentAlignment=Alignment.CenterEnd) { MenuLabel(if(next)"›" else "‹",22,amber) }
                        }
                    }
                }
            }
            val confirm: @Composable (Modifier)->Unit = { m ->
                Box(m.height(40.dp).clip(tile).background(Brush.verticalGradient(
                    if(ready)listOf(Color(0xFF854DB2),Color(0xFF49265E))
                    else listOf(Color(0xFF3B3049),Color(0xFF291F32))))
                    .border(1.dp,if(ready)amber else outline,tile)
                    .clickable(enabled=ready,role=Role.Button) { applyChoice(current.key) }
                    .padding(horizontal=6.dp),contentAlignment=Alignment.Center) {
                    MenuLabel(if(items)"Випити" else "Застосувати",13,if(ready)parchment else Color(0xFFB6A4C1))
                }
            }
            val stacked=grid && !small
            Row(Modifier.fillMaxWidth().weight(1f).padding(vertical=4.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                key(current.key) {
                    val details=rememberScrollState()
                    Column(Modifier.weight(1f).verticalScroll(details)) {
                        if(current.blocked!=null) MenuLabel(current.blocked,12,Color(0xFFFFB6A6))
                        Text(current.name+"  ·  "+current.details.replace("\n","  ·  "),
                            color=parchment,fontSize=12.sp,lineHeight=15.sp)
                    }
                    if(details.canScrollForward || details.canScrollBackward) MenuLabel("↕",14,amber)
                }
                if(!stacked)confirm(Modifier.width(if(grid)105.dp else 142.dp))
            }
            if(stacked){confirm(Modifier.fillMaxWidth());Spacer(Modifier.height(5.dp))}
        }
    }
}

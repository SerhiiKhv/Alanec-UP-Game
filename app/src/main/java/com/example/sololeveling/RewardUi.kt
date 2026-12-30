package com.example.sololeveling

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlin.math.sin

// One short burst per appearance. Only the drawing phase reads the animation clock.
@Composable
internal fun AwardSeal(icon:Int,size:Dp,tone:Color=Gold,item:Item?=null,effects:Boolean=true) {
    if(!effects){
        Box(Modifier.size(size),contentAlignment=Alignment.Center){
            if(item!=null)GearArt(item,Modifier.fillMaxSize(.75f)) else Pic(icon,(size.value*.72f).toInt())
        }
        return
    }
    val reveal=remember { Animatable(0f) }
    LaunchedEffect(Unit){reveal.animateTo(1f,tween(850,easing=LinearEasing))}
    Box(Modifier.size(size),contentAlignment=Alignment.Center){
        Canvas(Modifier.matchParentSize()){
            val p=reveal.value
            val flare=sin(p*Math.PI).toFloat().coerceIn(0f,1f)
            val radius=this.size.minDimension*.5f
            val r=radius*(.62f+.05f*flare)
            drawCircle(Brush.radialGradient(listOf(tone.copy(.45f),AmethystCore.copy(.54f),Color.Transparent),
                center,radius),radius)
            repeat(16){i->
                rotate(22.5f*i+12f*p){
                    val edge=radius*(if(i%2==0).89f else .78f)
                    drawLine(tone.copy(.48f+.48f*flare),center-Offset(0f,r),
                        center-Offset(0f,edge+radius*.08f*flare),1.dp.toPx())
                    if(i%2==0)drawCircle(tone,1.6.dp.toPx(),center-Offset(0f,edge))
                    if(p<1f)drawCircle(Ivory.copy(flare),1.2.dp.toPx(),
                        center-Offset(0f,radius*(.55f+.44f*p)))
                }
            }
            drawCircle(Color(0xFF241039),r)
            drawCircle(leafEdge,r,style=Stroke(1.5.dp.toPx()))
            drawCircle(tone.copy(.52f),r*.90f,style=Stroke(.8.dp.toPx()))
        }
        Box(Modifier.fillMaxSize(.55f).graphicsLayer {
            val t=LinearOutSlowInEasing.transform((reveal.value*2.8f).coerceIn(0f,1f))
            scaleX=.74f+.26f*t
            scaleY=scaleX
        },contentAlignment=Alignment.Center){
            if(item!=null)GearArt(item,Modifier.fillMaxSize())
            else Pic(icon,(size.value*.55f).toInt())
        }
    }
}

@Composable
private fun RewardValue(icon:Int,value:String,color:Color) {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
        Pic(icon,19)
        Text(value,fontWeight=FontWeight.Bold,color=color,fontSize=13.sp,lineHeight=16.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RewardValues(xp:Int,gold:Int,shards:Int,will:Int=0,combat:Boolean=false) {
    val entries=buildList {
        if(xp>0)add(Triple(if(combat)R.drawable.gem_swords else R.drawable.gem_crystal,
            if(combat)"+$xp бойового XP" else "+$xp XP",if(combat)Ivory else NeonSoft))
        if(gold>0)add(Triple(R.drawable.gem_coin,"+$gold",Gold))
        if(shards>0)add(Triple(R.drawable.gem_shards,"+$shards",NeonSoft))
        if(will>0)add(Triple(R.drawable.gem_spark,"+$will волі",MintLife))
    }
    if(entries.isEmpty())return
    val summary=listOfNotNull(
        if(xp>0)"$xp " + (if(combat)"бойового XP" else "XP розвитку") else null,
        if(gold>0)"$gold золота" else null,if(shards>0)"$shards уламків" else null,
        if(will>0)"$will волі" else null).joinToString(", ")
    FlowRow(Modifier.clearAndSetSemantics { contentDescription=summary },
        horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
        entries.forEach { (icon,value,tone)->RewardValue(icon,value,tone) }
    }
}

@Composable
private fun RewardToast(g:Game,receipt:RewardReceipt){
    val opacity=remember { Animatable(0f) }
    LaunchedEffect(receipt){
        opacity.animateTo(1f,tween(135))
        delay(1450)
        opacity.animateTo(0f,tween(230))
        g.clearReceipt(receipt)
    }
    // No pointer input: the controls under this transient overlay remain usable.
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout).padding(10.dp),
        contentAlignment=Alignment.BottomCenter){
        Box(Modifier.graphicsLayer {
            alpha=opacity.value
            translationY=12.dp.toPx()*(1f-opacity.value)
        }.semantics { liveRegion=LiveRegionMode.Polite }.folio().giltCorners().padding(horizontal=15.dp,vertical=10.dp)){
            RewardValues(receipt.xp,receipt.gold,receipt.shards,receipt.will)
        }
    }
}

@Composable
internal fun RewardOverlay(g:Game){
    if(g.arenaPlayback!=null)return
    val moments=g.moments
    val receipt=g.receipt?.takeIf { g.banner!=null || moments.isEmpty() }
    val message=g.banner ?: if(moments.isEmpty())null else ""
    if(message==null){
        if(receipt!=null)key(receipt){RewardToast(g,receipt)}
        return
    }
    val exam=g.examBannerResult
    val award=g.award
    val close={g.dismissBanner()}
    if(exam==null && award==null && receipt==null && moments.isEmpty()){
        GameAlertDialog(onDismissRequest=close,title={Glow("Повідомлення")},
            text={Text(message,Modifier.verticalScroll(rememberScrollState()),color=Ivory)},
            confirmButton={androidx.compose.material3.TextButton(onClick=close){Text("Гаразд",color=Gold)}})
        return
    }
    val leveled=receipt?.leveled==true
    val lead=moments.firstOrNull()?.takeIf { exam==null }
    val title=when {
        lead!=null->lead.title
        exam==ExamResult.FAILED->"Іспит завершено"
        exam==ExamResult.PASSED->"Відкрито ранг ${g.rank}"
        leveled->"Новий рівень"
        else->award?.title ?: "Нагорода"
    }
    val item=g.awardItems.maxByOrNull { it.tier }
    val icon=lead?.icon ?: when {
        exam==ExamResult.FAILED->R.drawable.exam_fail
        exam==ExamResult.PASSED->R.drawable.exam_pass
        leveled->R.drawable.fx_levelup
        award==Award.DAY->R.drawable.ach_perfect_day
        award==Award.WEEK->R.drawable.ach_boss_hunter
        award==Award.JOURNEY->R.drawable.gem_compass
        award==Award.EQUIPMENT || award==Award.LOOT->R.drawable.gem_bag
        else->R.drawable.gem_trophy
    }
    GameDialog(close){
        Column(Modifier.padding(9.dp).widthIn(max=538.dp).fillMaxWidth().heightIn(max=420.dp)
            .folio().giltCorners().padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
            Column(Modifier.weight(1f,fill=false).verticalScroll(rememberScrollState()),
                verticalArrangement=Arrangement.spacedBy(8.dp)){
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                    horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    AwardSeal(icon,94.dp,lead?.let { Color(it.color) } ?: if(exam==ExamResult.FAILED)Danger else Gold,
                        item?.takeIf { lead==null && !leveled && exam==null },g.armory.effects)
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
                        Glow(title,20)
                        if(lead!=null)Passage(lead.detail)
                        if(receipt!=null){
                            if(leveled && lead==null && moments.isEmpty())Text("${receipt.previousLevel}  →  ${receipt.currentLevel}"+if(exam==null)"   ·   Ранг ${g.rank}" else "",
                                color=Ivory,fontSize=18.sp,fontWeight=FontWeight.Bold)
                            RewardValues(receipt.xp,receipt.gold,receipt.shards,receipt.will)
                        }
                    }
                }
                for(extra in moments.drop(if(lead==null)0 else 1)){
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        AwardSeal(extra.icon,56.dp,Color(extra.color),effects=g.armory.effects)
                        Column(Modifier.weight(1f)){
                            Text(extra.title,color=Gold,fontWeight=FontWeight.Bold)
                            Passage(extra.detail)
                        }
                    }
                }
                if(message.isNotBlank())Spacer(Modifier.fillMaxWidth().height(1.dp).background(leafEdge))
                if(g.awardItems.size>1 || (item!=null && (lead!=null || leveled || exam!=null))){
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                        g.awardItems.forEach { drop->
                            GearArt(drop,Modifier.size(54.dp).border(1.dp,tierColors[drop.tier],RoundedCornerShape(8.dp)))
                        }
                    }
                }
                if(message.isNotBlank())Text(message,color=Ivory,fontSize=14.sp,lineHeight=19.sp)
            }
            LifeButton("Продовжити",Modifier.fillMaxWidth(),icon=R.drawable.gem_check,action=close)
        }
    }
}

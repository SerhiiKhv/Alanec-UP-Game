package com.example.sololeveling

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlin.math.abs

internal data class Difference(val title:String,val delta:Double,val percent:Boolean=false,val detail:String="")

internal fun compareGear(items:List<Item>,candidate:Item,streak:Int,build:CombatBuild):List<Difference> {
    val old=items.worn()
    val next=if(candidate.eq)old.filterNot { it.id==candidate.id } else old.previewWith(candidate)
    return compareWorn(old,next,streak,build)
}

internal fun compareWorn(old:List<Item>,next:List<Item>,streak:Int,build:CombatBuild):List<Difference> {
    val a=computeBonuses(old,streak)
    val b=computeBonuses(next,streak)
    val before=old.lookCounts()
    val after=next.lookCounts()
    val diffs=mutableListOf<Difference>()
    for(look in before.keys+after.keys) {
        val x=before[look] ?: 0
        val y=after[look] ?: 0
        for(n in listOf(3,5,7))if((x>=n)!=(y>=n)){
            val extra=look.family?.takeIf { build.trained(it) }?.let { " · "+setTalent(it).description(n) }.orEmpty()
            diffs.add(Difference(look.title,(y-x).toDouble(),detail=(if(y>=n)"+" else "−")+" бонус $n шт.$extra"))
        }
    }
    fun diff(name:String,from:Double,to:Double,pct:Boolean=false){
        if(abs(to-from)>1e-7)diffs+=Difference(name,to-from,pct)
    }
    diff("Атака",a.combat.attack,b.combat.attack)
    diff("Захист",a.combat.defense,b.combat.defense)
    diff("Мана",a.combat.mana,b.combat.mana)
    diff("Удача",a.combat.luck,b.combat.luck)
    diff("Золото",a.gold,b.gold,true)
    diff("Бойовий XP",a.combatXpGlobal,b.combatXpGlobal,true)
    diff("XP босів",a.combatXpBoss,b.combatXpBoss,true)
    diff("Збереження міцності",a.durRed,b.durRed,true)
    diff("Критичний удар",a.crit,b.crit,true)
    diff("Знижка",a.discount,b.discount,true)
    diff("Шанс знахідки",a.luck,b.luck,true)
    return diffs
}

@Composable
internal fun Comparison(g:Game,item:Item) {
    val current=g.gear.items.firstOrNull { it.eq && it.slot==item.slot }
    val diffs=remember(g.gear.items,item,g.streak,g.battleWorld.build) {
        compareGear(g.gear.items,item,g.streak,g.battleWorld.build)
    }
    GearDifferences(when { item.eq->"Якщо зняти";current==null->"Якщо одягнути";else->"Замість «${current.name}»" },diffs)
}

@Composable
internal fun GearDifferences(title:String,diffs:List<Difference>){
    Column(Modifier.fillMaxWidth().background(Color(0xff211632),RoundedCornerShape(10.dp)).padding(9.dp)) {
        Text(title,
            color=NeonSoft,fontSize=13.sp,fontWeight=FontWeight.Bold)
        if(diffs.isEmpty())Text("Характеристики не зміняться",color=Dim,fontSize=12.sp)
        for(d in diffs) {
            val num=abs(d.delta)*(if(d.percent)100.0 else 1.0)
            val delta=if(num<.01)"<0,01" else String.format(java.util.Locale.US,"%.2f",num).trimEnd('0').trimEnd('.').replace('.',',')
            val value=d.detail.ifEmpty { (if(d.delta>0)"+" else "−")+delta+(if(d.percent)"%" else "") }
            Text("${d.title}   $value",color=if(d.delta>0)Color(0xff85e6b0) else Color(0xffff909c),
                fontSize=12.sp,lineHeight=16.sp)
        }
    }
}

@Composable
internal fun KitDialog(g:Game,close:()->Unit) {
    val a=g.armory
    val worn=g.gear.items.worn().map { it.id }.toSet()
    var edit by remember { mutableIntStateOf(-1) }
    var erase by remember { mutableIntStateOf(-1) }
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    GameAlertDialog(onDismissRequest=close,containerColor=Bg2,title={Glow("Набори спорядження",17)},
        text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
            Text("Збережені речі захищені від продажу й розбирання. Порожні слоти також запам’ятовуються.",color=NeonSoft,fontSize=12.sp)
            if(g.battleWorld.battle!=null)Text("Змінити набір можна після бою.",color=Gold,fontSize=12.sp)
            for(i in 0..4) {
                val kit=a.kits[i]
                val parts=g.gear.items.filter { kit?.ids?.contains(it.id)==true }.sortedBy { it.slot }
                val ready=kit!=null && worn==kit.ids
                Column(Modifier.fillMaxWidth().background(Color(0xff2b1a41),RoundedCornerShape(12.dp)).padding(9.dp)){
                    Text((kit?.name ?: "Набір ${i+1}")+if(ready)"  ✓" else "",color=if(ready)Gold else Color.White,fontSize=14.sp)
                    if(kit!=null)Row(Modifier.fillMaxWidth()){
                        for(slot in 0..7)Box(Modifier.weight(1f).aspectRatio(1f),contentAlignment=Alignment.Center){
                            val part=parts.find { it.slot==slot }
                            if(part==null)Text("·",color=Dim) else GearArt(part,Modifier.fillMaxSize(),if(part.broken).35f else 1f)
                        }
                    }
                    if(parts.any { it.broken })Text("Потрібен ремонт",color=Danger,fontSize=12.sp)
                    if(worn.isEmpty() && kit==null)Text("Спершу одягни речі",color=Dim,fontSize=11.sp)
                    Row(horizontalArrangement=Arrangement.spacedBy(4.dp),verticalAlignment=Alignment.CenterVertically){
                        if(kit!=null)SmallBtn("Одягнути",Modifier.weight(1f),!ready && g.battleWorld.battle==null){
                            val message=a.applyKit(i,g.gear,g.level).msg
                            if(message==null){ g.applyKit(i);close() }else error=message
                        }
                        SmallBtn(if(kit==null)"Зберегти поточне" else "Записати",Modifier.weight(1f),worn.isNotEmpty()){
                            name=kit?.name ?: "Набір ${i+1}";edit=i
                        }
                        if(kit!=null)TextButton(onClick={erase=i},contentPadding=PaddingValues(2.dp)){Text("Стерти",color=Danger,fontSize=11.sp)}
                    }
                }
            }
        }},confirmButton={TextButton(onClick=close){Text("Закрити",color=Gold)}})
    if(error.isNotEmpty())GameAlertDialog(onDismissRequest={error=""},containerColor=Bg2,text={Text(error,color=Color.White)},
        confirmButton={TextButton(onClick={error=""}){Text("Гаразд")}})
    if(edit>=0)GameAlertDialog(onDismissRequest={edit=-1},containerColor=Bg2,
        title={Glow(if(edit in a.kits)"Замінити набір?" else "Зберегти набір",16)},
        text={Column {
            Text("Поточне спорядження · ${worn.size}/8",color=NeonSoft,fontSize=13.sp)
            OutlinedTextField(name,{ name=it.take(22) },singleLine=true,label={Text("Назва")})
        }},confirmButton={TextButton(onClick={g.updateArmory(a.saveKit(edit,name,g.gear.items));edit=-1}){Text("Зберегти",color=Gold)}},
        dismissButton={TextButton(onClick={edit=-1}){Text("Скасувати")}})
    if(erase>=0)GameAlertDialog(onDismissRequest={erase=-1},containerColor=Bg2,
        text={Text("Стерти набір «${a.kits[erase]?.name}»? Усі речі залишаться в інвентарі.",color=Color.White)},
        confirmButton={TextButton(onClick={g.updateArmory(a.copy(kits=a.kits-erase));erase=-1}){Text("Стерти",color=Danger)}},
        dismissButton={TextButton(onClick={erase=-1}){Text("Скасувати")}})
}

@Composable
internal fun BulkDialog(g:Game,filtered:List<Item>,close:()->Unit) {
    val eligible=filtered.filterNot { it.eq || g.armory.protected(it.id) }
    var selected by remember { mutableStateOf(emptySet<Int>()) }
    var confirm by remember { mutableStateOf(false) }
    val chosen=eligible.filter { it.id in selected }
    val shards=chosen.sumOf { shardValue(it).toLong() }
    GameAlertDialog(onDismissRequest=close,containerColor=Bg2,title={Glow("Розібрати речі",18)},text={
        Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text("Враховано фільтри сумки. Захищені речі приховано.",color=NeonSoft,fontSize=12.sp)
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                SmallBtn("Звичайні без +",Modifier.weight(1f)){
                    selected=eligible.filter { it.tier==0 && it.upg==0 }.map { it.id }.toSet()
                }
                SmallBtn("Скинути",Modifier.weight(1f)){selected=emptySet()}
            }
            if(eligible.isEmpty())Text("Немає доступних речей",color=Dim)
            LazyVerticalGrid(columns=GridCells.Adaptive(60.dp),modifier=Modifier.heightIn(max=290.dp),
                horizontalArrangement=Arrangement.spacedBy(4.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                items(eligible,key={it.id}) { p->
                    val on=p.id in selected
                    Box(Modifier.aspectRatio(1f).border(if(on)3.dp else 1.dp,if(on)Gold else tierColors[p.tier],RoundedCornerShape(8.dp))
                        .clickable { selected=if(on) selected-p.id else selected+p.id }.padding(3.dp)){
                        GearArt(p,Modifier.fillMaxSize(),if(on).55f else 1f)
                        if(on)Text("✓",Modifier.align(Alignment.Center),color=Gold,fontSize=24.sp)
                        Text("${p.quality}%  +${p.upg}",Modifier.align(Alignment.BottomCenter).background(Bg2),color=Color.White,fontSize=10.sp)
                    }
                }
            }
            Text("Обрано ${chosen.size} · +$shards уламків",color=Gold,fontSize=13.sp)
        }},confirmButton={TextButton(onClick={confirm=true},enabled=chosen.isNotEmpty()){Text("Розібрати")}},
        dismissButton={TextButton(onClick=close){Text("Назад")}})
    if(confirm)GameAlertDialog(onDismissRequest={confirm=false},containerColor=Bg2,title={Glow("Підтвердити розбирання",16,Danger)},
        text={Column(Modifier.verticalScroll(rememberScrollState())){
            Text("${chosen.size} речей → $shards уламків",color=Gold)
            for(p in chosen)Text("${p.name} · ${p.quality}% +${p.upg}",color=tierColors[p.tier],fontSize=12.sp)
        }},confirmButton={TextButton(onClick={g.dismantleMany(selected);close()}){Text("Розібрати",color=Danger)}},
        dismissButton={TextButton(onClick={confirm=false}){Text("Скасувати")}})
}

package com.example.sololeveling

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlinx.coroutines.delay

internal val MintLife=Color(0xFF8FE7CA)
internal val LilacLife=Dim
internal fun practiceLabel(g:Game,key:String):String? {
    val e=allEx[key]?:return null
    val label=when {
        e.physical -> "Підходи"
        key=="L7" -> "Переклад"
        key=="L0" -> "Нові слова"
        key=="L4" -> "Повторення"
        else -> return null
    }
    return "$label · ${g.life.count(key,g.epoch)}/${g.goal(e)}"
}
@Composable
internal fun LifeShortcuts(g:Game,open:(String)->Unit) {
    val l=g.life
    val day=g.epoch
    val done=l.sets.count{it.date==day}
    val review=l.cards.count{it.due<=day && it.first>0}
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(6.dp)) {
        for(train in listOf(true,false)){
            val shape=RoundedCornerShape(14.dp)
            val tint=if(train)NeonSoft else MintLife
            Row(Modifier.fillMaxWidth().clip(shape).background(Brush.horizontalGradient(listOf(
                if(train)Color(0xFF462665) else Color(0xFF153D48),Color(0xFF19122B))))
                .border(1.dp,tint.copy(alpha=.48f),shape).clickable(role=Role.Button){open(if(train)"train" else "study")}
                .heightIn(min=48.dp).padding(6.dp),verticalAlignment=Alignment.CenterVertically){
                Pic(if(train)R.drawable.stat_str else R.drawable.eng_vocab,30)
                Spacer(Modifier.width(5.dp))
                Column(Modifier.weight(1f)){
                    Text(if(train)"Тренування" else "Англійська",fontSize=13.sp,fontWeight=FontWeight.Bold,color=Color.White)
                    Text(if(train)when {l.book.run!=null->"Триває ›";g.resting->"Відпочинок";else->"Підходів · $done"} else if(review>0)"Повторити · $review" else "Слів · ${l.cards.size}",
                        color=tint,fontSize=11.sp,lineHeight=14.sp)
                }
            }
        }
    }
}
@Composable
internal fun LifeTitle(title:String,back:()->Unit){
    BackHandler(onBack=back)
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        TextButton(onClick=back){Text("‹ Назад",color=Gold)}
        Spacer(Modifier.width(6.dp))
        Glow(title,19)
    }
}
@Composable
internal fun LifeButton(label:String,mod:Modifier=Modifier,enabled:Boolean=true,icon:Int?=null,action:()->Unit) {
    val touch=remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Button(action,mod.heightIn(min=46.dp).pressResponse(touch).folio(enabled),interactionSource=touch,enabled=enabled,shape=RoundedCornerShape(12.dp),
        colors=ButtonDefaults.buttonColors(containerColor=Color.Transparent,contentColor=Ivory,
            disabledContainerColor=Color.Transparent,disabledContentColor=Dim),
        contentPadding=PaddingValues(9.dp,7.dp)){
        if(icon!=null) {
            Pic(icon,23)
            Spacer(Modifier.width(7.dp))
        }
        Text(label,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
    }
}
@Composable
internal fun LifeCaption(s:String,color:Color=LilacLife)=Text(s,fontSize=13.sp,lineHeight=18.sp,color=color)
@Composable
internal fun LifeOption(label:String,selected:Boolean,mod:Modifier,action:()->Unit) {
    Box(mod.heightIn(min=44.dp).folio(selected).jewelTap(action=action).padding(6.dp),contentAlignment=Alignment.Center){
        Text(label,color=if(selected)Color.White else LilacLife,fontSize=13.sp,lineHeight=16.sp)
    }
}

@Composable
internal fun TrainingPage(g:Game,start:String,close:()->Unit){
    var key by rememberSaveable{mutableStateOf(start.takeIf{it!="train"})}
    val day=g.day
    val l=g.life
    val today=g.epoch
    val run=l.book.run
    val plan=run?.plan
    val sessionRows=remember(l.sets,run?.id){ l.sessionSets() }
    var filter by rememberSaveable(run?.id){mutableIntStateOf(if(plan!=null)-2 else -1)}
    var page by rememberSaveable{mutableStateOf("home")}
    var selected by rememberSaveable{mutableLongStateOf(0L)}
    val ex=allEx[key]
    val title=when(page){
        "plans"->"Мої програми"
        "edit"->if(selected==0L)"Нова програма" else "Редагування"
        "reports"->if(selected==0L)"Звіти" else "Підсумок"
        else->if(ex==null)"Тренування" else "Запис підходів"
    }
    val back:()->Unit={
        when {
            page=="reports" && selected!=0L -> selected=0
            page=="edit" && l.book.plans.isNotEmpty() -> page="plans"
            page!="home" -> page="home"
            ex==null || start!="train" -> close()
            else -> key=null
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal=12.dp).imePadding()) {
        LifeTitle(title,back)
        when(page){
            "plans"->{ ProgramList(g,{selected=it;page="edit"},{page="home"});return@Column }
            "edit"->{ ProgramEditor(g,selected){page="plans"};return@Column }
            "reports"->{ TrainingReports(g,selected){if(it<0)page="home" else selected=it};return@Column }
        }
        RestCounter(g)
        if(ex!=null){
            Workout(g,ex)
            return@Column
        }
        val todayKeys=g.quests().map{it.id}.filter {allEx[it]?.physical==true}
        val available=(strPool+endPool).filter {it.key !in g.disabled || l.sets.any { s->s.key==it.key }}
        val rows=when{
            filter==-2 && plan!=null->plan.moves.map {allEx.getValue(it.key)}
            filter<0->(todayKeys+sessionRows.map{it.key}).distinct().mapNotNull{allEx[it]}
            else->available.filter{it.equipment.ordinal==filter}
        }
        Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(9.dp)) {
        Column(Modifier.weight(.44f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)){
            if(run==null){
                val finished=todayKeys.count { it in g.done }
                Column(Modifier.fillMaxWidth().folio().padding(10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    ChapterHeading(R.drawable.gem_body,"Сьогодні","Підходів · ${l.sets.count { it.date==today }}")
                    if(todayKeys.isNotEmpty()){
                        Milestones(finished,todayKeys.size,MintLife)
                        LifeCaption("Виконано вправ · $finished із ${todayKeys.size}")
                    }
                }
                TrainingHub(g,{
                    selected=0
                    page=if(l.book.plans.isEmpty())"edit" else "plans"
                },{selected=0;page="reports"})
                Recovery(g)
            }else SessionBar(g){selected=it;page="reports"}
        }
        LazyColumn(Modifier.weight(.56f),verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(bottom=24.dp)){
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    if(plan!=null)LifeOption("Мій план",filter==-2,Modifier.widthIn(min=68.dp)){filter=-2}
                    listOf("Сьогодні","Гиря","Гантель","Еспандер","Без ваги").forEachIndexed{i,label->
                        LifeOption(label,filter==i-1,Modifier.widthIn(min=68.dp)){filter=i-1}
                    }
                }
            }
            if(rows.isEmpty()) item {LifeCaption(if(g.resting)"Фізичні квести призупинено. Історія вправ доступна за типом спорядження." else "У цій групі немає доступних вправ.")}
            items(rows,key={it.key}){ e->
                val total=l.count(e.key,today)
                val assigned=e.key in todayKeys
                Row(Modifier.fillMaxWidth().folio(assigned && e.key in g.done)
                    .clickable(role=Role.Button){key=e.key}.padding(10.dp),verticalAlignment=Alignment.CenterVertically){
                    Pic(questIcon(g.dailyQuest(e.key)),48)
                    Column(Modifier.weight(1f).padding(horizontal=9.dp)){
                        Text(e.moveName,color=Color.White,fontWeight=FontWeight.SemiBold)
                        val move=plan?.moves?.find{it.key==e.key}
                        if(move!=null){
                            val n=move.reached(sessionRows)
                            LifeCaption("$n/${move.sets} підх. × ${move.amount} ${e.unitName} ${e.side}"+if(n==move.sets)" ✓" else "",MintLife)
                        }
                        val goal=if(assigned)"/${g.goal(e)}" else ""
                        if(move==null || assigned)LifeCaption("$total$goal ${e.unitName} "+when {
                            e.key in g.done -> " · Виконано"
                            !assigned -> " · Вільна вправа"
                            else -> e.side
                        },if(assigned)MintLife else LilacLife)
                    }
                    Text("›",color=Gold,fontSize=22.sp)
                }
            }
            if(run!=null)item {Panel {BonusCaption(g)}}
            if(run==null)item {
                Panel {
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Text("Адаптивна ціль",Modifier.weight(1f),color=NeonSoft,fontWeight=FontWeight.Bold)
                        Switch(l.adaptive,{g.changeLife(day,l.copy(adaptive=it))},enabled=l.sets.none{it.date==today} && g.done.none{allEx[it]?.physical==true})
                    }
                    LifeCaption("Дві оцінки «Легко» поспіль дають +10% до звичної цілі наступного разу. «Важко» зменшує її на 10%. Вага залишається на твій вибір.")
                    if(l.sets.any{it.date==today} || g.done.any{allEx[it]?.physical==true})LifeCaption("Змінити режим можна завтра до першої вправи.",Gold)
                }
            }
        }
        }
    }
}
@Composable
private fun Recovery(g:Game){
    val l=g.life
    val today=g.epoch
    val day=g.day
    val started=l.sets.any{it.date==today} || g.done.any { it=="x" || allEx[it]?.physical==true }
    var ask by rememberSaveable{mutableStateOf(false)}
    val free=l.freeDays(today)
    Panel {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("Мій тиждень",Modifier.weight(1f),fontWeight=FontWeight.Bold,color=Color.White)
            LifeCaption("Днів відпочинку · $free/2",MintLife)
        }
        val monday=today-LocalDate.parse(day).dayOfWeek.value+1
        Row(Modifier.fillMaxWidth().padding(vertical=10.dp),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            listOf("Пн","Вт","Ср","Чт","Пт","Сб","Нд").forEachIndexed { i,label->
                val date=monday+i
                val n=l.sets.count{it.date==date}
                val shape=RoundedCornerShape(10.dp)
                Column(Modifier.weight(1f).background(Color(0xFF271944),shape)
                    .border(1.dp,if(today==date)Gold else Color.Transparent,shape).padding(vertical=6.dp),horizontalAlignment=Alignment.CenterHorizontally){
                    Text(label,color=LilacLife,fontSize=11.sp)
                    Text(when{date in l.restDays->"☾";n>0->"$n";else->"·"},color=if(n>0)NeonSoft else MintLife,fontWeight=FontWeight.Bold)
                }
            }
        }
        LifeCaption("Підходи за днями    ☾ Відпочинок")
        if(started && !g.resting)LifeCaption("Відпочинок можна обрати до першої вправи.",Gold)
        else if(g.resting || free>0) TextButton({if(g.resting)g.restToday(day) else ask=true}){
            Text(if(g.resting)"Повернути вправи" else "Сьогодні відпочиваю",color=MintLife)
        }
    }
    if(ask)GameAlertDialog(onDismissRequest={ask=false},containerColor=Bg2,title={Glow("День відпочинку")},
        text={Text("Фізичні квести й штрафну вправу приховано до завтра. Англійська за бажанням. Серія збережеться без приросту, бонусу за ідеальний день і втрати міцності спорядження. До опівночі можна передумати.")},
        confirmButton={TextButton({ask=false;g.restToday(day)}){Text("Відпочити",color=Gold)}},
        dismissButton={TextButton({ask=false}){Text("Скасувати",color=NeonSoft)}})
}
@Composable
private fun RestCounter(g:Game){
    val until=g.life.until
    val day=g.day
    if(until==0L || until<System.currentTimeMillis()-3600000L)return
    var left by remember(until){mutableIntStateOf(QuestTimer.secondsLeft(until-System.currentTimeMillis()))}
    val haptic=androidx.compose.ui.platform.LocalHapticFeedback.current
    LaunchedEffect(until){
        val running=left>0
        while(left>0){delay(250);left=QuestTimer.secondsLeft(until-System.currentTimeMillis())}
        if(running)haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
    }
    Row(Modifier.fillMaxWidth().background(Color(0xFF153340),RoundedCornerShape(14.dp)).padding(horizontal=10.dp),
        verticalAlignment=Alignment.CenterVertically){
        Text(if(left>0)"Відпочинок  ${QuestTimer.display(left)}" else "Час вийшов",Modifier.weight(1f),color=MintLife,fontWeight=FontWeight.Bold)
        TextButton({g.changeLife(day,g.life.copy(until=0))}){Text(if(left>0)"Пропустити" else "Закрити",color=Color.White)}
    }
}

@Composable
private fun Workout(g:Game,e:Ex){
    val day=g.day
    val today=g.epoch
    val l=g.life
    val id=e.key
    val goal=g.goal(e)
    val assigned=g.quests().find { it.id==id }
    val history=remember(l.sets,id){ l.sets.filter { it.key==id } }
    val sets=history.filter { it.date==today }
    val total=sets.sumOf { it.count }
    val run=l.book.run
    val current=if(run==null)sets else sets.filter { it.session==run.id }
    val move=run?.plan?.moves?.find{it.key==id}
    val prior=history.lastOrNull()
    val timed=e.unitName!="повт."
    var qty by rememberSaveable(id,run?.id){mutableStateOf(move?.amount?.toString() ?: prior?.count?.toString() ?: if(timed)"$goal" else "")}
    var weight by rememberSaveable(id){mutableStateOf(prior?.load?.takeIf { it>0 }?.kilos().orEmpty())}
    var timer by rememberSaveable(id){mutableStateOf(false)}
    val count=qty.toIntOrNull()?:0
    val kg=weight.toWeight()
    val unit=e.unitName
    val effort=l.feedback.find { it.date==today && it.key==id }?.effort
    val oldBest=history.filter { it.date<today }.maxOfOrNull { it.count }
    val record=sets.maxOfOrNull{it.count}
    val bestLoad=history.maxOfOrNull{it.load}?:0
    ReadingPanes(.4f,first={
        Panel {
            Row(verticalAlignment=Alignment.CenterVertically){
                Pic(questIcon(g.dailyQuest(id)),58)
                Column(Modifier.weight(1f).padding(start=8.dp)){
                    Text(e.moveName,fontWeight=FontWeight.Bold,color=Color.White)
                    LifeCaption("$total"+(if(assigned!=null)" / $goal" else "")+" $unit ${e.side}",MintLife)
                }
            }
            PracticeRank(currentPractice(g).record(id))
            if(assigned!=null){
                Spacer(Modifier.height(6.dp))
                Bar(total.toFloat()/goal)
                val standard=volScale(valueAt(e.vals,g.dayLevel),volMult(g.dayDiff))
                if(standard!=goal)LifeCaption("Адаптована ціль · $standard → $goal $unit")
            }else when {
                run==null -> LifeCaption("Вільний запис · для бонусу спочатку почни тренування.")
                id in l.book.reserved -> LifeCaption("Ця вправа була в квестах дня · без бонусу")
                id in l.book.paid -> LifeCaption("Бонус за вправу вже отримано",Gold)
                l.book.paid.size>=BONUS_LIMIT -> LifeCaption("Бонуси на сьогодні отримано",Gold)
                else -> LifeCaption("До бонусу +$SET_BONUS XP · ${current.sumOf { it.count }}/${g.bonusThreshold(e)} $unit ${e.side}",Gold)
            }
            if(run!=null){
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text(run.name,Modifier.weight(1f),color=NeonSoft,fontWeight=FontWeight.Bold)
                    RunClock(run)
                }
                if(move!=null)LifeCaption("За планом · ${move.reached(current)}/${move.sets} підходів по ${move.amount} $unit",MintLife)
            }
            if(id in g.done)LifeCaption("Нагороду за квест отримано",Gold)
            else if(assigned!=null && total>=goal)LifeButton("Виконано · +${g.previewXp(assigned)} XP",Modifier.fillMaxWidth()){g.complete(assigned)}
        }
    }) {
        if(!g.resting)Panel {
            Text("Підхід ${current.size+1}",color=NeonSoft,fontWeight=FontWeight.Bold)
            if(e.side.isNotEmpty())LifeCaption("Введи кількість ${e.side}.")
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(qty,{s->if(s.length<=4 && s.all{it.isDigit()})qty=s},Modifier.weight(1f),
                    label={Text(when(unit){"с"->"Секунди";"хв"->"Хвилини";else->"Повторення"})},
                    singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
                if(e.weighted)OutlinedTextField(weight,{if(it.length<=6)weight=it},Modifier.weight(1f),
                    label={Text("Вага, кг")},singleLine=true,isError=kg==null,
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
            }
            if(kg==null)LifeCaption("Введи вагу до 500 кг, наприклад 7,5.",Gold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                if(timed) LifeButton("Таймер",Modifier.weight(.8f),count in 1..(QuestTimer.MAX_SECONDS/if(unit=="хв")60 else 1)){timer=true}
                LifeButton("Записати",Modifier.weight(1f),count>0 && kg!=null && l.sets.count{it.date==today}<200) {
                    if(g.life==l)g.changeLife(day,l.add(WorkSet(today,id,count,kg?:0),System.currentTimeMillis()))
                }
            }
            if(timer)TimerDialog(e.moveName,count*if(unit=="хв")60 else 1){timer=false}
            Spacer(Modifier.height(8.dp))
            LifeCaption("Пауза після запису")
            Row(Modifier.fillMaxWidth().padding(top=5.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                listOf(0,30,60,90,120).forEach {sec->
                    LifeOption(if(sec==0)"Вимк." else QuestTimer.display(sec),l.pause==sec,Modifier.weight(1f)){
                        g.changeLife(day,l.copy(pause=sec,until=if(sec==0)0 else l.until))
                    }
                }
            }
        }
        if(sets.isNotEmpty())Panel{
            Text("Сьогодні · ${sets.size} підх.",color=NeonSoft,fontWeight=FontWeight.Bold)
            LifeCaption(sets.joinToString("  ·  "){it.describe(unit)})
            if(record!=null && oldBest!=null && record>oldBest)LifeCaption("Особистий рекорд за підхід · $record $unit",Gold)
            if(sets.last().session==(run?.id ?: 0L))TextButton({g.changeLife(day,l.undoSet(id,today))}){Text("Прибрати останній підхід",color=LilacLife)}
            LifeCaption("Як далася вправа?")
            Row(Modifier.padding(top=6.dp),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                listOf("Легко","Добре","Важко").forEachIndexed { i,label->
                    LifeOption(label,effort==i,Modifier.weight(1f)){g.changeLife(day,l.rate(id,today,i))}
                }
            }
        }
        if(history.isNotEmpty())Panel {
            val days=remember(history){history.groupBy{it.date}.toSortedMap().entries.toList()}
            var byWeight by rememberSaveable { mutableStateOf(false) }
            var shown by rememberSaveable{mutableIntStateOf(5)}
            Text("Особисті рекорди",fontWeight=FontWeight.Bold,color=Gold)
            LifeCaption("За підхід · ${history.maxOf{it.count}} $unit    За день · ${days.maxOf{entry->entry.value.sumOf{it.count}}} $unit")
            if(bestLoad>0)LifeCaption("Найбільша вага · ${bestLoad.kilos()} кг")
            Spacer(Modifier.height(12.dp))
            if(bestLoad>0)Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                LifeOption("За день",!byWeight,Modifier.weight(1f)){byWeight=false}
                LifeOption("Вага, кг",byWeight,Modifier.weight(1f)){byWeight=true}
            }
            val plot=days.takeLast(14).mapNotNull { (date,list)->
                val value=if(byWeight && bestLoad>0)list.maxOf{it.load}/10.0 else list.sumOf{it.count}.toDouble()
                if(value==0.0)null else LocalDate.ofEpochDay(date).toString().drop(5) to value
            }
            LineChart(plot)
            Spacer(Modifier.height(10.dp))
            Text("Історія вправи",color=NeonSoft,fontWeight=FontWeight.Bold)
            days.asReversed().take(shown).forEach{ (date,list)->
                Text("${LocalDate.ofEpochDay(date)}   ·   ${list.sumOf{it.count}} $unit",Modifier.padding(top=8.dp),fontSize=14.sp,color=Color.White)
                LifeCaption(list.joinToString("   ·   "){it.describe(unit)})
            }
            if(days.size>shown)TextButton({shown+=10}){Text("Ще записи",color=NeonSoft)}
        }
    }
}
private fun WorkSet.describe(unit:String)="$count $unit"+if(load==0)"" else " × ${load.kilos()} кг"

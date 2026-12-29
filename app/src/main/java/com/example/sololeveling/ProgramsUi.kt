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

private val weekLabels=listOf("Пн","Вт","Ср","Чт","Пт","Сб","Нд")
private fun Program.schedule()=days.sorted().joinToString(" · "){weekLabels[it-1]}.ifEmpty { "Без розкладу" }
private fun duration(n:Int) = listOf(n/3600,n/60%60,n%60).joinToString(":"){it.toString().padStart(2,'0')}
private fun MoveGoal.description():String {
    val e=allEx.getValue(key)
    return "$sets × $amount ${e.unitName} ${e.side}".trim()
}
@Composable
internal fun SessionBar(g:Game,onReport:(Long)->Unit) {
    val l=g.life
    val run=l.book.run ?: return
    val rows=remember(l.sets,run.id){l.sessionSets()}
    var confirm by rememberSaveable(run.id){mutableStateOf(false)}
    val goals=run.plan?.moves.orEmpty()
    val planned=goals.sumOf { it.sets }
    val reached=goals.sumOf { it.reached(rows) }
    Panel {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text(run.name,Modifier.weight(1f),fontWeight=FontWeight.Bold,color=Color.White)
            RunClock(run)
        }
        Spacer(Modifier.height(6.dp))
        if(planned>0){
            Bar(reached.toFloat()/planned)
            LifeCaption("За планом · $reached/$planned    Записано · ${rows.size}",MintLife)
        }else LifeCaption("Підходів · ${rows.size}   Вправ · ${rows.distinctBy { it.key }.size}",MintLife)
        Spacer(Modifier.height(6.dp))
        LifeButton(if(rows.isEmpty())"Скасувати тренування" else "Завершити тренування",Modifier.fillMaxWidth()){confirm=true}
    }
    if(confirm)GameAlertDialog(onDismissRequest={confirm=false},containerColor=Bg2,
        title={Text(if(rows.isEmpty())"Скасувати тренування?" else "Завершити тренування?")},
        text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
            if(rows.isEmpty())LifeCaption("Підходів ще немає. Звіт не створиться.")
            else {
                if(reached<planned)LifeCaption("За планом виконано $reached із $planned підходів. Можна завершити раніше.",Gold)
                val preview=l.finish(run.id,System.currentTimeMillis()){g.bonusThreshold(it)}.book.reports.last()
                LifeCaption("Підходів · ${rows.size}    Бонус · +${preview.xp} XP",MintLife)
                LifeCaption("Підтвердь, що виконав вправи. Після цього записи тренування змінити не можна. Нагороди за квести забери окремо.")
            }
        }},
        confirmButton={TextButton({
            confirm=false
            val report=g.endTraining(run.id)
            if(report!=null)onReport(report.id)
        }){Text(if(rows.isEmpty())"Скасувати" else "Підтверджую",color=Gold)}},
        dismissButton={TextButton({confirm=false}){Text("Продовжити",color=MintLife)}})
}
@Composable
internal fun RunClock(run:TrainingRun){
    var n by remember(run.id){mutableIntStateOf(run.seconds(System.currentTimeMillis()))}
    LaunchedEffect(run.id){while(true){delay(1000);n=run.seconds(System.currentTimeMillis())}}
    Text(duration(n),color=MintLife,fontWeight=FontWeight.Bold)
}

@Composable
internal fun TrainingHub(g:Game,programs:()->Unit,history:()->Unit){
    val day=g.day
    val l=g.life
    val items=l.book.scheduled(g.epoch)
    val full=l.sets.count{it.date==g.epoch}>=200
    val canStart=!g.resting && !full
    Panel {
        Row(verticalAlignment=Alignment.CenterVertically){
            Text("План на сьогодні",Modifier.weight(1f),color=Color.White,fontWeight=FontWeight.Bold)
            if(l.book.reports.isNotEmpty()) TextButton(history){Text("Звіти ›",color=MintLife)}
        }
        if(g.resting)LifeCaption("День відпочинку",Gold)
        else if(full)LifeCaption("Досягнуто межі у 200 підходів за день.",Gold)
        if(items.isEmpty()){
            LifeCaption("Створи програму на тиждень або почни вільне тренування.")
            Spacer(Modifier.height(8.dp))
            LifeButton("Почати тренування",Modifier.fillMaxWidth(),canStart){g.startTraining(day,null)}
        }else for(plan in items){
            Text(plan.name,color=NeonSoft,fontWeight=FontWeight.SemiBold)
            LifeCaption("Вправ · ${plan.moves.size}    Підходів · ${plan.moves.sumOf { it.sets }}")
            LifeButton("Почати тренування",Modifier.fillMaxWidth(),canStart){g.startTraining(day,plan)}
        }
        Row(verticalAlignment=Alignment.CenterVertically) {
            TextButton(programs){Text(if(l.book.plans.isEmpty())"＋ Створити програму" else "Мої програми ›",color=Gold)}
            if(items.isNotEmpty())TextButton({g.startTraining(day,null)},enabled=canStart){Text("Вільне",color=MintLife)}
        }
        BonusCaption(g)
    }
}
@Composable
internal fun BonusCaption(g:Game) {
    val n=g.life.book.paid.size*SET_BONUS
    LifeCaption("Бонус сьогодні · $n/${SET_BONUS*BONUS_LIMIT} XP",Gold)
    if(n<SET_BONUS*BONUS_LIMIT)LifeCaption("+$SET_BONUS XP за кожну з двох різних вправ поза щоденними квестами. Набери вказаний обсяг за тренування й підтвердь завершення.")
}
@Composable
internal fun TrainingReports(g:Game,selected:Long,open:(Long)->Unit) {
    val reports=g.life.book.reports.asReversed()
    val result=reports.find { it.id==selected }
    LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(bottom=20.dp)){
        if(result==null)items(reports,key={it.id}){r->
            Row(Modifier.fillMaxWidth().background(PanelBg,RoundedCornerShape(12.dp)).clickable {open(r.id)}
                .padding(12.dp),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){
                    Text(r.name,color=Color.White,fontWeight=FontWeight.Bold)
                    LifeCaption("${LocalDate.ofEpochDay(r.day)} · ${duration(r.seconds)} · ${r.sets} підх.")
                }
                Text("+${r.xp} XP ›",color=Gold)
            }
        }else item {
            Panel {
                LifeCaption(LocalDate.ofEpochDay(result.day).toString())
                Text(result.name,color=Color.White,fontWeight=FontWeight.Bold,fontSize=20.sp)
                Text(duration(result.seconds),color=MintLife,fontSize=28.sp,fontWeight=FontWeight.Bold)
                LifeCaption("Час разом із паузами")
                Spacer(Modifier.height(12.dp))
                val fields=listOf("Всього підходів" to "${result.sets}",
                    "Повторень" to "${result.reps}","Піднята вага" to "${result.weight} кг",
                    "Вправи на час" to duration(result.timed))
                for((label,value) in fields)Row(Modifier.padding(vertical=4.dp)){
                    Text(label,Modifier.weight(1f),color=LilacLife)
                    Text(value,color=Color.White,fontWeight=FontWeight.Bold)
                }
                if(result.planned>0){
                    Spacer(Modifier.height(10.dp))
                    Bar(result.reached.toFloat()/result.planned)
                    LifeCaption("Підходи за планом · ${result.reached}/${result.planned}",MintLife)
                }
                Spacer(Modifier.height(14.dp))
                Text("Бонус тренування · +${result.xp} XP",color=Gold,fontWeight=FontWeight.Bold)
                for(id in result.awarded) LifeCaption(allEx.getValue(id).moveName)
                if(result.expired)LifeCaption("Завершено автоматично опівночі без бонусу.",Gold)
                Spacer(Modifier.height(10.dp))
                LifeCaption("Враховано обидві сторони. Піднята вага — сума повторень, помножених на вагу в кожному підході. Вправи на час враховано окремо.")
            }
            Spacer(Modifier.height(10.dp))
            LifeButton("До тренувань",Modifier.fillMaxWidth()){open(-1)}
        }
    }
}
@Composable
internal fun ProgramList(g:Game,edit:(Long)->Unit,home:()->Unit){
    val l=g.life
    val day=g.day
    var remove by rememberSaveable{mutableLongStateOf(0L)}
    val plans=l.book.plans
    LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(bottom=20.dp)){
        item {LifeButton("＋ Створити програму",Modifier.fillMaxWidth(),plans.size<MAX_PROGRAMS){edit(0)}}
        items(plans,key={it.id}){p->
            Panel {
                Text(p.name,fontWeight=FontWeight.Bold,color=Color.White)
                LifeCaption(p.schedule(),MintLife)
                p.moves.forEach { move->
                    Spacer(Modifier.height(7.dp))
                    Text(allEx.getValue(move.key).moveName,fontSize=14.sp,color=Color.White)
                    LifeCaption(move.description())
                }
                Row {
                    TextButton({edit(p.id)}){Text("Редагувати",color=NeonSoft)}
                    TextButton({remove=p.id}){Text("Видалити",color=Gold)}
                }
                LifeButton("Почати тренування",Modifier.fillMaxWidth(),!g.resting && l.sets.count{it.date==g.epoch}<200){
                    g.startTraining(day,p)
                    if(g.life.book.run!=null)home()
                }
            }
        }
    }
    plans.find { it.id==remove }?.let { p->
        GameAlertDialog(onDismissRequest={remove=0},containerColor=Bg2,title={Text("Видалити «${p.name}»?")},
            text={LifeCaption("Записи підходів і звіти збережуться.")},
            confirmButton={TextButton({g.changeLife(day,l.copy(book=l.book.copy(plans=plans-p)));remove=0}){Text("Видалити",color=Gold)}},
            dismissButton={TextButton({remove=0}){Text("Скасувати",color=MintLife)}})
    }
}

@Composable
internal fun ProgramEditor(g:Game,id:Long,back:()->Unit) {
    val l=g.life
    val day=g.day
    val old=l.book.plans.find { it.id==id }
    var name by rememberSaveable(id){mutableStateOf(old?.name.orEmpty())}
    var days by rememberSaveable(id){mutableStateOf(old?.days?.joinToString("").orEmpty())}
    var moves by rememberSaveable(id){mutableStateOf(ArrayList(old?.moves.orEmpty()))}
    var picker by rememberSaveable{mutableStateOf(false)}
    var editing by rememberSaveable{mutableStateOf("")}
    val candidate=Program(old?.id ?: l.book.next,name.trim(),days.map { it.digitToInt() }.toSet(),moves)
    val duplicate=l.book.plans.any { it.id!=id && it.name.equals(name.trim(),true) }
    LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(bottom=24.dp)){
        item {
            Panel {
                OutlinedTextField(name,{if(it.length<=40 && it.none(Char::isISOControl))name=it},
                    Modifier.fillMaxWidth(),label={Text("Назва програми")},placeholder={Text("Наприклад, Руки й плечі")},singleLine=true)
                if(duplicate)LifeCaption("Така назва вже є.",Gold)
                Spacer(Modifier.height(12.dp))
                LifeCaption("Дні тренувань · можна обрати кілька")
                Row(Modifier.fillMaxWidth().padding(vertical=6.dp),horizontalArrangement=Arrangement.spacedBy(3.dp)){
                    weekLabels.forEachIndexed { i,label->
                        val n=(i+1).toString()
                        LifeOption(label,n in days,Modifier.weight(1f)){
                            days=if(n in days)days.replace(n,"") else days+n
                        }
                    }
                }
                LifeCaption(if(days.isEmpty())"Без розкладу · запуск вручну" else "Щотижня · ${candidate.schedule()}",MintLife)
            }
        }
        items(moves,key={it.key}){m->
            val i=moves.indexOf(m)
            Panel {
                Row(verticalAlignment=Alignment.CenterVertically){
                    Pic(questIcon(g.dailyQuest(m.key)),42)
                    Column(Modifier.weight(1f).padding(start=6.dp)){
                        Text(allEx.getValue(m.key).moveName,color=Color.White,fontWeight=FontWeight.Bold)
                        LifeCaption(m.description(),MintLife)
                    }
                }
                Row(verticalAlignment=Alignment.CenterVertically){
                    TextButton({editing=m.key}){Text("Змінити",color=NeonSoft)}
                    if(i>0)TextButton({moves=ArrayList(moves).apply {add(i-1,removeAt(i))}}){Text("Вище",color=MintLife)}
                    TextButton({moves=ArrayList(moves-m)}){Text("Прибрати",color=Gold)}
                }
            }
        }
        item {
            LifeOption("＋ Додати вправу",false,Modifier.fillMaxWidth()){picker=true}
            Spacer(Modifier.height(12.dp))
            if(moves.sumOf { it.sets }>200)LifeCaption("Максимум 200 підходів на день.",Gold)
            if(moves.isEmpty())LifeCaption("Вкажи назву й додай хоча б одну вправу.")
            LifeButton("Зберегти програму",Modifier.fillMaxWidth(),candidate.valid() && !duplicate){
                val updated=l.book.update(candidate)
                g.changeLife(day,l.copy(book=updated))
                if(candidate in g.life.book.plans)back()
            }
        }
    }
    if(picker)GameAlertDialog(onDismissRequest={picker=false},containerColor=Bg2,title={Text("Обери вправу")},
        text={LazyColumn(Modifier.heightIn(max=400.dp)){
            for(group in ExerciseEquipment.values()){
                val rows=(strPool+endPool).filter { it.equipment==group && it.key !in g.disabled && moves.none { m->m.key==it.key } }
                if(rows.isNotEmpty())item {Text(group.label,Modifier.padding(vertical=8.dp),fontWeight=FontWeight.Bold,color=Gold)}
                items(rows,key={it.key}){e->
                    Row(Modifier.fillMaxWidth().clickable {picker=false;editing=e.key}.padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
                        Pic(questIcon(g.dailyQuest(e.key)),40)
                        Text(e.moveName,Modifier.padding(start=8.dp),fontSize=14.sp,color=Color.White)
                    }
                }
            }
            if((strPool+endPool).all { it.key in g.disabled || moves.any { m->m.key==it.key } })item{LifeCaption("Усі доступні вправи вже додано.")}
        }},confirmButton={TextButton({picker=false}){Text("Закрити",color=MintLife)}})
    allEx[editing]?.let { e->
        val previous=moves.find { it.key==editing }
        var sets by rememberSaveable(editing){mutableStateOf((previous?.sets ?: 3).toString())}
        var amount by rememberSaveable(editing){mutableStateOf(previous?.amount?.toString().orEmpty())}
        val goal=MoveGoal(editing,sets.toIntOrNull() ?: 0,amount.toIntOrNull() ?: 0)
        GameAlertDialog(onDismissRequest={editing=""},containerColor=Bg2,title={Text(e.moveName,fontSize=18.sp)},
            text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
                LifeCaption("Ціль на один підхід ${e.side}",MintLife)
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    OutlinedTextField(sets,{if(it.length<=2 && it.all(Char::isDigit))sets=it},Modifier.weight(1f),
                        label={Text("Підходи")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
                    OutlinedTextField(amount,{if(it.length<=4 && it.all(Char::isDigit))amount=it},Modifier.weight(1f),
                        label={Text(e.unitName)},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
                }
                LifeCaption(if(goal.valid())goal.description() else "Від 1 до 20 підходів. Вкажи кількість у кожному підході.")
            }},
            confirmButton={TextButton({
                moves=ArrayList(if(previous==null)moves+goal else moves.map { if(it.key==editing)goal else it })
                editing=""
            },enabled=goal.valid()){Text(if(previous==null)"Додати" else "Зберегти",color=MintLife)}},
            dismissButton={TextButton({editing=""}){Text("Скасувати",color=Gold)}})
    }
}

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

internal val badgeColors=listOf(Color(0xFFFF9E68),Color(0xFF9ECFFF),Gold,Color(0xFFF2A3F9),NeonSoft,MintLife)
private val cups=listOf(R.drawable.real_cup_0,R.drawable.real_cup_1,R.drawable.real_cup_2,
    R.drawable.real_cup_3,R.drawable.real_cup_4,R.drawable.real_cup_5)
private val movesList=strPool+endPool

@Composable internal fun currentPractice(g:Game)=remember(g.life,g.day,g.done){g.life.practice(g.epoch,g.epoch,g.done)}

@Composable internal fun PersonalPage(g:Game,back:()->Unit){
    var tab by rememberSaveable{mutableIntStateOf(0)}
    var route by rememberSaveable(g.day){mutableStateOf("")}
    if(route.isNotEmpty()){
        if(route=="study")StudyPage(g,route){route=""} else TrainingPage(g,route){route=""}
        return
    }
    val log=currentPractice(g)
    Column(Modifier.fillMaxSize().padding(horizontal=12.dp).imePadding()){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.weight(.4f)){ LifeTitle("Особистий шлях",back) }
        Row(Modifier.weight(.6f),horizontalArrangement=Arrangement.spacedBy(5.dp)){
            listOf("Цілі","Майстерність","Трофеї").forEachIndexed{i,label->
                LifeOption(label,i==tab,Modifier.weight(if(i==1)1.5f else 1f)){tab=i}
            }
        }
        }
        key(tab){
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top=10.dp,bottom=24.dp),
                verticalArrangement=Arrangement.spacedBy(10.dp)){
                when(tab){
                    0->Targets(g,log){route=it}
                    1->Mastery(g,log){route=it}
                    else->PersonalAwards(g)
                }
            }
        }
    }
}
@Composable private fun WeekLine(label:String,days:Set<Long>,plan:Int,day:Long,tint:Color){
    val monday=startOfWeek(day)
    val n=days.count{it in monday..monday+6}
    Row(verticalAlignment=Alignment.CenterVertically){
        Pic(if(n>=plan)R.drawable.gem_check else R.drawable.gem_clock,19)
        Spacer(Modifier.width(6.dp))
        Text(label,Modifier.weight(1f),color=Color.White,fontWeight=FontWeight.SemiBold)
        LifeCaption("$n / $plan дн.",if(n>=plan)Gold else tint)
    }
    Spacer(Modifier.height(5.dp))
    Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
        listOf("Пн","Вт","Ср","Чт","Пт","Сб","Нд").forEachIndexed{i,s->
            val d=monday+i
            val active=d in days
            val shape=RoundedCornerShape(9.dp)
            Box(Modifier.weight(1f).height(33.dp).background(if(active)tint else Color(0xFF2C1E40),shape)
                .then(if(d==day)Modifier.border(2.dp,leafEdge,shape) else Modifier),contentAlignment=Alignment.Center){
                Text(s,color=if(active)Color(0xFF170A23) else LilacLife,fontSize=12.sp)
            }
        }
    }
}
private fun PersonalGoal.caption()=listOfNotNull(allEx[key]?.moveName,aim.label).joinToString(" · ")
private fun Aim.format(n:Int,key:String)=when(this){
    Aim.WEIGHT->n.kilos()+" кг"
    Aim.SET->"$n "+allEx.getValue(key).unitName
    else->n.toString()
}
@Composable private fun Targets(g:Game,l:PracticeLog,open:(String)->Unit){
    val p=g.life.path
    val words=g.life.masteredWords
    var edit by rememberSaveable{mutableStateOf(false)}
    var create by rememberSaveable{mutableStateOf(false)}
    var cancel by remember{mutableStateOf<PersonalGoal?>(null)}
    if(edit){
        var sport by rememberSaveable{mutableIntStateOf(p.gymPlan)}
        var study by rememberSaveable{mutableIntStateOf(p.studyPlan)}
        GameAlertDialog(onDismissRequest={edit=false},title={Text("Днів на тиждень")},text={Column{
            listOf("Вправи","Англійська").forEachIndexed{i,name->
                Text(name,Modifier.padding(vertical=8.dp))
                Row(horizontalArrangement=Arrangement.spacedBy(3.dp)){
                    for(n in 1..7)LifeOption("$n",n==(if(i==0)sport else study),Modifier.weight(1f)){
                        if(i==0)sport=n else study=n
                    }
                }
            }
            Text("Цей орієнтир не впливає на щоденні квести. За пропуск немає штрафу.",Modifier.padding(top=12.dp),fontSize=13.sp)
        }},confirmButton={TextButton({g.planWeek(sport,study);edit=false}){Text("Зберегти")}},
            dismissButton={TextButton({edit=false}){Text("Назад")}})
    }
    if(create)NewGoal(g,l){create=false}
    cancel?.let{goal->
        GameAlertDialog(onDismissRequest={cancel=null},title={Text("Прибрати ціль?")},
            text={Text(goal.caption()+". Записи занять збережуться.")},
            confirmButton={TextButton({g.retireGoal(goal,false);cancel=null}){Text("Прибрати")}},
            dismissButton={TextButton({cancel=null}){Text("Залишити")}})
    }
    Panel{
        Row(verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.weight(1f)){ChapterHeading(R.drawable.gem_scroll,"Мій тиждень")}
            TextButton({edit=true}){Text("Змінити план",color=Gold)}
        }
        WeekLine("Вправи",l.sport,p.gymPlan,g.epoch,NeonSoft)
        Spacer(Modifier.height(10.dp))
        WeekLine("Англійська",l.english,p.studyPlan,g.epoch,MintLife)
    }
    Row(verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.weight(1f)){ChapterHeading(R.drawable.gem_trophy,"Цілі","${p.active.size}/8")}
        LifeButton("+ Нова ціль",enabled=p.active.size<8){create=true}
    }
    if(p.active.isEmpty())LifeCaption("Обери свій рубіж. Наприклад, 30 віджимань за підхід або 500 засвоєних слів.")
    for(goal in p.active){
        val aim=goal.aim
        val k=goal.key
        val n=aim.value(k,l,words)
        val ready=n>=goal.target
        val first=p.medals.none{it.goal.track==goal.track}
        Panel{
            Text(goal.caption(),color=Color.White,fontWeight=FontWeight.Bold)
            LifeCaption(aim.format(n,k)+" / "+aim.format(goal.target,k),MintLife)
            val progress=goal.fraction(n)*4
            Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                repeat(4){i->Box(Modifier.weight(1f)){Bar((progress-i).coerceIn(0f,1f))}}
            }
            val willBonus=g.will.goalBonus(goal)
            if(willBonus>0)LifeCaption("Есенція волі +$willBonus",MintLife)
            LifeCaption("Старт · "+aim.format(goal.start,k)+(if(first)"   ◆ +1 уламок" else "   ◆ Новий рекорд"),Gold)
            Row(verticalAlignment=Alignment.CenterVertically){
                if(ready)LifeButton(if(first)"Забрати нагороду" else "Зберегти рекорд",Modifier.fillMaxWidth()){g.retireGoal(goal,true)}
                else{
                    LifeButton("До заняття ›",Modifier.weight(1f)){
                        open(k.ifEmpty{if(aim==Aim.SPORT || aim==Aim.SESSIONS)"train" else "study"})
                    }
                    TextButton({cancel=goal}){Text("Прибрати",color=LilacLife)}
                }
            }
        }
    }
    if(p.medals.isNotEmpty()){
        Glow("Досягнуті рубежі",16,Gold)
        p.medals.asReversed().forEach{m->
            LifeCaption("◆ "+m.goal.caption()+" · "+m.goal.aim.format(m.goal.target,m.goal.key)+"  ·  "+LocalDate.ofEpochDay(m.day))
        }
    }
}
@Composable private fun NewGoal(g:Game,l:PracticeLog,close:()->Unit){
    var aim by rememberSaveable{mutableStateOf(Aim.SET)}
    var move by rememberSaveable{mutableStateOf("S3")}
    var raw by rememberSaveable{mutableStateOf("")}
    var picker by rememberSaveable{mutableStateOf(false)}
    val k=if(aim.movement)move else ""
    val current=aim.value(k,l,g.life.masteredWords)
    val target=if(aim==Aim.WEIGHT)raw.toWeight() else raw.toIntOrNull()
    val goal=PersonalGoal(aim,k,current,target?:0,g.epoch)
    val p=g.life.path
    val floor=maxOf(current,p.medals.find{it.goal.track==goal.track}?.goal?.target?:0)
    val exists=p.active.any{it.track==goal.track}
    if(picker){
        GameAlertDialog(onDismissRequest={picker=false},title={Text("Вправа")},text={
            LazyColumn{items(movesList.filter{aim.accepts(it.key)}){e->
                TextButton({move=e.key;picker=false;raw=""},Modifier.fillMaxWidth()){
                    Text(e.moveName,Modifier.fillMaxWidth())
                }
            }}
        },confirmButton={TextButton({picker=false}){Text("Назад")}})
        return
    }
    GameAlertDialog(onDismissRequest=close,title={Text("Нова ціль")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
            Aim.values().toList().chunked(2).forEach{pair->
                Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    for(a in pair)LifeOption(a.label,aim==a,Modifier.weight(1f)){
                        aim=a
                        if(a.movement && !a.accepts(move))move=movesList.first{a.accepts(it.key)}.key
                        raw=""
                    }
                }
            }
            if(aim.movement)LifeButton(allEx.getValue(k).moveName+" ›",Modifier.fillMaxWidth()){picker=true}
            if(aim==Aim.SESSIONS)Text("Зараховується кнопка завершення тренування з підходами.",fontSize=13.sp)
            if(aim==Aim.WORDS)Text("Усі теми разом. Кожне слово рахується один раз після чотирьох успішних перевірок.",fontSize=13.sp)
            Text("Зараз · "+aim.format(current,k))
            OutlinedTextField(raw,{if(it.length<=6)raw=it},singleLine=true,modifier=Modifier.fillMaxWidth(),
                label={Text(if(aim==Aim.WEIGHT)"Вага, кг" else "Ціль")},
                keyboardOptions=KeyboardOptions(keyboardType=if(aim==Aim.WEIGHT)KeyboardType.Decimal else KeyboardType.Number))
            if(p.canStart(goal)){
                val bonus=g.will.goalBonus(goal)
                Text(if(bonus>0)"Есенція волі +$bonus за поточного ліміту" else "Без есенції · мала ціль або тижневий ліміт",fontSize=13.sp)
            }
            Text(when{
                exists->"Така ціль уже активна."
                floor>=aim.limit->"Досягнуто максимуму."
                else->"Понад "+aim.format(floor,k)+" і до "+aim.format(aim.limit,k)
            },fontSize=13.sp)
        }
    },confirmButton={TextButton({if(g.setGoal(aim,k,goal.target))close()},enabled=p.canStart(goal)){Text("Додати")}},
        dismissButton={TextButton(close){Text("Назад")}})
}
@Composable internal fun PracticeRank(m:PracticeRecord){
    val next=grades.getOrNull(m.grade+1)
    LifeCaption("Ранг ${m.rank}  ·  "+(if(next==null)"Найвищий ранг" else "${m.points} / $next до ${"FEDCBAS"[m.grade+1]}"),Gold)
}
@Composable internal fun EnglishRecord(g:Game,l:PracticeLog){
    LifeCaption("Усі теми · засвоєно ${g.life.masteredWords} слів",MintLife)
    LifeCaption("Днів практики · ${l.english.size}    Повторення · ${l.repeats.size} дн.")
}
@Composable private fun Mastery(g:Game,l:PracticeLog,open:(String)->Unit){
    var filter by rememberSaveable{mutableIntStateOf(-1)}
    Panel{
        Row(verticalAlignment=Alignment.CenterVertically){
            Pic(R.drawable.eng_vocab,36)
            Spacer(Modifier.width(8.dp))
            Glow("Англійська",16)
            Spacer(Modifier.weight(1f))
            TextButton({open("study")}){Text("Вчитися ›",color=MintLife)}
        }
        EnglishRecord(g,l)
    }
    Glow("Вправи · ${l.sport.size} дн.",17)
    LifeCaption("За день із вправою +3. Ще +1 за квест, план або базову норму та +1 за новий рекорд повторень, часу чи ваги.")
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        listOf("Усі","Гиря","Гантель","Еспандер","Без ваги").forEachIndexed{i,s->
            LifeOption(s,filter==i-1,Modifier.widthIn(min=52.dp)){filter=i-1}
        }
    }
    for(e in movesList.filter{filter<0 || it.equipment.ordinal==filter}.sortedByDescending{l.record(it.key).points}){
        val m=l.record(e.key)
        Panel{
            Row(Modifier.fillMaxWidth().clickable(role=Role.Button){open(e.key)},verticalAlignment=Alignment.CenterVertically){
                Pic(questIcon(g.dailyQuest(e.key)),48)
                Column(Modifier.weight(1f).padding(horizontal=8.dp)){
                    Text(e.moveName,color=Color.White,fontWeight=FontWeight.SemiBold,fontSize=15.sp)
                    PracticeRank(m)
                }
                Text("›",fontSize=22.sp,color=Gold)
            }
            val base=grades[m.grade]
            Bar(if(m.grade==grades.lastIndex)1f else (m.points-base).toFloat()/(grades[m.grade+1]-base))
            if(m.days>0)LifeCaption("Днів · ${m.days}   Норм · ${m.plans}"+
                (if(m.best>0)"   Рекорд · ${m.best} ${e.unitName}" else "")+
                (if(m.load>0)"   ${m.load.kilos()} кг" else ""))
        }
    }
}
@Composable internal fun PersonalAwards(g:Game){
    val l=currentPractice(g)
    val p=g.life.path
    val words=g.life.masteredWords
    Glow("Особисті трофеї · ${p.prizes.size}/6",17,Gold)
    personalPrizes.forEachIndexed{i,prize->
        val owned=i in p.prizes
        val worn=i==p.badge
        val n=prize.score(l,words).coerceAtMost(prize.target)
        Panel{
            Row(verticalAlignment=Alignment.CenterVertically){
                Pic(cups[i],70)
                Column(Modifier.padding(start=10.dp).weight(1f)){
                    Text(prize.title,color=badgeColors[i],fontWeight=FontWeight.Bold)
                    LifeCaption(prize.task)
                    if(!owned){
                        LifeCaption(when(i){
                            4->"${minOf(words,20)}/20 слів · ${minOf(l.repeats.size,5)}/5 дн."
                            5->"${minOf(words,100)}/100 слів · ${minOf(l.english.size,30)}/30 дн."
                            else->"$n / ${prize.target}"
                        }+"   ◆ +${prize.shards}",Gold)
                        Bar(n.toFloat()/prize.target)
                    }
                }
            }
            if(owned)LifeOption(if(worn)"Зняти титул і рамку" else "Обрати титул і рамку",worn,Modifier.fillMaxWidth()){
                g.wearBadge(if(worn)-1 else i)
            } else if(n==prize.target)LifeButton("Забрати трофей",Modifier.fillMaxWidth()){g.takePersonalPrize(i)}
        }
    }
}

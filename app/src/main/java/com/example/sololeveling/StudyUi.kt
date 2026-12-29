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

internal val studyTasks=setOf("L0","L4","L7")
@Composable
internal fun StudyPage(g:Game,start:String,close:()->Unit) {
    val l=g.life
    val today=g.epoch
    var mode by rememberSaveable {mutableStateOf(if(start=="study")"home" else start)}
    val deck=remember(l.cards,l.selectedTopic){l.deck}
    val due=remember(deck,today){l.due(today)}
    val review=due.filter{it.first in 1 until today}
    val fresh=due.filter{it.first==0L || it.first==today}
    val learned=deck.count{it.learned}
    val active=g.quests().filter { it.id in studyTasks && it.id !in g.done }
    Column(Modifier.fillMaxSize().padding(horizontal=12.dp).imePadding()){
        LifeTitle(when(mode){
            "home"->"Англійська";"dict"->"Мій словник";"test"->"Мінітест";"L7"->"Переклад"
            "L0"->"Нові слова";"L4"->"Повторення";else->"Картки"
        }) { if(mode=="home")close() else mode="home" }
        if(mode!="L7" && mode!="dict")TopicBar(g){mode="dict"}
        key(mode,l.selectedTopic) {
            when(mode){
                "home" -> ReadingPanes(.42f,first={
                    EnglishRecord(g,currentPractice(g))
                    if(deck.isNotEmpty())Panel {
                        Row(verticalAlignment=Alignment.CenterVertically){
                            Pic(R.drawable.gem_book,52)
                            Column(Modifier.weight(1f).padding(start=9.dp)){
                                Text("Засвоєно $learned із ${deck.size}",fontWeight=FontWeight.Bold,color=Color.White,fontSize=17.sp)
                                Bar(learned.toFloat()/deck.size.coerceAtLeast(1))
                                LifeCaption("На повторення · ${review.size}",MintLife)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        LifeCaption("Усі теми за день   +${l.count("L0",today)} нових   ·   ${l.count("L4",today)} повторено   ·   ${l.translated(today).size} реч.")
                    }
                }) {
                    if(l.topics.isNotEmpty())StudyRow(R.drawable.eng_reading,"Мій словник",
                        if(deck.isEmpty())"Додай перші слова або встав список" else "Слів · ${deck.size}   Додати або змінити"){mode="dict"}
                    active.filter{it.id=="L7" || deck.isNotEmpty()}.forEach { q -> StudyGoal(g,q){mode=it} }
                    if(deck.isNotEmpty()){
                        StudyRow(R.drawable.eng_vocab,"Картки","${fresh.size} нових · ${review.size} до повторення"){mode="cards"}
                        StudyRow(R.drawable.eng_grammar,"Мінітест","Обери переклад · до 10 слів"){mode="test"}
                    }
                    StudyRow(R.drawable.eng_writing,"Переклад речень","З української на англійську · A1"){mode="L7"}
                    if(deck.isNotEmpty())LifeCaption("Повторення через 1, 3, 7, 14 і далі 30 днів. Слово засвоєне після чотирьох успішних відповідей у різні дні.")
                }
                "dict" -> if(l.topics.isNotEmpty())Dictionary(g,deck) else TopicBar(g){}
                else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom=24.dp),
                    verticalArrangement=Arrangement.spacedBy(12.dp)){
                    if(mode=="L7")SentenceDrill(g) else if(l.topics.isNotEmpty())FlashDrill(g,mode,deck,when(mode){
                        "L0"->fresh
                        "L4"->review
                        else->due
                    }){ mode=it }
                    active.filter {it.id==mode || (mode in listOf("cards","test") && it.id!="L7") }.forEach{ q->StudyGoal(g,q,null)}
                    if(l.topics.isNotEmpty())TextButton({mode="dict"}){Text("Мій словник  ›",color=NeonSoft)}
                }
            }
        }
    }
}
@Composable
private fun StudyGoal(g:Game,q:Quest,open:((String)->Unit)?){
    val total=g.life.count(q.id,g.epoch)
    val goal=g.goal(allEx.getValue(q.id))
    val ready=total>=goal
    Row(Modifier.fillMaxWidth().background(Color(0xFF26203F),RoundedCornerShape(13.dp)).padding(10.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
        Column(Modifier.weight(1f)){
            Text(when(q.id){"L0"->"Нові слова";"L4"->"Повторення";else->"Переклад"},color=Color.White,fontWeight=FontWeight.SemiBold)
            LifeCaption("$total/$goal · +${g.previewXp(q)} XP",MintLife)
            Bar(total.toFloat()/goal)
        }
        if(ready)LifeButton("Виконано"){g.complete(q)}
        else if(open!=null)LifeButton("Почати"){open(q.id)}
    }
}
@Composable
private fun StudyRow(icon:Int,title:String,desc:String,action:()->Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(
        Brush.horizontalGradient(listOf(Color(0xFF362151),Color(0xFF17112C))))
        .clickable(role=Role.Button,onClick=action).padding(11.dp),verticalAlignment=Alignment.CenterVertically){
        Pic(icon,43)
        Column(Modifier.weight(1f).padding(horizontal=8.dp)){
            Text(title,color=Color.White,fontWeight=FontWeight.Bold)
            LifeCaption(desc)
        }
        Text("›",color=Gold,fontSize=22.sp)
    }
}
@Composable
private fun Dictionary(g:Game,deck:List<NoteCard>) {
    val l=g.life
    var search by rememberSaveable { mutableStateOf("") }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var filter by rememberSaveable {mutableIntStateOf(0)}
    val results=remember(search,deck,filter,g.epoch){deck.filter {
        (it.en.contains(search,true) || it.ua.contains(search,true) || it.topic.contains(search,true)) && when(filter){
            1 -> it.first==0L
            2 -> it.first>0 && it.due<=g.epoch
            3 -> it.learned
            else->true
        }
    }}
    Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
    Column(Modifier.weight(.47f).verticalScroll(rememberScrollState())) {
    TopicBar(g){}
    val mastered=deck.count { it.learned }
    if(deck.isNotEmpty()){
        ChapterHeading(R.drawable.gem_book,"Засвоєно","$mastered / ${deck.size}")
        Bar(mastered.toFloat()/deck.size)
    }
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
        OutlinedTextField(search,{search=it},Modifier.weight(1f),singleLine=true,label={Text("Пошук · ${results.size}")})
    }
    Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        LifeButton("+ Слово",enabled=l.cards.size<MAX_CARDS){editing=""}
        LifeButton("Список",enabled=l.cards.size<MAX_CARDS){editing="batch"}
    }
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(5.dp)){
        listOf("Усі","Нові","Повторити","Засвоєні").forEachIndexed {i,s->LifeOption(s,filter==i,Modifier.widthIn(min=54.dp)){filter=i}}
    }
    if(l.cards.size>=MAX_CARDS)LifeCaption("У словнику вже $MAX_CARDS слів.",Gold)
    if(deck.isEmpty())LifeCaption("Додай слово або встав список пар із перекладом.")
    else if(results.isEmpty())LifeCaption("За цим фільтром слів немає.")
    }
    key(filter,search) {
        LazyColumn(Modifier.weight(.53f),verticalArrangement=Arrangement.spacedBy(6.dp),contentPadding=PaddingValues(bottom=20.dp)){
            items(results,key={it.cardKey}) { w->
                Column(Modifier.fillMaxWidth().folio()
                    .clickable(role=Role.Button){editing=w.cardKey}.padding(10.dp)){
                    if(l.selectedTopic.isEmpty()) LifeCaption(w.topic,NeonSoft)
                    Text(w.en,color=Color.White,fontWeight=FontWeight.Bold)
                    LifeCaption(w.ua)
                    Spacer(Modifier.height(5.dp))
                    Milestones(w.stage.coerceIn(0,4),4,if(w.learned)Gold else AmethystLight)
                    LifeCaption(when {
                        w.first==0L -> "Нове"
                        w.due<=g.epoch -> "Повторити сьогодні"
                        else -> (if(w.learned)"Засвоєно" else "Етап ${w.stage}/4")+"  ·  ${LocalDate.ofEpochDay(w.due)}"
                    },if(w.learned)Gold else MintLife)
                }
            }
        }
    }
    }
    if(editing!=null) WordEditor(g,deck.find{it.cardKey==editing},editing=="batch"){editing=null}
}

@Composable
private fun FlashDrill(g:Game,mode:String,deck:List<NoteCard>,due:List<NoteCard>,open:(String)->Unit){
    val day=g.day
    val today=g.epoch
    val l=g.life
    val quiz=mode=="test"
    var practice by rememberSaveable {mutableStateOf(false)}
    var batch by rememberSaveable {mutableIntStateOf(0)}
    if(deck.isEmpty()){
        LifeCaption("Додай перше слово у словник, щоб почати.")
        return
    }
    val pool=remember(quiz,deck){ if(quiz)QuizPool(deck) else null }
    if(pool!=null && deck.none(pool::canAsk)){
        LifeCaption("Для тесту додай в обрану тему хоча б два різні слова з різними перекладами.")
        return
    }
    val available=if(pool==null)due else due.filter(pool::canAsk)
    val needsCards=available.isEmpty() && due.isNotEmpty()
    key(batch,practice){
        val queue=rememberSaveable {
            val source=if(practice)deck.filter{pool==null || pool.canAsk(it)}.shuffled() else available
            source.take(if(quiz)10 else 20).map{it.cardKey}.toTypedArray()
        }
        var index by rememberSaveable {mutableIntStateOf(0)}
        var score by rememberSaveable {mutableIntStateOf(0)}
        var answer by rememberSaveable {mutableStateOf<String?>(null)}
        var flipped by rememberSaveable {mutableStateOf(false)}
        val word=deck.find{it.cardKey==queue.getOrNull(index)}
        if(word==null){
            Panel {
                Glow(if(queue.isEmpty() && needsCards)"Повтори картки" else if(queue.isEmpty())"На сьогодні все" else "Результат · $score/${queue.size}")
                LifeCaption(when{
                    needsCards -> "Для решти слів немає однозначних варіантів тесту. Їх можна повторити в картках."
                    queue.isEmpty() && mode=="L4" -> "Немає слів зі старих занять на сьогодні. Можна вивчити нові або повторити слова поза застосунком."
                    queue.isEmpty() && mode=="L0" -> "Для нових карток додай власні слова у словник."
                    due.isNotEmpty() -> "Залишилося карток · ${due.size}. Слова з помилками повернуться в чергу."
                    else -> "Усі заплановані картки пройдено. Вільна практика не змінює графік повторень."
                })
                Spacer(Modifier.height(10.dp))
                if(needsCards)LifeButton("Перейти до карток",Modifier.fillMaxWidth()){open("cards")}
                else if(available.isNotEmpty())LifeButton("Продовжити",Modifier.fillMaxWidth()){practice=false;batch++}
                else LifeButton("Вільна практика",Modifier.fillMaxWidth()){practice=true;batch++}
                if(mode=="L4")TextButton({open("L0")}){Text("Нові слова",color=NeonSoft)}
            }
        } else {
            fun advance(){
                flipped=false
                answer=null
                index++
            }
            fun rate(ok:Boolean){
                if(answer!=null || g.life!=l)return
                if(ok)score++
                if(!practice)g.changeLife(day,l.study(word,today,ok)) else if(ok)g.logExtraStudy(day)
            }
            val choices=rememberSaveable(index){
                if(pool!=null)pool.answersFor(word).toTypedArray() else emptyArray<String>()
            }
            Panel {
                LifeCaption((if(practice)"Практика" else if(quiz)"Тест" else "Картка")+"   ${index+1} / ${queue.size}    ·    Правильно $score",Gold)
                Bar((index+1f)/queue.size)
                Column(Modifier.fillMaxWidth().padding(vertical=22.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                    if(l.selectedTopic.isEmpty()) LifeCaption(word.topic,NeonSoft)
                    Text(word.en,color=Color.White,fontSize=28.sp,lineHeight=34.sp,fontWeight=FontWeight.Bold)
                    if(flipped)Text(word.ua,Modifier.padding(top=12.dp),color=MintLife,fontSize=21.sp)
                }
                if(quiz){
                    choices.forEach {option->
                        val color=when{
                            answer==null->Color(0xFF372051)
                            option==word.ua->Color(0xFF125345)
                            option==answer->Color(0xFF7B283B)
                            else->Color(0xFF242034)
                        }
                        Box(Modifier.fillMaxWidth().padding(vertical=4.dp).heightIn(min=48.dp)
                            .clip(RoundedCornerShape(11.dp)).background(color)
                            .clickable(enabled=answer==null,role=Role.Button){
                                if(answer==null){rate(option==word.ua);answer=option}
                            }.padding(11.dp),contentAlignment=Alignment.CenterStart){
                            Text(option,color=Color.White)
                        }
                    }
                    if(answer!=null){
                        LifeCaption(if(answer==word.ua)"Правильно!" else "Правильна відповідь · ${word.ua}",MintLife)
                        LifeButton("Далі",Modifier.fillMaxWidth()){advance()}
                    }
                }else if(!flipped)LifeButton("Показати переклад",Modifier.fillMaxWidth()){flipped=true}
                else Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    LifeButton("Ще раз",Modifier.weight(1f)){if(flipped){rate(false);advance()}}
                    LifeButton("Знаю",Modifier.weight(1f)){if(flipped){rate(true);advance()}}
                }
            }
        }
    }
}
@Composable
private fun SentenceDrill(g:Game){
    val day=g.day
    val today=g.epoch
    val l=g.life
    val solved=l.translated(today)
    val order=rememberSaveable {phrases.indices.shuffled(kotlin.random.Random(today)).filterNot{it in solved}.toIntArray()}
    var pos by rememberSaveable {mutableIntStateOf(0)}
    var text by rememberSaveable {mutableStateOf("")}
    var result by rememberSaveable {mutableIntStateOf(0)}
    if(solved.size==phrases.size || order.isEmpty()){
        Glow("Усі речення перекладено!")
        return
    }
    val index=order[pos%order.size]
    val phrase=phrases[index]
    fun next(){
        if(order.all { it in solved })return
        do { pos++ } while(order[pos%order.size] in solved)
        result=0
        text=""
    }
    Panel {
        LifeCaption("Перекладено сьогодні · ${solved.size} / ${phrases.size}",Gold)
        Text(phrase.ua,Modifier.padding(vertical=16.dp),fontSize=21.sp,color=Color.White,fontWeight=FontWeight.Bold)
        OutlinedTextField(text,{ if(it.length<=200){text=it;result=0} },Modifier.fillMaxWidth(),label={Text("Англійською")},enabled=result!=1)
        Spacer(Modifier.height(10.dp))
        when(result){
            1 -> LifeCaption("Правильно!  ${phrase.en}",MintLife)
            2 -> LifeCaption("Спробуй ще раз. Можливий варіант — ${phrase.en}",Gold)
            else -> LifeCaption("Регістр і крапка в кінці не впливають на перевірку.")
        }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
            if(result!=1)TextButton({next()}){Text("Пропустити",color=NeonSoft)}
            LifeButton(if(result==1)"Далі" else "Перевірити",Modifier.weight(1f),text.isNotBlank()){
                if(result==1)next()
                else if(phrase.accepts(text)){
                    g.changeLife(day,l.translate(index,text,today))
                    result=1
                }else result=2
            }
        }
    }
}

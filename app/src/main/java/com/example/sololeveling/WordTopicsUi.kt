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

@Composable
internal fun TopicBar(g:Game,created:()->Unit) {
    val l=g.life
    val day=g.day
    var picker by rememberSaveable {mutableStateOf(false)}
    var edit by rememberSaveable {mutableStateOf<String?>(null)}
    val canAdd=l.topics.size<MAX_TOPICS
    if(l.topics.isEmpty()){
        Panel {
            Row(verticalAlignment=Alignment.CenterVertically){
                Pic(R.drawable.eng_vocab,50)
                Column(Modifier.weight(1f).padding(start=10.dp)){
                    Text("Що хочеш вивчити?",fontWeight=FontWeight.Bold,color=Color.White,fontSize=17.sp)
                    LifeCaption("Назви тему й додай свої слова з перекладом.")
                }
            }
            Spacer(Modifier.height(8.dp))
            LifeButton("Створити першу тему",Modifier.fillMaxWidth()){edit=""}
        }
    }else Row(Modifier.fillMaxWidth().padding(bottom=6.dp),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(7.dp)){
        Row(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color(0xFF302041))
            .clickable(role=Role.Button){picker=true}.heightIn(min=48.dp).padding(horizontal=12.dp,vertical=6.dp),
            verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){
                Text("ТЕМА",fontSize=10.sp,lineHeight=13.sp,color=MintLife)
                Text(l.selectedTopic.ifEmpty{"Усі теми"},color=Color.White,fontWeight=FontWeight.Bold,fontSize=15.sp,
                    maxLines=2,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            Text("▾",color=Gold,fontSize=18.sp)
        }
        if(canAdd)LifeButton("+ Тема"){edit=""}
    }
    if(picker){
        val counts=remember(l.cards){l.cards.groupingBy { it.topic }.eachCount()}
        val due=remember(l.cards,g.day){l.cards.filter{it.first>0 && it.due<=g.epoch}.groupingBy{it.topic}.eachCount()}
        GameAlertDialog(onDismissRequest={picker=false},containerColor=Bg2,title={Glow("Мої теми")},
            text={
                LazyColumn(Modifier.fillMaxWidth().heightIn(max=390.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    items(listOf("")+l.topics,key={it}){name->
                        val active=name==l.selectedTopic
                        val n=if(name.isEmpty())l.cards.size else counts[name]?:0
                        val repeat=if(name.isEmpty())due.values.sum() else due[name]?:0
                        Row(Modifier.fillMaxWidth().background(if(active)Color(0xFF502B72) else Color(0xFF291B3A),RoundedCornerShape(12.dp)),
                            verticalAlignment=Alignment.CenterVertically){
                            Column(Modifier.weight(1f).clickable(role=Role.Button){
                                g.changeLife(day,l.chooseTopic(name));picker=false
                            }.padding(11.dp)){
                                Text(name.ifEmpty{"Усі теми"},color=if(active)Gold else Color.White,fontWeight=FontWeight.SemiBold)
                                LifeCaption("Слів · $n"+if(repeat>0)"   Повторити · $repeat" else "")
                            }
                            if(name.isNotEmpty())TextButton({picker=false;edit=name}){Text("Змінити",fontSize=12.sp,color=NeonSoft)}
                        }
                    }
                }
            },confirmButton={TextButton({picker=false}){Text("Закрити",color=Gold)}})
    }
    val old=edit
    if(old!=null){
        val add=old.isEmpty()
        var name by rememberSaveable(old){mutableStateOf(old)}
        var list by rememberSaveable(old){mutableStateOf("")}
        var deleting by rememberSaveable(old){mutableStateOf(false)}
        val error=l.topicError(name,old.takeUnless { add })
        val next=remember(l,name,old){if(add)l.createTopic(name) else l.renameTopic(old,name)}
        val parsed=remember(next,list){if(add && list.isNotBlank() && error==null)next.parseWords(next.selectedTopic,list) else WordBatch()}
        GameAlertDialog(onDismissRequest={edit=null},containerColor=Bg2,
            title={Glow(when{deleting->"Видалити тему?";add->"Нова тема";else->"Змінити тему"})},
            text={
                Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)){
                    if(deleting){
                        val n=l.cards.count{it.topic==old}
                        Text("Тему «$old» буде видалено разом із картками та їхньою історією повторень. Кількість карток — $n.")
                    } else {
                        OutlinedTextField(name,{if(it.length<=TOPIC_LIMIT)name=it},Modifier.fillMaxWidth(),singleLine=true,
                            label={Text("Назва теми")},placeholder={Text("Наприклад, Подорожі")})
                        if(error!=null && name.isNotEmpty())LifeCaption(error,Gold)
                        if(add){
                            LifeCaption("Слова можна додати зараз або пізніше.")
                            WordListField(list,parsed){list=it}
                        }else{
                            LifeCaption("Перейменування збереже картки й дати повторень.")
                            TextButton({deleting=true}){Text("Видалити тему",color=Danger)}
                        }
                    }
                }
            },confirmButton={
                TextButton({
                    val result=when{
                        deleting->l.dropTopic(old)
                        add && list.isNotBlank()->next.addWords(next.selectedTopic,list)
                        else->next
                    }
                    g.changeLife(day,result)
                    edit=null
                    if(add && result.deck.isEmpty())created()
                },enabled=deleting || (error==null && parsed.error==null && next!=l)){
                    Text(when{deleting->"Видалити";add->"Створити";else->"Зберегти"},color=Gold)
                }
            },dismissButton={TextButton({edit=null}){Text("Скасувати",color=NeonSoft)}})
    }
}

@Composable
private fun WordListField(text:String,parsed:WordBatch,change:(String)->Unit){
    OutlinedTextField(text,change,Modifier.fillMaxWidth(),minLines=3,maxLines=6,
        label={Text("По одній парі в рядку")},placeholder={Text("ticket — квиток\ntrain — потяг\nto travel — подорожувати")})
    if(parsed.error!=null) LifeCaption(parsed.error,Gold)
    else if(text.isNotBlank())LifeCaption("До додавання · ${parsed.cards.size}"+if(parsed.repeats>0)"   Повторів · ${parsed.repeats}" else "",MintLife)
    else LifeCaption("Розділи слово й переклад тире, знаком = або табуляцією.")
}

@Composable
internal fun WordEditor(g:Game,old:NoteCard?,batch:Boolean,close:()->Unit){
    val l=g.life
    val day=g.day
    var en by rememberSaveable{mutableStateOf(old?.en.orEmpty())}
    var ua by rememberSaveable{mutableStateOf(old?.ua.orEmpty())}
    var list by rememberSaveable{mutableStateOf("")}
    var topic by rememberSaveable {mutableStateOf(old?.topic ?: l.selectedTopic.ifEmpty { l.topics.singleOrNull().orEmpty() })}
    var deleting by rememberSaveable{mutableStateOf(false)}
    var choose by rememberSaveable{mutableStateOf(false)}
    val parsed=remember(l,list,topic){if(batch && topic.isNotEmpty())l.parseWords(topic,list) else WordBatch()}
    val error=if(batch)parsed.error else l.wordError(old,topic,en,ua)
    val next=if(batch)l else l.edit(old,en,ua,topic)
    GameAlertDialog(onDismissRequest=close,containerColor=Bg2,
        title={Glow(when {deleting->"Видалити слово?";batch->"Додати список";old==null->"Нове слово";else->"Редагувати"})},
        text={
            Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
                if(deleting) Text("${old?.en} · дані повторень цього слова буде видалено.")
                else {
                    OutlinedButton({choose=true},Modifier.fillMaxWidth()) {
                        Text(topic.ifEmpty{"Обери тему"}+"  ▾",color=MintLife)
                    }
                    if(batch)WordListField(list,parsed){list=it}
                    else{
                        OutlinedTextField(en,{if(it.length<=60)en=it},singleLine=true,label={Text("English")})
                        OutlinedTextField(ua,{if(it.length<=100)ua=it},singleLine=true,label={Text("Українською")})
                        if(error!=null && en.isNotBlank() && ua.isNotBlank())LifeCaption(error,Gold)
                        if(old!=null){
                            if(!en.trim().equals(old.en,true))LifeCaption("Нове написання почне цикл повторень заново.")
                            else if(topic!=old.topic)LifeCaption("Перенесення збереже прогрес повторень.",MintLife)
                            TextButton({deleting=true}){Text("Видалити слово",color=Danger)}
                        }
                    }
                }
            }
        },confirmButton={
            TextButton({
                val changed=when {
                    deleting && old!=null->l.copy(cards=l.cards-old)
                    batch->l.addWords(topic,list)
                    else->next
                }
                g.changeLife(day,if(deleting || l.selectedTopic.isEmpty())changed else changed.chooseTopic(topic))
                close()
            },enabled=deleting || (error==null && if(batch)parsed.cards.isNotEmpty() else next!=l)){
                Text(if(deleting)"Видалити" else if(batch)"Додати" else "Зберегти",color=Gold)
            }
        },dismissButton={TextButton(close){Text("Скасувати",color=NeonSoft)}})
    if(choose)GameAlertDialog(onDismissRequest={choose=false},containerColor=Bg2,title={Glow("Обери тему")},
        text={LazyColumn(Modifier.heightIn(max=350.dp)){
            items(l.topics,key={it}){name->
                Text(name,Modifier.fillMaxWidth().clickable(role=Role.Button){topic=name;choose=false}.padding(12.dp),
                    color=if(name==topic)Gold else Color.White)
            }
        }},confirmButton={TextButton({choose=false}){Text("Закрити",color=Gold)}})
}

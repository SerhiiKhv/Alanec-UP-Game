package com.example.sololeveling

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

// Reuse one atlas across the map, conversation window and expression changes.
internal val LocalTownArt=staticCompositionLocalOf<ImageBitmap> { error("Missing city portraits") }

@Composable
private fun FaceTile(frame:Int,label:String,modifier:Modifier){
    val sheet=LocalTownArt.current
    Canvas(modifier.semantics { contentDescription=label }.sceneChange(frame)){
        val cell=sheet.width/3
        val side=cell-10
        drawImage(sheet,IntOffset(frame%3*cell+5,frame/3*cell+5),IntSize(side,side),
            IntOffset.Zero,IntSize(size.width.toInt(),size.height.toInt()),filterQuality=FilterQuality.Medium)
    }
}

@Composable
internal fun MeetButton(people:KingdomPeople,compact:Boolean,action:()->Unit){
    val left=people.available
    val guest=Guest.values().firstOrNull{people.visit(it)==null} ?: Guest.MERCHANT
    Row(Modifier.folio().clickable(role=Role.Button,onClickLabel="Зустрічі на площі",onClick=action)
        .heightIn(min=44.dp).padding(horizontal=6.dp),verticalAlignment=Alignment.CenterVertically){
        FaceTile(guest.portrait,guest.role,Modifier.size(31.dp).clip(CircleShape).border(1.dp,AntiqueGold,CircleShape))
        if(!compact)Text("  Зустрічі",fontSize=13.sp,color=Ivory,maxLines=1)
        if(left>0)Text(" $left",color=Gold,fontSize=13.sp,fontWeight=FontWeight.Bold)
    }
}

@Composable
internal fun TalkButton(who:Resident,people:KingdomPeople,action:()->Unit){
    val bond=people.bond(who)
    val greeting=who.greeting(bond,climate(LocalWorldTime.current).sun)
    val mood=if(people.victory.isNotEmpty() && people.ready(who))Expression.JOY else Expression.WARM
    Row(Modifier.widthIn(max=227.dp).folio().clickable(role=Role.Button,onClickLabel="Поговорити · ${who.title}",onClick=action)
        .padding(5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
        FaceTile(who.portrait+mood.frame,who.title,Modifier.size(36.dp).clip(CircleShape).border(1.dp,AntiqueGold,CircleShape))
        Column(Modifier.weight(1f,fill=false)){
            Text(who.title+if(people.ready(who))" · Розмова  ✦" else " · Розмова",color=Gold,fontWeight=FontWeight.Bold,
                fontSize=13.sp,lineHeight=15.sp,maxLines=1)
            Text(greeting,color=Ivory,fontSize=12.sp,lineHeight=14.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun LineText(text:String,small:Boolean=false){
    Text(text,fontSize=if(small)13.sp else 16.sp,lineHeight=if(small)17.sp else 22.sp,
        color=if(small)Dim else Ivory)
}

@Composable
private fun DialogueAction(label:String,primary:Boolean=false,action:()->Unit){
    val shape=RoundedCornerShape(10.dp)
    Row(Modifier.fillMaxWidth().heightIn(min=44.dp).clip(shape)
        .background(if(primary)Color(0xff572578) else Color(0xff271633))
        .border(1.dp,if(primary)AntiqueGold else Color(0xff664c78),shape)
        .clickable(role=Role.Button,onClick=action).padding(horizontal=11.dp,vertical=7.dp),
        verticalAlignment=Alignment.CenterVertically){
        Text(label,Modifier.weight(1f),color=if(primary)Gold else Ivory,fontSize=14.sp,lineHeight=18.sp,
            fontWeight=FontWeight.SemiBold)
        Text("  ›",color=Gold,fontSize=19.sp)
    }
}

@Composable
private fun DialoguePanel(name:String,role:String,frame:Int,mood:Expression?,bond:Bond?,back:(()->Unit)?,
                          close:()->Unit,screen:Any,content:@Composable ColumnScope.()->Unit){
    val shape=RoundedCornerShape(13.dp)
    BoxWithConstraints(Modifier.fillMaxSize()){
        val portrait=minOf(maxWidth*.29f,maxHeight*.68f,190.dp)
        Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(14.dp)){
            Column(Modifier.width(portrait).verticalScroll(rememberScrollState()),
                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){
                FaceTile(frame,name+(mood?.let{" · "+it.label} ?: ""),Modifier.size(portrait)
                    .clip(shape).border(1.dp,AntiqueGold,shape))
                if(bond!=null){
                    val rank=bond.trust.ordinal+1
                    Text("Довіра · $rank/5",color=Gold,fontSize=13.sp,fontWeight=FontWeight.Bold)
                    Row(horizontalArrangement=Arrangement.spacedBy(3.dp)){
                        repeat(5){i->Box(Modifier.weight(1f).height(5.dp)
                            .background(if(i<rank)Gold else Color(0xff4f345e),CircleShape))}
                    }
                    LineText(bond.trust.title,true)
                }
            }
            Column(Modifier.weight(1f)){
                Row(verticalAlignment=Alignment.CenterVertically){
                    Column(Modifier.weight(1f)){
                        Text(name,color=Gold,fontFamily=FontFamily.Serif,fontWeight=FontWeight.Bold,
                            fontSize=19.sp,lineHeight=22.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                        Text(role,color=Dim,fontSize=12.sp,lineHeight=15.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                    }
                    if(back!=null)Marker("‹ Назад",action=back)
                    Marker("Закрити",action=close)
                }
                Spacer(Modifier.height(6.dp))
                key(screen){
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
                }
            }
        }
    }
}

@Composable
private fun StoryText(scene:Conversation,choice:Int?,choose:(Int)->Unit){
    Text(scene.title,color=Gold,fontFamily=FontFamily.Serif,fontSize=17.sp,fontWeight=FontWeight.Bold)
    if(choice==null){
        LineText(scene.opening.text)
        for(i in 0..1)DialogueAction(scene.option(i).text,true){choose(i)}
    }else{
        val chosen=scene.option(choice)
        LineText("Твоя відповідь · "+chosen.text,true)
        LineText(chosen.reaction.text)
    }
}

@Composable
private fun ConversationWindow(close:()->Unit,content:@Composable ()->Unit){
    GameDialog(close){
        Box(Modifier.fillMaxSize().padding(10.dp),contentAlignment=Alignment.Center){
            Box(Modifier.widthIn(max=704.dp).heightIn(max=382.dp).fillMaxSize()
                .folio().giltCorners().padding(13.dp)){content()}
        }
    }
}

private const val GREETING=-1
private const val JOURNAL=-2

@Composable
internal fun ResidentDialog(g:Game,who:Resident,close:()->Unit){
    val now=LocalWorldTime.current
    val world=g.battleWorld
    val people=world.people.forDay(g.cityDay)
    val bond=people.bond(who)
    val news=who.news(world,people)
    var page by rememberSaveable(who){mutableIntStateOf(GREETING)}
    var history by rememberSaveable(who){mutableStateOf(false)}
    val index=page.takeIf { it in 0..4 && (it<bond.answers.length || (it==bond.answers.length && people.ready(who))) }
    val scene=index?.let { who.chapter(it,bond) }
    val chosen=index?.takeIf { it<bond.answers.length }?.let(bond::answer)
    val mood=when{
        scene==null->news.firstOrNull()?.mood ?: Expression.WARM
        chosen!=null->scene.option(chosen).reaction.mood
        else->scene.opening.mood
    }
    fun up(){
        page=if(history && page>=0)JOURNAL else GREETING
        history=false
    }
    ConversationWindow({if(page==GREETING)close() else up()}){
        val back:(()->Unit)?=if(page==GREETING)null else ::up
        DialoguePanel(who.title,who.role,who.portrait+mood.frame,mood,bond,back,close,page to chosen){
                when{
                    page==JOURNAL->{
                        LineText("Особиста історія · ${bond.answers.length}/5")
                        repeat(bond.answers.length){i->
                            DialogueAction("${i+1}. "+who.chapter(i,bond).title){history=true;page=i}
                        }
                    }
                    scene!=null->{
                        if(history)LineText(scene.opening.text,true)
                        StoryText(scene,chosen){i->g.talk(people,TownReply.Story(who,index,i))}
                        if(chosen!=null){
                            if(!history && index<4)Text("Довіра зросла · "+bond.trust.title,
                                color=Gold,fontWeight=FontWeight.Bold,fontSize=14.sp)
                            if(history)DialogueAction("До записів"){up()}
                            else if(people.ready(who))DialogueAction("Наступна розмова",true){page=bond.answers.length}
                            else if(bond.complete)LineText("Особисту історію завершено. Усі розмови збережені.",true)
                            else LineText("Продовження завтра або після перемоги чи зустрічі на площі.",true)
                        }
                    }
                    else->{
                        LineText(who.greeting(bond,climate(now).sun))
                        if(people.ready(who)){
                            val next=who.chapter(bond.answers.length,bond)
                            DialogueAction("Поговорити · "+next.title,true){page=bond.answers.length}
                        }else if(!bond.complete)LineText("Нова розмова завтра або після перемоги чи зустрічі на площі.",true)
                        if(bond.answers.isNotEmpty())DialogueAction("Мої розмови · ${bond.answers.length}/5"){page=JOURNAL}
                        news.forEach { reading->
                            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                                FaceTile(who.portrait+reading.mood.frame,reading.mood.label,
                                    Modifier.size(42.dp).clip(CircleShape).border(1.dp,AntiqueGold,CircleShape))
                                LineText(reading.text)
                            }
                        }
                        LineText("Довіра зростає після відповідей. Перші чотири розмови відкривають нові рівні. Вибір зберігається.",true)
                    }
                }
        }
    }
}

@Composable
internal fun SquareGuests(g:Game,close:()->Unit){
    val now=LocalWorldTime.current
    val day=remember(now,g){g.cityDay}
    val people=g.battleWorld.people.forDay(day)
    var selected by rememberSaveable(day){mutableStateOf<Guest?>(null)}
    val guest=selected
    ConversationWindow({if(guest==null)close() else selected=null}){
        if(guest==null){
            Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(7.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text("Зустрічі на площі",Modifier.weight(1f),fontFamily=FontFamily.Serif,fontSize=19.sp,
                        fontWeight=FontWeight.Bold,color=Gold)
                    Marker("Закрити",action=close)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    LineText(if(people.lia.complete && people.bran.complete)
                        "Обидві особисті історії завершено. На площі щодня можна почути нові розповіді."
                        else "Зустрічі відкривають додаткові розмови з Лією в гільдії та Браном у кузні на сьогодні.",true)
                    Guest.values().forEach { visitor->
                        val done=people.visit(visitor)!=null
                        Row(Modifier.fillMaxWidth().folio(!done).clickable(role=Role.Button){selected=visitor}.padding(7.dp),
                            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                            FaceTile(visitor.portrait,visitor.title,Modifier.size(52.dp).clip(CircleShape).border(1.dp,AntiqueGold,CircleShape))
                            Column(Modifier.weight(1f)){
                                Text(visitor.title+" · "+visitor.role,color=Ivory,fontSize=15.sp,fontWeight=FontWeight.Bold)
                                LineText(visitor.encounter(day).title,true)
                            }
                            Text(if(done)"Згадати  ›" else "Зустріти  ›",color=Gold,fontSize=13.sp)
                        }
                    }
                }
            }
        }else{
            val choice=people.visit(guest)
            DialoguePanel(guest.title,guest.role,guest.portrait,null,null,{selected=null},close,guest to choice){
                val encounter=guest.encounter(day)
                if(choice!=null)LineText(encounter.opening.text,true)
                StoryText(encounter,choice){answer->g.talk(people,TownReply.Meeting(guest,answer))}
                if(choice!=null)DialogueAction("До інших зустрічей",true){selected=null}
            }
        }
    }
}

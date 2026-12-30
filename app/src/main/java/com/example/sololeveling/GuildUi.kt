package com.example.sololeveling

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val parchment=Color(0xFFFFE6BF)
private val mint=Color(0xFF83EAC4)

@Composable
internal fun GuildHall(g:Game,back:()->Unit) {
    val now=LocalWorldTime.current
    LaunchedEffect(now){g.refreshBattles(now)}
    val world=g.battleWorld
    val guild=world.guild
    var order by rememberSaveable { mutableStateOf<Contract?>(null) }
    var report by rememberSaveable { mutableStateOf(false) }
    var talking by rememberSaveable { mutableStateOf(false) }
    val available=Contract.values().filter { it.active(guild.week) || guild.due(it)>0 }
        .sortedBy { when { guild.due(it)>0->0; !it.unlocked(g.rank,guild.rep)->3;guild.count(it)==it.goal->2;else->1 } }
    val patrol=guild.patrol?.takeIf { now in it.born until it.ends }
    Box(Modifier.fillMaxSize()){
        InteriorArt(R.drawable.guild_hall)
        RoomLife("guild",R.drawable.guild_hall,order!=null || report || talking)
        BoxWithConstraints(Modifier.fillMaxSize()){
            Box(Modifier.offset(maxWidth*.73f,maxHeight*.18f).size(maxWidth*.14f,maxHeight*.27f)
                .clickable(interactionSource=remember{androidx.compose.foundation.interaction.MutableInteractionSource()},
                    indication=null,role=androidx.compose.ui.semantics.Role.Button,onClickLabel="Поговорити з Лією"){talking=true})
        }
        SceneTitle("Гільдія",back){
            Row(Modifier.folio().padding(6.dp),verticalAlignment=Alignment.CenterVertically){
                Pic(rankIcon(g.rank),25)
                Text("  Репутація · ${guild.rep}",color=Gold,fontSize=14.sp)
                if(guild.pending.isNotEmpty())Text("   Нагороди · ${guild.pending.values.sum()}",color=mint,fontSize=13.sp)
            }
        }
        val wood=RoundedCornerShape(10.dp)
        Column(Modifier.padding(start=12.dp,top=52.dp,bottom=9.dp).fillMaxWidth(.63f).fillMaxHeight()
            .clip(wood).background(Brush.verticalGradient(listOf(Color(0xD5533023),Color(0xCD26151C),Color(0xD547281C))))
            .border(2.dp,Color(0xFFBB8451),wood).padding(horizontal=8.dp,vertical=4.dp)){
            Text("Дошка замовлень  ·  "+duration(guildReset(guild.week)-now),color=parchment,
                modifier=Modifier.align(Alignment.CenterHorizontally),fontSize=13.sp,fontWeight=FontWeight.Bold)
            Column(Modifier.verticalScroll(rememberScrollState()).padding(5.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
                available.chunked(3).forEach { row->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
                        row.forEachIndexed { i,c->
                            val ready=guild.due(c)>0
                            val ink=Color(0xFFFFF4DB)
                            val paper=RoundedCornerShape(2.dp,9.dp,2.dp,6.dp)
                            Column(Modifier.weight(1f).rotate(if(i==1)1.4f else -1.2f)
                                .clip(paper).background(Brush.verticalGradient(listOf(Color(0xFFD89F63),parchment,Color(0xFFE7B773))))
                                .border(if(ready)2.dp else 1.dp,if(ready)mint else Color(0xFFBA794A),paper)
                                .clickable(role=androidx.compose.ui.semantics.Role.Button){order=c}.padding(5.dp),
                                horizontalAlignment=Alignment.CenterHorizontally){
                                Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){
                                    Pic(if(c==Contract.CREST)R.drawable.guild_crest else rankIcon(c.rank),26)
                                    Canvas(Modifier.align(Alignment.TopEnd).size(15.dp)){
                                        val r=size.minDimension/2
                                        drawCircle(Color(0xff79301b),r)
                                        drawCircle(Brush.radialGradient(listOf(Color(0xffe74e37),Color(0xff941728))),r*.92f)
                                        drawCircle(Color(0xffffa570),r*.7f,style=androidx.compose.ui.graphics.drawscope.Stroke(.7.dp.toPx()))
                                    }
                                }
                                Column(Modifier.fillMaxWidth().background(Color(0xFF301C24),RoundedCornerShape(5.dp))
                                    .padding(horizontal=3.dp,vertical=2.dp),horizontalAlignment=Alignment.CenterHorizontally){
                                Text(c.title,color=ink,fontSize=13.sp,lineHeight=15.sp,minLines=2,
                                    textAlign=androidx.compose.ui.text.style.TextAlign.Center,fontWeight=FontWeight.Bold)
                                Text(when{
                                    ready->"Забрати"
                                    !c.unlocked(g.rank,guild.rep)->"Закрито"
                                    guild.count(c)>=c.goal->"Виконано"
                                    else->"${guild.count(c)} / ${c.goal}"
                                },fontSize=12.sp,lineHeight=15.sp,color=if(ready)mint else Gold,fontWeight=FontWeight.Bold)
                                }
                            }
                        }
                        repeat(3-row.size){Spacer(Modifier.weight(1f))}
                    }
                }
            }
        }
        Column(Modifier.align(Alignment.BottomEnd).fillMaxWidth(.35f).padding(end=8.dp,bottom=5.dp),
            horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(3.dp)){
            TalkButton(Resident.LIA,world.people.forDay(g.cityDay)){talking=true}
            Marker("Лія · Зведення"){report=true}
        }
        if(talking)ResidentDialog(g,Resident.LIA){talking=false}
        order?.let { c->
            InteriorSheet("Замовлення",{order=null}){
                ContractCard(g,c)
                if(world.battle!=null)Text("Заверши бій, щоб отримати нагороди.",color=Gold)
                Text("Прогрес зараховується автоматично за перемоги на карті. Тренування й Далекі землі не враховуються.",color=Dim,fontSize=14.sp)
            }
        }
        if(report)InteriorSheet("Зведення гільдії",{report=false}){
                Text("Патруль гільдії",fontWeight=FontWeight.Bold,color=Gold,fontSize=18.sp)
                if(patrol!=null){
                    Text("${patrol.incident?.title}  ·  ${duration(patrol.ends-now)}",color=parchment)
                    Text("Локації → ${patrol.region.shortName}  ·  ${patrol.attempts}/3 спроби",color=NeonSoft,fontSize=14.sp)
                } else Text("Наступний патруль через "+duration((guild.day+1)*GUILD_DAY-now),color=Dim)
                Region.values().forEach { region ->
                    ThreatBar(region.shortName,guild.danger(region),patrol?.region==region)
                }
                Text("Кожні 12 годин небезпека зростає на 5 пунктів. Перемога в патрулі знімає 50 пунктів, у розломі чи нашесті — 20. Вища небезпека посилює ворогів патруля й збільшує здобич.",color=Dim,fontSize=13.sp,lineHeight=18.sp)
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF443553)))
                Text("Зоряний пил  ·  ${guild.dust}",color=Gold,fontWeight=FontWeight.Bold)
                Text("За одну порцію пилу з елітного контракту обери еліксир. Шукати його можна в майстерні.",color=Dim,fontSize=13.sp)
                Formula.values().filterNot { it.rune }.forEach { f ->
                    FightButton("${f.title}  ·  ${world.artisan.count(f)}/20",world.battle==null && guild.dust>0 && world.artisan.count(f)<20,Modifier.fillMaxWidth()){
                        g.tradeDust(f)
                    }
                }
                Text("Правила гільдії",fontWeight=FontWeight.Bold,color=Gold)
                Text("Ранг визначає розвиток героя в реальному житті. Доступні контракти зараховуються автоматично за перемоги на карті. Тренування та Далекі землі не враховуються. Після 20 репутації відкриється особливе замовлення. Щопонеділка о 00:00 UTC дошка оновлюється.",color=Dim,fontSize=13.sp,lineHeight=18.sp)
        }
    }
}

@Composable
private fun ContractCard(g:Game,c:Contract){
    val board=g.battleWorld.guild
    val due=board.due(c)
    val ready=due>0
    val current=c.active(board.week)
    val unlocked=c.unlocked(g.rank,board.rep)
    val n=board.count(c)
    val accent=when{ready->mint; !unlocked->Dim; c.reputation>0->Gold; else->NeonSoft}
    val shape=RoundedCornerShape(14.dp)
    Column(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(accent.copy(alpha=.115f),Color(0xFF1B1429))),shape)
        .border(1.dp,accent.copy(alpha=if(ready).75f else .34f),shape).padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            Pic(if(c==Contract.CREST)R.drawable.guild_crest else rankIcon(c.rank),38)
            Column(Modifier.weight(1f)){
                Text(c.title,color=if(unlocked)parchment else Dim,fontSize=16.sp,fontWeight=FontWeight.Bold)
                Text(if(c.reputation>0)"Особливе · +${c.rep} репутації" else "Ранг ${c.rank}  ·  +${c.rep} репутації",color=accent,fontSize=12.sp)
            }
            if(unlocked && current && !(ready && n<c.goal))Text("$n/${c.goal}",color=accent,fontWeight=FontWeight.Bold)
        }
        Text(c.instruction,color=Color.White,fontSize=14.sp,lineHeight=18.sp)
        if(unlocked && current && !ready && n<c.goal){
            Box(Modifier.fillMaxWidth().height(5.dp).background(Color(0xFF40354D),RoundedCornerShape(6.dp))){
                Box(Modifier.fillMaxWidth(n.toFloat()/c.goal).fillMaxHeight().background(accent,RoundedCornerShape(6.dp)))
            }
            if(c==Contract.CREST)Text("Залишилися · "+Region.values().filter {
                    ((board.progress[c.name] ?: 0) and (1 shl it.ordinal))==0
                }.joinToString { it.shortName },fontSize=12.sp,color=Dim)
            if(c==Contract.RESCUE && n==1)Text(if(board.progress[c.name]==1)"Залишилося відбити нашестя" else "Залишилося завершити патруль",color=Dim,fontSize=12.sp)
        }
        Text(c.payout,color=Gold,fontSize=13.sp,lineHeight=17.sp)
        when {
            ready -> FightButton(if(due>1)"Забрати нагороду · $due" else "Забрати нагороду",g.battleWorld.battle==null,Modifier.fillMaxWidth(),Color(0xFF24645A)){g.collectContract(c)}
            n>=c.goal -> Text("Нагороду отримано",color=mint,fontSize=13.sp)
            !unlocked -> Text(if(c.reputation>board.rep)"Потрібно ${c.reputation} репутації" else "Відкриється з рангу ${c.rank}",color=Dim,fontSize=12.sp)
        }
    }
}

@Composable
internal fun ThreatBar(name:String,level:Int,active:Boolean){
    val tint=when{level>=75->Color(0xFFFF8783);level>=40->Gold;else->mint}
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
        if(active)Pic(R.drawable.guild_crest,24)
        Text(name,color=Color.White,fontSize=13.sp)
        Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF40354D))){
            Box(Modifier.fillMaxWidth(level/100f).fillMaxHeight().background(tint))
        }
        Text("$level%",color=tint,fontSize=14.sp,fontWeight=FontWeight.Bold)
    }
}

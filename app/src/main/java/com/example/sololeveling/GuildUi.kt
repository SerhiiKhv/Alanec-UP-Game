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
internal fun GuildHall(g:Game) {
    val now=LocalWorldTime.current
    LaunchedEffect(now){g.refreshBattles(now)}
    val world=g.battleWorld
    val guild=world.guild
    var page by rememberSaveable { mutableIntStateOf(0) }
    val available=Contract.values().filter { it.active(guild.week) || guild.due(it)>0 }
        .sortedBy { when { guild.due(it)>0->0; !it.unlocked(g.rank,guild.rep)->3;guild.count(it)==it.goal->2;else->1 } }
    val patrol=guild.patrol?.takeIf { now in it.born until it.ends }
    ReadingPanes(.42f,first={
        Image(painterResource(R.drawable.guild_hall),"Лія за стійкою гільдії біля дошки контрактів",
            modifier=Modifier.fillMaxWidth().aspectRatio(2.19f),contentScale=ContentScale.Crop)
        Column(Modifier.padding(horizontal=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                Pic(rankIcon(g.rank),42)
                Column(Modifier.weight(1f)){
                    Text("Репутація  ·  ${guild.rep}",color=Gold,fontWeight=FontWeight.Bold)
                    Text("Оновлення через "+duration(guildReset(guild.week)-now),color=Dim,fontSize=12.sp)
                }
                if(guild.pending.isNotEmpty())Text("Нагороди  ${guild.pending.values.sum()}",color=mint,fontSize=12.sp)
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                listOf("Контракти","Зведення").forEachIndexed { i,label ->
                    FightButton(label,modifier=Modifier.weight(1f),tone=if(i==page)Color(0xFF673B96) else Color(0xFF292036)){page=i}
                }
            }
        }
    }) {
        Column(Modifier.fillMaxWidth().padding(horizontal=8.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
            if(page==0){
                Text(when {
                    world.battle!=null -> "Лія  ·  Заверши бій, щоб отримати нагороди."
                    guild.pending.isNotEmpty() -> "Лія  ·  Твої нагороди вже тут. Я притримаю їх і після зміни дошки."
                    patrol!=null -> "Лія  ·  Сьогодні патруль чекає на тебе. На карті шукай крилатий компас."
                    else -> "Лія  ·  Сьогодні патрулів більше немає. Нові накази надійдуть завтра."
                },color=parchment,fontSize=13.sp,lineHeight=18.sp)
                for(c in available) ContractCard(g,c)
            } else {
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
            Spacer(Modifier.height(10.dp))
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

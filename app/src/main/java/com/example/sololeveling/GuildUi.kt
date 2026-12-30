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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.Color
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
    var index by rememberSaveable { mutableStateOf(false) }
    val bills=ImageBitmap.imageResource(R.drawable.guild_bills)
    val notices=guild.notices()
    val reset=duration(guildReset(guild.week)-now)
    val patrol=guild.patrol?.takeIf { now in it.born until it.ends }
    Box(Modifier.fillMaxSize().background(Color(0xff100917))){
        // Fit the complete painting. Cropping to the device used to cut off the left wall.
        Box(Modifier.align(Alignment.Center).aspectRatio(1858f/846f)){
            InteriorArt(R.drawable.guild_hall)
            RoomLife("guild",R.drawable.guild_hall,order!=null || report || talking || index)
            BoxWithConstraints(Modifier.fillMaxSize()){
                val w=maxWidth
                val h=maxHeight
                notices.forEach { pin->
                    val c=pin.contract
                    val seal=guild.seal(c,g.rank)
                    Box(Modifier.offset(w*(pin.x-pin.width/2),h*(pin.y-pin.height/2))
                        .size(w*pin.width,h*pin.height)
                        .clickable(role=Role.Button,onClickLabel="Відкрити замовлення"){order=c}
                        .semantics { contentDescription=c.title+" · "+guild.noticeStatus(c,g.rank) }){
                        Bill(bills,c,Modifier.matchParentSize().rotate(pin.angle),seal==Seal.LOCKED)
                        val badge=when(seal){
                            Seal.REWARD->"✦"
                            Seal.COMPLETE->"✓"
                            Seal.LOCKED->if(c.reputation>guild.rep)"◆" else c.rank
                            Seal.OPEN->"${guild.count(c)}/${c.goal}"
                        }
                        Text(badge,Modifier.clearAndSetSemantics {}.align(Alignment.BottomStart)
                            .background(if(seal==Seal.REWARD)Color(0xff146047) else Color(0xee28151b),RoundedCornerShape(5.dp))
                            .padding(horizontal=4.dp,vertical=1.dp),fontWeight=FontWeight.Bold,
                            color=when(seal){Seal.COMPLETE,Seal.REWARD->mint;Seal.LOCKED->NeonSoft;Seal.OPEN->Gold},
                            fontSize=11.sp,lineHeight=13.sp,maxLines=1)
                    }
                }
                Box(Modifier.offset(w*.73f,h*.18f).size(w*.14f,h*.27f)
                    .clickable(interactionSource=remember{androidx.compose.foundation.interaction.MutableInteractionSource()},
                        indication=null,role=Role.Button,onClickLabel="Поговорити з Лією"){talking=true})
            }
        }
        SceneTitle("Гільдія",back){
            Row(Modifier.folio().padding(6.dp),verticalAlignment=Alignment.CenterVertically){
                Pic(rankIcon(g.rank),25)
                Text("  Репутація · ${guild.rep}",color=Gold,fontSize=14.sp)
                if(guild.pending.isNotEmpty())Text("   Нагороди · ${guild.pending.values.sum()}",color=mint,fontSize=13.sp)
            }
        }
        Box(Modifier.align(Alignment.BottomStart).padding(start=9.dp,bottom=5.dp)){
            Marker("Замовлення · $reset"){index=true}
        }
        Column(Modifier.align(Alignment.BottomEnd).fillMaxWidth(.35f).padding(end=8.dp,bottom=5.dp),
            horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(3.dp)){
            TalkButton(Resident.LIA,world.people.forDay(g.cityDay)){talking=true}
            Marker("Лія · Зведення"){report=true}
        }
        if(talking)ResidentDialog(g,Resident.LIA){talking=false}
        if(index && order==null)ReadingSheet("Замовлення · $reset",{index=false}){
            notices.sortedBy { guild.seal(it.contract,g.rank)!=Seal.REWARD }.forEach { pin->
                val c=pin.contract
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xff281e35))
                    .clickable(role=Role.Button){order=c}.padding(8.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    Bill(bills,c,Modifier.size(48.dp))
                    Column(Modifier.weight(1f)){
                        Text(c.title,color=Ivory,fontWeight=FontWeight.Bold,fontSize=16.sp)
                        Passage(guild.noticeStatus(c,g.rank),if(guild.due(c)>0)mint else Gold)
                    }
                    Text("›",color=Gold,fontSize=23.sp)
                }
            }
        }
        order?.let { c->
            if(notices.none { it.contract==c }){
                LaunchedEffect(c){order=null}
            }else ReadingSheet(c.title,{order=null}){
                ContractCard(g,c,bills,reset)
            }
        }
        if(report)ReadingSheet("Зведення гільдії",{report=false}){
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
private fun Bill(atlas:ImageBitmap,c:Contract,mod:Modifier,locked:Boolean=false){
    Canvas(mod){
        val cell=atlas.width/3
        val frame=c.ordinal
        drawImage(atlas,IntOffset(frame%3*cell,frame/3*cell),IntSize(cell,cell),
            IntOffset.Zero,IntSize(size.width.toInt(),size.height.toInt()),
            alpha=if(locked).65f else 1f,filterQuality=FilterQuality.Medium)
    }
}

@Composable
private fun ContractCard(g:Game,c:Contract,bills:ImageBitmap,reset:String){
    val board=g.battleWorld.guild
    val due=board.due(c)
    val n=board.count(c)
    val state=board.seal(c,g.rank)
    val active=c.active(board.week)
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(14.dp)){
        Bill(bills,c,Modifier.size(96.dp))
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                Pic(if(c==Contract.CREST)R.drawable.guild_crest else rankIcon(c.rank),23)
                Text(if(!active)"Минулий тиждень" else if(c.reputation>0)"Особливе замовлення" else "Ранг ${c.rank}",
                    color=NeonSoft,fontSize=14.sp)
            }
            Text(c.instruction,color=Ivory,fontWeight=FontWeight.SemiBold,fontSize=17.sp,lineHeight=22.sp)
            if(active && c.unlocked(g.rank,board.rep)){
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    Box(Modifier.weight(1f)){Bar(n.toFloat()/c.goal)}
                    Text("$n / ${c.goal}",color=Gold,fontWeight=FontWeight.Bold,fontSize=15.sp)
                }
            }
        }
    }
    if(active && c.unlocked(g.rank,board.rep) && n<c.goal){
        if(c==Contract.CREST)Passage("Залишилися · "+Region.values().filter {
            ((board.progress[c.name] ?: 0) and (1 shl it.ordinal))==0
        }.joinToString { it.shortName },NeonSoft)
        if(c==Contract.RESCUE && n==1)Passage(if(board.progress[c.name]==1)"Залишилося відбити нашестя" else "Залишилося завершити патруль")
    }
    ReadingBlock("Нагорода  ·  +${c.rep} репутації"){
        Passage(c.payout)
        when(state){
            Seal.REWARD->{
                if(active && n<c.goal)Passage("Збережено з попереднього тижня",NeonSoft)
                FightButton(if(due>1)"Забрати одну нагороду з $due" else "Забрати нагороду",
                    g.battleWorld.battle==null,Modifier.fillMaxWidth(),Color(0xFF24645A)){g.collectContract(c)}
                if(g.battleWorld.battle!=null)Passage("Спершу заверши бій.",Gold)
            }
            Seal.COMPLETE->Passage(board.noticeStatus(c,g.rank),mint)
            Seal.LOCKED->Passage(board.noticeStatus(c,g.rank),Gold)
            Seal.OPEN->Unit
        }
    }
    if(active)Passage("Оновлення через $reset. Перемоги на карті зараховуються автоматично. Тренування й Далекі землі не враховуються.",NeonSoft)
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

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

import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource

private val iceFlame=Color(0xFF8EE8FF)
@Composable internal fun WillCounter(g:Game,open:()->Unit){
    val shape=RoundedCornerShape(18.dp)
    Row(Modifier.heightIn(min=44.dp).clip(shape).background(Color(0xFF211A41))
        .border(1.dp,Color(0xFF564882),shape).clickable(role=Role.Button,onClickLabel="Сила волі",onClick=open)
        .padding(horizontal=9.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically){
        Image(painterResource(R.drawable.will_flame),"Есенція волі",Modifier.size(30.dp).clip(androidx.compose.foundation.shape.CircleShape))
        Spacer(Modifier.width(5.dp))
        Text("${g.will.balance} ›",color=iceFlame,fontWeight=FontWeight.Bold,fontSize=15.sp)
    }
}
@Composable private fun Spend(g:Game,label:String,price:Int,detail:String,action:()->Boolean){
    var confirm by remember(label){mutableStateOf(false)}
    val left=price-g.will.balance
    LifeButton(if(left>0)"$label · $price  (бракує $left)" else "$label · $price",Modifier.fillMaxWidth(),left<=0){confirm=true}
    if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text(label)},
        text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(detail)
            Text("Есенція волі   ${g.will.balance} → ${g.will.balance-price}",fontWeight=FontWeight.Bold)
        }},confirmButton={TextButton({confirm=false;action()},enabled=left<=0){Text("Витратити $price")}},
        dismissButton={TextButton({confirm=false}){Text("Назад")}})
}
@Composable internal fun WillPage(g:Game,back:()->Unit,ruins:(()->Unit)?=null){
    val w=g.will
    var tab by rememberSaveable{mutableIntStateOf(0)}
    val now by produceState(System.currentTimeMillis()){
        while(true){delay(1000);value=System.currentTimeMillis()}
    }
    Column(Modifier.fillMaxSize().padding(horizontal=12.dp)){
        LifeTitle("Сила волі",back)
        Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){
            listOf("Світ","Таємниці","Джерела").forEachIndexed{i,s->
                LifeOption(s,tab==i,Modifier.weight(1f)){tab=i}
            }
        }
        key(tab){
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top=10.dp,bottom=22.dp),
                verticalArrangement=Arrangement.spacedBy(10.dp)){
                Box(Modifier.fillMaxWidth().aspectRatio(2.12f).clip(RoundedCornerShape(18.dp))){
                    Image(painterResource(R.drawable.will_altar),null,Modifier.matchParentSize(),alignment=Alignment.TopCenter,contentScale=ContentScale.Crop)
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(0.45f to Color.Transparent,1f to Color(0xFF0E0820))))
                    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically){
                        Glow("Есенція волі",18,iceFlame)
                        Spacer(Modifier.weight(1f))
                        Glow(w.balance.toString(),25,Color.White)
                    }
                }
                if(w.net<0)LifeCaption("Після скасування завдань наступні ${-w.net} од. покриють уже витрачену есенцію.",Gold)
                when(tab){
                    0->{
                        val gate=g.battleWorld.rifts.find{it.vault && it.ends>now}
                        Panel{
                            Glow(VAULT,17,Gold)
                            LifeCaption("Руїни · 2 хвилі · 3 спроби за 24 год")
                            LifeCaption("Додаткова здобич · 3 уламки та по 2 матеріали кожного виду.",MintLife)
                            Spacer(Modifier.height(8.dp))
                            when{
                                gate!=null->{
                                    LifeCaption("Відкрито ще ${duration(gate.ends-now)} · спроб ${gate.attempts}/3",iceFlame)
                                    if(ruins!=null)LifeButton("До руїн ›",Modifier.fillMaxWidth(),action=ruins)
                                    else LifeCaption("Увійти можна через Локації → Руїни.")
                                }
                                w.gateDay>=g.epoch->LifeCaption("Наступне відкриття завтра.")
                                g.battleWorld.battle!=null || g.battleWorld.result!=null->LifeCaption("Спершу заверши поточний бій.")
                                else->Spend(g,"Відкрити сховище",WILL_GATE,"Портал з’явиться в Руїнах на 24 години. Повторні спроби безкоштовні."){g.summonVault()}
                            }
                        }
                        Panel{
                            Glow("Стародавні вівтарі",17)
                            LifeCaption("На один наступний бій поза тренуванням і Колізеєм.")
                            if(w.shrine!=null)LifeCaption("${w.shrine.title} · ${w.shrine.effect}",MintLife)
                            else for(s in Shrine.values()){
                                Spacer(Modifier.height(8.dp))
                                LifeCaption(s.effect,iceFlame)
                                Spend(g,s.title,WILL_ALTAR,s.effect+" на початку наступного бою."){g.lightAltar(s)}
                            }
                        }
                        EchoPanel(g)
                    }
                    1->{
                        for(land in SecretLand.values())LandPanel(g,land)
                        Panel{
                            Glow("Легендарне кування",17,Gold)
                            LifeCaption("Майстерня → Кузня · з рівня 45")
                            LifeCaption("Під час створення легендарної речі додай $WILL_FORGE есенції волі для якості 120%. Стандартний рецепт залишається доступним.")
                        }
                    }
                    else->{
                        Panel{
                            Glow("Сьогодні",17,Gold)
                            SourceLine("Щоденні квести · ${w.tasks}/5",w.tasks*5)
                            SourceLine("Ідеальний день",if(w.perfect)10 else 0)
                            LifeCaption("По 5 за вправи й англійську, ще 10 за повний день. У день відпочинку доступна англійська.")
                        }
                        Panel{
                            Glow("Цього тижня",17,Gold)
                            SourceLine("Випробування тижня",if(w.weekly)15 else 0)
                            SourceLine("Особисті цілі",w.goalPaid)
                            LifeCaption("За все випробування +15. За ціль +20, +30 або +50, разом до 50 за тиждень.")
                            LifeCaption("Один крок — 3 повторення, 10 секунд, 1 кг, 10 слів або 3 дні чи тренування. Для +30 потрібно 2 кроки, для +50 — 5. Мінімальна виплата — 20.")
                        }
                        LifeCaption("Квести зараховуються автоматично. Для цілі забери нагороду у «Цілях й майстерності». Звичайні бої й мандрівки не витрачають есенції.")
                    }
                }
            }
        }
    }
}
@Composable private fun SourceLine(title:String,n:Int){
    Row(Modifier.fillMaxWidth().padding(vertical=6.dp)){
        Text(title,Modifier.weight(1f),color=Color.White,fontSize=14.sp)
        LifeCaption("+$n",iceFlame)
    }
}
@Composable internal fun EchoPanel(g:Game){
    val t=g.will.trip
    Panel{
        Glow("Експедиція духа",17)
        if(t==null){
            var i by rememberSaveable{mutableIntStateOf(0)}
            val r=Route.values()[i]
            LifeCaption("4 години · дух мандрує окремо від фамільяра.")
            Row(Modifier.fillMaxWidth().padding(vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                Route.values().forEachIndexed{index,route->
                    LifeOption(route.title,i==index,Modifier.weight(1f)){i=index}
                }
            }
            LifeCaption("${r.material.title} ×3   ·   Есенція волі ${g.will.balance}",iceFlame)
            Spend(g,"Відправити духа",WILL_TRIP,"${r.title} · 4 год · ${r.material.title} ×3"){g.sendEcho(r)}
        }else{
            val now by produceState(System.currentTimeMillis(),t){
                while(value<t.end){delay(1000);value=System.currentTimeMillis()}
            }
            LifeCaption("${t.route.title} · ${t.route.material.title} ×3",iceFlame)
            Bar(((now-t.start).toFloat()/(t.end-t.start)).coerceIn(0f,1f))
            if(now<t.end)LifeCaption("До повернення · ${duration(t.end-now)}")
            else LifeButton("Забрати матеріали",Modifier.fillMaxWidth()){g.returnEcho()}
        }
    }
}
@Composable internal fun LandPanel(g:Game,land:SecretLand){
    val last=g.will.lands[land]
    Panel{
        Image(painterResource(if(land==SecretLand.LAKE)R.drawable.arena_grove else R.drawable.arena_vault),null,
            Modifier.fillMaxWidth().height(104.dp).clip(RoundedCornerShape(12.dp)),contentScale=ContentScale.Crop)
        Spacer(Modifier.height(7.dp))
        Glow(land.title,16,Gold)
        LifeCaption(land.region.title,iceFlame)
        if(last!=null)LifeCaption(land.story)
        LifeCaption("Щодня · ${land.material.title} ×1",MintLife)
        Spacer(Modifier.height(7.dp))
        when{
            last==null->Spend(g,"Дослідити",land.cost,"${land.title} назавжди відкриється в локації «${land.region.shortName}»."){g.scoutLand(land)}
            last<g.epoch->LifeButton("Зібрати",Modifier.fillMaxWidth()){g.gatherLand(land)}
            else->LifeCaption("Зібрано · нові матеріали завтра")
        }
    }
}

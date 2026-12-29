package com.example.sololeveling

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

internal val Familiar.art get()=when(this){
    Familiar.LUNA -> R.drawable.pet_0
    Familiar.OWL -> R.drawable.pet_3
    Familiar.FOX -> R.drawable.pet_1
    Familiar.DRAKE -> R.drawable.pet_2
}
internal val keepsakes=intArrayOf(
    R.drawable.keepsake_0,
    R.drawable.keepsake_1,
    R.drawable.keepsake_2,
    R.drawable.keepsake_3,
    R.drawable.keepsake_4,
    R.drawable.keepsake_5,
    R.drawable.keepsake_6,
    R.drawable.keepsake_7,
    R.drawable.keepsake_8,
    R.drawable.keepsake_9,
    R.drawable.keepsake_10,
    R.drawable.keepsake_11,
    R.drawable.keepsake_12,
    R.drawable.keepsake_13,
    R.drawable.keepsake_14,
    R.drawable.keepsake_15, R.drawable.guild_crest
)

@Composable
internal fun Familiars(g:Game) {
    val e=g.battleWorld.estate
    for(p in Familiar.values()){
        val owned=e.owns(p)
        val rank=e.rank(p)
        val busy=e.trip?.pet==p
        val active=e.companion==p
        Panel {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Image(painterResource(p.art),null,Modifier.size(84.dp),alpha=if(owned)1f else .43f)
                Column(Modifier.weight(1f)){
                    Glow(p.title,18,if(active)Gold else NeonSoft)
                    Text(p.kind,color=Dim,fontSize=13.sp)
                    Text(p.benefit(rank),color=Color.White,fontSize=14.sp)
                }
            }
            Spacer(Modifier.height(7.dp))
            if(!owned)Text(p.condition,color=Gold,fontSize=14.sp)
            else {
                val n=e.journeys[p.name] ?: 0
                val goal=if(rank==1)2 else 5
                Text("Зв’язок $rank / 3"+if(rank<3)"   ·   Експедиції $n / $goal" else "   ·   Найвищий рівень",
                    color=Dim,fontSize=13.sp)
                when {
                    busy->Text("В експедиції",color=Gold)
                    active->Text("Супроводжує в бою",color=Gold)
                    else->FightButton("Взяти із собою",modifier=Modifier.fillMaxWidth()){g.selectPet(p)}
                }
            }
        }
    }
}

@Composable
internal fun Journeys(g:Game){
    EchoPanel(g)
    val e=g.battleWorld.estate
    val t=e.trip
    var selected by rememberSaveable { mutableStateOf(e.chosen.name) }
    val pet=Familiar.values().find{it.name==selected && e.owns(it)} ?: Familiar.LUNA
    if(t!=null) {
        val now by produceState(System.currentTimeMillis(),t){
            while(true){value=System.currentTimeMillis();if(value>=t.end)break;kotlinx.coroutines.delay(1000)}
        }
        val left=(t.end-now).coerceAtLeast(0)
        Panel {
            Image(painterResource(t.pet.art),t.pet.title,Modifier.align(Alignment.CenterHorizontally).size(150.dp))
            Glow(t.pet.title+" · "+t.route.title)
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(progress={ (1f-left.toFloat()/(t.end-t.start)).coerceIn(0f,1f) },
                modifier=Modifier.fillMaxWidth(),color=Gold)
            Spacer(Modifier.height(10.dp))
            if(left<=0)FightButton("Забрати знахідки",modifier=Modifier.fillMaxWidth()){g.collectTrip()}
            else Text("До повернення · "+duration(left),color=Gold)
            if(e.companion==null && Familiar.values().any { e.owns(it) && it!=t.pet })
                Text("У розділі «Фамільяри» можна обрати іншого супутника.",color=Dim,fontSize=13.sp)
        }
        return
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        Familiar.values().filter { e.owns(it) }.forEach { p ->
            val shape=RoundedCornerShape(12.dp)
            Column(Modifier.weight(1f).border(1.dp,if(pet==p)Gold else Dim,shape)
                .clickable(role=Role.RadioButton){selected=p.name}.padding(5.dp),
                horizontalAlignment=Alignment.CenterHorizontally){
                Pic(p.art,54)
                Text(p.title,color=if(pet==p)Gold else Color.White,fontSize=13.sp)
            }
        }
    }
    if(pet==e.companion)Text("Поки ${pet.title} у дорозі, бонус супутника не діє в нових боях.",color=Dim,fontSize=13.sp)
    for(r in Route.values()){
        val n=r.pieces.count {it in e.relics}
        val amount=r.prize+e.rank(pet)-1
        val shards=r.hours/12+if(n==2)5 else 0
        Panel {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Pic(keepsakes[r.first+n.coerceAtMost(2)],50)
                Column(Modifier.weight(1f)){
                    Glow(r.title,17)
                    Text("${r.setTitle} · $n/3",color=Gold,fontSize=13.sp)
                }
            }
            Text("${r.material.title} ×$amount"+if(shards>0)"   ·   Уламки ×$shards" else "",color=Color.White,fontSize=14.sp)
            if(n<3)Text("Знахідка · "+keepsakeNames[r.first+n],color=NeonSoft,fontSize=13.sp)
            Spacer(Modifier.height(6.dp))
            FightButton("Відправити на ${r.hours} год",modifier=Modifier.fillMaxWidth()){g.dispatch(pet,r)}
        }
    }
}

@Composable
internal fun Gallery(g:Game){
    var personal by rememberSaveable{mutableStateOf(false)}
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
        LifeOption("Пригоди",!personal,Modifier.weight(1f)){personal=false}
        LifeOption("Особисті",personal,Modifier.weight(1f)){personal=true}
    }
    if(personal){PersonalAwards(g);return}
    val world=g.battleWorld
    val e=world.estate
    val trophies=(0..6).filter{e.hasTrophy(it,world.records)}
    val owned=e.relics+trophies
    var detail by rememberSaveable {mutableIntStateOf(-1)}
    if(detail in keepsakes.indices){
        val i=detail
        val shown=e.display==i
        GameAlertDialog(onDismissRequest={detail=-1},title={Text(keepsakeNames[i])},
            text={Column(horizontalAlignment=Alignment.CenterHorizontally,modifier=Modifier.fillMaxWidth().verticalScroll(rememberScrollState())){
                Pic(keepsakes[i],96)
                Text(if(i in owned)if(shown)"Над каміном і на терасі" else "У колекції"
                    else if(i==GUILD_CREST)"Виконай контракт гільдії рангу S" else trophyRules.getOrNull(i) ?: "Експедиція «"+Route.values().first{ i in it.pieces }.title+"»")
            }},
            confirmButton={if(i in owned)FightButton(if(shown)"Прибрати" else "Виставити в маєтку й на терасі"){
                g.exhibit(if(shown)null else i);detail=-1
            }},
            dismissButton={TextButton(onClick={detail=-1}){Text("Закрити")}})
    }
    @Composable fun shelf(indices:IntRange){
        for(row in indices.chunked(3))Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
            row.forEach { i ->
                val shape=RoundedCornerShape(10.dp)
                val color=when{e.display==i->Gold;i in owned->NeonSoft;else->Dim}
                Column(Modifier.weight(1f).background(Color(0xFF201630),shape).border(1.dp,color.copy(alpha=.68f),shape)
                    .clickable(role=Role.Button){detail=i}.padding(5.dp),horizontalAlignment=Alignment.CenterHorizontally){
                    Image(painterResource(keepsakes[i]),null,Modifier.size(68.dp),alpha=if(i in owned)1f else .28f)
                    Text(keepsakeNames[i],color=color,textAlign=TextAlign.Center,minLines=2,fontSize=12.sp,lineHeight=15.sp)
                }
            }
            repeat(3-row.size){Spacer(Modifier.weight(1f))}
        }
    }
    Glow("Трофеї   ${trophies.size}/7",18,Gold)
    shelf(0..6)
    Glow("Гільдія авантюристів",18,Gold)
    shelf(GUILD_CREST..GUILD_CREST)
    Glow("Колекції   ${e.relics.count { it in 7..15 }}/9",18,Gold)
    for(r in Route.values()){
        Text(r.setTitle+"  ·  "+r.pieces.count{it in e.relics}+"/3",color=NeonSoft)
        shelf(r.pieces)
    }
}

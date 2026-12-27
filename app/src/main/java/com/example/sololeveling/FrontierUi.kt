package com.example.sololeveling

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.*

@Composable
internal fun FrontierMap(e:Estate,level:Int,back:()->Unit,open:(Trail)->Unit) {
    Column(Modifier.fillMaxSize().background(Color(0xFF100B1D))){
        AtlasHeader("Далекі землі",level)
        IllustratedMap(painting={size->
            Image(painterResource(R.drawable.far),null,size,contentScale=ContentScale.FillBounds)
        }){
            MapPassage(true,back)
            fun available(t:Trail)=e.floor>=t.gate
            @Composable fun destination(t:Trail,x:Float,y:Float) {
                val title=when {
                    !available(t) -> t.title+" · закрито"
                    t==Trail.TOWER -> "Вежа · "+(e.floor+1)
                    else -> t.title
                }
                MapSpot(x,y,title,title,"Переглянути випробування",{open(t)},if(available(t))Gold else Dim)
            }
            destination(Trail.TOWER,.509f,.44f)
            destination(Trail.ICE,.237f,.578f)
            destination(Trail.FIRE,.766f,.674f)
        }
    }
}

@Composable
internal fun TrailPage(g:Game,trail:Trail,now:Long,back:()->Unit){
    val e=g.battleWorld.estate
    val t=e.next(trail)
    val day=java.time.Instant.ofEpochMilli(now).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()
    val left=e.remaining(day)
    val prep=riftPreparation(t.rift(now,left),g.bonuses().combat)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())){
        Row(verticalAlignment=Alignment.CenterVertically) {
            AtlasBack(back)
            Glow(trail.title,18)
        }
        Image(painterResource(trail.scene),null,Modifier.fillMaxWidth().aspectRatio(2f),contentScale=ContentScale.Crop)
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            if(e.floor<trail.gate){
                Glow("Шлях закрито",18,Gold)
                Text("Здолай поверх ${trail.gate} у Вежі випробувань. Пройдено · ${e.floor}",color=NeonSoft)
            } else {
                Panel {
                    Glow((if(trail==Trail.TOWER)"Поверх " else "Етап ")+t.step+
                        if(t.boss)" · Бос" else " · Рівень ${t.level}",18,Gold)
                    t.lineup().forEach { role ->
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                            Pic(monsterIcon(role),40)
                            Text(role.label,color=Color.White)
                        }
                    }
                    if(!prep.ready)Text("Слабке спорядження · шкода ${(prep.damageFactor*100).toInt()}%",color=Gold,fontSize=13.sp)
                    Text(if(t.boss)"Нагорода · артефакт, матеріали й 3 уламки" else "Нагорода · матеріали й 1 уламок",
                        color=NeonSoft,fontSize=14.sp)
                    Spacer(Modifier.height(9.dp))
                    FightButton(if(left>0)"Почати бій" else "Нові спроби опівночі",left>0,Modifier.fillMaxWidth()){g.startBattle("trial",t)}
                }
                Text("Спільні спроби на сьогодні · $left/$TRIAL_LIMIT",color=Dim,fontSize=13.sp)
            }
            when(trail) {
                Trail.TOWER -> {
                    Text("Кожен п’ятий поверх охороняє бос. Після поразки залишаєшся на тому ж поверсі.",color=NeonSoft,fontSize=14.sp)
                    if(e.floor<3)Text(if(e.floor==0)"Після перемоги відкриється Крижаний перевал."
                        else "Здолай третій поверх, щоб відкрити Попелясту кузню.",color=Gold,fontSize=14.sp)
                }
                else -> {
                    val p=if(trail==Trail.ICE)Familiar.FOX else Familiar.DRAKE
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        Pic(p.art,64)
                        Text(p.title+" · "+if(e.owns(p))"у маєтку" else "приєднається після першої перемоги тут",color=Gold,fontSize=14.sp)
                    }
                }
            }
        }
    }
}

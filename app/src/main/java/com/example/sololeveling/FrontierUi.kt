package com.example.sololeveling

import androidx.compose.foundation.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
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
        IllustratedMap(panorama=true,painting={size->
            Image(painterResource(R.drawable.wide_atlas1),null,size,contentScale=ContentScale.FillBounds)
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
            destination(Trail.TOWER,.509f,.58f)
            destination(Trail.ICE,.175f,.517f)
            destination(Trail.FIRE,.849f,.534f)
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
    Box(Modifier.fillMaxSize()){
        InteriorArt(trail.scene)
        SceneTitle(trail.title,back)
        Column(Modifier.align(Alignment.CenterEnd).fillMaxWidth(.45f)
            .padding(top=51.dp,end=10.dp,bottom=8.dp).folio().verticalScroll(rememberScrollState())
            .padding(9.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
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
        if(trail==Trail.TOWER)TowerSteps(t.step)
    }
}

/** Index zero stays at ground level. The extra landings preview the next challenges. */
@Composable
private fun TowerSteps(current:Int){
    val list=rememberLazyListState((current-3).coerceAtLeast(0))
    var preview by remember(current){mutableIntStateOf(current)}
    BoxWithConstraints(Modifier.fillMaxWidth(.54f).fillMaxHeight().padding(top=51.dp,start=8.dp,bottom=7.dp)){
        val rise=(maxHeight/3.55f).coerceIn(54.dp,89.dp)
        LaunchedEffect(current){
            list.animateScrollToItem((current-2).coerceAtLeast(0))
        }
        LazyColumn(Modifier.fillMaxSize(),state=list,reverseLayout=true){
            items(current+5){ index->
                val floor=index+1
                val trial=Trial(Trail.TOWER,floor)
                val left=floor%2==1
                val active=floor==current
                val clear=floor<current
                val light=when {active->Gold;clear->Color(0xff91ead2);trial.boss->Color(0xffff9f81);else->Color(0xffc5bada)}
                Box(Modifier.fillMaxWidth().height(rise)){
                    Canvas(Modifier.matchParentSize()){
                        val h=size.height/10
                        val w=size.width
                        val dir=if(left)1f else -1f
                        val start=if(left).21f else .79f
                        val stone=Brush.horizontalGradient(listOf(Color(0xff43294f),Color(0xff796087),Color(0xff32233e)))
                        for(i in 0..9){
                            val x=w*(start+dir*.058f*i)
                            val y=size.height-h*(i+1)
                            drawRect(stone,Offset(x-w*.115f,y),Size(w*.23f,h+1f))
                            drawLine(if(clear)Gold else light.copy(.65f),Offset(x-w*.115f,y),Offset(x+w*.115f,y),1.dp.toPx())
                        }
                        val x=if(left)0f else w*.57f
                        drawRect(Color(0xff301c37),Offset(x,size.height-h),Size(w*.43f,h))
                        drawLine(light,Offset(x,size.height-h),Offset(x+w*.43f,size.height-h),2.dp.toPx())
                    }
                    Row(Modifier.align(if(left)Alignment.BottomStart else Alignment.BottomEnd)
                        .padding(bottom=rise/10).folio(active)
                        .clickable {preview=floor}.heightIn(min=44.dp).padding(horizontal=8.dp),
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
                        if(active)Pic(R.drawable.face_hero,32)
                        else if(trial.boss)Pic(monsterIcon(EnemyRole.BOSS),26)
                        Column {
                            Text("Поверх $floor",color=light,fontSize=13.sp,fontWeight=FontWeight.Bold)
                            Text((if(clear)"✓ Пройдено" else if(active)"Ви тут" else "Закрито")+
                                (if(trial.boss)" · Бос" else ""),color=light,fontSize=11.sp,lineHeight=13.sp)
                        }
                    }
                }
            }
        }
    }
    if(preview!=current){
        val trial=Trial(Trail.TOWER,preview)
        InteriorSheet(trial.title,{preview=current}){
            Glow(if(preview<current)"Пройдено" else "Спершу здолай поверх ${preview-1}",17)
            trial.lineup().forEach{ role->
                Row(verticalAlignment=Alignment.CenterVertically){
                    Pic(monsterIcon(role),44)
                    Text("  ${role.label} · Рівень ${trial.level}",color=Gold)
                }
            }
        }
    }
}

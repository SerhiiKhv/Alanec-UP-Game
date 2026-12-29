package com.example.sololeveling

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ember = Color(0xFFFFB375)
private val portal = Color(0xFFDBBCFF)
private val night = Color(0xFF100B1D)
private val pale = Color(0xFFECE6FC)
internal val Region.light: Int get() = when(this) {
    Region.WOOD -> 0xffdc93ff.toInt()
    Region.CAVE -> 0xff77dfff.toInt()
    Region.MIRE -> 0xff59ffb4.toInt()
    Region.RUINS, Region.KEEP -> 0xffffc167.toInt()
}

@Composable
internal fun AtlasBack(back: () -> Unit) {
    TextButton(onClick=back) { Text("‹  До карти",color=Gold,fontWeight=FontWeight.SemiBold) }
}

@Composable
internal fun MapHeading(title:String,subtitle:String?=null) {
    val shadow=androidx.compose.ui.graphics.Shadow(Color.Black,androidx.compose.ui.geometry.Offset(0f,2f),6f)
    Column(Modifier.background(Brush.horizontalGradient(listOf(Color(0xAD160B1F),Color.Transparent)),
        RoundedCornerShape(9.dp)).padding(start=8.dp,end=20.dp,top=3.dp,bottom=3.dp)){
        Text(title,color=Gold,fontFamily=androidx.compose.ui.text.font.FontFamily.Serif,
            style=androidx.compose.ui.text.TextStyle(shadow=shadow),fontSize=19.sp,fontWeight=FontWeight.Bold)
        if(subtitle!=null)Text(subtitle,fontSize=12.sp,lineHeight=14.sp,color=Color.White,
            style=androidx.compose.ui.text.TextStyle(shadow=shadow),fontWeight=FontWeight.Bold)
    }
}

@Composable
internal fun AtlasHeader(title:String,level:Int,actions:@Composable RowScope.()->Unit={}) {
    Row(Modifier.fillMaxWidth().padding(horizontal=9.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically){
        MapHeading(title,"Бойовий рівень $level")
        Spacer(Modifier.weight(1f))
        actions()
    }
}

@Composable
internal fun MapFrame.MapPassage(returning:Boolean,onTap:()->Unit) {
    val label=if(returning)"‹ Локації" else "Далекі землі ›"
    val action=if(returning)"Повернутися до локацій" else "Перейти до Далеких земель"
    MapSpot(.5f,.96f,label,action,action,onTap,accent=Gold,compact=true)
}

@Composable
internal fun AtlasMap(g:Game, events:List<Rift>, open:(String)->Unit) {
    val pulse = rememberInfiniteTransition(label="Маяки").animateFloat(
        initialValue=.15f,targetValue=1f,animationSpec=infiniteRepeatable(tween(1100),RepeatMode.Reverse),label="Сяйво")
    Box(Modifier.fillMaxSize().background(night)) {
        var info by remember { mutableStateOf(false) }
        val air=climate(LocalWorldTime.current)
        IllustratedMap(panorama=true,painting={ size ->
            Image(painterResource(R.drawable.wide_atlas0),null,size,colorFilter=if(air.daylight)null else nightFilter,contentScale=ContentScale.FillBounds)
            WorldSky(air,Modifier.fillMaxSize())
        }) {
            air.cycle.event?.let { event ->
                MapSpot(.50f,.698f,event.title,event.effect,"Подробиці події",{ info=true },accent=Gold,compact=true)
                if(info)androidx.compose.material3.AlertDialog(onDismissRequest={info=false},
                    title={Text(event.title)},text={Text(event.effect)},confirmButton={TextButton(onClick={info=false}){Text("Закрити")}})
            }
            Region.values().forEach { zone ->
                val here=events.filter { it.region==zone }
                val hunts=here.any { it.type==RiftType.INVASION }
                val dispatch=here.any { it.incident!=null }
                val portals=here.count { it.type!=RiftType.INVASION && it.incident==null }
                val accent=if(dispatch) Gold else if(hunts) ember else if(portals>0) portal else Color(0xFFB7B0C9)
                val (x,y)=when(zone){
                    Region.WOOD -> .18f to .44f
                    Region.CAVE -> .852f to .45f
                    Region.MIRE -> .17f to .90f
                    Region.RUINS -> .847f to .895f
                    Region.KEEP -> .51f to .335f
                }
                MapSpot(x,y,zone.shortName,
                    zone.title+". Розломів — $portals"+(if(hunts)". Нашестя монстрів" else "")+(if(dispatch)". Патруль" else ""),
                    "Увійти в локацію",{ open(zone.name) },accent,here.size) {
                    if(g.will.lands.any{it.key.region==zone && it.value<g.epoch}) Beacon(R.drawable.will_flame,MintLife,pulse)
                    if(portals>0) Beacon(R.drawable.exam_gate_c,portal,pulse)
                    if(hunts) Beacon(R.drawable.face_berserk,ember,pulse)
                    if(dispatch) Beacon(R.drawable.guild_crest,Gold,pulse)
                }
            }
            MapPassage(false){open("far")}
        }
        AtlasHeader("Локації",g.combatLevel){WillCounter(g){open("will")}}
    }
}

@Composable
internal fun WorldNotes(world:BattleWorld,now:Long) {
    val hunt=world.invasion?.takeIf { it.born<=now && now<it.ends && it.attempts>0 }
    val dungeon = world.rifts.firstOrNull { it.isDepths && now in it.born until it.ends }
    WorldEntry(R.drawable.rift_crypt,Gold,"Глибини підземель",
        dungeon?.let { "До закриття · " + duration(it.ends-now) } ?: "Новий прохід щопонеділка о 00:00 UTC",
        "Руїни світанку · обери один із трьох шляхів. Між боями розгадай загадку й відвідай одну кімнату. Відступ або поразка коштує однієї спроби.",
        dungeon?.let { "Залишилося спроб · ${it.attempts}/3" })
    WorldEntry(R.drawable.guild_crest,Gold,"Патрулі гільдії",
        "Зміна варти через "+duration((world.guild.day+1)*GUILD_DAY-now),
        "Щодня загін вирушає в одну з п’яти локацій. Небезпека зростає на 5 пунктів за 12 годин. Патруль знижує її на 50, перемога в розломі чи нашесті — на 20. Контракти й нагороди чекають у столиці.",
        world.guild.patrol?.let { it.region.title+" · "+it.incident?.title })
    WorldEntry(R.drawable.exam_gate_c,portal,"Розломи",
        "Новий розлом — через ${duration(world.next-now)}",
        "Між спалахами фіолетового світла минає ${RIFT_INTERVAL/HOUR} годин. Кожен прохід лишається відкритим ${RIFT_LIFETIME/HOUR} годин.")
    WorldEntry(R.drawable.face_berserk,ember,"Нашестя монстрів",
        "Наступне нашестя — через ${duration(world.nextInvasion-now)}",
        "Раз на ${HuntRules.PERIOD/(24*HOUR)} доби сліди зграї з’являються в іншому краї. Монстри залишаються там до ${HuntRules.DURATION/HOUR} годин.",
        hunt?.let { "${it.region.title} · ще ${duration(it.ends-now)}" })
}

@Composable
private fun WorldEntry(icon:Int,accent:Color,title:String,timer:String,note:String,active:String?=null) {
    val shape=RoundedCornerShape(14.dp)
    Column(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(accent.copy(alpha=.12f),
        Color(0xFF181125))),shape).border(1.dp,accent.copy(alpha=.42f),shape).padding(12.dp),
        verticalArrangement=Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
            Pic(icon,36)
            Text(title,color=accent,fontSize=17.sp,fontWeight=FontWeight.Bold)
        }
        Text(note,color=pale,fontSize=13.sp,lineHeight=19.sp)
        if(active!=null) Text(active,color=Gold,fontSize=13.sp,fontWeight=FontWeight.SemiBold)
        Text(timer,color=Color.White,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
    }
}

@Composable
private fun Beacon(icon:Int, accent:Color, pulse:State<Float>) {
    Box(Modifier.size(47.dp),contentAlignment=Alignment.Center) {
        Box(Modifier.size(44.dp).graphicsLayer {
            alpha=pulse.value
            scaleX=.8f+.25f*pulse.value
            scaleY=scaleX
        }.background(Brush.radialGradient(listOf(accent,accent.copy(alpha=.15f))),CircleShape)
            .border(1.dp,accent,CircleShape))
        Pic(icon,32,Modifier.clip(CircleShape).background(night).border(1.dp,accent,CircleShape))
    }
}

@Composable
internal fun RegionView(g:Game, region:Region, events:List<Rift>, now:Long, back:()->Unit, depths:(Rift)->Unit) {
    Box(Modifier.fillMaxSize().background(night)) {
        Image(painterResource(region.scenery),null,Modifier.matchParentSize(),contentScale=ContentScale.Crop)
        val air=climate(now)
        WorldSky(air,Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color(0xAE0C0715),.19f to Color.Transparent,.49f to Color(0xAA0C0715),1f to night)))
        Box(Modifier.fillMaxSize().padding(horizontal=10.dp)) {
            ReadingPanes(.39f,first={
                Box(Modifier.folio()){AtlasBack(back)}
                Spacer(Modifier.height(32.dp))
                Column(Modifier.fillMaxWidth().background(Color(0xD5100B1D),RoundedCornerShape(14.dp)).padding(13.dp)) {
                    Text(region.title,color=Color(region.light),fontSize=22.sp,fontWeight=FontWeight.Bold)
                    Text(region.description,color=pale,fontSize=13.sp,lineHeight=18.sp)
                    Spacer(Modifier.height(7.dp))
                    ThreatBar("Небезпека",g.battleWorld.guild.danger(region),false)
                }
                air.cycle.event?.takeIf { it !in listOf(Omen.FAIR,Omen.CARAVAN) }?.let {
                    Text("${it.title} · ${it.effect}",color=Gold,fontSize=13.sp)
                }
                }) {
                val lands=g.will.lands.keys.filter{it.region==region}
                if (events.isEmpty() && lands.isEmpty()) Panel {
                    Text("Тут поки тихо",color=Gold,fontWeight=FontWeight.Bold)
                    Text("Коли з’явиться подія, над локацією засяє маяк.",color=pale,fontSize=13.sp)
                }
                lands.forEach{LandPanel(g,it)}
                events.sortedWith(compareBy<Rift> { it.incident==null }.thenBy { it.type!=RiftType.INVASION }.thenBy { it.ends }).forEach { r ->
                    val incident=r.incident
                    if(incident!=null) {
                        Panel {
                            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                                Pic(R.drawable.guild_crest,40)
                                Column(Modifier.weight(1f)){
                                    Text(incident.title,color=Gold,fontSize=17.sp,fontWeight=FontWeight.Bold)
                                    Text("Рівень ${r.level} · ${r.attempts}/3 спроби · "+duration(r.ends-now),color=pale,fontSize=12.sp)
                                }
                            }
                            Text(incident.story,color=Color.White,fontSize=14.sp,lineHeight=18.sp)
                            Text(incident.enemies.joinToString("  ·  "){it.label}+"  ·  +${r.danger*4/10}% HP",color=NeonSoft,fontSize=13.sp)
                            Text("${r.patrolGold} золота · ${incident.material.title} ×${r.patrolAmount} · Уламки ×${r.patrolShards}",color=Gold,fontSize=13.sp)
                            FightButton("Вийти в патруль",modifier=Modifier.fillMaxWidth(),tone=Color(0xFF634377)){g.startBattle(r.id)}
                        }
                        return@forEach
                    }
                    val hunt = r.type==RiftType.INVASION
                    val accent = if(hunt) ember else if(r.type.boss) Gold else portal
                    val shape = RoundedCornerShape(14.dp)
                    Column(Modifier.fillMaxWidth().background(Color(0xEF140D22),shape)
                        .border(1.dp,accent.copy(alpha=.7f),shape).padding(12.dp),
                        verticalArrangement=Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            if (hunt) Pic(R.drawable.face_berserk,44)
                            else Image(painterResource(if(r.isDepths) R.drawable.rift_crypt else arenaArt(r.type)),null,Modifier.size(60.dp,51.dp)
                                .clip(RoundedCornerShape(8.dp)),contentScale=ContentScale.Crop)
                            Column(Modifier.weight(1f).padding(start=9.dp)) {
                                Text(if(r.isDepths)"Глибини підземель" else if(r.vault)VAULT else if(hunt) r.type.label else "Розлом · "+r.type.label,color=accent,fontSize=17.sp,fontWeight=FontWeight.Bold)
                                Text("Рівень ${r.level} · ${r.attempts}/3 спроби · "+duration(r.ends-now),color=pale,fontSize=12.sp)
                            }
                        }
                        if(hunt) {
                            Text(region.pack.joinToString("  ·  ") { it.label },color=Color.White,fontSize=14.sp)
                            MaterialList(dropsFor(region.pack),onlyDrops=true)
                            Text("Здобич за перемогу для створення та покращення спорядження.",color=pale,fontSize=12.sp)
                        } else {
                            if(r.vault)LifeCaption("Бонус · 3 уламки й по 2 матеріали кожного виду",MintLife)
                            val prep=riftPreparation(r,g.bonuses().combat)
                            Text(if(r.isDepths)"3 маршрути · 2 бої · загадка й кімната" else "За порталом · "+riftPlace(r.type)+if(r.waves>1)" · ${r.waves} хвилі" else "",color=Color.White,fontSize=15.sp)
                            if(prep.target>0) Text(if(prep.ready) "Спорядження готове" else
                                "Підготовка ${(prep.ratio*100).toInt()}% · шкода ${(prep.damageFactor*100).toInt()}%\nПотрібні атака або мана й захист +${f1(prep.target)}",
                                color=if(prep.ready)Color(0xFF8FE8BB) else ember,fontSize=12.sp)
                        }
                        FightButton(if(r.isDepths) "Обрати маршрут" else if(hunt) "Відбити нашестя" else "Увійти в розлом",modifier=Modifier.fillMaxWidth(),
                            tone=if(hunt)Color(0xFF953D2D) else if(r.type.boss)Color(0xFF942F51) else Color(0xFF6931A9)) { if (r.isDepths) depths(r) else g.startBattle(r.id) }
                    }
                }
            }
        }
    }
}

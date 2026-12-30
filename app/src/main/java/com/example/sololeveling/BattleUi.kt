package com.example.sololeveling

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import kotlin.math.roundToInt
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay

private val Mana=Color(0xFF77A9FF)
internal fun duration(ms: Long): String {
    val minutes=((ms.coerceAtLeast(0)+59_999)/60_000)
    return "${minutes/60}г ${minutes%60}хв"
}
private fun iconFor(u:Fighter)=monsterIcon(u.role)
internal fun monsterIcon(role:EnemyRole)=when(role) {
    EnemyRole.HERO -> R.drawable.face_hero
    EnemyRole.GRUNT -> R.drawable.face_grunt
    EnemyRole.TANK -> R.drawable.face_tank
    EnemyRole.ASSASSIN -> R.drawable.face_assassin
    EnemyRole.MAGE -> R.drawable.face_mage
    EnemyRole.HEALER -> R.drawable.face_healer
    EnemyRole.BERSERK -> R.drawable.face_berserk
    EnemyRole.BOSS -> R.drawable.face_boss
    EnemyRole.FROST -> R.drawable.face_frost
    EnemyRole.EMBER -> R.drawable.face_ember
}
private fun colorFor(tier: Int)=listOf(Dim,Mana,NeonSoft,Gold,Danger)[tier.coerceIn(0,4)]
@Composable
private fun Meter(value:Int,max:Int,color:Color) {
    Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF33253D))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth((value.toFloat()/max.coerceAtLeast(1)).coerceIn(0f,1f)).background(color))
    }
}
@Composable
internal fun FightButton(label:String, enabled:Boolean=true, modifier:Modifier=Modifier, tone:Color=Color(0xFF6931A9), icon:Int?=null, click:()->Unit) {
    val touch=remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Button(onClick=click,enabled=enabled,interactionSource=touch,modifier=modifier.heightIn(min=44.dp).pressResponse(touch),
        border=gameEdge(enabled), shape=RoundedCornerShape(10.dp), contentPadding=PaddingValues(horizontal=9.dp,vertical=8.dp),
        colors=ButtonDefaults.buttonColors(containerColor=tone, contentColor=Color.White,
            disabledContainerColor=Color(0xFF30283F),disabledContentColor=Color(0xFFBDB3CA))) {
        if(icon!=null) { Pic(icon,26);Spacer(Modifier.width(5.dp)) }
        Text(label,color=if(enabled)Color.White else Color(0xFFBDB3CA),fontSize=13.sp,fontWeight=FontWeight.SemiBold)
    }
}

@Composable
internal fun LocationsHub(g: Game) {
    var page by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while(true) {
            now=System.currentTimeMillis()
            g.refreshBattles(now)
            delay(10_000)
        }
    }
    val world = g.arenaWorld
    if(world.battle!=null && !world.inCity) {
        if (world.battle.inChamber) DepthRooms(g,world.battle) else FightScreen(g,world.battle)
        return
    }
    if(world.result!=null && !world.inCity) {
        ResultScreen(g,world.result)
        return
    }
    val trail=Trail.values().find { page=="path_"+it.name }
    val back: () -> Unit = { page = when { page.startsWith("depth:") -> Region.RUINS.name; trail != null -> "far"; else -> "" } }
    androidx.activity.compose.BackHandler(enabled=page.isNotEmpty(), onBack=back)
    val events = world.events.filter { it.born <= now && it.ends > now && it.attempts > 0 }
    val dungeon = events.firstOrNull { it.isDepths && page == "depth:" + it.id }
    val place = if(page.startsWith("depth:")) Region.RUINS else Region.values().firstOrNull { it.name == page }
    DisposableEffect(g,place,dungeon!=null){
        g.audio.cellar=place==Region.CAVE || dungeon!=null
        onDispose { g.audio.cellar=false }
    }
    Box(Modifier.fillMaxSize().sceneChange(page)){
    when {
        page=="will" -> WillPage(g,back){page=Region.RUINS.name}
        page=="far" -> FrontierMap(world.estate,g.combatLevel,back) { page="path_"+it.name }
        trail!=null -> TrailPage(g,trail,now,back)
        dungeon != null -> DepthEntrance(g,dungeon,now,back) { page = Region.RUINS.name }
        place != null -> RegionView(g,place,events.filter { it.region == place },now,back) { page="depth:"+it.id }
        else -> AtlasMap(g,events) { page=it }
    }
    }
}
@Composable
internal fun CombatLevelPanel(g: Game) {
    var showStats by remember { mutableStateOf(false) }
    Panel {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Pic(R.drawable.nav_boss,42)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Glow("БОЙОВИЙ РІВЕНЬ ${g.combatLevel}",17)
                Text("${g.combatXpInLevel} / ${g.combatXpNeed} бойового XP",color=Dim,fontSize=12.sp)
                Meter(g.combatXpInLevel,g.combatXpNeed,Mana)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("SP: ${g.battleWorld.build.points(g.combatLevel)}  •  Перемог: ${g.battleWorld.records.wins}  •  Босів: ${g.battleWorld.records.bosses}",color=NeonSoft,fontSize=12.sp)
        TextButton(onClick={showStats=!showStats},contentPadding=PaddingValues(horizontal=0.dp)) {
            Text(if(showStats) "Згорнути показники  −" else "Бойові показники  +",color=NeonSoft,fontSize=13.sp)
        }
        if(showStats) {
            val hero=g.battleHero()
            Text("STR ${hero.str} · END ${hero.end} · INT ${hero.int}",color=Color.White,fontSize=12.sp)
            Text("AGI ${hero.agi} · PER ${hero.per} · LUK ${hero.luk.toInt()}",color=Color.White,fontSize=12.sp)
            Text("AGI і PER залежать від вроджених характеристик, LUK — від спорядження.",color=Dim,fontSize=11.sp)
            Text("Бойовий XP не змінює рівень розвитку, ранги чи вроджені характеристики.",color=Dim,fontSize=11.sp)
        }
    }
}
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun FightScreen(g: Game,f: Fight) {
    val skin=f.kit.battleLook(g.gear.items)
    val style=g.battleWorld.build.style(f.kit,g.armory.effects)
    val marks=remember(style,skin){style.marks(skin)}
    var selected by remember(f.rift.id) { mutableStateOf("") }
    var inspected by remember(f.rift.id) { mutableStateOf("") }
    val info=f.foes.firstOrNull { it.id==inspected && it.alive }
    var askRetreat by remember { mutableStateOf(false) }
    var openPanel by remember(f.rift.id) { mutableStateOf("") }
    val threat=f.urgent
    val target=f.foes.firstOrNull { it.id==selected && it.alive }?.id ?: threat?.id ?: f.foes.firstOrNull { it.alive }?.id.orEmpty()
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    var resumed by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(lifecycle) {
        val observer=LifecycleEventObserver { _,_ -> resumed=lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val pending = g.arenaPlayback
    val busy=pending!=null
    androidx.activity.compose.BackHandler { if(openPanel.isNotEmpty())openPanel="" else if(!busy)askRetreat=true }
    val playing=resumed && !askRetreat && info==null
    val canAct=f.heroTurn && !busy && playing
    fun dispatch(action:String) {
        if(playing) g.playTurn(f,action,target,skin)
    }
    LaunchedEffect(f.rift.id,f.sequence,f.current,playing,pending?.cue?.token) {
        if(playing && pending==null && f.status==FightStatus.ACTIVE && !f.heroTurn) {
            delay(420)
            g.playTurn(f,"enemy",target,skin)
        }
    }
    LaunchedEffect(pending?.cue?.token) {
        val cue=pending?.cue ?: return@LaunchedEffect
        if(playing){
            delay(cue.length*3/10)
            if(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && !askRetreat && inspected.isEmpty())
                g.audio.play(hitSound(cue.kind,cue.heavy))
        }
    }
    LaunchedEffect(pending?.cue?.token,playing) {
        val p=pending ?: return@LaunchedEffect
        if(playing) {
            delay(p.cue.length)
            g.finishPlayback(p)
        }
    }
    val selectedEnemy=f.foes.firstOrNull { it.id==target && it.alive }
    val closePanel = { openPanel="" }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if(maxWidth>=490.dp && maxWidth>maxHeight && maxHeight>=232.dp) {
            CinemaBattle(f,skin,marks,target,pending?.cue,playing,canAct,
                choose={ selected=it },inspect={ inspected=it },panel={ openPanel=it },
                retreat={ askRetreat=true },dispatch={ action -> if(playing) g.playTurn(f,action,target,skin) })
        } else {
            Column(Modifier.fillMaxSize().padding(horizontal=8.dp,vertical=5.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Glow(f.depths?.let { if(f.wave==1) it.path.title else it.path.gate } ?: if(f.rift.onBridge)"Перший міст" else if(f.rift.vault)VAULT else if(f.rift.colRound>0)"Колізей · ${f.rift.colRound}/3" else f.rift.incident?.title ?: f.rift.trial?.title ?: f.rift.type.label,18)
                        Text(if(f.depths!=null) "Хід героя ${f.heroTurns} · Кімната ${f.depths.step(f.wave)}/4" else "Хід героя ${f.heroTurns} · Хвиля ${f.wave}/${f.rift.waves}",color=Dim,fontSize=11.sp)
                    }
                    FightButton("Відступ",!busy,tone=Color(0xFF8D3450)) { askRetreat=true }
                }
                // Compact, independent turn strip. Only the strip scrolls horizontally.
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(Color(0xFF1B1228))
                    .border(1.dp,Color(0xFF876847),RoundedCornerShape(9.dp)).padding(4.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    Text("ХІД",color=Dim,fontSize=10.sp,fontWeight=FontWeight.Bold)
                    Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                        BattleEngine.queue(f).forEachIndexed { i,u ->
                            val shape=RoundedCornerShape(6.dp)
                            Column(Modifier.width(49.dp).clip(shape).background(if(i==0)Color(0xFF543752) else Color(0xFF262032))
                                .border(1.dp,if(i==0)Gold else Color(0xFF483653),shape).padding(vertical=2.dp,horizontal=2.dp),
                                horizontalAlignment=Alignment.CenterHorizontally) {
                                Pic(if(u.id=="hero") skin.face else iconFor(u),31)
                                Text(if(u.id=="hero")"Ви" else fighterLabel(u),color=if(i==0)Gold else Color(0xFFD5C6E5),
                                    fontSize=9.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                val sceneShape=RoundedCornerShape(12.dp)
                Box(Modifier.fillMaxWidth().weight(1f).clip(sceneShape).border(1.dp,Color(0xFFAD8A60),sceneShape)) {
                    Image(painterResource(f.arenaScene.image),null,Modifier.matchParentSize(),contentScale=ContentScale.Crop)
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color(0x310B0718),Color(0x0C0B0718),Color(0x3D0B0718)))))
                    AndroidView(factory={ BattleArenaView(it) },modifier=Modifier.matchParentSize(),update={ view ->
                        view.setAmbience(f.arenaScene.light)
                        view.shakeEnabled=android.animation.ValueAnimator.areAnimatorsEnabled()
                        view.setTargetListener { id -> if(!busy) selected=id }
                        view.setInspectListener { id -> if(!busy) inspected=id }
                        view.style(skin.role,marks)
                        view.setScene(arenaActors(f,skin),target,f.current,pending?.cue,playing)
                    })
                }
                // Persistent action dock: no vertical scrolling and no duplicate resource bars.
                val dockShape=RoundedCornerShape(11.dp)
                Column(Modifier.fillMaxWidth().clip(dockShape).background(Color(0xFF21152E))
                    .border(1.dp,Color(0xFF694A91),dockShape).padding(6.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                        if(threat!=null && !busy) {
                            val urgent=threat.charge<=1
                            val accent=if(urgent)Color(0xFFFFAF96) else Gold
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(7.dp)).background(Color(0xFF411D36))
                                .clickable(role=Role.Button,onClickLabel="Вибрати й оглянути загрозу"){selected=threat.id;inspected=threat.id}
                                .padding(horizontal=6.dp,vertical=4.dp)){
                                val turns=when(threat.charge){2->"2 ходи";1->"1 хід";else->"Зараз"}
                                Text("$turns · ${threat.castTitle}",color=accent,fontSize=12.sp,lineHeight=15.sp,fontWeight=FontWeight.Bold)
                                Text("Шкода ${f.castRange(threat).damageText()} · Щит ${threat.shield}\nСлабке місце · ${threat.weakPoint?.label}",
                                    color=Color.White,fontSize=11.sp,lineHeight=14.sp)
                            }
                        } else Column(Modifier.weight(1f)) {
                            Text(if(busy) pending?.cue?.title ?: "ДІЯ" else if(f.heroTurn) "ВАШ ХІД" else "ХІД ВОРОГА",
                                color=if(f.heroTurn)NeonSoft else Color(0xFFFFA9AE),fontSize=13.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
                            Text(selectedEnemy?.let { listOfNotNull(if(it.phase>0)it.phaseName else fighterLabel(it),
                                if(it.has(Effect.BREACH))"Пробиття · ${it.statuses.first { s->s.effect==Effect.BREACH }.turns}" else if(it.shield>0)"Щит ${it.shield}" else BattleEngine.intent(it,f),it.mark?.label).joinToString(" · ") } ?: "Немає цілі",
                                color=Color(0xFFE4D4F1),fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                        }
                        CombatMiniButton("Цілі",Modifier.widthIn(min=51.dp)) { openPanel="targets" }
                        CombatMiniButton("Журнал") { openPanel="log" }
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                        CombatActionTile(if(selectedEnemy?.finishable==true)"Добити" else if(f.basicType==DamageType.PHYSICAL)"Атака" else f.basicType.short,R.drawable.skill_w1,canAct,Modifier.weight(1f),if(selectedEnemy?.finishable==true)Color(0xFF98441B) else Color(0xFF91374D),
                            selectedEnemy?.let { f.damageRange(it,null).damageText() }) { dispatch("attack") }
                        CombatActionTile("Захист",R.drawable.skill_g1,canAct,Modifier.weight(1f),Color(0xFF315B94),
                            if(threat?.charge==1)"↓ "+f.castRange(threat,guard=true).damageText() else null) { dispatch("defend") }
                        CombatActionTile("Навички",R.drawable.skill_m3,canAct,Modifier.weight(1f),Color(0xFF6730A2)) { openPanel="skills" }
                        CombatActionTile("Предмети",R.drawable.ic_bag,canAct,Modifier.weight(1f),Color(0xFF25695E)) { openPanel="items" }
                    }
                    UltimateAction(f,selectedEnemy,!busy && playing && f.canUltimate()) { dispatch("ultimate") }
                    if(f.hero.shield>0 || f.hero.statuses.isNotEmpty()) {
                        Text((listOfNotNull(if(f.hero.shield>0)"Щит: ${f.hero.shield}" else null)+
                            f.hero.statuses.map { "${it.effect.label} ${it.turns}" }).joinToString(" · "),
                            Modifier.fillMaxWidth().clickable { openPanel="targets" },color=NeonSoft,fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if(openPanel=="skills" || openPanel=="items") {
            BattleMenu(f,openPanel=="items",target,playing && !busy,closePanel) { action ->
                closePanel()
                dispatch(action)
            }
        }
    }
    if(info!=null) EnemyDetails(f,info) { inspected="" }
    else when(openPanel) {
        "targets" -> CombatSheet("Цілі та стан","Дотик — вибрати, утримання — оглянути",closePanel) {
            Panel {
                Text("Ваш герой",color=NeonSoft,fontWeight=FontWeight.Bold)
                Text("HP ${f.hero.hp}/${f.hero.maxHp}  ·  MP ${f.hero.mp}/${f.hero.maxMp}",color=Color.White,fontSize=13.sp)
                if(f.hero.shield>0) Text("Щит: ${f.hero.shield}",color=Mana,fontSize=12.sp)
                if(f.hero.statuses.isNotEmpty()) Text(f.hero.statuses.joinToString(" · ") { "${it.effect.label} ${it.turns}" },color=NeonSoft,fontSize=12.sp)
            }
            f.foes.forEach { u ->
                val isTarget=u.id==target && u.alive
                val shape=RoundedCornerShape(10.dp)
                Row(Modifier.fillMaxWidth().clip(shape).background(if(isTarget)Color(0xFF463064) else Color(0xFF281D35))
                    .border(if(isTarget)2.dp else 1.dp,if(isTarget)Gold else Color(0xFF695478),shape)
                    .combinedClickable(enabled=u.alive && !busy,role=Role.Button,
                        onLongClickLabel="Оглянути ворога",onLongClick={ inspected=u.id },
                        onClick={ selected=u.id;openPanel="" }).padding(10.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                    Pic(iconFor(u),43)
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                        Text(fighterLabel(u)+if(isTarget)" · Ціль" else "",color=Color.White,fontWeight=FontWeight.Bold,fontSize=13.sp)
                        Text(if(u.alive)"HP ${u.hp}/${u.maxHp}" else "Переможений",color=if(u.alive)Color(0xFFFFA0A6) else Dim,fontSize=12.sp)
                        Meter(u.hp,u.maxHp,Danger)
                        if(u.alive) Text(if(u.charging)"${u.castTitle} · ходів ${u.charge} · Слабке місце · ${u.weakPoint?.label}" else BattleEngine.intent(u,f),color=Gold,fontSize=12.sp)
                        if(u.maxMp>0) Text("MP ${u.mp}/${u.maxMp}",color=Mana,fontSize=12.sp)
                        if(u.shield>0) Text("Щит: ${u.shield}",color=Mana,fontSize=12.sp)
                        if(u.alive&&u.statuses.isNotEmpty()) Text(u.statuses.joinToString(" · ") { "${it.effect.label} ${it.turns}" },color=NeonSoft,fontSize=12.sp)
                    }
                }
            }
        }
        "log" -> CombatSheet("Журнал битви","Останні дії — від найновішої",closePanel) {
            f.log.asReversed().forEach { entry ->
                Text(entry,Modifier.fillMaxWidth().background(Color(0xFF281D35),RoundedCornerShape(8.dp)).padding(10.dp),color=Color(0xFFE7DBF4),fontSize=13.sp)
            }
            if(f.log.isEmpty()) Text("Ще немає дій.",color=Dim,fontSize=13.sp)
        }
    }
    if(askRetreat) GameAlertDialog(onDismissRequest={askRetreat=false},title={Text("Відступити?")},
        text={Text(when {
            f.rift.onBridge -> "Можна змінити спорядження й повернутися до бою без штрафу."
            f.rift.colRound==3 -> "Серія обнулиться. Тінь арени зменшить атаку й магію на 5% на три бої."
            f.rift.colRound>0 -> "Доведеться почати серію спочатку."
            f.rift.type==RiftType.TRAINING -> "Тренування завершиться."
            f.rift.trial!=null -> "Спробу вже витрачено. Цей етап залишиться доступним."
            else -> "Ви втратите одну спробу."
        })},
        confirmButton={FightButton("Відступ",tone=Color(0xFF8D3450)){askRetreat=false;g.combatAction("retreat")}},
        dismissButton={FightButton("Продовжити"){askRetreat=false}})
}

@Composable
private fun CombatMiniButton(label:String,modifier:Modifier=Modifier,click:()->Unit) {
    val shape=RoundedCornerShape(7.dp)
    Box(modifier.heightIn(min=42.dp).clip(shape).background(Color(0xFF493263))
        .border(1.dp,Color(0xFF8968AD),shape).clickable(role=Role.Button,onClick=click)
        .padding(horizontal=7.dp,vertical=7.dp),contentAlignment=Alignment.Center) {
        Text(label,color=Color.White,fontSize=11.sp,fontWeight=FontWeight.SemiBold)
    }
}
@Composable
private fun CombatActionTile(label:String,icon:Int,enabled:Boolean,modifier:Modifier,tone:Color,range:String?=null,click:()->Unit) {
    val shape=RoundedCornerShape(9.dp)
    Column(modifier.heightIn(min=60.dp).clip(shape).background(if(enabled)tone else Color(0xFF332A40))
        .border(1.dp,if(enabled)Color(0xFFBB9AC9) else Color(0xFF564861),shape)
        .clickable(enabled=enabled,role=Role.Button,onClick=click).padding(horizontal=2.dp,vertical=4.dp),
        verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally) {
        if(range==null) Pic(icon,27)
        else Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(2.dp)) {
            if(range.length<=5) Pic(icon,16)
            Text(range,color=Color.White,fontSize=if(range.length>7)10.sp else 12.sp,fontWeight=FontWeight.Bold,maxLines=1)
        }
        Text(label,color=if(enabled)Color.White else Color(0xFFC2B7CF),fontSize=11.sp,fontWeight=FontWeight.Bold,maxLines=1)
    }
}
@Composable
private fun UltimateAction(f:Fight,target:Fighter?,enabled:Boolean,click:()->Unit) {
    val shape=RoundedCornerShape(8.dp)
    Box(Modifier.fillMaxWidth().heightIn(min=44.dp).clip(shape).background(Color(0xFF352942))
        .border(1.dp,if(enabled)Gold else Color(0xFF75614A),shape).clickable(enabled=enabled,role=Role.Button,onClick=click)) {
        Box(Modifier.matchParentSize()) {
            Box(Modifier.fillMaxHeight().fillMaxWidth((f.energy/100f).coerceIn(0f,1f))
                .background(if(enabled)Color(0xFF83581F) else Color(0xFF594324)))
        }
        Row(Modifier.fillMaxWidth().heightIn(min=44.dp).padding(horizontal=9.dp,vertical=4.dp),
            horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically) {
            Pic(skillIconResource(f.ultimate?.id ?: "awakening"),29)
            Column(Modifier.weight(1f)) {
                val ult=f.ultimate
                Text(ult?.name ?: "Пробудження",color=if(enabled)Color.White else Color(0xFFE8D8BF),
                    fontSize=12.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
                if(target!=null && (ult==null || ult.multiplier>0)) {
                    val range=f.damageRange(target,ult,base=AWAKENING_MULTIPLIER).damageText()
                    Text("${fighterLabel(target)} · $range",color=Color.White,fontSize=11.sp)
                }
            }
            Text("Енергія ${f.energy}%",color=if(enabled)Color.White else Gold,fontSize=12.sp,fontWeight=FontWeight.Bold)
        }
    }
}
@Composable
private fun CombatSheet(title:String,subtitle:String,onClose:()->Unit,content:@Composable ColumnScope.()->Unit) {
    GameDialog(onDismissRequest=onClose) {
        val shape=RoundedCornerShape(16.dp)
        Column(Modifier.fillMaxWidth(.96f).fillMaxHeight(.84f).clip(shape).background(Color(0xFF180F25))
            .border(1.dp,Color(0xFFB58BE4),shape).padding(12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(title,color=NeonSoft,fontSize=22.sp,fontWeight=FontWeight.Bold)
                    Text(subtitle,color=Color(0xFFD5C6E5),fontSize=12.sp)
                }
                CombatMiniButton("Закрити",click=onClose)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF5F447A)))
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp),content=content)
        }
    }
}
@Composable
internal fun ResultScreen(g: Game,r: BattleResult) {
    androidx.activity.compose.BackHandler { g.dismissBattleResult() }
    Box(Modifier.fillMaxSize().padding(10.dp).windowArrival()) {
    ReadingPanes(.53f,first={
        Panel {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(7.dp)){
                if(r.won)AwardSeal(R.drawable.gem_trophy,68.dp,effects=g.armory.effects)
                else Pic(R.drawable.gem_swords,36)
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                    Glow(if(r.won)"Перемога" else "Битву завершено",21,if(r.won)Gold else Ivory)
                    RewardValues(r.xp,r.gold,r.shards,combat=true)
                }
            }
            if(r.eventName.isNotBlank()) Text(r.eventName,color=Gold)
            r.artifact?.let { item ->
                Row(verticalAlignment=Alignment.CenterVertically) {
                    GearArt(item,Modifier.size(59.dp))
                    Column(Modifier.weight(1f).padding(start=8.dp)) {
                        Text(item.name,color=tierColors[item.tier],fontWeight=FontWeight.Bold)
                        Text("${GearInfo.tierNames[item.tier]} · ${item.quality}% · ${item.statText()}",color=Color.White,fontSize=12.sp)
                    }
                }
            }
            Text("Ходів героя: ${r.turns}",color=Dim)
            Text("Завдано ${r.dealt} · Отримано ${r.taken} шкоди",color=Dim)
            if(r.training) {
                if(!r.eventName.startsWith("Колізей"))Text("Тренування без нагород",color=Dim)
            }
            else if(r.won && r.invasion) {
                Glow("Нашестя відбито",19,Gold)
                MaterialList(r.materials,onlyDrops=true)
                Text("Здобич у розділі «Герой → Інвентар → Матеріали».",color=NeonSoft,fontSize=13.sp)
            } else if(r.won) {
                MaterialList(r.materials,onlyDrops=true)
                if(r.droppedHint>=0) Text("Знайдено новий фрагмент Кодексу!",color=Gold)
                Text("Основний XP не змінено.",color=Dim,fontSize=12.sp)
            } else Text("Залишилось спроб: ${r.attempts}. Реальний прогрес збережено.",color=Dim)
            FightButton("Повернутися",modifier=Modifier.fillMaxWidth()) { g.dismissBattleResult() }
        }
    }) {
        r.previousCombatLevel(g.combatXp)?.let { before->
            Panel {
                ChapterHeading(R.drawable.gem_swords,"Новий бойовий рівень")
                Glow("$before  →  ${g.combatLevel}",23)
            }
        }
        CombatLevelPanel(g)
    }
    }
}
@Composable
internal fun SkillsScreen(g: Game, back: () -> Unit) {
    var forms by remember { mutableStateOf(false) }
    if(forms) { FormsScreen(g) { forms=false }; return }
    val b=g.battleWorld.build
    val hero=g.battleHero()
    val graph=remember(b,hero) { atlasGraph(b,hero) }
    var selectedSkill by remember { mutableStateOf("") }
    var showDetails by remember { mutableStateOf(false) }
    var loadout by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(horizontal=10.dp,vertical=4.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            HeroBack(back)
            Box(Modifier.weight(1f)) { Glow("Навички",18) }
            TextButton(onClick={loadout=true}){
                Pic(R.drawable.gem_swords,21)
                Text("  Споряджено · ${b.equipped.size}/${SkillKind.values().sumOf { it.capacity }}",color=Ivory,fontSize=13.sp)
            }
            Text("${b.points(g.combatLevel)} SP",Modifier.folio().padding(horizontal=9.dp,vertical=5.dp),
                color=Gold,fontSize=15.sp,fontWeight=FontWeight.Bold)
        }
        SkillTree(graph,selectedSkill,Modifier.fillMaxWidth().weight(1f),g.battleWorld.activeTitle,{forms=true}) { id ->
            selectedSkill=id
            showDetails=true
        }
        if (g.battleWorld.battle != null) Text("Змінити навички можна після бою.",color=Gold,fontSize=13.sp)
        Text("✓ Споряджена   ·   + Доступна   ·   ◇ Закрита",color=Color(0xFFE0D4EE),fontSize=12.sp)
    }
    if(loadout) LandscapeDialog("Споряджені навички",{loadout=false},568.dp){
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
            SkillKind.values().forEach { kind->
                val skills=b.equipped.mapNotNull { SkillBook.byId[it] }.filter { it.kind==kind }
                val title=when(kind){
                    SkillKind.ACTIVE->"Активні"
                    SkillKind.PASSIVE->"Пасивні"
                    SkillKind.ULTIMATE->"Ультимативна"
                }
                ChapterHeading(R.drawable.gem_swords,title,"${skills.size}/${kind.capacity}")
                if(skills.isEmpty())Text("Вибери вивчену навичку в дереві.",color=Dim,fontSize=13.sp)
                skills.forEach { skill->
                    Row(Modifier.fillMaxWidth().folio().clickable {
                        selectedSkill=skill.id
                        loadout=false
                        showDetails=true
                    }.padding(7.dp),horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.CenterVertically){
                        Pic(skillIconResource(skill.id),36)
                        Text(skill.name,Modifier.weight(1f),color=Ivory,fontSize=14.sp)
                        Box(Modifier.width(74.dp)){Milestones(b.learned[skill.id] ?: 0,5,colorFor(skill.tier))}
                        Text("›",color=Gold,fontSize=18.sp)
                    }
                }
            }
        }
    }
    val s=SkillBook.byId[selectedSkill]
    if(showDetails && s!=null && b.visible(s)) {
        val level=b.learned[s.id] ?: 0
        val reason=b.requirements(s,hero)
        val equipped=s.id in b.equipped
        GameAlertDialog(onDismissRequest={showDetails=false},containerColor=Color(0xFF20132F),
            title={Glow(s.name,19,colorFor(s.tier))},
            text={
                Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Pic(skillIconResource(s.id),60)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("${s.branch.label} · ${s.kind.label}",color=Color.White,fontSize=13.sp,fontWeight=FontWeight.Bold)
                            Text("${listOf("Звичайна","Рідкісна","Епічна","Легендарна","Міфічна")[s.tier]} · ${if(level==0) "Не вивчено" else "Рівень $level/5"}",color=NeonSoft,fontSize=12.sp)
                            Spacer(Modifier.height(5.dp))
                            Milestones(level,5,colorFor(s.tier))
                        }
                    }
                    Text(s.description(level.coerceAtLeast(1)),color=Color.White,fontSize=13.sp)
                    if(level in 1..4) Text("Наступний рівень: ${s.description(level+1)}",color=Color(0xFFD7C6EA),fontSize=12.sp)
                    Text("Доступно: ${b.points(g.combatLevel)} SP",color=Gold,fontSize=13.sp)
                    Text(SkillKind.values().joinToString(" · ") { kind->
                        "${kind.label} ${b.equipped.count { SkillBook.byId[it]?.kind==kind }}/${kind.capacity}"
                    },color=NeonSoft,fontSize=12.sp)
                    if(reason!=null && level<5) Text(reason,color=Gold,fontSize=12.sp)
                    if(level<5) FightButton("${if(level==0)"Вивчити" else "Покращити"} · ${if(level==0)s.cost else s.upgradeCost(level)} SP",reason==null && g.battleWorld.battle==null,Modifier.fillMaxWidth()) { g.learnSkill(s.id) }
                    if(level>0) {
                        val cap=s.kind.capacity
                        FightButton(if(equipped)"Зняти" else "Спорядити",g.battleWorld.battle==null && equippedOrSpace(equipped,b,s.kind,cap),Modifier.fillMaxWidth(),Color(0xFF305F85)) { g.equipSkill(s.id) }
                    }
                }
            },confirmButton={FightButton("Закрити",tone=Color(0xFF483261)){showDetails=false}})
    }
}
private fun equippedOrSpace(equipped:Boolean, b:CombatBuild, kind:SkillKind, cap:Int)=equipped || b.equipped.count{SkillBook.byId[it]?.kind==kind}<cap
@Composable
private fun EnemyDetails(f:Fight,u:Fighter,close:()->Unit) {
    fun pct(v:Double)="${(v*100).roundToInt()}%"
    CombatSheet(fighterLabel(u),"Рівень ${f.rift.level} · ${BattleEngine.intent(u,f)}",close) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Pic(iconFor(u),60)
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                Text("HP ${u.hp} / ${u.maxHp}   ·   Щит ${u.shield}",fontSize=14.sp,color=Color.White)
                Meter(u.hp,u.maxHp,Danger)
                if(u.maxMp>0) Text("MP ${u.mp} / ${u.maxMp}",fontSize=13.sp,color=Mana)
            }
        }
        if(u.statuses.isNotEmpty()) Text(u.statuses.joinToString(" · ") { "${it.effect.label} (${it.turns} ход.)" },
            color=Gold,fontSize=13.sp)
        if(u.charging) {
            Text("${u.castTitle}  ·  Ходів на відповідь ${u.charge}",color=Gold,fontWeight=FontWeight.Bold)
            Text("Шкода ${f.castRange(u).damageText()} · крит ${f.castRange(u,critical=true).damageText()} · під захистом ${f.castRange(u,guard=true).damageText()}",
                color=Color.White,fontSize=14.sp)
            Text("Влуч у слабке місце (${u.weakPoint?.label}) або зламай щит через «Навички → Пробиття щита». Оглушення, замороження чи мовчання також зірвуть підготовку, якщо ворог не чинитиме опір.",
                color=NeonSoft,fontSize=13.sp)
            Text("Захищайся в останній хід. Показано поточну шкоду до поглинання щитом.",color=Dim,fontSize=12.sp)
        }
        if(u.phase>0)Text("${u.phaseName} · Слабке місце під час підготовки — ${u.weakPoint?.label}. За 65% HP отримує щит, за 30% переходить у лють.",color=Gold,fontSize=13.sp)
        if(u.has(Effect.BREACH))Text("Захист і магічний опір знижені на 40%.",color=Mana,fontSize=13.sp)
        if(u.finishable)Text("Завершальний удар · базова атака завдасть на 45% більше шкоди.",color=Gold,fontSize=13.sp)
        u.mark?.let { mark ->
            Text("Мітка · ${mark.label} · ходів цілі: ${u.markTurns}",color=Gold)
            for(t in DamageType.values())u.reaction(t)?.let { Text("${t.short} → ${it.title} +${it.bonus}%${it.detail}",color=NeonSoft,fontSize=13.sp) }
        }
        if(u.role.name in f.mastered)Text("Бестіарій · +3% шкоди цьому виду",color=Gold,fontSize=13.sp)
        Text("Опір шкоді",color=NeonSoft,fontSize=16.sp,fontWeight=FontWeight.Bold)
        Text("Плюс зменшує шкоду, мінус підсилює її.",fontSize=12.sp,color=Color(0xffdbcee9))
        DamageType.values().toList().chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                pair.forEach { type ->
                    val r=u.damageResist(type)
                    val tint=when { r>0 -> Mana; r<0 -> Color(0xffffa183); else -> Color(0xffc9bbdc) }
                    Row(Modifier.weight(1f).background(tint.copy(alpha=.10f),RoundedCornerShape(8.dp))
                        .padding(horizontal=7.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
                        Text(type.label,Modifier.weight(1f),color=Color.White,fontSize=12.sp)
                        Text((if(r>0)"+" else "")+"$r%",color=tint,fontSize=13.sp,fontWeight=FontWeight.Bold)
                    }
                }
            }
        }
        Text("Характеристики",color=NeonSoft,fontSize=16.sp,fontWeight=FontWeight.Bold)
        val stats=listOf("Броня" to u.defense.roundToInt().toString(), "Магічний захист" to u.resist.roundToInt().toString(),
            "Опір ефектам" to pct(u.resistance), "Атака" to u.atk.roundToInt().toString(),
            "Магічна сила" to u.magic.roundToInt().toString(), "Швидкість" to u.effectiveSpeed.roundToInt().toString(),
            "Ухилення" to pct(u.dodge),"Точність" to pct(u.accuracy),
            "Шанс криту" to pct(u.crit), "Критична шкода" to pct(u.critDamage))
        stats.forEach { (label,value) ->
            Row(Modifier.fillMaxWidth()) {
                Text(label,Modifier.weight(1f),color=Color(0xffdbcee9),fontSize=13.sp)
                Text(value,color=Color.White,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
            }
        }
    }
}

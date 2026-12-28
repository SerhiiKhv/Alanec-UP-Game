package com.example.sololeveling

import android.content.pm.ActivityInfo
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay

/** Only the arena owns the landscape request. Dialogs and recompositions keep the same owner. */
@Composable
internal fun FightOrientation() {
    val activity = LocalView.current.context.let { context ->
        generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }
            .filterIsInstance<android.app.Activity>().firstOrNull()
    } ?: return
    DisposableEffect(activity) {
        val previous = activity.requestedOrientation
        val window = activity.window
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val behavior = controller.systemBarsBehavior
        val bars = WindowInsetsCompat.Type.systemBars()
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(bars)
        if (!activity.isInMultiWindowMode)
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            controller.show(bars)
            controller.systemBarsBehavior = behavior
            if (activity.requestedOrientation != previous) activity.requestedOrientation = previous
        }
    }
}

private val brass = Color(0xFFE7C282)
private val ivory = Color(0xFFFFEED4)
private val ink = Color(0xDC110C1E)
private val cut = GenericShape { size, _ ->
    val d = size.width * .11f
    moveTo(d,0f)
    lineTo(size.width,0f)
    lineTo(size.width-d,size.height)
    lineTo(0f,size.height)
    close()
}
private val gem = GenericShape { s, _ ->
    moveTo(s.width/2,0f)
    lineTo(s.width,s.height/2)
    lineTo(s.width/2,s.height)
    lineTo(0f,s.height/2)
    close()
}

@Composable
private fun Inscription(label:String, size:Int, color:Color=ivory, modifier:Modifier=Modifier) {
    Text(label, modifier, color=color, fontSize=size.sp, lineHeight=(size+2).sp,
        fontFamily=FontFamily.Serif, fontWeight=FontWeight.Bold, maxLines=1, overflow=TextOverflow.Ellipsis)
}

@Composable
private fun Tool(label:String, click:()->Unit) {
    val shape=RoundedCornerShape(7.dp)
    Box(Modifier.height(44.dp).widthIn(min=44.dp).clickable(role=Role.Button,onClick=click)
        .padding(vertical=5.dp).background(ink,shape).border(1.dp,brass.copy(alpha=.7f),shape)
        .padding(horizontal=8.dp), contentAlignment=Alignment.Center) {
        Inscription(label,11)
    }
}

@Composable
private fun Portrait(id:Int, side:Dp, active:Boolean, description:String) {
    Box(Modifier.size(side).clip(gem).background(ink).border(if(active)2.dp else 1.dp,
        if(active)Color(0xFFFFD579) else Color(0xFFA48772),gem), contentAlignment=Alignment.Center) {
        Image(painterResource(id),description, Modifier.fillMaxSize(.85f),contentScale=ContentScale.Crop)
    }
}

@Composable
private fun Vital(value:Int, max:Int, tone:Color) {
    val shape=RoundedCornerShape(6.dp)
    Box(Modifier.fillMaxWidth().height(17.dp).clip(shape).background(ink)
        .border(1.dp,brass,shape),contentAlignment=Alignment.Center) {
        Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth((value/max.coerceAtLeast(1).toFloat()).coerceIn(0f,1f))
            .background(Brush.verticalGradient(listOf(tone,tone.copy(alpha=.48f)))))
        Inscription("$value / $max",11, Color.White)
    }
}

@Composable
private fun Energy(f:Fight, available:Boolean, click:()->Unit) {
    val color=if(available)Color(0xFFFFDA76) else Color(0xFFC987FF)
    Box(Modifier.size(51.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFF652899),ink)))
        .border(1.dp,brass,CircleShape).clickable(enabled=available,role=Role.Button,
            onClickLabel=f.ultimate?.name ?: "Пробудження",onClick=click), contentAlignment=Alignment.Center) {
        Canvas(Modifier.matchParentSize().padding(3.dp)) {
            drawArc(color,-90f,3.6f*f.energy,false,style=androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
        }
        Inscription(if(available)"Ульта" else "${f.energy}%",11,if(available)color else ivory)
    }
}

@Composable
private fun RowScope.Order(label:String, art:Int, enabled:Boolean, glow:Color,
                           compact:Boolean, hint:String?=null, click:()->Unit) {
    val edge=if(enabled && hint!=null)Color(0xFFFFCE68) else brass
    Column(Modifier.weight(1f).fillMaxHeight().alpha(if(enabled)1f else .56f)
        .clip(cut).background(Brush.verticalGradient(listOf(glow,ink,Color(0xFC10091B))))
        .border(if(enabled && hint!=null)2.dp else 1.dp,edge,cut)
        .clickable(enabled=enabled,role=Role.Button,onClick=click).padding(vertical=3.dp),
        horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.Center) {
        Image(painterResource(art),null,Modifier.weight(1f).fillMaxWidth(.78f),contentScale=ContentScale.Fit)
        Inscription(label,if(compact)10 else 12)
        if(hint!=null) Inscription(hint,10,Color(0xFFFFD889))
    }
}

@Composable
internal fun CinemaBattle(f:Fight, skin:SetLook, target:String, cue:BattleArenaView.Cue?,
                          playing:Boolean, canAct:Boolean, choose:(String)->Unit, inspect:(String)->Unit,
                          panel:(String)->Unit, retreat:()->Unit, dispatch:(String)->Unit) {
    val enemy=f.foes.firstOrNull { it.alive && it.id==target }
    val threat=f.urgent
    val forge=f.depths?.path==Descent.FORGE
    val stage=when {
        forge -> R.drawable.cinema_forge
        f.rift.onBridge -> R.drawable.chronicle_bridge
        f.rift.type==RiftType.TRAINING -> R.drawable.district_coliseum
        f.rift.type==RiftType.INVASION || f.rift.incident!=null -> f.rift.region.scenery
        else -> f.rift.trial?.trail?.scene ?: battleStage(f.rift.type,f.wave)
    }
    val title=f.depths?.let { if(f.wave==1) it.path.title else it.path.gate } ?:
        when {
            f.rift.onBridge -> "Перший міст"
            f.rift.vault -> VAULT
            f.rift.colRound>0 -> "Колізей · ${f.rift.colRound}/3"
            else -> f.rift.incident?.title ?: f.rift.trial?.title ?: f.rift.type.label
        }
    var shoulder by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(true) }
    var impact by remember(cue?.token) { mutableStateOf(false) }
    LaunchedEffect(cue?.token,playing) {
        if(playing && cue!=null) {
            delay((cue.length * ArenaMotion.IMPACT).toLong())
            impact=true
        }
    }
    val hp=if(impact) cue?.afterHp?.get("hero") ?: f.hero.hp else f.hero.hp
    val mp=if(impact) cue?.afterMp?.get("hero") ?: f.hero.mp else f.hero.mp
    val available=playing && cue==null && f.canUltimate()
    val turns=remember(f) { BattleEngine.queue(f) }
    val actors=remember(f,skin) { arenaActors(f,skin) }
    BoxWithConstraints(Modifier.fillMaxSize().background(ink)) {
        val compact=maxWidth<650.dp || maxHeight<315.dp
        val dock=(maxHeight*.215f).coerceIn(54.dp,81.dp)
        Image(painterResource(stage),null,Modifier.matchParentSize(),contentScale=ContentScale.Crop)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color(0xAD0D0815),.27f to Color.Transparent,.68f to Color.Transparent,1f to Color(0xE50B0614))))
        AndroidView(factory={ BattleArenaView(it) },modifier=Modifier.matchParentSize(),update={ view ->
            view.setCinema(true,shoulder)
            view.setAmbience(if(forge)0xffffa55e.toInt() else if(f.rift.type==RiftType.INVASION ||
                f.rift.incident!=null) f.rift.region.light else stageTint(f.rift.type,f.wave))
            view.shakeEnabled=android.animation.ValueAnimator.areAnimatorsEnabled()
            view.setTargetListener { if(cue==null) choose(it) }
            view.setInspectListener { if(cue==null) inspect(it) }
            view.setScene(actors,target,f.current,cue,playing)
        })
        Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal=9.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            Column(Modifier.weight(1f)) {
                Inscription(title,if(compact)13 else 16)
                Inscription((f.depths?.let { "Кімната ${it.step(f.wave)}/4" }
                    ?: "Хвиля ${f.wave}/${f.rift.waves}")+"  ·  Хід ${f.heroTurns}",10,brass)
            }
            Row(Modifier.weight(1.25f).horizontalScroll(rememberScrollState()),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                turns.forEachIndexed { i,u ->
                    Portrait(if(u.id=="hero")skin.face else monsterIcon(u.role),if(compact)32.dp else 40.dp,
                        i==0,fighterLabel(u))
                }
            }
            Tool("Цілі") { panel("targets") }
            Tool("Журнал") { panel("log") }
            Tool("Відступ") { if(cue==null)retreat() }
        }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal=8.dp,vertical=5.dp),
            verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
            Column(Modifier.weight(.415f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                if(threat!=null && cue==null) {
                    Column(Modifier.fillMaxWidth().background(ink,RoundedCornerShape(7.dp))
                        .clickable { choose(threat.id);inspect(threat.id) }.padding(4.dp)) {
                        Inscription("${threat.castTitle} · ${threat.charge} х. · ${f.castRange(threat).damageText()}",11,Color(0xFFFFAB88))
                        Inscription("Слабкість · ${threat.weakPoint?.label}   Щит ${threat.shield}",10)
                    }
                } else if(available) {
                    val ult=f.ultimate
                    val range=if(enemy!=null && (ult==null || ult.multiplier>0))
                        f.damageRange(enemy,ult,base=AWAKENING_MULTIPLIER).damageText() else ""
                    Inscription((ult?.name ?: "Пробудження")+"  "+range,11,brass)
                } else if(enemy!=null) {
                    Inscription(listOfNotNull(if(enemy.phase>0)enemy.phaseName else fighterLabel(enemy),
                        if(enemy.has(Effect.BREACH))"Пробиття" else if(enemy.shield>0)"Щит ${enemy.shield}"
                        else BattleEngine.intent(enemy,f),enemy.mark?.label).joinToString(" · "),10,ivory,
                        Modifier.background(ink,RoundedCornerShape(5.dp)).padding(horizontal=5.dp,vertical=2.dp))
                }
                if(f.hero.shield>0 || f.hero.statuses.isNotEmpty()) {
                    Inscription((listOfNotNull(if(f.hero.shield>0)"Щит ${f.hero.shield}" else null)+
                        f.hero.statuses.map { "${it.effect.label} ${it.turns}" }).joinToString(" · "),10,brass,
                        Modifier.clickable { panel("targets") })
                }
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.clickable(enabled=cue==null,role=Role.Button,onClickLabel="Змінити ракурс"){
                        shoulder=!shoulder
                    }) { Portrait(skin.face,if(compact)44.dp else 56.dp,true,"Змінити ракурс") }
                    Column(Modifier.weight(1f).clickable { panel("targets") },verticalArrangement=Arrangement.spacedBy(3.dp)) {
                        Vital(hp,f.hero.maxHp,Color(0xFFD8264B))
                        Vital(mp,f.hero.maxMp,Color(0xFF317FF2))
                    }
                    Energy(f,available) { dispatch("ultimate") }
                }
            }
            Column(Modifier.weight(.585f),horizontalAlignment=Alignment.CenterHorizontally) {
                Inscription(cue?.title ?: if(f.heroTurn)"ВАШ ХІД" else "ХІД ВОРОГА",
                    if(compact)12 else 14,if(f.heroTurn)brass else Color(0xFFFFBAB3))
                Row(Modifier.fillMaxWidth().height(dock),horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                    Order(if(enemy?.finishable==true)"Добити" else if(f.basicType==DamageType.PHYSICAL)"Атака" else f.basicType.short,
                        R.drawable.skill_w1,canAct,Color(0xE68B2731),compact,enemy?.let { f.damageRange(it,null).damageText() }) { dispatch("attack") }
                    Order("Захист",R.drawable.skill_g1,canAct,Color(0xE631538D),compact,
                        if(threat?.charge==1)"↓ "+f.castRange(threat,guard=true).damageText() else null) { dispatch("defend") }
                    Order("Навички",R.drawable.skill_m3,canAct,Color(0xDF7029A3),compact) { panel("skills") }
                    Order("Предмети",R.drawable.ic_bag,canAct,Color(0xDF245F52),compact) { panel("items") }
                }
            }
        }
    }
}

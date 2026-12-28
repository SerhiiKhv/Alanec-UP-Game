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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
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
    val w=size.width
    val h=size.height
    val d=w*.135f
    val r=h*.075f
    moveTo(d+r,0f)
    lineTo(w-r,0f)
    lineTo(w,r)
    lineTo(w-d,h-r)
    lineTo(w-d-r,h)
    lineTo(r,h)
    lineTo(0f,h-r)
    lineTo(d,r)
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
        style=TextStyle(shadow=Shadow(Color.Black,Offset(0f,2f),4f)),fontFamily=FontFamily.Serif, fontWeight=FontWeight.Bold, maxLines=1, overflow=TextOverflow.Ellipsis)
}

private val gilding=Brush.verticalGradient(listOf(Color(0xFFFFE7B5),Color(0xFFA37549),Color(0xFFFDE1A3)))

@Composable
private fun Tool(label:String, click:()->Unit) {
    val shape=RoundedCornerShape(8.dp)
    Box(Modifier.height(46.dp).widthIn(min=46.dp).clickable(role=Role.Button,onClickLabel=label,onClick=click)
        .padding(vertical=5.dp,horizontal=2.dp).background(ink,shape).border(1.dp,gilding,shape)
        .padding(horizontal=8.dp),contentAlignment=Alignment.Center) {
        if(label=="Журнал") Canvas(Modifier.size(23.dp)) {
            val w=size.width
            val h=size.height
            for(edge in listOf(.04f,.96f)){
                val path=Path().apply {
                    moveTo(w*.5f,h*.24f)
                    quadraticBezierTo(w*(edge+.5f)/2,h*.08f,w*edge,h*.18f)
                    lineTo(w*edge,h*.78f)
                    quadraticBezierTo(w*(edge+.5f)/2,h*.68f,w*.5f,h*.85f)
                    close()
                }
                drawPath(path,brass)
                drawPath(path,ink,style=Stroke(1.dp.toPx()))
                drawLine(brass,Offset(w*edge,h*.85f),Offset(w*.5f,h*.94f),1.dp.toPx())
            }
        } else Inscription("Відступ  ➜",12)
    }
}

@Composable
private fun Flourish(modifier:Modifier) {
    Canvas(modifier.height(10.dp)) {
        val y=size.height*.5f
        val x=size.width*.84f
        val r=y*.74f
        drawLine(Brush.horizontalGradient(listOf(Color.Transparent,brass)),Offset(0f,y),Offset(x-r,y),1.dp.toPx())
        val diamond=Path().apply {
            moveTo(x-r,y);lineTo(x,y-r);lineTo(x+r,y);lineTo(x,y+r);close()
        }
        drawPath(diamond,brass,style=Stroke(1.dp.toPx()))
        drawLine(brass,Offset(x+r,y),Offset(size.width,y),1.dp.toPx())
    }
}

@Composable
private fun Portrait(id:Int, side:Dp, active:Boolean, description:String) {
    Box(Modifier.size(side).clip(gem).background(ink).border(if(active)2.dp else 1.dp,
        if(active)Color(0xFFFFD579) else Color(0xFFA48772),gem), contentAlignment=Alignment.Center) {
        Image(painterResource(id),description, Modifier.fillMaxSize(.97f),contentScale=ContentScale.Crop)
    }
}

@Composable
private fun Vital(value:Int, max:Int, tone:Color) {
    val shape=GenericShape { s,_ ->
        val end=s.height*.47f
        moveTo(0f,end);lineTo(end,0f);lineTo(s.width-end,0f);lineTo(s.width,end)
        lineTo(s.width-end,s.height);lineTo(end,s.height);close()
    }
    Box(Modifier.fillMaxWidth().height(17.dp).clip(shape).background(ink)
        .border(1.dp,gilding,shape),contentAlignment=Alignment.Center) {
        Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth((value/max.coerceAtLeast(1).toFloat()).coerceIn(0f,1f))
            .background(Brush.verticalGradient(listOf(tone,tone.copy(alpha=.48f)))))
        Inscription("$value / $max",11, Color.White)
    }
}

@Composable
private fun Energy(f:Fight, energy:Int, available:Boolean, click:()->Unit) {
    val color=if(available)Color(0xFFFFDA76) else Color(0xFFC987FF)
    Box(Modifier.size(54.dp).clickable(enabled=available,role=Role.Button,
            onClickLabel=f.ultimate?.name ?: "Пробудження",onClick=click)
        .drawBehind { drawCircle(Brush.radialGradient(listOf(if(available)Color(0xFFFFA534) else Color(0xFFB754FF),Color.Transparent),radius=size.width*.75f),radius=size.width*.75f) }
        .padding(2.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFF652899),ink)))
        .border(1.5.dp,gilding,CircleShape), contentAlignment=Alignment.Center) {
        Canvas(Modifier.matchParentSize().padding(3.dp)) {
            drawArc(color,-90f,3.6f*energy,false,style=androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
        }
        Inscription(if(available)"Ульта" else "${energy}%",11,if(available)color else ivory)
    }
}

@Composable
private fun RowScope.Order(label:String, art:Int, enabled:Boolean, glow:Color,
                           compact:Boolean, hint:String?=null, click:()->Unit) {
    val lit=enabled && art==R.drawable.order_blade
    val frame=if(lit)Brush.verticalGradient(listOf(Color(0xFFFFE998),Color(0xFFFF962F),brass)) else gilding
    Box(Modifier.weight(1f).fillMaxHeight().alpha(if(enabled)1f else .64f)
        .clickable(enabled=enabled,role=Role.Button,onClick=click)
        .drawBehind {
            if(lit)drawCircle(Brush.radialGradient(listOf(Color(0x99FF9A39),Color.Transparent),
                radius=size.width*.73f),radius=size.width*.73f)
        }.clip(cut).background(Color(0xFF140E1D))
        .border(if(lit)2.dp else 1.dp,frame,cut)) {
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(glow.copy(alpha=.34f),ink))))
        Image(painterResource(art),null,Modifier.align(Alignment.TopCenter).fillMaxWidth()
            .fillMaxHeight(if(hint==null).73f else .64f).offset(x=2.dp)
            .graphicsLayer { compositingStrategy=CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(Brush.radialGradient(0f to Color.Black,.64f to Color.Black,1f to Color.Transparent,
                    radius=size.height*.60f),blendMode=BlendMode.DstIn)
            },contentScale=ContentScale.Fit)
        Canvas(Modifier.matchParentSize()) {
            val d=3.dp.toPx()
            val x=size.width*.075f
            val y=size.height-d*1.6f
            val curve=Path().apply {
                moveTo(x-d,y-d*2.8f)
                cubicTo(x-d,y+d,x+d,y-d*2,x+d,y)
                quadraticBezierTo(x+d,y+d,x+d*4,y)
            }
            drawPath(curve,brass,style=Stroke(.8.dp.toPx()))
            drawCircle(brass,d*.45f,Offset(x,y))
        }
        Column(Modifier.align(Alignment.BottomCenter).padding(bottom=3.dp,end=4.dp),
            horizontalAlignment=Alignment.CenterHorizontally) {
            Inscription(label,if(compact)10 else 13)
            if(hint!=null) Inscription(hint,if(compact)9 else 11,Color(0xFFFFD889))
        }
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
        f.rift.type==RiftType.TRAINING -> R.drawable.cinema_coliseum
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
        val dock=(maxHeight*.225f).coerceIn(55.dp,94.dp)
        Image(painterResource(stage),null,Modifier.matchParentSize(),contentScale=ContentScale.Crop)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color(0xAD0D0815),.27f to Color.Transparent,.68f to Color.Transparent,1f to Color(0xE50B0614))))
        AndroidView(factory={ BattleArenaView(it) },modifier=Modifier.matchParentSize(),update={ view ->
            view.setCinema(true)
            view.setAmbience(if(forge || f.rift.type==RiftType.TRAINING)0xffffb771.toInt() else if(f.rift.type==RiftType.INVASION ||
                f.rift.incident!=null) f.rift.region.light else stageTint(f.rift.type,f.wave))
            view.shakeEnabled=android.animation.ValueAnimator.areAnimatorsEnabled()
            view.setTargetListener { if(cue==null) choose(it) }
            view.setInspectListener { if(cue==null) inspect(it) }
            view.setScene(actors,target,f.current,cue,playing)
        })
        val plaque=RoundedCornerShape(topEnd=19.dp,bottomEnd=19.dp)
        Column(Modifier.align(Alignment.TopStart).padding(top=3.dp).widthIn(max=maxWidth*.31f)
            .background(Brush.horizontalGradient(listOf(ink,Color(0xA9191024))),plaque)
            .border(.8.dp,gilding,plaque).padding(start=10.dp,end=16.dp,top=3.dp,bottom=3.dp)) {
            Inscription(title,if(compact)13 else 16)
            Inscription((f.depths?.let { "Кімната ${it.step(f.wave)}/4" }
                ?: "Хвиля ${f.wave}/${f.rift.waves}")+"  ·  Хід ${f.heroTurns}",10,brass)
        }
        val side=if(compact)32.dp else 40.dp
        val count=if(maxWidth>=890.dp)5 else 3
        key(f.sequence) {
            Row(Modifier.align(Alignment.TopCenter).padding(top=3.dp)
                .widthIn(max=minOf(maxWidth*.365f,side*count+14.dp*(count-1)))
                .horizontalScroll(rememberScrollState()),verticalAlignment=Alignment.CenterVertically) {
                turns.forEachIndexed { i,u ->
                    if(i>0)Box(Modifier.width(14.dp),contentAlignment=Alignment.Center) { Inscription("›",16,brass) }
                    Portrait(if(u.id=="hero")skin.face else monsterIcon(u.role),side,i==0,fighterLabel(u))
                }
            }
        }
        Row(Modifier.align(Alignment.TopEnd).padding(end=6.dp)) {
            Tool("Журнал") { panel("log") }
            Tool("Відступ") { if(cue==null)retreat() }
        }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal=8.dp,vertical=5.dp),
            verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
            Column(Modifier.weight(.37f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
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
                    Box(Modifier.clickable(role=Role.Button,onClickLabel="Цілі та стан") { panel("targets") }) {
                        Portrait(skin.face,if(compact)44.dp else 60.dp,true,"Цілі та стан")
                    }
                    Column(Modifier.weight(1f).clickable { panel("targets") },verticalArrangement=Arrangement.spacedBy(3.dp)) {
                        Vital(hp,f.hero.maxHp,Color(0xFFD8264B))
                        Vital(mp,f.hero.maxMp,Color(0xFF317FF2))
                    }
                    Energy(f,if(impact && cue!=null)cue.afterEnergy else f.energy,available) { dispatch("ultimate") }
                }
            }
            if(!compact) Spacer(Modifier.weight(.09f))
            Column(Modifier.weight(.54f),horizontalAlignment=Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(.88f).padding(bottom=2.dp),verticalAlignment=Alignment.CenterVertically,
                    horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                    Flourish(Modifier.weight(1f))
                    Inscription(cue?.title ?: if(f.heroTurn)"ВАШ ХІД" else "ХІД ВОРОГА",
                        if(compact)12 else 15,if(f.heroTurn)Color(0xFFFFDB8F) else Color(0xFFFFBAB3))
                    Flourish(Modifier.weight(1f).graphicsLayer { scaleX=-1f })
                }
                Row(Modifier.fillMaxWidth().height(dock),horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                    Order(if(enemy?.finishable==true)"Добити" else if(f.basicType==DamageType.PHYSICAL)"Атака" else f.basicType.short,
                        R.drawable.order_blade,canAct,Color(0xE68B2731),compact,enemy?.let { f.damageRange(it,null).damageText() }) { dispatch("attack") }
                    Order("Захист",R.drawable.order_guard,canAct,Color(0xE631538D),compact,
                        if(threat?.charge==1)"↓ "+f.castRange(threat,guard=true).damageText() else null) { dispatch("defend") }
                    Order("Навички",R.drawable.order_spell,canAct,Color(0xDF7029A3),compact) { panel("skills") }
                    Order("Предмети",R.drawable.order_potion,canAct,Color(0xDF245F52),compact) { panel("items") }
                }
            }
        }
    }
}

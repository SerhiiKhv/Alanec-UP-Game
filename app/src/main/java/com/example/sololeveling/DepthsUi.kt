package com.example.sololeveling

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ink = Color(0xFF100A1C)
private val pearl = Color(0xFFE5DBF5)
private val frame = RoundedCornerShape(16.dp)
private val Descent.scene get() = when (this) {
    Descent.TIDE -> R.drawable.atlas_cave
    Descent.FORGE -> R.drawable.trail_fire
    Descent.VEIL -> R.drawable.rift_crypt
}
private val Descent.accent get() = when (this) {
    Descent.TIDE -> Color(0xFF88E8FF)
    Descent.FORGE -> Color(0xFFFFBA75)
    Descent.VEIL -> Color(0xFFD6A8FF)
}
private val Descent.mechanism get() = when (this) {
    Descent.TIDE -> "Порядок рун"
    Descent.FORGE -> "Терези"
    Descent.VEIL -> "Логіка"
}
private fun List<EnemyRole>.names() = joinToString(" і ") { it.label }

@Composable
private fun Inscription(line: String, color: Color = pearl) {
    Text(line,color=color,fontSize=14.sp,lineHeight=20.sp)
}

@Composable
private fun Passage(art: Int, title: String, detail: String, accent: Color, active: Boolean,
                    note: String? = null, pick: () -> Unit) {
    Box(Modifier.fillMaxWidth().clip(frame).background(ink)
        .border(if (active) 2.dp else 1.dp, if (active) accent else accent.copy(alpha=.38f),frame)
        .semantics { selected=active }.clickable(role=Role.RadioButton,onClick=pick)) {
        Image(painterResource(art),null,Modifier.matchParentSize(),contentScale=ContentScale.Crop)
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
            listOf(Color(0xF5090614), Color(0xCE100921),Color(0x70140928)))))
        Row(Modifier.fillMaxWidth().padding(15.dp),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(title,color=accent,fontWeight=FontWeight.Bold,fontSize=19.sp)
                Inscription(detail, Color.White)
                if (note != null) Inscription(note,Gold)
            }
            if (active) Pic(R.drawable.ic_check,28)
        }
    }
}

@Composable
private fun RouteStrip(step: Int) {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
        listOf("Варта","Загадка","Вибір","Фінал").forEachIndexed { i,label ->
            val tint = when {
                i+1 == step -> Gold
                i+1 < step -> Color(0xFF81E8C8)
                else -> Color(0xFFAC9BC4)
            }
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().height(3.dp).background(tint,RoundedCornerShape(2.dp)))
                Text(label,color=tint,fontSize=12.sp,modifier=Modifier.padding(top=4.dp))
            }
        }
    }
}

@Composable
internal fun DepthEntrance(g: Game,r: Rift,now: Long,back: () -> Unit,started: () -> Unit) {
    var choice by rememberSaveable(r.id,r.attempts) { mutableStateOf(Descent.TIDE.name) }
    val path = Descent.valueOf(choice)
    Box(Modifier.fillMaxSize()){
        InteriorArt(path.scene)
    Column(Modifier.fillMaxSize().padding(horizontal=14.dp),
        verticalArrangement=Arrangement.spacedBy(7.dp)) {
        Marker("‹  Руїни світанку",action=back)
        Box(Modifier.weight(1f)) {
        ReadingPanes(.4f,first={
            Column(Modifier.fillMaxWidth().background(ink.copy(.78f),frame).padding(10.dp),
                verticalArrangement=Arrangement.spacedBy(7.dp)){
            Text("Глибини підземель",color=Color.White,fontSize=25.sp,fontWeight=FontWeight.Bold)
            Inscription("Рівень ${r.level} · Спроби ${r.attempts}/3 · ${duration(r.ends-now)}",Gold)
            RouteStrip(1)
            Inscription("Обери шлях. Після першого бою відкриються зала загадок і три бічні кімнати.")
            Inscription("${path.gate} · ${path.keepers.names()}",path.accent)
            }
        }) {
            Descent.values().forEach { item ->
                Passage(item.scene,item.title,item.guard.names()+"  ·  "+item.mechanism,
                    item.accent,item==path,"За перемогу +2 · "+item.material.title) { choice=item.name }
            }
            Box(Modifier.background(ink.copy(.78f),frame).padding(7.dp)){Inscription("Здоров’я, мана й ходи спільні для обох боїв. Відступ або поразка забирає спробу.")}
            Spacer(Modifier.height(3.dp))
        }
        }
        FightButton("Почати · ${path.title}",modifier=Modifier.fillMaxWidth().padding(bottom=8.dp)) {
            g.startBattle(r.id,path=path)
            if (g.battleWorld.battle?.rift?.id == r.id) started()
        }
    }
    }
}

@Composable
internal fun DepthRooms(g: Game, f: Fight) {
    val run = f.depths ?: return
    val step = run.step(f.wave)
    var confirm by remember { mutableStateOf("") }
    BackHandler { confirm="retreat" }
    fun act(action: DepthAction) = g.exploreDepths(f,action)
    Box(Modifier.fillMaxSize().background(ink)) {
        Image(painterResource(if (step==2) run.path.scene else R.drawable.will_altar),null,
            Modifier.matchParentSize(),contentScale=ContentScale.Crop)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            listOf(Color(0xA4090713), Color(0x600D0620), ink))))
        key(step) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
                verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Text(run.path.title,color=Color.White,fontSize=18.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
                    TextButton(onClick={confirm="retreat"}) { Text("Відступ",color=Color(0xFFFFBEC5)) }
                }
                RouteStrip(step)
                Spacer(Modifier.height(50.dp))
                Column(Modifier.fillMaxWidth().background(Color(0xF0100B1F),frame)
                    .border(1.dp,run.path.accent.copy(alpha=.6f),frame).padding(14.dp),
                    verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Text(if (step==2) run.path.hall else "Роздоріжжя",color=run.path.accent,
                        fontWeight=FontWeight.Bold,fontSize=22.sp)
                    if (step==2) {
                        SealBoard(run,run.path.puzzle(f.rift),f.hero.maxHp/5,::act) { confirm="pass" }
                    } else {
                        Inscription(if (run.seal==SealState.SOLVED) "Печатку знято · Щит +${f.hero.maxHp/5}"
                            else "Обхідний хід · Без додаткового щита",Gold)
                        Inscription("HP ${f.hero.hp}/${f.hero.maxHp} · Мана ${f.hero.mp}/${f.hero.maxMp} · Енергія ${f.energy}/100")
                        Inscription("Відвідай одну кімнату перед фіналом. Далі чекають ${run.path.keepers.names()}.")
                    }
                }
                if (step==3) RoomChoice(f,::act)
            }
        }
    }
    if (confirm.isNotEmpty()) {
        val leave = confirm=="retreat"
        AlertDialog(onDismissRequest={confirm=""},containerColor=ink,
            title={ Text(if (leave) "Відступити?" else "Обійти печатку?",color=Gold) },
            text={ Inscription(if (leave) "Ти втратиш одну спробу й здобич цього походу."
                else "До кінця походу повернутися до загадки й отримати щит уже не вдасться.") },
            confirmButton={ TextButton(onClick={
                confirm=""
                if (leave) g.combatAction("retreat") else act(DepthAction.Pass)
            }) { Text(if (leave) "Відступити" else "Обійти",color=Gold) } },
            dismissButton={ TextButton(onClick={confirm=""}) { Text("Назад",color=pearl) } })
    }
}

@Composable
private fun SealBoard(run: Depths, puzzle: SealPuzzle, shield: Int, act: (DepthAction)->Unit, pass: ()->Unit) {
    var hint by rememberSaveable { mutableStateOf(false) }
    Inscription(puzzle.task,Color.White)
    puzzle.clues.forEach { Inscription("◆  $it") }
    val full = run.input.size == puzzle.answer.size
    val picks = run.input.map { puzzle.options[it] }
    Inscription(if (picks.isEmpty()) "Розв’яжи загадку й отримай щит +$shield"
        else picks.joinToString(if (puzzle.unordered) "  +  " else "  →  "),Gold)
    puzzle.options.indices.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            pair.forEach { i ->
                FightButton(puzzle.options[i],!full && i !in run.input,Modifier.weight(1f),Color(0xFF523483)) {
                    act(DepthAction.Pick(i))
                }
            }
        }
    }
    if (full) Inscription("Печатка не піддалася. Спробуй ще раз без втрати спроби.",Color(0xFFFFB09E))
    if (hint) Inscription(puzzle.hint,run.path.accent)
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        FightButton("Скинути",picks.isNotEmpty(),Modifier.weight(1f),Color(0xFF523557)) { act(DepthAction.Reset) }
        FightButton("Підказка",!hint,Modifier.weight(1f),Color(0xFF274569)) { hint=true }
    }
    TextButton(onClick=pass) { Text("Обійти без щита",color=pearl) }
}

@Composable
private fun RoomChoice(f: Fight, act: (DepthAction)->Unit) {
    var selection by rememberSaveable { mutableStateOf("") }
    val room = Chamber.values().find { it.name == selection }
    val hp = minOf(f.hero.maxHp/4,f.hero.maxHp-f.hero.hp)
    val mp = minOf(f.hero.maxMp/4,f.hero.maxMp-f.hero.mp)
    Passage(R.drawable.district_garden,Chamber.SPRING.title,"+$hp HP · +$mp мани",
        Color(0xFF8CF3CB),room==Chamber.SPRING) { selection=Chamber.SPRING.name }
    Passage(R.drawable.arena_vault,Chamber.FIRE.title,"+${minOf(40,100-f.energy)} енергії",
        Color(0xFFFFBB79),room==Chamber.FIRE) { selection=Chamber.FIRE.name }
    Passage(R.drawable.atlas_cave,Chamber.MINE.title,"+3 уламки лише за перемогу",
        Color(0xFFD8BEFF),room==Chamber.MINE) { selection=Chamber.MINE.name }
    FightButton("До фінального бою",room!=null,Modifier.fillMaxWidth()) {
        if (room!=null) act(DepthAction.Enter(room))
    }
}

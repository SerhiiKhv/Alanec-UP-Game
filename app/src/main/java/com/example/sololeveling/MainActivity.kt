package com.example.sololeveling

import android.Manifest
import androidx.compose.foundation.layout.*
import androidx.compose.ui.text.font.FontFamily
import androidx.core.view.WindowCompat
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Bg1 = Color(0xFF07030F)
val Bg2 = Color(0xFF1A0833)
val Neon = Color(0xFFAE78D5)
val NeonSoft = Color(0xFFE6D2F5)
val PanelBg = Color(0xCC12061F)
val Gold = Color(0xFFFFD68D)
val Danger = Color(0xFFFF4D6D)
val Dim = Color(0xFFC6B8D4)

class MainActivity : ComponentActivity() {
    private lateinit var game: Game
    private val notifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if(Build.VERSION.SDK_INT>=29) window.decorView.isForceDarkAllowed=false
        WindowCompat.setDecorFitsSystemWindows(window,false)
        immerse()
        val storage=ProgressFiles(applicationContext)
        if(!runCatching { storage.prepare() }.getOrDefault(false)){
            setContent { MaterialTheme { Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing)){RecoveryScreen(storage){recreate()}} } }
            return
        }
        game = Game(applicationContext)
        storage.warning?.let { game.banner=it }
        Reminders.schedule(this)
        if (Build.VERSION.SDK_INT >= 33) {
            val meta = getSharedPreferences("meta", MODE_PRIVATE)
            if (!meta.getBoolean("permAsked", false) &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                meta.edit().putBoolean("permAsked", true).apply()
                notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        setContent { App(game) }
    }

    private fun immerse() = window.hideGameBars()
    override fun onWindowFocusChanged(hasFocus:Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if(hasFocus) immerse()
    }

    override fun onResume() {
        super.onResume()
        immerse()
        if (!::game.isInitialized)return
        game.roll()
        Reminders.schedule(this)
    }
}

@Composable
fun Pic(id: Int, size: Int, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id),
        contentDescription = null,
        modifier = modifier.size(size.dp),
        contentScale = ContentScale.Fit
    )
}

fun rankIcon(rank: String): Int = when (rank) {
    "S" -> R.drawable.rank_s
    "A" -> R.drawable.rank_a
    "B" -> R.drawable.rank_b
    "C" -> R.drawable.rank_c
    "D" -> R.drawable.rank_d
    else -> R.drawable.rank_e
}

fun examGateIcon(rank: String): Int = when (rank) {
    "D" -> R.drawable.exam_gate_d
    "C" -> R.drawable.exam_gate_c
    "B" -> R.drawable.exam_gate_b
    "A" -> R.drawable.exam_gate_a
    "S" -> R.drawable.exam_gate_s
    else -> R.drawable.ic_exam
}

val bossImages = intArrayOf(R.drawable.boss_1, R.drawable.boss_2, R.drawable.boss_3, R.drawable.boss_4)

val achImages = intArrayOf(
    R.drawable.ach_awakening, R.drawable.ach_perfect_day, R.drawable.ach_iron_will,
    R.drawable.ach_month_discipline, R.drawable.ach_language_novice, R.drawable.ach_word_master,
    R.drawable.ach_kettlebell, R.drawable.ach_iron_athlete, R.drawable.ach_boss_hunter,
    R.drawable.ach_rank_d, R.drawable.ach_rank_c, R.drawable.ach_rank_b,
    R.drawable.ach_rank_a, R.drawable.ach_rank_s
)

@Composable
fun Glow(text: String, size: Int = 18, color: Color = Gold) {
    Text(
        text,
        color = color,
        fontSize = size.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Serif, style = TextStyle(shadow = Shadow(Bg1, Offset(0f,2f), 5f))
    )
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .folio()
            .padding(horizontal=12.dp,vertical=10.dp),
        content = content
    )
}

@Composable
fun Bar(p: Float) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFF2A1344))
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(p.coerceIn(0f, 1f))
                .background(Brush.horizontalGradient(listOf(Color(0xFF8756C6), Color(0xFFFFD390))))
        )
    }
}

fun tag(stat: String) = when (stat) {
    "STR" -> "СИЛА"
    "END" -> "ВИТРИВАЛІСТЬ"
    "INT" -> "ІНТЕЛЕКТ"
    else -> "ДИСЦИПЛІНА"
}

@Composable
private fun QuestAction(icon: Int, description: String, label: String?, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Box(Modifier.heightIn(min = 48.dp).clip(shape)
        .semantics { contentDescription = description }
        .clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Row(Modifier.heightIn(min = 40.dp).background(Color(0xFF301743), shape)
            .border(1.dp, Color(0xFFB89168), shape)
            .padding(horizontal = if (label == null) 13.dp else 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Pic(icon, 22)
            if (label != null) {
                Spacer(Modifier.width(5.dp))
                Text(label, color = Color(0xFFEEDAFF), fontWeight = FontWeight.Medium, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun QuestCard(q: Quest, done: Boolean, info: String, onDone: () -> Unit, onUndo: () -> Unit, battleLook: Boolean = false, onReplace: (() -> Unit)? = null, icon: Int = questIcon(q), practice: String?=null, openPractice: (() -> Unit)?=null) {
    var showTimer by rememberSaveable(q.id, q.title) { mutableStateOf(false) }
    val secs = parseSeconds(q.title)
    val head=if(practice!=null && openPractice!=null)
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(role=Role.Button,onClick=openPractice)
        else Modifier.fillMaxWidth()
    Panel {
        Row(head,verticalAlignment = Alignment.CenterVertically) {
            Pic(icon, 56, Modifier.alpha(if (done) 0.45f else 1f))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(q.title, color = if (done) Dim else Color.White, fontSize = 16.sp)
                Spacer(Modifier.height(4.dp))
                Text("${tag(q.stat)}  $info", color = Dim, fontSize = 13.sp)
                if(practice!=null && openPractice!=null) Text(practice+"  ›",Modifier.padding(top=4.dp),
                    color=MintLife,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        if (done) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                Pic(R.drawable.ic_check, 22)
                Spacer(Modifier.width(6.dp))
                Text("ВИКОНАНО", color = Gold, fontWeight = FontWeight.Bold)
                TextButton(onClick = onUndo) {
                    Pic(R.drawable.ic_undo, 16)
                    Spacer(Modifier.width(4.dp))
                    Text("СКАСУВАТИ", color = if (battleLook) NeonSoft else Dim, fontSize = 12.sp)
                }
            }
        } else {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                // Keep the touch targets in one row, even on timed tasks or with a larger font.
                val width = maxWidth.value / LocalDensity.current.fontScale.coerceAtLeast(1f)
                val showReplaceLabel = width >= (if (secs == null) 260f else 348f)
                val showTimerLabel = width >= (if (onReplace == null) 224f else 290f)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (secs != null) {
                        if (showTimerLabel) {
                            if (battleLook) {
                                Button(onClick = { showTimer = true }, modifier = Modifier.width(80.dp),
                                    contentPadding = PaddingValues(4.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF345E98), contentColor = Color.White)
                                ) { Text("Таймер", fontSize = 12.sp) }
                            } else {
                                SmallBtn("Таймер", Modifier.width(76.dp)) { showTimer = true }
                            }
                        } else {
                            QuestAction(R.drawable.ic_quest_timer, "Таймер", null) { showTimer = true }
                        }
                    }
                    if (onReplace != null) {
                        QuestAction(R.drawable.ic_replace_quest, "Замінити квест",
                            if (showReplaceLabel) "Замінити" else null, onReplace)
                    }
                    Button(onClick = onDone,
                        contentPadding = if (width < 260f) PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            else ButtonDefaults.ContentPadding,
                        colors = if (battleLook) ButtonDefaults.buttonColors(containerColor = Color(0xFF6931A9), contentColor = Color.White)
                            else ButtonDefaults.buttonColors(containerColor = Neon, contentColor = Color(0xFF160523))
                    ) {
                        Text("ВИКОНАНО", fontWeight = FontWeight.SemiBold,
                            fontSize = if (width < 210f) 12.sp else 14.sp)
                    }
                }
            }
        }
        if (showTimer && secs != null) {
            TimerDialog(q.title, secs) { showTimer = false }
        }
    }
}

@Composable
fun StatRow(name: String, count: Int, icon: Int) {
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Pic(icon, 30)
        Spacer(Modifier.width(10.dp))
        Text(name, color = NeonSoft, modifier = Modifier.weight(1f))
        Text("${10 + count / 5}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
    Spacer(Modifier.height(4.dp))
    Bar((count % 5) / 5f)
    Text("${count % 5} / 5 до наступного пункту", color = Dim, fontSize = 11.sp)
}

@Composable
fun QuestScreen(g: Game) {
    var weekly by rememberSaveable { mutableStateOf(false) }
    var showTimer by rememberSaveable { mutableStateOf(false) }
    val dailyScroll = rememberScrollState()
    val weeklyScroll = rememberScrollState()
    var mode by rememberSaveable(g.day) { mutableStateOf("") }
    if(mode=="will"){WillPage(g,{mode=""});return}
    if(mode=="goals"){PersonalPage(g){mode=""};return}
    if(mode.isNotEmpty()){
        androidx.compose.runtime.key(g.day,mode) {
            if(mode=="train" || allEx[mode]?.physical==true) TrainingPage(g,mode){mode=""}
            else StudyPage(g,mode){mode=""}
        }
        return
    }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.weight(1f).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Щоденні", "Тижневі").forEachIndexed { index, label ->
                    val selected = weekly == (index == 1)
                    val shape = RoundedCornerShape(10.dp)
                    Box(
                        Modifier.weight(1f).heightIn(min = 46.dp).clip(shape)
                            .background(if (selected) Color(0xFF54316B) else Color(0xFF21152F))
                            .border(1.dp, if (selected) Gold else Color(0xFF786452), shape)
                            .selectable(selected = selected, role = Role.Tab) { weekly = index == 1 }
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = Color.White, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, fontSize = 13.sp)
                    }
                }
            }
            SmallBtn("Таймер", Modifier.width(76.dp).heightIn(min = 46.dp)) { showTimer = true }
        }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            if (weekly) BossScreen(g, weeklyScroll) else DailyQuests(g, dailyScroll){mode=it}
        }
    }
    if (showTimer) TimerDialog("Відпочинок або власна вправа", 60) { showTimer = false }
}

@Composable
private fun DailyQuests(g: Game, scroll: ScrollState, open:(String)->Unit) {
    val qs = g.quests()
    var replaceId by rememberSaveable { mutableStateOf<String?>(null) }
    Column(
        Modifier.fillMaxSize().padding(horizontal=9.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        ReadingPanes(.39f,scroll,first={
        Glow("Сьогодні",19)
        val completed = qs.count { it.id in g.done }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Виконано $completed із ${qs.size}", Modifier.weight(1f), color = NeonSoft, fontWeight = FontWeight.Bold)
            Pic(R.drawable.ic_streak, 22)
            Text(" Серія ${g.streak} дн.", color = Gold, fontSize = 13.sp)
        }
        Bar(completed.toFloat() / qs.size.coerceAtLeast(1))
        LifeShortcuts(g,open)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
            LifeOption("Цілі й майстерність ›",false,Modifier.weight(1f)){open("goals")}
            WillCounter(g){open("will")}
        }
        if(g.resting) Text("День відпочинку · серія збережена. Англійська за бажанням.",color=MintLife,fontSize=13.sp)
        if (g.penalty && !g.resting) {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pic(R.drawable.ic_warning, 32)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Glow("ШТРАФНА ЗОНА", 16, Danger)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Попередній день не виконано повністю. Додано штрафний квест.",
                            color = Color.White
                        )
                    }
                }
            }
        }
        ExamSection(g)
        }) {
            DailyBoard(g,qs,open){replaceId=it}
        }
    }
    val requested = replaceId?.let { id -> qs.firstOrNull { it.id == id } }
    if (requested != null) {
        val alternatives = g.questAlternatives(requested.id)
        GameAlertDialog(
            onDismissRequest = { replaceId = null },
            containerColor = Bg2,
            title = { Glow("ЗАМІНИТИ КВЕСТ", 18) },
            text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tag(requested.stat) + " · ${g.previewXp(requested)} XP", color = NeonSoft, fontWeight = FontWeight.Bold)
                    Text("Оберіть доступну альтернативу. Нагорода та характеристика залишаються такими самими.", color = Dim, fontSize = 12.sp)
                    if (alternatives.isEmpty()) Text("Немає доступних альтернатив цієї категорії.", color = Color.White)
                    alternatives.forEach { alt ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF2B1C3E)).border(1.dp, Color(0xFF675084), RoundedCornerShape(9.dp))
                            .clickable {
                                if (g.replaceQuest(requested.id, alt.id)) replaceId = null
                                else { replaceId = null; g.banner = "Квест уже змінився. Перевірте список завдань." }
                            }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Pic(questIcon(alt), 38)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(alt.title, color = Color.White, fontSize = 14.sp)
                                if (alt.stat != "INT") Text(
                                    allEx.getValue(alt.id).equipment.label,
                                    color = if (alt.id in equipmentExercises) Dim else Color(0xFF81DDB0), fontSize = 11.sp
                                )
                            }
                            Text("›", color = NeonSoft, fontSize = 24.sp)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { replaceId = null }) { Text("Скасувати", color = Gold) } }
        )
    }
}

@Composable
private fun CompactQuestRow(q:Quest,icon:Int,done:Boolean,accent:Color,details:()->Unit,
                            toggle:()->Unit,extra:@Composable RowScope.()->Unit){
    Row(Modifier.fillMaxWidth().folio().heightIn(min=49.dp),
        verticalAlignment=Alignment.CenterVertically){
        Row(Modifier.weight(1f).heightIn(min=48.dp)
            .clickable(role=Role.Button,onClickLabel="Завдання й нагороди"){details()}
            .padding(horizontal=6.dp,vertical=3.dp),verticalAlignment=Alignment.CenterVertically){
            Pic(icon,34,Modifier.alpha(if(done).55f else 1f))
            Text(q.title,Modifier.weight(1f).padding(horizontal=6.dp),
                fontSize=13.sp,lineHeight=16.sp,color=if(done)MintLife else Color.White,
                maxLines=2,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Text("›",color=accent,fontSize=19.sp)
        }
        extra()
        val action=if(done)"Скасувати виконання" else "Позначити виконаним"
        Box(Modifier.size(48.dp).semantics{contentDescription=action+" · "+q.title}
            .clickable(role=Role.Button,onClickLabel=action){toggle()}.padding(6.dp)
            .background(if(done)Color(0xff154338) else Color(0xff522876),RoundedCornerShape(9.dp))
            .border(1.dp,if(done)MintLife else NeonSoft,RoundedCornerShape(9.dp)),contentAlignment=Alignment.Center){
            if(done)Pic(R.drawable.ic_undo,20)
            else Text("✓",fontWeight=FontWeight.Bold,color=Color.White,fontSize=20.sp)
        }
    }
}

@Composable
private fun QuestDetails(title:String,close:()->Unit,content:@Composable ()->Unit){
    GameDialog(onDismissRequest=close){
        Column(Modifier.padding(12.dp)
            .widthIn(max=510.dp).fillMaxWidth().folio().verticalScroll(rememberScrollState())){
            Row(Modifier.fillMaxWidth().padding(start=12.dp),verticalAlignment=Alignment.CenterVertically){
                Box(Modifier.weight(1f)){Glow(title,16)}
                TextButton(onClick=close){Text("Закрити  ×",color=Gold)}
            }
            content()
        }
    }
}

@Composable
private fun DailyBoard(g:Game,qs:List<Quest>,open:(String)->Unit,replace:(String)->Unit){
    var detail by rememberSaveable(g.day){mutableStateOf<String?>(null)}
    val extra=g.customQuests()
    @Composable fun group(title:String,tasks:List<Quest>,accent:Color,custom:Boolean=false){
        if(tasks.isEmpty())return
        Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(3.dp)){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
                Text(title,color=accent,fontSize=13.sp,lineHeight=16.sp,fontWeight=FontWeight.Bold)
                Box(Modifier.weight(1f).height(1.dp).background(accent.copy(.32f)))
                Text("${tasks.count{it.id in g.done}} / ${tasks.size}",color=accent,fontSize=12.sp,lineHeight=16.sp)
            }
            tasks.forEach { q->
                val done=q.id in g.done
                val practice=if(!done && !custom)practiceLabel(g,q.id) else null
                fun toggle(){
                    if(custom){if(done)g.undoCustom(q) else g.completeCustom(q)}
                    else if(done)g.undo(q) else g.complete(q)
                }
                CompactQuestRow(q,questIcon(q),done,accent,{detail=q.id},{toggle()}){
                    if(practice!=null)Box(Modifier.widthIn(min=52.dp,max=92.dp).heightIn(min=46.dp)
                        .semantics{contentDescription=practice}
                        .clickable(role=Role.Button,onClickLabel="Відкрити заняття"){open(q.id)}.padding(4.dp),
                        contentAlignment=Alignment.Center){
                        Text(practice.replace(" · ","\n"),color=accent,fontSize=11.sp,lineHeight=13.sp,
                            textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
                if(detail==q.id)QuestDetails(title,{detail=null}){
                    val reward=if(custom){
                        val xp=g.previewCustomXp(q)
                        if(xp>0)"+$xp XP" else "Без нагороди"
                    } else "+${g.previewXp(q)} XP · +${g.previewGold(q)} золота"+if(q.id in allEx)" · +5 волі" else ""
                    QuestCard(q,done,reward,{detail=null;toggle()},{detail=null;toggle()},
                        onReplace=if(!custom && q.id in allEx && !done) ({detail=null;replace(q.id)}) else null,
                        practice=practice,openPractice={detail=null;open(q.id)})
                }
            }
        }
    }
    group("Тренування",qs.filter{allEx[it.id]?.physical==true},NeonSoft)
    group("Англійська",qs.filter{allEx[it.id]?.physical==false},Color(0xff87e6ef))
    group("Штрафна зона",qs.filter{it.id !in allEx},Gold)
    group("Мої квести",extra,MintLife,true)
}

@Composable
private fun BossScreen(g: Game, scroll: ScrollState) {
    val b=g.boss()
    val tasks=g.bossTasks()
    val completed=tasks.count{it.id in g.bossDone}
    val won=completed==tasks.size
    var detail by rememberSaveable(g.week){mutableStateOf<String?>(null)}
    var timer by rememberSaveable(g.week){mutableStateOf<String?>(null)}
    Box(Modifier.fillMaxSize().padding(horizontal=9.dp)){
        ReadingPanes(.39f,scroll,first={
            Glow(if(won)"Боса переможено" else "Тижневий бос",19)
            Column(Modifier.fillMaxWidth().folio().padding(10.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    Image(painterResource(bossImages[g.bossIndex()%bossImages.size]),null,
                        Modifier.size(81.dp),contentScale=ContentScale.Fit)
                    Column(Modifier.weight(1f)){
                        Glow(b.name,16,Gold)
                        Text(b.desc,color=NeonSoft,fontSize=13.sp,lineHeight=16.sp)
                    }
                }
                Bar(completed.toFloat()/tasks.size.coerceAtLeast(1))
                Text(if(won)"Нагороду отримано" else "За всі завдання",fontSize=13.sp,
                    fontWeight=FontWeight.Bold,color=if(won)MintLife else Gold)
                Text("+150 XP розвитку  ·  +150 золота  ·  +15 волі",color=Color.White,fontSize=13.sp,lineHeight=17.sp)
            }
            Text("Кожне завдання дає 1 із 5 балів до наступного пункту характеристики.",
                color=Dim,fontSize=12.sp,lineHeight=16.sp)
        }){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Text("Випробування тижня",color=NeonSoft,fontSize=14.sp,fontWeight=FontWeight.Bold)
                Spacer(Modifier.weight(1f).height(1.dp).background(NeonSoft.copy(.32f)))
                Text("$completed / ${tasks.size}",color=if(won)MintLife else Gold,fontWeight=FontWeight.Bold)
            }
            tasks.forEachIndexed{ index,q->
                val done=q.id in g.bossDone
                val icon=weeklyQuestIcon(q,g.bossIndex(),index)
                val seconds=parseSeconds(q.title)
                fun toggle(){if(done)g.undoBoss(q) else g.completeBoss(q)}
                CompactQuestRow(q,icon,done,Gold,{detail=q.id},{toggle()}){
                    if(!done && seconds!=null)QuestAction(R.drawable.ic_quest_timer,"Таймер",null){timer=q.id}
                }
                if(!done && seconds!=null && timer==q.id)TimerDialog(q.title,seconds){timer=null}
                if(detail==q.id)QuestDetails(b.name,{detail=null}){
                    QuestCard(q,done,"+${g.previewXp(q,true)} XP · +${g.previewGold(q,true)} золота",
                        {detail=null;toggle()},{detail=null;toggle()},battleLook=true,icon=icon)
                }
            }
        }
    }
}

@Composable
fun AchScreen(g: Game) {
    val entries=g.achievements()
    val earned=entries.count { it.third }
    Column(Modifier.fillMaxSize().padding(10.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Glow("Досягнення",21)
            Spacer(Modifier.weight(1f))
            Text("$earned / ${entries.size}",color=Gold,fontWeight=FontWeight.Bold)
        }
        Bar(earned.toFloat()/entries.size.coerceAtLeast(1))
        BoxWithConstraints(Modifier.weight(1f)) {
            val cols=if(maxWidth>=520.dp)2 else 1
            Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                entries.chunked(cols).forEachIndexed { row,cards ->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                        cards.forEachIndexed { column,(name,desc,ok) ->
                            val i=row*cols+column
                            Row(Modifier.weight(1f).folio(ok).padding(10.dp),verticalAlignment=Alignment.CenterVertically) {
                                Pic(if(ok && i<achImages.size)achImages[i] else R.drawable.ach_locked,48)
                                Column(Modifier.weight(1f).padding(start=9.dp)) {
                                    Text(name,color=if(ok)Gold else NeonSoft,fontWeight=FontWeight.Bold,fontFamily=FontFamily.Serif)
                                    Text(desc,color=Dim,fontSize=13.sp,lineHeight=17.sp)
                                }
                            }
                        }
                        if(cards.size<cols) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun App(g: Game) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var report by rememberSaveable { mutableStateOf(false) }
    val autoReport=g.reportPending && g.lastReport!=null
    val overlay=settings || report || autoReport
    val world = g.arenaWorld
    val inArena = world.battle?.let { fight ->
        (tab == 2 && !world.inCity && !fight.inChamber) || (tab == 3 && world.inCity)
    } == true
    val cityPage = rememberSaveable(tab) { mutableStateOf("") }
    val items = listOf(
        "Герой" to R.drawable.nav_hero,
        "Квести" to R.drawable.nav_quests,
        "Локації" to R.drawable.ic_atlas,
        "Місто" to R.drawable.ic_shop,
        "Ачівки" to R.drawable.nav_achievements
    )
    MaterialTheme(colorScheme = darkColorScheme(primary = NeonSoft, background = Bg1, surface = Bg2,
        onPrimary=Bg1,secondary=Gold,outline=Color(0xFFAE906C))) {
        val showNav=!inArena && (tab!=3 || cityPage.value!="chronicle" || world.inCity)
        Box(Modifier.fillMaxSize().background(Bg1)) {
            if(showNav) {
                Image(painterResource(R.drawable.wide_terrace1),null,Modifier.matchParentSize(),contentScale=ContentScale.Crop)
                Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(
                    Color(0xF410091B), Color(0xD51D1229),Color(0xF40D0819)))))
            }
            // Transient navigation bars overlay the artwork. Only physical cutouts
            // and an active text editor should change the content bounds.
            val edges=when{
                inArena -> Modifier
                overlay -> Modifier.windowInsetsPadding(WindowInsets.displayCutout)
                else -> Modifier.windowInsetsPadding(WindowInsets.displayCutout).imePadding()
            }
            BoxWithConstraints(Modifier.fillMaxSize().then(edges).then(if(overlay)Modifier.clearAndSetSemantics{} else Modifier)) {
                val rail=showNav && !(tab==0 && maxWidth>maxHeight && maxWidth>=436.dp)
                Row(Modifier.fillMaxSize()) {
                    if(rail) RealmRail(items,tab){tab=it}
                    Box(Modifier.weight(1f).fillMaxHeight().then(if(rail)Modifier.padding(end=10.dp) else Modifier)) {
                        WorldClock { when(tab) {
                            0 -> HeroScreen(g,{tab=1},{settings=true},{report=true}) { tab=it }
                            1 -> QuestScreen(g)
                            2 -> LocationsHub(g)
                            3 -> CityScreen(g,cityPage)
                            else -> AchScreen(g)
                        } }
                    }
                }
            }
            if(settings) SettingsDialog(g){settings=false}
            else if(report || autoReport)ReportDialog(g){
                report=false
                if(autoReport){
                    g.reportPending=false
                    g.save()
                }
            }
        }
        val b = g.banner
        if (b != null) {
            GameAlertDialog(
                onDismissRequest = { g.dismissBanner() },
                containerColor = Bg2,
                title = { Glow("[ СИСТЕМА ]", 20) },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState()),horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painter = painterResource(
                                when (g.examBannerResult) {
                                    ExamResult.PASSED -> R.drawable.exam_pass
                                    ExamResult.FAILED -> R.drawable.exam_fail
                                    null -> R.drawable.fx_levelup
                                }
                            ),
                            contentDescription = null,
                            modifier = Modifier.fillMaxWidth().height(110.dp),
                            contentScale = ContentScale.Fit
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(b, color = Color.White)
                    }
                },
                confirmButton = {
                    TextButton(onClick = { g.dismissBanner() }) { Text("ОК", color = Gold) }
                }
            )
        }
    }
}

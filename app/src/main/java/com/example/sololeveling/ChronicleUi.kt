package com.example.sololeveling

import android.graphics.BitmapFactory
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

private val paper = Color(0xFFFFF1D8)
private val ink = Color(0xFF150E23)
private val binding = RoundedCornerShape(15.dp)

@Composable
internal fun ChronicleEntry(c: Chronicle, testing: Boolean, open: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp).clip(binding)
        .border(1.dp, Color(0xFF896B58), binding).clickable(role = Role.Button, onClick = open)) {
        Image(painterResource(R.drawable.chronicle_bridge), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(ink, ink.copy(.84f), ink.copy(.1f))))
            .padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Хроніки героя", color = paper, fontFamily = FontFamily.Serif, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                LifeCaption("Два береги  ·  " + when {
                    testing -> "Тестове проходження"
                    c.finished -> "Журнал"
                    c == Chronicle() -> "Почати главу 1"
                    else -> "Продовжити"
                }, Gold)
            }
            Text("›", color = paper, fontSize = 28.sp)
        }
    }
}

private val brass = Color(0xFFE9C58B)
private val night = Color(0xFF110D1C)
private val mist = Color(0xFFDCD8ED)

@Composable
private fun FrameImage(shot: Shot, mod: Modifier, fit: Boolean = false) {
    val resources = LocalContext.current.resources
    // Decode only the current illustration off the UI thread. Crossfade keeps the outgoing shot briefly.
    val bitmap by produceState<ImageBitmap?>(null, shot, resources) {
        value = withContext(Dispatchers.Default) {
            BitmapFactory.decodeResource(resources, shot.art)?.asImageBitmap()
        }
    }
    Crossfade(bitmap, mod, animationSpec = tween(240), label = "Перехід між кадрами") { image ->
        if (image != null) Image(image, null, Modifier.fillMaxSize(),
            contentScale = if (fit) ContentScale.Fit else ContentScale.Crop,
            alignment = if (fit) Alignment.Center else BiasAlignment(0f,-.48f))
    }
}

@Composable
private fun SceneRail(scene: Int) {
    Canvas(Modifier.fillMaxWidth().height(14.dp)) {
        val step = (size.width-14.dp.toPx())/4
        val muted = Color(0xff62566D)
        for (i in 0..4) {
            val center = Offset(7.dp.toPx()+i*step,size.height/2)
            val tint = if (i <= scene) brass else muted
            if (i != 4) drawLine(if (i < scene) brass else muted,
                center+Offset(8.dp.toPx(),0f),center+Offset(step-8.dp.toPx(),0f),1.dp.toPx())
            withTransform({ rotate(45f,center) }) {
                val r = 3.dp.toPx()
                drawRect(tint,center-Offset(r,r),androidx.compose.ui.geometry.Size(2*r,2*r))
                if (i == scene) drawRect(tint,center-Offset(1.7f*r,1.7f*r),
                    androidx.compose.ui.geometry.Size(3.4f*r,3.4f*r),style=Stroke(1.dp.toPx()))
            }
        }
    }
}

@Composable
private fun StoryButton(label: String, index: Int = 0, enabled: Boolean = true,
                        portrait: Shot? = null, onClick: () -> Unit) {
    val tone = if (!enabled) mist else if (index == 2) Color(0xFF9FDBFA) else brass
    val shape = RoundedCornerShape(6.dp)
    val from = when (index) {
        1 -> Color(0xFF533133)
        2 -> Color(0xFF183B54)
        else -> Color(0xFF513263)
    }
    Row(Modifier.fillMaxWidth().clip(shape)
        .background(Brush.horizontalGradient(listOf(from,Color(0xff23192F))))
        .border(1.dp,tone.copy(.65f),shape).clickable(enabled=enabled,role=Role.Button,onClick=onClick)
        .heightIn(min=50.dp).padding(horizontal=12.dp,vertical=6.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        if (portrait != null) {
            FrameImage(portrait,Modifier.size(44.dp).clip(shape))
        } else Text(if(index > 0) "$index." else "✦",color=tone,fontWeight=FontWeight.Bold,fontSize=17.sp)
        Text(label,Modifier.weight(1f),color=if(enabled) paper else mist,fontSize=16.sp,lineHeight=21.sp,
            fontWeight=FontWeight.SemiBold,textAlign=if(index==0)TextAlign.Center else TextAlign.Start)
        Text("›",color=tone,fontSize=25.sp)
    }
}

@Composable
private fun ShotView(shot: Shot, scene: Int, ep: Episode, beat: Beat, enlarge: () -> Unit,
                     actions: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if(maxWidth>maxHeight && maxWidth>=485.dp) {
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(.47f).fillMaxHeight().clip(binding)
                    .clickable(role=Role.Button,onClickLabel="Розгорнути ілюстрацію",onClick=enlarge)) {
                    FrameImage(shot,Modifier.matchParentSize())
                    Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(
                        Brush.verticalGradient(listOf(night.copy(.68f),night.copy(.97f)))).padding(12.dp)) {
                        Text(ep.place,color=brass,fontSize=14.sp)
                        Text(ep.title,color=paper,fontSize=20.sp,fontFamily=FontFamily.Serif,fontWeight=FontWeight.Bold)
                        SceneRail(scene)
                    }
                }
                key(scene,beat) {
                    Column(Modifier.weight(.53f).fillMaxHeight().background(ink,binding).verticalScroll(rememberScrollState())
                        .padding(horizontal=15.dp,vertical=10.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                        if(beat.speaker.isNotEmpty()) Text(beat.speaker,color=brass,fontSize=16.sp,fontWeight=FontWeight.Bold)
                        Text(beat.text,color=paper,fontSize=18.sp,lineHeight=26.sp)
                        actions()
                    }
                }
            }
            return@BoxWithConstraints
        }
        val compact = maxHeight < 490.dp
        val limit = maxHeight * if (compact || beat.prompt == Prompt.KNOT) .69f else .56f
        val minimum = maxHeight * .29f
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().weight(1f).clickable(role=Role.Button,
                onClickLabel="Розгорнути ілюстрацію",onClick=enlarge)) {
                FrameImage(shot,Modifier.matchParentSize())
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                    0f to night.copy(.1f), .5f to Color.Transparent, .78f to night.copy(.42f), 1f to night)))
                Canvas(Modifier.align(Alignment.TopEnd).padding(12.dp).size(34.dp)
                    .background(night.copy(.65f),RoundedCornerShape(5.dp)).padding(9.dp)) {
                    repeat(4) { i ->
                        withTransform({ rotate(90f*i,center) }) {
                            drawLine(paper,Offset.Zero,Offset(size.width*.36f,0f),1.5.dp.toPx())
                            drawLine(paper,Offset.Zero,Offset(0f,size.height*.36f),1.5.dp.toPx())
                        }
                    }
                }
                if (!compact) Column(Modifier.fillMaxWidth().align(Alignment.BottomStart).padding(horizontal=19.dp)) {
                    val label = if (scene==4) "ФІНАЛ" else "СЦЕНА ${scene+1}"
                    Text("$label   /   ${ep.place.uppercase()}",color=brass,fontSize=11.sp,
                        fontWeight=FontWeight.Bold,letterSpacing=1.4.sp)
                    Text(ep.title,color=paper,fontWeight=FontWeight.Bold,fontFamily=FontFamily.Serif,
                        fontSize=24.sp,lineHeight=28.sp)
                    Spacer(Modifier.height(6.dp))
                    SceneRail(scene)
                }
            }
            key(scene,beat) {
                Column(Modifier.fillMaxWidth().heightIn(max=limit).verticalScroll(rememberScrollState())
                    .heightIn(min=minimum).padding(horizontal=19.dp).padding(top=12.dp,bottom=16.dp),
                    verticalArrangement=Arrangement.SpaceBetween) {
                    Column(Modifier.fillMaxWidth().padding(bottom=14.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                        if (beat.speaker.isNotEmpty()) Text(beat.speaker,
                            color=when(beat.speaker) {
                                "Напис на склі","Ярина з мосту" -> Color(0xFF90DFFF)
                                "Ярина зі столиці" -> Color(0xFFFFB080)
                                else -> brass
                            },fontSize=16.sp,lineHeight=21.sp,fontWeight=FontWeight.Bold)
                        Text(beat.text,color=paper,fontSize=18.sp,lineHeight=26.sp)
                    }
                    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(9.dp),content=actions)
                }
            }
        }
    }
}

@Composable
internal fun ChronicleScreen(g: Game, close: () -> Unit) {
    val world = g.battleWorld
    val c = world.story
    val testing = world.storyTest != null
    var journal by rememberSaveable { mutableStateOf(false) }
    var review by rememberSaveable { mutableIntStateOf(-1) }
    var page by rememberSaveable { mutableIntStateOf(0) }
    var full by remember { mutableStateOf(false) }
    var pending by remember(c,testing) { mutableStateOf<Knot?>(null) }
    var testAction by remember { mutableStateOf<Boolean?>(null) }
    val pages = c.journalPages(review)
    val reviewing = pages.isNotEmpty()
    val book = !reviewing && (journal || c.finished)
    val back: () -> Unit = {
        when {
            full -> full=false
            reviewing -> review = -1
            journal && !c.finished -> journal = false
            else -> close()
        }
    }
    BackHandler(onBack=back)
    Column(Modifier.fillMaxSize().background(night)) {
        Row(Modifier.fillMaxWidth().padding(horizontal=5.dp),verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick=back) {
                Text(when {
                    reviewing || journal && !c.finished -> "‹ Назад"
                    c.finished -> "‹ Бібліотека"
                    else -> "‹ Пауза"
                },color=brass)
            }
            Text(when {
                testing -> "ТЕСТ"
                reviewing -> "ПЕРЕГЛЯД"
                book -> "Хроніки героя"
                else -> "ДВА БЕРЕГИ"
            },Modifier.weight(1f),textAlign=TextAlign.Center,color=if(testing) Gold else paper,
                fontSize=15.sp,fontWeight=FontWeight.Bold,letterSpacing=.6.sp)
            if (!book && !reviewing) TextButton(onClick={journal=true}) { Text("Журнал",color=brass) }
            else Text(if (reviewing) "${page+1} / ${pages.size}" else "Глава I",
                Modifier.widthIn(min=78.dp).padding(end=9.dp),color=mist,fontSize=13.sp,textAlign=TextAlign.End)
        }
        if (book) {
            ChronicleJournal(c, testing, { review=it; page=0 }, { testAction=it },back)
        } else {
            val scene = if (reviewing) review else c.scene
            val original = pages.getOrNull(page.coerceAtMost(pages.lastIndex))
            val line = original?.first ?: c.line
            val beat = original?.second ?: requireNotNull(c.current)
            val shot = Shot.forPage(scene,line,c)
            ShotView(shot,scene,c.episodes[scene],beat,{full=true}) {
                if (reviewing) {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        if (page>0) TextButton(onClick={page--}) { Text("‹ Назад",color=brass) }
                        Box(Modifier.weight(1f)) {
                            StoryButton(if(page<pages.lastIndex)"Далі" else if(journal || c.finished)"До журналу" else "До вибору") {
                                if(page<pages.lastIndex)page++ else back()
                            }
                        }
                    }
                } else when (beat.prompt) {
                    Prompt.NEXT -> StoryButton(beat.button) { g.turnPage(c) }
                    Prompt.QUESTION -> Witness.values().forEachIndexed { i, who ->
                        StoryButton(who.question,i+1,portrait=if(i==0)Shot.OREST else Shot.CAPITAL) { g.turnPage(c,witness=who) }
                    }
                    Prompt.GHOST -> {
                        val ready = world.battle==null && world.result==null
                        LifeCaption(when {
                            !ready -> "Заверши бій або забери нагороду в Локаціях, потім повернися сюди."
                            c.retry -> "Линва ще тримається. Можна змінити спорядження й спробувати знову."
                            else -> "Без витрат есенції  ·  Спроби необмежені"
                        },mist)
                        StoryButton(if(c.retry)"Повторити бій" else beat.button,enabled=ready){ g.fightGhost() }
                    }
                    Prompt.KNOT -> {
                        Knot.values().forEachIndexed { i,k ->
                            StoryButton(k.choice,i+1,portrait=if(k==Knot.CAPITAL)Shot.MARKO else Shot.SEVERYN) { pending=k }
                        }
                        TextButton(onClick={review=c.scene;page=0},modifier=Modifier.fillMaxWidth()){
                            Text("Перечитати розмову",color=brass)
                        }
                    }
                }
            }
            if (full) GameDialog(onDismissRequest={full=false}) {
                Box(Modifier.fillMaxSize().background(Color.Black).clickable(onClickLabel="Закрити"){full=false}) {
                    FrameImage(shot,Modifier.fillMaxSize(),fit=true)
                    Text("✕",Modifier.align(Alignment.TopEnd).padding(22.dp),fontSize=22.sp,color=paper)
                }
            }
        }
    }
    pending?.let { k ->
        GameAlertDialog(onDismissRequest={pending=null},containerColor=ink,
            title={Text(k.title,color=brass)},
            text={Text(k.choice+"? "+if(testing)"Це рішення діятиме лише в тестовому проходженні."
                else "Після підтвердження змінити основне рішення вже не вдасться.",color=paper)},
            confirmButton={LifeButton("Підтвердити"){pending=null;g.turnPage(c,knot=k)}},
            dismissButton={TextButton(onClick={pending=null}){Text("Повернутися",color=mist)}})
    }
    testAction?.let { start ->
        GameAlertDialog(onDismissRequest={testAction=null},containerColor=ink,
            title={Text(if(start)"Почати главу спочатку?" else "Завершити тест?",color=brass)},
            text={Text(when {
                !start -> "Тестове проходження буде видалено. Ти повернешся до основного сюжету."
                testing -> "Поточну тестову спробу буде замінено. Основне проходження збережеться."
                else -> "Ти знову пройдеш діалоги, бій і вибір фіналу. Основне проходження й нагороди збережуться."
            },color=paper)},
            confirmButton={LifeButton(if(start)"Почати тест" else "Повернутися"){
                testAction=null
                g.storyTest(start)
                journal=false
                review=-1
                page=0
            }},
            dismissButton={TextButton(onClick={testAction=null}){Text("Скасувати",color=mist)}})
    }
}

@Composable
private fun ChronicleJournal(c: Chronicle, testing: Boolean, read: (Int)->Unit, test: (Boolean)->Unit, back: ()->Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal=12.dp).padding(bottom=8.dp)){
        val spacing=Arrangement.spacedBy(10.dp)
        if(maxWidth>=490.dp){
            Row(Modifier.fillMaxSize(),horizontalArrangement=spacing){
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=spacing){
                    ChapterSummary(c,testing,test)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=spacing){
                    SceneIndex(c,read,back)
                }
            }
        }else{
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=spacing){
                SceneIndex(c,read,back)
                ChapterSummary(c,testing,test)
            }
        }
    }
}

@Composable
private fun ChapterSummary(c:Chronicle,testing:Boolean,test:(Boolean)->Unit){
    val cover=when{
        !c.finished->Shot.BRIDGE
        c.knot==Knot.CAPITAL->Shot.TAVERN
        else->Shot.DRAWING
    }
    Box(Modifier.fillMaxWidth().heightIn(min=94.dp).clip(binding)){
        FrameImage(cover,Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(night,night.copy(.55f))))
            .padding(14.dp)){
            Text("Два береги",color=paper,fontSize=22.sp,lineHeight=27.sp,
                fontFamily=FontFamily.Serif,fontWeight=FontWeight.Bold)
            Passage(if(c.finished)"Главу завершено" else "Сцена ${c.scene+1} з 5",brass)
            SceneRail(c.scene.coerceAtMost(4))
        }
    }
    c.knot?.let {
        ReadingBlock(it.title){
            Passage("Твоє рішення · "+it.choice,mist)
            if(c.finished)Passage(it.consequence)
        }
        if(c.finished && !testing)Keepsake()
    }
    if(testing)StoryButton("До основної історії"){test(false)}
    if(ENABLE_STORY_TESTS){
        StoryButton(if(testing)"Почати тест заново" else "Перепройти главу · Тест"){test(true)}
        Passage("Тестове проходження зберігається окремо. Основний сюжет і нагороди не зміняться.",mist)
    }
}

@Composable
private fun SceneIndex(c:Chronicle,read:(Int)->Unit,back:()->Unit){
    Text("Прочитані сцени",color=brass,fontSize=18.sp,fontWeight=FontWeight.Bold)
    if(c==Chronicle())Passage("Тут з’являться діалоги, твоє рішення та його наслідок.",mist)
    c.episodes.forEachIndexed { i,ep ->
        if(c.journal(i).isNotEmpty())Row(Modifier.fillMaxWidth().clip(binding).background(Color(0xff271c35))
            .clickable(role=Role.Button){read(i)}.padding(8.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            FrameImage(Shot.forPage(i,0,c),Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)))
            Column(Modifier.weight(1f)){
                Text("Сцена ${i+1}  ·  ${ep.place}",color=brass,fontSize=13.sp,lineHeight=17.sp)
                Text(ep.title,color=paper,fontSize=16.sp,lineHeight=21.sp,fontWeight=FontWeight.SemiBold)
            }
            Text("›",color=brass,fontSize=22.sp)
        }
    }
    if(c.finished)Passage("Першу главу завершено. Далі — «Ніж розвідника».",brass)
    StoryButton(if(c.finished)"До бібліотеки" else "Продовжити главу",onClick=back)
}

@Composable
private fun Keepsake() {
    Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFFFFE9BA), Color(0xFFD7AC77))), binding)
        .padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val sepia = Color(0xFF5A362A)
        Canvas(Modifier.size(170.dp, 94.dp).semantics { contentDescription = "Малюнок рибки на чотирьох кривих ніжках" }) {
            withTransform({ scale(size.width / 170f, size.height / 94f, Offset.Zero) }) {
                val sketch = Path().apply {
                    moveTo(42f,39f)
                    cubicTo(70f,3f,129f,4f,152f,37f)
                    cubicTo(132f,64f,76f,73f,42f,39f)
                    lineTo(14f,55f); quadraticBezierTo(21f,39f,14f,21f); close()
                    moveTo(110f,14f); quadraticBezierTo(95f,40f,118f,58f)
                    moveTo(133f,42f); quadraticBezierTo(138f,46f,147f,41f)
                    moveTo(66f,23f); lineTo(77f,5f); lineTo(94f,13f)
                    moveTo(88f,34f); lineTo(68f,44f); quadraticBezierTo(83f,51f,90f,42f)
                    for ((x,y,d) in listOf(Triple(61f,52f,-7f),Triple(80f,59f,6f),Triple(103f,61f,-5f),Triple(123f,56f,9f))) {
                        moveTo(x,y); lineTo(x+d,71f); lineTo(x-d,84f); lineTo(x-d+8f,83f)
                    }
                }
                drawPath(sketch, sepia, style = Stroke(2.3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(sepia, 3f, Offset(127f,30f))
            }
        }
        Text("Рибка на ніжках", color = sepia, fontSize = 18.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
    }
}

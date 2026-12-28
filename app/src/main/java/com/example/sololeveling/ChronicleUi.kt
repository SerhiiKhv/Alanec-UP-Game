package com.example.sololeveling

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
internal fun ChronicleEntry(c: Chronicle, open: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp).clip(binding)
        .border(1.dp, Color(0xFF896B58), binding).clickable(role = Role.Button, onClick = open)) {
        Image(painterResource(R.drawable.chronicle_bridge), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(ink, ink.copy(.84f), ink.copy(.1f))))
            .padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Хроніки героя", color = paper, fontFamily = FontFamily.Serif, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                LifeCaption("Два береги  ·  " + when {
                    c.finished -> "Журнал"
                    c == Chronicle() -> "Почати главу 1"
                    else -> "Продовжити"
                }, Gold)
            }
            Text("›", color = paper, fontSize = 28.sp)
        }
    }
}

@Composable
private fun ChapterArt(scene: Int, line: Int, title: String, place: String, knot: Knot?) {
    val art = when {
        scene == 0 -> R.drawable.district_library
        scene == 4 && line >= 7 && knot == Knot.CAPITAL -> R.drawable.district_tavern
        scene == 4 && line >= 5 -> R.drawable.home_cottage
        else -> R.drawable.chronicle_bridge
    }
    Box(Modifier.fillMaxWidth().clip(binding).background(ink)) {
        Image(painterResource(art), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        Column(Modifier.fillMaxWidth().heightIn(min = 164.dp)
            .background(Brush.verticalGradient(listOf(Color.Transparent, ink.copy(.10f), ink)))
            .padding(14.dp), verticalArrangement = Arrangement.Bottom) {
            Text(place.uppercase(), color = Gold, fontSize = 11.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.Bold)
            Text(title, color = paper, fontSize = 24.sp, lineHeight = 29.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Passage(beat: Beat) {
    Column(Modifier.fillMaxWidth().background(Color(0xFF241930), binding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)) {
        if (beat.speaker.isNotBlank()) Text(beat.speaker,
            color = when (beat.speaker) {
                "Ярина з мосту", "Напис на склі" -> Color(0xFF98E1F9)
                "Ярина зі столиці" -> Color(0xFFFFBD91)
                else -> Gold
            }, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(beat.text, color = paper, fontSize = 18.sp, lineHeight = 26.sp, fontFamily = FontFamily.Serif)
    }
}

@Composable
internal fun ChronicleScreen(g: Game, close: () -> Unit) {
    val world = g.battleWorld
    val c = world.chronicle
    var journal by rememberSaveable { mutableStateOf(false) }
    var review by rememberSaveable { mutableIntStateOf(-1) }
    var pending by remember(c) { mutableStateOf<Knot?>(null) }
    val showingBook = journal || c.finished
    val back: () -> Unit = {
        when {
            review >= 0 -> review = -1
            journal && !c.finished -> journal = false
            else -> close()
        }
    }
    BackHandler(onBack = back)
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(ink, Color(0xFF0C0915))))) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = back) {
                Text(when {
                    review >= 0 || journal && !c.finished -> "‹ Назад"
                    c.finished -> "‹ Бібліотека"
                    else -> "‹ Пауза"
                }, color = Gold)
            }
            Box(Modifier.weight(1f)) { Glow(if (showingBook || review >= 0) "Журнал" else "Два береги", 17) }
            if (!showingBook && review < 0) TextButton(onClick = { journal = true }) { Text("Журнал", color = Gold) }
        }
        key(review, showingBook, c.scene, c.line, c.retry) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)
                .padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    review >= 0 && c.journal(review).isNotEmpty() -> {
                        val ep = c.episodes[review]
                        ChapterArt(review, 0, ep.title, ep.place, c.knot)
                        c.journal(review).forEach { Passage(it) }
                        LifeButton(if (showingBook) "До журналу" else "Повернутися до вибору", Modifier.fillMaxWidth(), action = back)
                    }
                    showingBook -> ChronicleJournal(c, { review = it }, back)
                    else -> {
                        val episode = c.episodes[c.scene]
                        val beat = requireNotNull(c.current)
                        val part = if (c.scene == 4) "Фінал" else "Сцена ${c.scene+1}"
                        ChapterArt(c.scene, c.line, episode.title, "$part  ·  ${episode.place}", c.knot)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(5) { i ->
                                Box(Modifier.weight(1f).height(3.dp).background(if (i <= c.scene) Gold else Color(0xFF463355), binding))
                            }
                        }
                        Passage(beat)
                        when (beat.prompt) {
                            Prompt.NEXT -> LifeButton(beat.button, Modifier.fillMaxWidth()) { g.turnPage(c) }
                            Prompt.QUESTION -> Witness.values().forEach { who ->
                                LifeButton(who.question, Modifier.fillMaxWidth()) { g.turnPage(c, witness = who) }
                            }
                            Prompt.GHOST -> {
                                val ready = world.battle == null && world.result == null
                                if (!ready) LifeCaption("Заверши поточний бій або забери нагороду в Локаціях, потім повернися сюди.", Gold)
                                else LifeCaption(if (c.retry) "Линва ще тримається. Можна змінити спорядження й спробувати знову."
                                    else "Підійде будь-який клас. Спроби необмежені, есенція не витрачається.")
                                LifeButton(if (c.retry) "Повторити бій" else beat.button, Modifier.fillMaxWidth(), ready) { g.fightGhost() }
                            }
                            Prompt.KNOT -> {
                                Knot.values().forEach { knot ->
                                    LifeButton(knot.choice, Modifier.fillMaxWidth()) { pending = knot }
                                }
                                TextButton(onClick = { review = c.scene }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Перечитати розмову", color = Gold)
                                }
                            }
                        }
                        if (c.scene == 0 && c.line == 0) LifeCaption("Глава 1  ·  Прогрес зберігається після кожної репліки.")
                    }
                }
            }
        }
    }
    pending?.let { knot ->
        AlertDialog(onDismissRequest = { pending = null }, containerColor = Color(0xFF271A38),
            title = { Text(knot.title, color = Gold) },
            text = { Text(knot.choice + "? Після підтвердження змінити рішення вже не вдасться.", color = paper) },
            confirmButton = { LifeButton("Підтвердити") { pending = null; g.turnPage(c, knot = knot) } },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Повернутися", color = NeonSoft) } })
    }
}

@Composable
private fun ChronicleJournal(c: Chronicle, read: (Int) -> Unit, back: () -> Unit) {
    ChapterArt(-1, 0, "Я вже вдома", "Два береги  ·  Глава 1", c.knot)
    c.knot?.let {
        Glow(it.title, 17, Gold)
        LifeCaption("Твоє рішення · " + it.choice)
        if (c.finished) {
            Passage(Beat("Наслідок", it.consequence))
            Keepsake()
        }
    }
    Glow("Прочитані сцени", 16)
    if (c == Chronicle()) LifeCaption("Тут з’являться діалоги, твоє рішення та його наслідок.")
    c.episodes.forEachIndexed { i, ep ->
        if (c.journal(i).isNotEmpty()) LifeOption("${if (i == 4) "Фінал" else (i+1).toString()}   ·   ${ep.title}",
            false, Modifier.fillMaxWidth()) { read(i) }
    }
    if (c.finished) LifeCaption("Першу главу завершено. Далі — «Ніж розвідника».", Gold)
    LifeButton(if (c.finished) "До бібліотеки" else "Продовжити главу", Modifier.fillMaxWidth(), action = back)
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

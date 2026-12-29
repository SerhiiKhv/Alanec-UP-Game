@file:Suppress("DEPRECATION")

package com.example.sololeveling

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.exifinterface.media.ExifInterface
import java.io.File
import kotlin.math.max
import kotlinx.coroutines.delay

// ---------------------------------------------------------------- timer

@Composable
private fun TimePart(label: String, value: String, limit: Int, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { text ->
            if (text.length <= 2 && text.all { it in '0'..'9' }) onChange(text)
        },
        label = { Text(label, fontSize = 12.sp) },
        placeholder = { Text("00") },
        isError = (value.toIntOrNull() ?: 0) > limit,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier
    )
}

@Composable
fun TimerDialog(title: String, initial: Int, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val view = LocalView.current
    var total by rememberSaveable(title, initial) { mutableIntStateOf(initial.coerceIn(1, QuestTimer.MAX_SECONDS)) }
    var remainingMs by rememberSaveable(title, initial) { mutableStateOf(total * 1000L) }
    var deadline by rememberSaveable(title, initial) { mutableStateOf(0L) }
    var notified by rememberSaveable(title, initial) { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var hours by rememberSaveable { mutableStateOf("") }
    var minutes by rememberSaveable { mutableStateOf("") }
    var seconds by rememberSaveable { mutableStateOf("") }
    val running = deadline > 0L
    val left = QuestTimer.secondsLeft(remainingMs)
    val finished = !running && remainingMs == 0L

    fun setTime(value: Int) {
        deadline = 0L
        total = value
        remainingMs = value * 1000L
        editing = false
    }

    DisposableEffect(view) {
        val previous = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = previous }
    }
    // Calculate from a monotonic clock so long frames don't stretch the countdown.
    LaunchedEffect(deadline) {
        val end = deadline
        if (end == 0L) return@LaunchedEffect
        while (true) {
            val remaining = (end - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            remainingMs = remaining
            if (remaining == 0L) break
            delay((remaining - 1L) % 1000L + 1L)
        }
        deadline = 0L
    }

    // Preserve the existing end-of-timer notification. Release its resources on dismissal too.
    LaunchedEffect(finished) {
        if (!finished || notified) return@LaunchedEffect
        notified = true
        val tone = runCatching { ToneGenerator(AudioManager.STREAM_ALARM, 100) }.getOrNull()
        try {
            runCatching { tone?.startTone(ToneGenerator.TONE_PROP_BEEP2, 900) }
            runCatching {
                val vib = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                vib?.vibrate(VibrationEffect.createOneShot(700, VibrationEffect.DEFAULT_AMPLITUDE))
            }
            delay(1000)
        } finally {
            tone?.release()
        }
    }

    val presets = listOf(30, 60, 90, 120, 180)
    val custom = QuestTimer.duration(hours, minutes, seconds)
    GameAlertDialog(
        onDismissRequest = { if (editing) editing = false else onClose() },
        containerColor = Bg2,
        title = { Glow(if (editing) "СВІЙ ЧАС" else "ТАЙМЕР", 20) },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (title.isNotEmpty()) Text(title, color = NeonSoft, fontSize = 13.sp)
                if (editing) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TimePart("Год", hours, 99, Modifier.weight(1f)) { hours = it }
                        TimePart("Хв", minutes, 59, Modifier.weight(1f)) { minutes = it }
                        TimePart("Сек", seconds, 59, Modifier.weight(1f)) { seconds = it }
                    }
                    when {
                        (minutes.toIntOrNull() ?: 0) > 59 || (seconds.toIntOrNull() ?: 0) > 59 ->
                            Text("Для хвилин і секунд введіть число від 0 до 59.", color = Danger, fontSize = 13.sp)
                        custom == 0 -> Text("Мінімальна тривалість — 1 секунда.", color = NeonSoft, fontSize = 13.sp)
                        else -> Text(QuestTimer.display(custom), color = Gold, fontWeight = FontWeight.Bold, fontSize = 25.sp)
                    }
                } else {
                    Text(
                        QuestTimer.display(left), color = if (finished) Gold else Color.White,
                        fontSize = if (total >= 3600) 37.sp else 52.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Bar(1f - remainingMs.toFloat() / (total * 1000f))
                    if (finished) Text("Час вийшов!", color = Gold, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallBtn(
                            when {
                                running -> "Пауза"
                                finished -> "Знову"
                                remainingMs < total * 1000L -> "Продовжити"
                                else -> "Старт"
                            },
                            Modifier.weight(1f)
                        ) {
                            val now = SystemClock.elapsedRealtime()
                            if (running) {
                                remainingMs = (deadline - now).coerceAtLeast(0L)
                                deadline = 0L
                            } else {
                                if (finished) remainingMs = total * 1000L
                                notified = false
                                deadline = now + remainingMs
                            }
                        }
                        SmallBtn("Скинути", Modifier.weight(1f)) { setTime(total) }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        presets.forEach { s ->
                            Chip(QuestTimer.display(s), total == s) { setTime(s) }
                        }
                    }
                    SmallBtn("Свій час", Modifier.fillMaxWidth(), enabled = !running) {
                        hours = ""
                        minutes = ""
                        seconds = ""
                        editing = true
                    }
                }
            }
        },
        confirmButton = {
            if (editing) {
                SmallBtn("Застосувати", Modifier.width(112.dp), enabled = custom > 0) { setTime(custom) }
            } else {
                TextButton(onClick = onClose) { Text("Закрити", color = Gold) }
            }
        },
        dismissButton = {
            if (editing) TextButton(onClick = { editing = false }) { Text("Назад", color = NeonSoft) }
        }
    )
}

// ---------------------------------------------------------------- weekly report

@Composable
fun ReportDialog(g: Game, onClose: () -> Unit) {
    val last=g.lastReport
    val current=g.currentWeek()
    LandscapeDialog("Тижневий звіт",onClose,610.dp){
        Column(Modifier.fillMaxSize().padding(horizontal=4.dp)){
            @Composable fun line(name:String,icon:Int?,previous:String?,value:String){
                Row(Modifier.fillMaxWidth().heightIn(min=33.dp).padding(vertical=3.dp),
                    verticalAlignment=Alignment.CenterVertically){
                    if(icon!=null)Pic(icon,21) else Spacer(Modifier.width(21.dp))
                    Text(name,Modifier.weight(1.4f).padding(start=6.dp),fontSize=14.sp,
                        lineHeight=17.sp,color=if(icon==null)Gold else Color.White)
                    if(previous!=null)Text(previous,Modifier.weight(1f),color=NeonSoft,
                        textAlign=androidx.compose.ui.text.style.TextAlign.Center,fontSize=14.sp,lineHeight=17.sp)
                    Text(value,Modifier.weight(1f),fontSize=14.sp,lineHeight=17.sp,fontWeight=FontWeight.Bold,
                        textAlign=androidx.compose.ui.text.style.TextAlign.Center,color=Gold)
                }
            }
            line("Показник",null,if(last!=null)"Минулий тиждень" else null,"Цей тиждень")
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())){
                @Composable fun metric(label:String,icon:Int,measure:((WeekReport)->Int)?=null,get:(WeekReport)->String){
                    androidx.compose.material3.HorizontalDivider(color=NeonSoft.copy(.16f))
                    line(label,icon,last?.let(get),get(current))
                    if(last!=null && measure!=null){
                        val previous=measure(last)
                        val now=measure(current)
                        val peak=maxOf(previous,now,1)
                        Row(Modifier.fillMaxWidth().padding(start=27.dp,bottom=6.dp)){
                            Spacer(Modifier.weight(1.4f))
                            for((value,tone) in listOf(previous to NeonSoft,now to Gold)){
                                Box(Modifier.weight(1f).padding(horizontal=5.dp).height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)).background(Color(0xFF513560))){
                                    Spacer(Modifier.fillMaxHeight().fillMaxWidth(value.toFloat()/peak).background(tone))
                                }
                            }
                        }
                    }
                }
                metric("XP розвитку",R.drawable.gem_crystal,{it.xp}){it.xp.toString()}
                metric("Золото",R.drawable.gem_coin,{it.gold}){it.gold.toString()}
                metric("Квести",R.drawable.gem_scroll,{it.quests}){it.quests.toString()}
                metric("Ідеальні дні",R.drawable.ach_perfect_day,{it.perfect}){"${it.perfect} / 7"}
                metric("Бос тижня",R.drawable.gem_swords){if(it.bossWon)"Перемога" else "${it.bossTasks} / 3"}
                metric("Серія днів",R.drawable.ic_streak){it.streak.toString()}
                metric("Рівень",R.drawable.ic_upgrade){it.level.toString()}
                if(last==null)Text("Порівняння з’явиться після першого повного тижня.",color=Dim,fontSize=12.sp)
            }
        }
    }
}

// ---------------------------------------------------------------- rank exam

@Composable
fun ExamSection(g: Game) {
    if (!g.examAvailable && !g.examActive) return
    val tasks = g.examTasks()
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Pic(examGateIcon(g.examTarget), 86)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Glow("ІСПИТ НА РАНГ ${g.examTarget}", 18, Gold)
                Text(
                    "Рівень зупинено на ${g.level}-му, доки ви не складете іспит. XP продовжує накопичуватись.",
                    color = Dim,
                    fontSize = 12.sp
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        if (!g.examActive) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pic(R.drawable.ic_hourglass, 36)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Шість завдань треба виконати за один день, до опівночі. Якщо не встигнете, спробуйте знову: спроб скільки завгодно.",
                    modifier = Modifier.weight(1f),
                    color = Color.White,
                    fontSize = 13.sp
                )
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { g.startExam() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Neon)
            ) {
                Pic(R.drawable.ic_exam, 28)
                Spacer(Modifier.width(8.dp))
                Text("ПОЧАТИ ІСПИТ")
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pic(R.drawable.ic_hourglass, 36)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Іспит триває до кінця сьогоднішнього дня: ${tasks.count { it.id in g.examDone }} із ${tasks.size}",
                    modifier = Modifier.weight(1f),
                    color = Gold,
                    fontSize = 13.sp
                )
            }
        }
    }
    if (g.examActive) {
        tasks.forEach { q ->
            QuestCard(q, q.id in g.examDone, "завдання іспиту", { g.completeExamTask(q) }, { g.undoExamTask(q) })
        }
    }
}

// ---------------------------------------------------------------- custom quests

@Composable
fun CustomDialog(g: Game, onClose: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var stat by remember { mutableStateOf("DISC") }
    var diff by remember { mutableIntStateOf(1) }
    var realActionConfirmed by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }
    GameAlertDialog(
        onDismissRequest = onClose,
        containerColor = Bg2,
        title = { Glow("МОЇ КВЕСТИ", 18) },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Увімкнені квести з’являються в «Щоденних». Нагороду дають перші три за день. Для ідеального дня вони необов’язкові.",
                    color = NeonSoft, fontSize = 12.sp
                )
                if (g.customs.isEmpty()) {
                    Text("Поки що порожньо. Додайте щось своє: читання, вода, прогулянка.", color = Dim, fontSize = 13.sp)
                }
                g.customs.forEach { c ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(c.title, color = Color.White, fontSize = 14.sp)
                            Text("${tag(c.stat)} • базові +${c.xp} XP", color = Dim, fontSize = 11.sp)
                        }
                        Switch(checked = c.on, onCheckedChange = { g.setCustomOn(c.id, it) })
                        TextButton(onClick = { g.removeCustom(c.id) }) {
                            Text("Видалити", color = Danger, fontSize = 11.sp)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Glow("НОВИЙ РЕАЛЬНИЙ КВЕСТ", 14)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(40) },
                    label = { Text("Назва") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Яку вроджену характеристику розвиває:", color = Dim, fontSize = 12.sp)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("STR", "END", "INT", "DISC").forEach { s -> Chip(tag(s), stat == s) { stat = s } }
                }
                Text("Складність:", color = Dim, fontSize = 12.sp)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip("Легка +5 XP", diff == 0) { diff = 0 }
                    Chip("Звичайна +10 XP", diff == 1) { diff = 1 }
                    Chip("Важка +15 XP", diff == 2) { diff = 2 }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = realActionConfirmed, onCheckedChange = { realActionConfirmed = it })
                    Text("Підтверджую: завдання виконується в реальному житті, а не в грі.", color = Color.White, fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        val e = g.addCustom(title, stat, diff, realActionConfirmed)
                        if (e == null) {
                            title = ""
                            realActionConfirmed = false
                            err = ""
                        } else {
                            err = e
                        }
                    },
                    enabled = realActionConfirmed,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Neon)
                ) { Text("Додати") }
                if (err.isNotEmpty()) Text(err, color = Danger, fontSize = 12.sp)
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Закрити", color = Gold) } }
    )
}

// ---------------------------------------------------------------- body journal

fun photoFile(ctx: Context, date: String): File = File(File(ctx.filesDir, "photos"), "$date.jpg")

fun savePhoto(ctx: Context, uri: Uri, date: String): Boolean {
    return try {
        val orientation = ctx.contentResolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
        var bmp: Bitmap = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            ?: return false
        val s = 1024f / max(bmp.width, bmp.height)
        if (s < 1f) {
            bmp = Bitmap.createScaledBitmap(bmp, (bmp.width * s).toInt(), (bmp.height * s).toInt(), true)
        }
        val deg = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (deg != 0f) {
            val m = Matrix()
            m.postRotate(deg)
            bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        }
        val f = photoFile(ctx, date)
        f.parentFile?.mkdirs()
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        true
    } catch (e: Exception) {
        false
    }
}

fun loadPhoto(ctx: Context, date: String): Bitmap? = try {
    val f = photoFile(ctx, date)
    if (f.exists()) BitmapFactory.decodeFile(f.path) else null
} catch (e: Exception) {
    null
}

fun parseNum(s: String): Double? = s.replace(',', '.').trim().toDoubleOrNull()?.takeIf { it > 0 && it < 500 }

@Composable
fun LineChart(values: List<Pair<String, Double>>) {
    if (values.size < 2) {
        Text("Для графіка потрібно щонайменше 2 записи цього показника.", color = Dim, fontSize = 12.sp)
        return
    }
    val lo = values.minOf { it.second }
    val hi = values.maxOf { it.second }
    val span = if (hi - lo < 0.1) 1.0 else hi - lo
    Canvas(Modifier.fillMaxWidth().height(160.dp)) {
        val w = size.width
        val h = size.height
        val pad = 14f
        fun px(i: Int): Float = pad + (w - 2 * pad) * i / (values.size - 1)
        fun py(v: Double): Float = (h - pad - (h - 2 * pad) * ((v - lo) / span)).toFloat()
        for (i in 0 until values.size - 1) {
            drawLine(
                Neon,
                Offset(px(i), py(values[i].second)),
                Offset(px(i + 1), py(values[i + 1].second)),
                strokeWidth = 5f
            )
        }
        for (i in values.indices) {
            drawCircle(Gold, 7f, Offset(px(i), py(values[i].second)))
        }
    }
    val first = values.first().second
    val lastV = values.last().second
    val d = lastV - first
    Text(
        "${values.first().first}: ${f1(first)}  →  ${values.last().first}: ${f1(lastV)}   (${if (d >= 0) "+" else ""}${f1(d)})",
        color = NeonSoft,
        fontSize = 12.sp
    )
    Text("Мінімум ${f1(lo)}  •  максимум ${f1(hi)}", color = Dim, fontSize = 11.sp)
}

@Composable
fun JournalScreen(g: Game, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val today = g.day
    val cur = g.journal.firstOrNull { it.date == today }
    var wText by remember { mutableStateOf(cur?.weight?.toString() ?: "") }
    var waistText by remember { mutableStateOf(cur?.waist?.toString() ?: "") }
    var chestText by remember { mutableStateOf(cur?.chest?.toString() ?: "") }
    var hipsText by remember { mutableStateOf(cur?.hips?.toString() ?: "") }
    var bicepsText by remember { mutableStateOf(cur?.biceps?.toString() ?: "") }
    var metric by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("") }
    var photoTick by remember { mutableIntStateOf(0) }
    var viewDate by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            if (savePhoto(ctx, uri, today)) {
                val e = g.journal.firstOrNull { it.date == today }
                    ?: JournalEntry(today, null, null, null, null, null, false)
                g.addJournal(e.copy(photo = true))
                photoTick += 1
                status = "Фото додано"
            } else {
                status = "Не вдалося зберегти фото"
            }
        }
    }

    val numOpts = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    ReadingPanes(.48f,first={
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← Назад", color = Gold) }
            Spacer(Modifier.width(8.dp))
            Glow("ЖУРНАЛ ТІЛА", 22)
        }
        Panel {
            Glow("ЗАПИС ЗА СЬОГОДНІ", 14)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(wText, { wText = it.take(6) }, label = { Text("Вага, кг") }, singleLine = true,
                    keyboardOptions = numOpts, modifier = Modifier.weight(1f))
                OutlinedTextField(waistText, { waistText = it.take(6) }, label = { Text("Талія, см") }, singleLine = true,
                    keyboardOptions = numOpts, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(chestText, { chestText = it.take(6) }, label = { Text("Груди, см") }, singleLine = true,
                    keyboardOptions = numOpts, modifier = Modifier.weight(1f))
                OutlinedTextField(hipsText, { hipsText = it.take(6) }, label = { Text("Стегна, см") }, singleLine = true,
                    keyboardOptions = numOpts, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(bicepsText, { bicepsText = it.take(6) }, label = { Text("Біцепс, см") }, singleLine = true,
                keyboardOptions = numOpts, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val vals = listOf(parseNum(wText), parseNum(waistText), parseNum(chestText), parseNum(hipsText), parseNum(bicepsText))
                        if (vals.all { it == null }) {
                            status = "Введіть хоча б одне значення"
                        } else {
                            val photo = g.journal.firstOrNull { it.date == today }?.photo ?: false
                            g.addJournal(JournalEntry(today, vals[0], vals[1], vals[2], vals[3], vals[4], photo))
                            status = "Запис збережено"
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Neon)
                ) { Text("Зберегти", fontSize = 13.sp) }
                Button(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Neon)
                ) { Text("Додати фото", fontSize = 13.sp) }
            }
            if (status.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(status, color = Gold, fontSize = 13.sp)
            }
            Text("Фото зберігаються лише на цьому телефоні й не входять у файл прогресу.", color = Dim, fontSize = 11.sp)
        }
    }) {
        Panel {
            Glow("ГРАФІК", 14)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                JournalEntry.metricNames.forEachIndexed { i, n -> Chip(n, metric == i) { metric = i } }
            }
            Spacer(Modifier.height(8.dp))
            LineChart(g.journal.mapNotNull { e -> e.value(metric)?.let { v -> Pair(e.date.drop(5), v) } })
        }
        Glow("ЗАПИСИ", 14)
        if (g.journal.isEmpty()) Text("Записів ще немає.", color = Dim, fontSize = 13.sp)
        g.journal.reversed().forEach { e ->
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (e.photo) {
                        val bmp = remember(e.date, photoTick) { loadPhoto(ctx, e.date) }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(8.dp))
                                    .clickable { viewDate = e.date },
                                contentScale = ContentScale.Crop
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(e.date, color = Gold, fontWeight = FontWeight.Bold)
                        val parts = JournalEntry.metricNames.mapIndexedNotNull { i, n ->
                            e.value(i)?.let { v -> "${n.substringBefore(",")} ${f1(v)}" }
                        }
                        Text(if (parts.isEmpty()) "тільки фото" else parts.joinToString("  •  "), color = Color.White, fontSize = 13.sp)
                    }
                    TextButton(onClick = {
                        photoFile(ctx, e.date).delete()
                        g.removeJournal(e.date)
                        photoTick += 1
                    }) { Text("Видалити", color = Danger, fontSize = 11.sp) }
                }
            }
        }
    }
    if (viewDate.isNotEmpty()) {
        val big = remember(viewDate, photoTick) { loadPhoto(ctx, viewDate) }
        GameAlertDialog(
            onDismissRequest = { viewDate = "" },
            containerColor = Bg2,
            title = { Glow(viewDate, 16) },
            text = {
                if (big != null) {
                    Image(
                        bitmap = big.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth(),
                        contentScale = ContentScale.Fit
                    )
                }
            },
            confirmButton = { TextButton(onClick = { viewDate = "" }) { Text("Закрити", color = Gold) } }
        )
    }
}

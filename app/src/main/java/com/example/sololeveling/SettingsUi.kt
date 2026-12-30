package com.example.sololeveling

import android.app.Activity
import android.app.TimePickerDialog
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun Context.findActivity(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

@Composable
fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun TimeRow(label: String, on: Boolean, minutes: Int, onToggle: (Boolean) -> Unit, onTime: (Int) -> Unit) {
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, color = Color.White, fontSize = 14.sp)
            Text("о %02d:%02d".format(minutes / 60, minutes % 60), color = Gold, fontSize = 13.sp)
        }
        TextButton(onClick = {
            TimePickerDialog(ctx, { _, h, m -> onTime(h * 60 + m) }, minutes / 60, minutes % 60, true).apply {
                window?.hideGameBars()
                setOnShowListener { window?.hideGameBars() }
                show()
            }
        }) { Text("Змінити час", color = NeonSoft, fontSize = 12.sp) }
        Switch(checked = on, onCheckedChange = onToggle)
    }
}

@Composable
fun SettingsDialog(g: Game, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var nameText by remember { mutableStateOf(g.playerName) }
    var status by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<String?>(null) }
    var history by remember { mutableStateOf(false) }
    var showCustom by remember { mutableStateOf(false) }
    var showExercises by remember { mutableStateOf(false) }

    fun remind(change: () -> Unit) {
        change()
        g.save(sync=true)
        Reminders.schedule(ctx)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri != null) {
            status = try {
                requireNotNull(ctx.contentResolver.openOutputStream(uri,"wt")).use {
                    it.write(g.exportBackup().toByteArray(Charsets.UTF_8))
                }
                "Прогрес збережено у файл"
            } catch (e: Exception) {
                "Не вдалося зберегти файл"
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = ctx.progressText(uri)
                if (g.validBackup(text)) {
                    pending = text
                } else {
                    status = "Файл неповний, пошкоджений або несумісний"
                }
            } catch (e: Exception) {
                status = "Не вдалося прочитати файл"
            }
        }
    }

    var tab by rememberSaveable {mutableStateOf(0)}
    val sections=listOf("Профіль" to R.drawable.gem_hero,"Квести" to R.drawable.gem_scroll,
        "Складність" to R.drawable.gem_swords,"Нагадування" to R.drawable.gem_clock,
        "Копії даних" to R.drawable.gem_bag,"Звук" to R.drawable.gem_sound)
    LandscapeDialog("Налаштування",onClose) {
        Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Column(Modifier.fillMaxWidth(.30f).verticalScroll(rememberScrollState()),
                verticalArrangement=Arrangement.spacedBy(5.dp)){
                sections.forEachIndexed{ i,section->
                    Row(Modifier.fillMaxWidth().folio(i==tab)
                        .selectable(i==tab,role=Role.Tab){tab=i;status=""}
                        .heightIn(min=46.dp).padding(7.dp),verticalAlignment=Alignment.CenterVertically){
                        Pic(section.second,24)
                        Text(section.first,Modifier.weight(1f).padding(start=7.dp),color=if(i==tab)Gold else Color.White,
                            fontSize=14.sp,lineHeight=17.sp,fontWeight=FontWeight.Bold)
                    }
                }
            }
            key(tab){
                Column(Modifier.weight(1f).windowArrival().verticalScroll(rememberScrollState()).padding(5.dp),
                    verticalArrangement=Arrangement.spacedBy(8.dp)){
                    ChapterHeading(sections[tab].second,sections[tab].first)
                    if(status.isNotEmpty())Text(status,color=Gold,fontSize=13.sp)
                    when(tab){
                        0->{
                            HeroIdentity(g,g.armory.display(g.gear.items),true,null)
                            SwitchRow("Показувати шолом",g.armory.showHelm){g.updateArmory(g.armory.copy(showHelm=it))}
                            SwitchRow("Декоративні ефекти героя",g.armory.effects){g.updateArmory(g.armory.copy(effects=it))}
                            Text("Аура, сяйво рун, відзнаки й анімації нагород. Бойові підказки залишаються видимими.",color=NeonSoft,fontSize=13.sp)
                            OutlinedTextField(
                                value = nameText,
                                onValueChange = { nameText = it.take(20) },
                                label = { Text("Ім'я гравця") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    g.setName(nameText)
                                    status = "Ім'я збережено"
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = AmethystCore,contentColor=Color.White)
                            ) { Text("Зберегти ім'я") }
                        }
                        1->{
                            Button(
                                onClick = { showCustom = true },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = AmethystCore, contentColor = Color.White)
                            ) { Text("Мої квести") }
                            Button(
                                onClick = { showExercises = true },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = AmethystCore,contentColor=Color.White)
                            ) { Text("Обрати вправи  ·  ${allEx.keys.count { it !in g.disabled }}/${allEx.size}", color = Color.White) }
                        }
                        2->{
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Chip("Легкий", g.difficulty == 0) { g.changeDifficulty(0) }
                                Chip("Звичайний", g.difficulty == 1) { g.changeDifficulty(1) }
                                Chip("Важкий", g.difficulty == 2) { g.changeDifficulty(2) }
                            }
                            Text(
                                when (g.difficulty) {
                                    0 -> "Обсяг квестів ×0,75, XP і золото ×0,8. Рівні зростають повільніше."
                                    2 -> "Обсяг квестів ×1,3, XP і золото ×1,2. Рівні зростають швидше."
                                    else -> "Базовий обсяг квестів і нагород."
                                },
                                color = Dim,
                                fontSize = 12.sp
                            )
                            Text("Зміна діє одразу, якщо сьогодні ще нічого не виконано, інакше з наступного дня.", color = Dim, fontSize = 11.sp)
                        }
                        3->{
                            TimeRow("Ранкові квести", g.remMOn, g.remMMin,
                                { v -> remind { g.remMOn = v } }, { m -> remind { g.remMMin = m } })
                            TimeRow("Вечірнє нагадування про серію", g.remEOn, g.remEMin,
                                { v -> remind { g.remEOn = v } }, { m -> remind { g.remEMin = m } })
                            SwitchRow("Новий бос у понеділок (у ранковий час)", g.remBossOn) { v -> remind { g.remBossOn = v } }
                            SwitchRow("Тижневий звіт у неділю (у вечірній час)", g.remWOn) { v -> remind { g.remWOn = v } }
                            Text(
                                "Якщо нагадування не приходять, перевір дозвіл на сповіщення. На MIUI також перевір «Автозапуск» і обмеження батареї для гри.",
                                color = Dim,
                                fontSize = 11.sp
                            )
                        }
                        5->{
                            Channel.values().forEach { c->
                                val v=g.audio.level(c)
                                Text("${c.label} · $v%",color=Ivory,fontSize=14.sp)
                                androidx.compose.material3.Slider(value=v.toFloat(),onValueChange={g.audio.adjust(c,it.toInt())},
                                    valueRange=0f..100f,onValueChangeFinished={g.audio.commit(c)},
                                    modifier=Modifier.fillMaxWidth().semantics { contentDescription=c.label })
                            }
                            Text("На нулі відповідний звук вимкнено. Сигнал таймера тренування працює окремо.",
                                color=Dim,fontSize=12.sp)
                        }
                        4->{
                            SmallBtn("Локальні копії",Modifier.fillMaxWidth()){history=true}
                            Button(
                                onClick = { exportLauncher.launch("alanec_life_up_progress.txt") },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = AmethystCore,contentColor=Color.White)
                            ) { Text("Зберегти прогрес у файл") }
                            Button(
                                onClick = { importLauncher.launch(arrayOf("*/*")) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = AmethystCore,contentColor=Color.White)
                            ) { Text("Завантажити прогрес із файлу") }
                            Text(
                                "Файл можна зберегти на телефоні чи на Google Диску й завантажити після перевстановлення застосунку. Фото журналу тіла у файл не входять.",
                                color = Dim,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCustom) CustomDialog(g) { showCustom = false }
    if (showExercises) ExercisesDialog(g) { showExercises = false }

    if(history) HistoryDialog(g,{history=false}) { history=false;pending=it }
    val p = pending
    if (p != null) {
        GameAlertDialog(
            onDismissRequest = { pending = null },
            containerColor = Bg2,
            title = { Glow("ЗАМІНИТИ ПРОГРЕС?", 18, Danger) },
            text = {
                Text(
                    "Вибрана копія замінить поточний прогрес. Перед заміною гра збереже окрему локальну копію.",
                    color = Color.White
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (g.importBackup(p)) {
                        pending = null
                        ctx.findActivity()?.recreate()
                    } else {
                        pending = null
                        status = "Не вдалося завантажити прогрес"
                    }
                }) { Text("Замінити", color = Danger) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text("Скасувати", color = Gold) }
            }
        )
    }
}

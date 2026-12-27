package com.example.sololeveling

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun ExercisesDialog(g: Game, onClose: () -> Unit) {
    var category by rememberSaveable { mutableIntStateOf(0) }
    var section by rememberSaveable { mutableIntStateOf(-1) }
    var error by remember { mutableStateOf("") }
    val scroll = rememberLazyListState()
    val disabled = g.disabled
    LaunchedEffect(category, section) {
        // Only one category is open, so each preceding category occupies one row.
        val target = if (section >= 0) category + 1 + section else category.coerceAtLeast(0)
        scroll.scrollToItem(target)
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.widthIn(max = 540.dp).fillMaxWidth(.94f).fillMaxHeight(.90f),
            shape = RoundedCornerShape(20.dp), color = Bg2,
            border = BorderStroke(1.dp, Color(0xFF8750B5))) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { Glow("Обрати вправи", 20) }
                    Text("${allEx.keys.count { it !in disabled }}/${allEx.size}", color = Gold, fontSize = 15.sp)
                }
                Text("Зміни зберігаються одразу. Вимкнені щоденні квести заміняться, якщо їх ще не виконано.",
                    color = Color(0xFFC6B4D9), fontSize = 12.sp, lineHeight = 17.sp,
                    modifier = Modifier.padding(vertical = 8.dp))
                LazyColumn(Modifier.weight(1f), state = scroll,
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    exerciseCategories.forEachIndexed { i, group ->
                        val active = category == i
                        item(key = group.label) {
                            ExerciseHeading(group.label, when (group.pool.first().stat) {
                                "STR" -> R.drawable.stat_str
                                "END" -> R.drawable.stat_end
                                else -> R.drawable.stat_int
                            }, group.pool.count { it.key !in disabled }, group.pool.size, active, true) {
                                category = if (active) -1 else i
                                section = -1
                                error = ""
                            }
                        }
                        if (active) {
                            group.sections.forEachIndexed { j, part ->
                                item(key = part.exercises.first().key) {
                                    val expanded = section == j
                                    val count = part.keys.count { it !in disabled }
                                    val first = questOf(part.exercises.first().key, g.dayLevel)
                                    Column(Modifier.padding(start = 8.dp).fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp)).background(Color(0xFF261338))) {
                                        ExerciseHeading(part.label, questIcon(first), count, part.keys.size,
                                            expanded, false) {
                                            section = if (expanded) -1 else j
                                            error = ""
                                        }
                                        if (expanded) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                                TextButton(enabled = count < part.keys.size, onClick = {
                                                    error = g.toggleExercises(part.keys, true).orEmpty()
                                                }) { Text("Увімкнути всі", fontSize = 12.sp,
                                                    color = if (count < part.keys.size) NeonSoft else Dim) }
                                                TextButton(enabled = count > 0, onClick = {
                                                    error = g.toggleExercises(part.keys, false).orEmpty()
                                                }) { Text("Вимкнути всі", fontSize = 12.sp,
                                                    color = if (count > 0) Gold else Dim) }
                                            }
                                            for (ex in part.exercises) {
                                                val q = questOf(ex.key, g.dayLevel, volMult(g.dayDiff))
                                                ExerciseChoice(q, ex.key !in disabled) { enabled ->
                                                    error = g.toggleExercises(setOf(ex.key), enabled).orEmpty()
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (error.isNotEmpty()) Text(error, color = Color(0xFFFFAFB6),
                    fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                Button(onClick = onClose, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7135AE),
                        contentColor = Color.White)) { Text("Готово", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun ExerciseHeading(label: String, icon: Int, count: Int, total: Int,
    expanded: Boolean, primary: Boolean, onClick: () -> Unit) {
    val fill = when {
        primary && expanded -> Color(0xFF582687)
        primary -> Color(0xFF351B50)
        expanded -> Color(0xFF402358)
        else -> Color.Transparent
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(fill)
        .semantics { stateDescription = if (expanded) "Розгорнуто" else "Згорнуто" }
        .clickable(role = Role.Button, onClickLabel = if (expanded) "Згорнути" else "Розгорнути", onClick = onClick)
        .heightIn(min = 54.dp).padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pic(icon, if (primary) 38 else 34)
        Text(label, modifier = Modifier.weight(1f), color = Color.White, lineHeight = 19.sp,
            fontSize = if (primary) 16.sp else 14.sp, fontWeight = if (primary) FontWeight.Bold else FontWeight.Medium)
        Text("$count/$total", color = if (count == 0) Dim else Gold, fontSize = 13.sp)
        Canvas(Modifier.size(16.dp)) {
            val y = if (expanded) size.height * .65f else size.height * .35f
            val middle = androidx.compose.ui.geometry.Offset(center.x, size.height - y)
            drawLine(NeonSoft, androidx.compose.ui.geometry.Offset(2.dp.toPx(), y), middle, 2.dp.toPx())
            drawLine(NeonSoft, middle, androidx.compose.ui.geometry.Offset(size.width - 2.dp.toPx(), y), 2.dp.toPx())
        }
    }
}

@Composable
private fun ExerciseChoice(q: Quest, enabled: Boolean, onToggle: (Boolean) -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp).height(1.dp).background(Color(0xFF462A5C)))
    Row(Modifier.fillMaxWidth().toggleable(value = enabled, role = Role.Switch, onValueChange = onToggle)
        .heightIn(min = 60.dp).padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Pic(questIcon(q), 40)
        Column(Modifier.weight(1f)) {
            Text(q.title.substringBefore(":"), color = if (enabled) Color.White else Color(0xFFC2AFCF),
                fontSize = 14.sp, lineHeight = 18.sp)
            val amount = q.title.substringAfter(":", "").trim()
            if (amount.isNotEmpty()) Text(amount, color = if (enabled) NeonSoft else Dim,
                fontSize = 12.sp, lineHeight = 16.sp)
        }
        Switch(checked = enabled, onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF8F41D2),
                uncheckedTrackColor = Color(0xFF261338), uncheckedThumbColor = Color(0xFFAA92C2)))
    }
}

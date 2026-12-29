package com.example.sololeveling

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import java.io.ByteArrayOutputStream
import java.time.*
import java.time.format.DateTimeFormatter

internal fun dateLabel(ms:Long)=Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
    .format(DateTimeFormatter.ofPattern("dd.MM.yyyy · HH:mm"))

internal fun Context.progressText(uri:Uri):String {
    return requireNotNull(contentResolver.openInputStream(uri)).use { src ->
        val dest=ByteArrayOutputStream()
        val buffer=ByteArray(8192)
        while(true){
            val n=src.read(buffer)
            if(n<0)break
            require(dest.size()+n<=ProgressCodec.MAX_BYTES)
            dest.write(buffer,0,n)
        }
        String(dest.toByteArray(),Charsets.UTF_8)
    }
}

@Composable
internal fun HistoryDialog(g:Game,close:()->Unit,choose:(String)->Unit) {
    var entries by remember { mutableStateOf(g.backups.history()) }
    var feedback by remember { mutableStateOf(g.backups.warning.orEmpty()) }
    GameAlertDialog(onDismissRequest=close,containerColor=Bg2,title={Glow("Локальні копії",19)},
        text={ Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text("Останній стан і до 6 попередніх копій. Видалення застосунку видалить і ці копії. Для перенесення збережи прогрес у файл.",
                color=NeonSoft,fontSize=12.sp)
            SmallBtn("Створити копію зараз",Modifier.fillMaxWidth()){
                feedback=if(g.backups.checkpoint("manual")) "Копію збережено" else "Не вдалося записати копію"
                entries=g.backups.history()
            }
            if(feedback.isNotBlank())Text(feedback,color=Gold,fontSize=12.sp)
            for(point in entries) {
                val gear=GearData.decode(point.fields.getValue("gear") as String)
                Column(Modifier.fillMaxWidth().background(Color(0xff231736),androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                    .clickable { choose(ProgressCodec.encode(point.fields)) }.padding(12.dp)){
                    Text(point.reason,color=Gold,fontSize=14.sp)
                    Text(dateLabel(point.time),color=Color.White,fontSize=13.sp)
                    Text("Рівень ${point.level} · ${gear.gold} зол. · ${gear.items.size} речей",color=NeonSoft,fontSize=12.sp)
                }
            }
        }},confirmButton={TextButton(onClick=close){Text("Закрити",color=Gold)}})
}

@Composable
internal fun RecoveryScreen(store:ProgressFiles,reload:()->Unit) {
    val ctx=LocalContext.current
    var pending by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf("") }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null){
            val text=runCatching { ctx.progressText(uri) }.getOrNull()
            if(text!=null && ProgressCodec.parse(text)!=null)pending=text
            else error="Не вдалося перевірити копію. Вибери інший файл."
        }
    }
    Column(Modifier.fillMaxSize().background(Bg1).padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement=Arrangement.spacedBy(14.dp,Alignment.CenterVertically)){
        Glow("Відновлення прогресу")
        Text("Основне збереження не вдалося прочитати. Автозапис зупинено, щоб не затерти дані.",color=Color.White)
        SmallBtn("Спробувати ще раз",Modifier.fillMaxWidth(),onClick=reload)
        SmallBtn("Вибрати файл прогресу",Modifier.fillMaxWidth()){picker.launch(arrayOf("*/*"))}
        Text(error,color=Gold)
    }
    pending?.let { data ->
        GameAlertDialog(onDismissRequest={pending=null},title={Text("Відновити прогрес?")},
            text={Text("Файл замінить пошкоджені дані на пристрої.")},
            confirmButton={ TextButton(onClick={
                pending=null
                if(store.restore(data,true))reload() else error="Запис не вдався. Перевір вільне місце."
            }){Text("Відновити")} },
            dismissButton={TextButton(onClick={pending=null}){Text("Скасувати")}})
    }
}

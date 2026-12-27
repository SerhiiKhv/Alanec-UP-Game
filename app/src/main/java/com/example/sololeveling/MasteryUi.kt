package com.example.sololeveling

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val DamageType.short get()=if(this==DamageType.WATER)"Вода" else label
internal val DamageType.tint get()=when(this){
    DamageType.FIRE -> 0xffff7845
    DamageType.WATER -> 0xff74d5ff
    DamageType.LIGHTNING -> 0xff9ca3ff
    DamageType.LIGHT -> 0xffffd464
    DamageType.DARK -> 0xffcf8aff
    DamageType.POISON -> 0xffabed72
    else -> 0xffe1d4ff
}.toInt()
private val faces=intArrayOf(R.drawable.rise_face_0,R.drawable.rise_face_1,R.drawable.rise_face_2,R.drawable.rise_face_3,R.drawable.rise_face_4,R.drawable.rise_face_5)
private val nightForms=intArrayOf(R.drawable.rise_0,R.drawable.rise_1,R.drawable.rise_2,R.drawable.rise_3,R.drawable.rise_4,R.drawable.rise_5)
private val dayForms=intArrayOf(R.drawable.rise_day_0,R.drawable.rise_day_1,R.drawable.rise_day_2,R.drawable.rise_day_3,R.drawable.rise_day_4,R.drawable.rise_day_5)
internal val PathForm.face get()=faces[ordinal]
internal fun PathForm.scene(day:Boolean)=(if(day)dayForms else nightForms)[ordinal]
internal val BattleWorld.stage get()=artisan.form?.stage(build,records) ?: 0
internal val BattleWorld.activeTitle get()=if(stage==2)artisan.form?.finalTitle else artisan.form?.title

@Composable
internal fun FormsScreen(g:Game,back:()->Unit) {
    BackHandler(onBack=back)
    val w=g.battleWorld
    val active=w.artisan.form
    val forms=PathForm.values()
    var selected by rememberSaveable { mutableIntStateOf(active?.ordinal ?: forms.maxBy { it.ranks(w.build) }.ordinal) }
    val f=forms[selected]
    val stage=f.stage(w.build,w.records)
    val tone=Color(f.color)
    val shape=RoundedCornerShape(13.dp)
    Column(Modifier.fillMaxSize().padding(horizontal=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick=back){Text("‹  Навички",color=Gold)}
            Glow("Пробудження",19)
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
            forms.forEachIndexed { i,form ->
                val border=when(form){ f->tone;active->Gold;else->Color(0xff564367) }
                Image(painterResource(form.face),form.branch.label,
                    Modifier.weight(1f).aspectRatio(1f).clip(shape).border(if(i==selected)3.dp else 1.dp,border,shape)
                        .clickable { selected=i },contentScale=ContentScale.Crop)
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Box(Modifier.fillMaxWidth().height(278.dp).clip(shape).background(Brush.horizontalGradient(
                listOf(Color(0xff10091d),tone.copy(alpha=.35f),Color(0xff10091d)))),contentAlignment=Alignment.Center) {
                Image(painterResource(f.scene(climate(LocalWorldTime.current).daylight)),f.title,
                    Modifier.fillMaxHeight(),contentScale=ContentScale.FillHeight)
                Text(f.branch.label,Modifier.align(Alignment.TopStart).padding(9.dp)
                    .background(Color(0xdf130e20),shape).padding(9.dp),color=tone,fontWeight=FontWeight.Bold)
            }
            Text("${f.title}  →  ${f.finalTitle}",color=tone,fontWeight=FontWeight.Bold,fontSize=17.sp)
            Text(f.bonus,color=Color.White,fontSize=14.sp)
            val n=f.ranks(w.build)
            val wins=w.records.wins
            Text("I   Сума рівнів навичок гілки ${minOf(n,2)}/2 · Перемоги ${minOf(wins,3)}/3",
                color=if(stage>=1)Gold else NeonSoft,fontSize=13.sp)
            Text("II   Рівні навичок ${minOf(n,5)}/5 · Перемоги ${minOf(wins,10)}/10 · Боси ${minOf(w.records.bosses,1)}/1",
                color=if(stage==2)Gold else NeonSoft,fontSize=13.sp)
            Text("Активна форма · ${w.activeTitle ?: "Базова"}",color=Gold,fontSize=14.sp)
            Text("Форму можна змінити поза боєм. Для цього образу потрібні 4 речі з комплекту «${GearCatalog.setName(f.ordinal+2)}».",color=Dim,fontSize=12.sp)
        }
        FightButton(when { w.battle!=null->"Заверши бій"; active==f->"Повернути базову форму";stage==0->"Умови не виконано";else->"Активувати форму" },
            w.battle==null && (stage>0 || active==f),Modifier.fillMaxWidth().padding(bottom=8.dp)){
            g.chooseForm(if(active==f)null else f)
        }
    }
}

@Composable
internal fun ReactionGuide() {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Panel {
        TextButton(onClick={expanded=!expanded}) { Text("Взаємодія стихій  "+if(expanded)"−" else "+",color=Gold,fontWeight=FontWeight.Bold) }
        if(expanded) {
            Text("Влучання залишає мітку на 3 ходи цілі. Другий елемент у будь-якому порядку активує реакцію й знімає мітку. Інша стихія замінює її.",color=Color.White,fontSize=13.sp)
            Reaction.values().forEach { r ->
                Text("${r.a.short} + ${r.b.short}  ·  ${r.title}",Modifier.padding(top=8.dp),color=Color(r.b.tint),fontSize=14.sp)
                Text("+${r.bonus}% до удару${r.detail}",color=NeonSoft,fontSize=13.sp)
            }
        }
    }
}

@Composable
internal fun FormulaList(g:Game,runes:Boolean){
    val world=g.battleWorld
    val a=world.artisan
    val busy=world.battle!=null
    Panel {
        Glow(if(runes)"Руни зброї" else "Алхімія",18)
        Text(if(runes)"Встав до двох рун. Вони чергуються після влучних звичайних атак. Вони залишаються в слотах після зміни зброї."
            else "Підготуй один еліксир. Він витратиться на початку наступного бою й діятиме до його кінця. На арені запас зберігається.",
            color=NeonSoft,fontSize=13.sp)
        val ready=if(runes)a.sockets.joinToString(" → "){it.type!!.short} else a.prepared?.title.orEmpty()
        Text("Готово · ${ready.ifEmpty { "—" }}",color=Gold,fontWeight=FontWeight.Bold)
        if(runes && a.sockets.size==2) {
            val pair=a.sockets.mapNotNull { it.type }
            val combo=Reaction.values().find { it.a in pair && it.b in pair }
            Text(if(combo==null)"Ці руни не створюють реакції між собою." else "${combo.title} · +${combo.bonus}%${combo.detail}",
                color=if(combo==null)Dim else Color.White,fontSize=13.sp)
        }
        if(runes && g.gear.items.none { it.slot==0 && it.eq && !it.broken }) Text("Споряди справну зброю, щоб руни діяли.",color=Gold)
        if(busy)Text("Зміни доступні після бою.",color=Gold)
    }
    if(runes)ReactionGuide()
    Formula.values().filter { it.rune==runes }.forEach { f ->
        val count=a.count(f)
        val on=if(runes) f in a.sockets else a.prepared==f
        Panel {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Pic(skillIconResource(f.icon),45)
                Column(Modifier.weight(1f)){
                    Text(f.title,color=f.type?.let { Color(it.tint) } ?: Gold,fontSize=16.sp,fontWeight=FontWeight.Bold)
                    Text(f.type?.short ?: f.effect,color=NeonSoft,fontSize=13.sp)
                }
                if(!runes)Text("× $count",color=Color.White)
            }
            if(!runes || count==0) {
                for(m in MaterialDrop.values()){
                    val need=f.ingredients[m.name] ?: continue
                    val have=world.materials.countOf(m)
                    Text("${m.title} · $have/$need",color=if(have>=need)Color.White else Color(0xffffaa99),fontSize=13.sp)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top=7.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                if(!runes || count==0)FightButton(if(count>=20)"Запас повний" else (if(runes)"Викувати" else "Зварити")+" · ${f.cost} зол.",
                    world.make(g.gear,f)!=null,Modifier.weight(1f),Color(0xff34597a)){g.makeFormula(f)}
                if(count>0) {
                    val full=runes && !on && a.sockets.size>=2
                    FightButton(when { on->"Зняти";full->"Слоти зайняті";runes->"Вставити";else->"Підготувати" },
                        !busy && !full,Modifier.weight(1f),if(on)Color(0xff714150) else Color(0xff236b5b)){g.toggleFormula(f)}
                }
            }
        }
    }
}

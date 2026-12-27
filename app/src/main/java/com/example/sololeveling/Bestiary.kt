package com.example.sololeveling

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun WorldAlmanac(now:Long) {
    val climate=climate(now)
    val cycle=climate.cycle
    val active=cycle.event
    val season=listOf("Зима","Весна","Літо","Осінь")[climate.season]
    Panel {
        Text("$season  ·  ${climate.sun.label}  ·  ${climate.sky.label}",color=NeonSoft,fontSize=13.sp)
        if(active!=null) {
            Glow(active.title,19)
            Text(active.story,color=Color.White,fontSize=14.sp)
            Text(active.effect,color=Gold,fontSize=13.sp)
            Text("До завершення · ${duration(cycle.until-now)}",color=NeonSoft,fontSize=13.sp)
        } else Text("${cycle.next.title} · через ${duration(cycle.until-now)}",color=Gold)
    }
}

private fun EnemyRole.lore()=when(this) {
    EnemyRole.FROST -> "Мара вирізьбила спис із криги підземного озера." to "Першим і кожним третім ходом після нього б’є крижаною голкою та може сповільнити. Вразлива до вогню."
    EnemyRole.EMBER -> "Таур стерегтиме підземну кузню, доки не згасне жар у його грудях." to "На другому ході з кожних трьох може підпалити палаючою сокирою. Використай воду."
    EnemyRole.GRUNT -> "За старими переказами, Тінь з’являється там, де згас останній ліхтар." to "Б’є звичайною атакою. Особливо вразлива до світла."
    EnemyRole.TANK -> "Колись кам’яні велетні тримали на плечах склепіння цитаделі." to "На другому ході з кожних трьох відновлює щит. Вода руйнує камінь."
    EnemyRole.ASSASSIN -> "Подорожні впізнають Привида за кроками, які лунають позаду в тумані." to "Висока швидкість і 7% ухилення. Застосуй світло чи блискавку."
    EnemyRole.MAGE -> "Кристали печер досі зберігають уривки його заклинань." to "Дає хід на відповідь перед вогняним вибухом. Влуч вогнем під час підготовки або зірви її мовчанням."
    EnemyRole.HEALER -> "Він давав обітницю в храмі, від якого лишилися тільки колони." to "На непарному ході лікує пораненого союзника з менш ніж половиною HP."
    EnemyRole.BERSERK -> "Воїн зберіг лють останнього бою навіть після смерті." to "Коли HP менше половини, його удар стає на 35% сильнішим."
    EnemyRole.BOSS -> "Вартовий пам’ятає, хто першим відчинив ворота між світами." to "За два ходи зламай щит або влуч у слабке місце. Від першої фази до третьої це блискавка, вода й світло. Нижче 30% HP удар посилюється до ×2,5."
    EnemyRole.HERO -> error("Hero is not a monster")
}

@Composable
internal fun Bestiary(book:Map<String,Int>) {
    var selected by rememberSaveable { mutableStateOf("") }
    val roles=EnemyRole.values().filter { it!=EnemyRole.HERO }
    Text("Досліджено ${roles.count { it.name in book }} із ${roles.size}",color=Gold,fontSize=14.sp)
    roles.forEach { role ->
        val count=book[role.name]
        val open=role.name==selected
        val shape=RoundedCornerShape(15.dp)
        Column(Modifier.fillMaxWidth().background(Color(0xff20152f),shape)
            .border(1.dp,if(open)Gold else Color(0xff64477e),shape).padding(10.dp),
            verticalArrangement=Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth().clickable(enabled=count!=null) { selected=if(open)"" else role.name },
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Pic(if(count==null) R.drawable.ic_atlas else monsterIcon(role),52)
                Column(Modifier.weight(1f)) {
                    Text(if(count==null)"Невідома істота" else role.label,color=if(count==null) Dim else NeonSoft,
                        fontWeight=FontWeight.Bold,fontSize=16.sp)
                    if(count!=null) Text(if(count>=25)"$count перемог · +3% шкоди" else "Перемог · $count",
                        color=if(count>=25) Gold else Color.White,fontSize=12.sp)
                }
                if(count!=null) Text(if(open)"−" else "+",color=Gold,fontSize=22.sp)
            }
            if(open && count!=null) {
                val (story,tactic)=role.lore()
                if(count>=1) {
                    Text(story,color=Color.White,fontSize=14.sp)
                    val model=Fighter("book",role,1,1,atk=0.0,magic=0.0,defense=0.0,resist=0.0,speed=0.0)
                    val elements=DamageType.values().filter { model.damageResist(it)!=0 }
                    Text(elements.joinToString("  ·  ") {
                        val n=model.damageResist(it)
                        "${it.label} ${if(n>0)"+" else ""}$n%"
                    },color=NeonSoft,fontSize=13.sp)
                }
                if(count>=5)Text(tactic,color=Color.White,fontSize=14.sp)
                if(count>=10) {
                    val mat=if(role==EnemyRole.BOSS)"Усі три матеріали" else MaterialDrop.fromRole(role).title
                    Text("Здобич · $mat. Рідкість артефакту залежить від рівня героя й складності події.",color=Gold,fontSize=13.sp)
                }
                if(count<25) {
                    val next=when { count<1->"1 · історія й опори";count<5->"5 · тактика";count<10->"10 · здобич";else->"25 · +3% шкоди цьому виду" }
                    Text("Наступне відкриття · $next",color=Gold,fontSize=12.sp)
                }
            }
        }
    }
}

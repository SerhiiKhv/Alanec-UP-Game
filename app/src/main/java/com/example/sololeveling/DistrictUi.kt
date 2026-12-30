package com.example.sololeveling

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlinx.coroutines.delay

import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource

internal val districts=linkedMapOf(
    "tavern" to ("Таверна" to R.drawable.plaza_district_0),
    "library" to ("Бібліотека" to R.drawable.plaza_district_2),
    "temple" to ("Храм" to R.drawable.plaza_district_3),
    "bank" to ("Банк" to R.drawable.plaza_district_1),
    "forge" to ("Кузня Брана" to R.drawable.market_vendor_0),
    "garden" to ("Сад алхіміка" to R.drawable.plaza_district_4),
    "stable" to ("Стійла" to R.drawable.plaza_district_5),
    "coliseum" to ("Колізей" to R.drawable.cinema_coliseum),
    "dark" to ("Чорний ринок" to R.drawable.district_dark),
    "palace" to ("Королівський палац" to R.drawable.wide_capital)
)
@Composable
internal fun CityDirectory(close:()->Unit,open:(String)->Unit){
    val places=linkedMapOf("meetings" to "Зустрічі на площі","guild" to "Гільдія","home" to "Маєток","market" to "Ринкова площа")+
        stallSites.associate { it.id to it.title }+
        (if(climate(LocalWorldTime.current).cycle.event==Omen.CARAVAN)mapOf("caravan" to "Караван") else emptyMap())+
        districts.filterKeys { it!="forge" }.mapValues{it.value.first}
    GameAlertDialog(onDismissRequest=close,title={Glow("Місця столиці")},
        containerColor=Color(0xff170d29),
        text={Column(Modifier.verticalScroll(rememberScrollState())){
            places.forEach{ (id,name)->
                val closed=id=="dark" || id=="palace"
                Row(Modifier.fillMaxWidth().clickable {open(id)}.heightIn(min=46.dp),
                    verticalAlignment=Alignment.CenterVertically){
                    Text(name,Modifier.weight(1f),color=if(closed)NeonSoft else Color.White)
                    Text(when(id){"library"->"Хроніки";"coliseum"->"Арена";"dark","palace"->"Зачинено";else->"›"},color=Gold,fontSize=13.sp)
                }
                HorizontalDivider(color=NeonSoft.copy(alpha=.14f))
            }
        }},confirmButton={TextButton(onClick=close){Text("Закрити",color=Gold)}})
}
@Composable
private fun DistrictCard(title:String,body:@Composable ColumnScope.()->Unit){
    Panel {
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Glow(title,16,Gold)
            body()
        }
    }
}

@Composable
internal fun DistrictView(g:Game,id:String,place:Pair<String,Int>,back:()->Unit,chronicles:()->Unit) {
    val now=LocalWorldTime.current
    val w=g.battleWorld
    val s=w.district
    val day=remember(now,g){g.cityDay}
    var tab by rememberSaveable(id){mutableIntStateOf(0)}
    val library=id=="library"
    LaunchedEffect(library){if(library)while(true){g.refreshBattles();delay(30000)}}
    var selected by rememberSaveable(id){mutableIntStateOf(-1)}
    Box(Modifier.fillMaxSize()){
        InteriorArt(place.second)
        RoomLife(id,place.second,selected>=0)
        SceneTitle(place.first,back){
            if(id !in listOf("palace","dark","coliseum")){
                Row(Modifier.folio().padding(7.dp),verticalAlignment=Alignment.CenterVertically){
                    Pic(R.drawable.ic_gold,17)
                    Text(" ${g.gear.gold}",color=Gold,fontSize=13.sp)
                }
            }
        }
        when(id){
            "library"->{
                Spot(.49f,.72f,"Хроніки героя",action=chronicles)
                Spot(.86f,.57f,"Кодекс світу"){selected=0}
            }
            "stable"->{
                // The left two stalls share a rail, so stagger the two nameplates.
                fun name(i:Int)=steeds[i].substringAfter("· ")+if(i==s.mount)"  ✓" else ""
                Spot(.095f,.69f,name(1)){selected=1}
                Spot(.33f,.86f,name(2)){selected=2}
                Spot(.81f,.73f,name(0)){selected=0}
            }
            "garden"->s.beds.forEachIndexed { i,b->
                Spot(.09f+.41f*i,if(i==1).68f else .86f,when {
                    b==null->"Грядка ${i+1}"
                    now>=b.ready->"Зібрати · ${i+1}"
                    else->b.crop.title
                }){selected=i}
            }
            "temple"->{
                Spot(.48f,.58f,"Молитва"){selected=0}
                Spot(.88f,.82f,"Очищення"){selected=1}
            }
            "bank"->Spot(.85f,.62f,"Сховище · ${s.bank}",R.drawable.ic_gold){selected=0}
            "tavern"->{
                Spot(.5f,.54f,"Запитати Нелю"){selected=0}
                Spot(.15f,.84f,if(s.jobDay==day && s.done && s.job!=null)"Забрати платню" else "Доручення"){selected=1}
            }
            "coliseum"->{
                Spot(.49f,.45f,"Кубок столиці · ${s.score(day)}/3"){selected=0}
                Spot(.16f,.8f,"Тренування"){selected=1}
            }
            "forge"->Spot(.45f,.78f,"Гартування"){selected=0}
            else->Spot(.5f,.7f,"Зачинено"){selected=0}
        }
        if(selected<0)return@Box
        val close={selected=-1}
        val busy=w.battle!=null || w.result!=null
        when(id){
            "library"->ReadingSheet("Кодекс світу",close,width=770.dp,
                sections=listOf("Події","Історія","Заклинання","Бестіарій","Бій","Фрагменти"),
                selected=tab,select={tab=it}){
                if(busy)Passage("Спершу заверши бій у Локаціях.",Gold)
                LibraryPages(g,tab,now)
            }
            "tavern"->ReadingSheet(if(selected==0)"Господиня Неля" else "Доручення таверни",
                close,width=530.dp,atTable=selected==0){
                if(busy && selected==1)Passage("Спершу заверши бій у Локаціях.",Gold)
                Tavern(g,day,now,selected)
            }
            else->InteriorSheet(place.first,close){
                if(busy)LifeCaption("Спершу заверши бій у Локаціях.",Gold)
                when(id){
                    "forge"->MasterForge(g)
                    "garden"->Garden(g,now,selected)
                    "bank"->Bank(g)
                    "temple"->Temple(g,selected)
                    "stable"->{
                        LifeCaption("Обери скакуна для майбутніх мандрівок. Нині всі шляхи доступні й пішки.")
                        steeds.forEachIndexed {i,title->
                            if(i!=selected)return@forEachIndexed
                            val bought=s.owned and (1 shl i)!=0
                            DistrictCard(title){
                                if(i==s.mount)LifeCaption("Осідлано",Gold)
                                else LifeButton(if(bought)"Осідлати" else "Придбати й осідлати · ${stablePrices[i]} зол.",Modifier.fillMaxWidth(),bought || g.gear.gold>=stablePrices[i]){
                                    g.cityAction(s,CityOrder(Service.MOUNT,i))
                                }
                            }
                        }
                    }
                    "coliseum"->{
                        val wins=s.score(day)
                        if(selected==0)DistrictCard("Кубок столиці · $wins/3"){
                            Bar(wins/3f)
                            roundRules.forEachIndexed{i,t->LifeCaption((if(i<wins)"✓ " else "${i+1}. ")+t,if(i==wins)Gold else NeonSoft)}
                            LifeCaption("До опівночі виграй три бої поспіль. Нагорода раз на день — 140 золота й 2 уламки.")
                            LifeCaption("Поразка або відступ скидають серію. У фіналі вони також накладають Тінь арени на три бої поза Колізеєм.")
                            if(wins<3)LifeButton("Раунд ${wins+1}",Modifier.fillMaxWidth()){g.startBattle("coliseum")}
                            else LifeCaption("Кубок здобуто. Нова серія завтра.",Gold)
                        }
                        if(selected==1)DistrictCard("Тренувальна арена"){
                            LifeCaption("Необмежені бої без нагород і витрат благословень.")
                            LifeButton("Тренуватися",Modifier.fillMaxWidth()){g.startBattle("training")}
                        }
                        CombatLevelPanel(g)
                    }
                    "dark"->DistrictCard("Зачинено"){ LifeCaption("За цією брамою торгуватимуть рідкісними й проклятими речами.") }
                    "palace"->DistrictCard("Аудієнції призупинено"){ LifeCaption("Згодом тут відкриються королівська історія та завдання для досвідчених героїв.") }
                }
            }
        }
    }
}

@Composable
private fun LibraryPages(g:Game,tab:Int,now:Long){
    val w=g.battleWorld
    val s=w.district
    when(tab){
    0->{WorldAlmanac(now);WorldNotes(w,now)}
    1->{
        ReadingBlock("I · Перший міст"){Passage("До появи столиці ріка розділяла два поселення. Щовесни течія забирала дерев’яний міст. Тоді каменярі обох берегів висікли по половині арки. На стику досі видно два герби.")}
        ReadingBlock("II · Ніч Зорепаду"){Passage("Коли перша зоря торкнулася води, у вікнах бібліотеки спалахнули літери. Вранці за містом знайшли розлом. Відтоді писарі записують час появи кожного проходу.")}
        ReadingBlock("III · Кубок варти"){Passage("Перші загони варти сперечалися, хто піде в розлом. Щоб обрати загін, на піску накреслили коло й провели три поєдинки. Коло стало Колізеєм, а звичай зберігся.")}
    }
    2->{
        Passage("Одне підготовлене заклинання діє автоматично в боях поза Колізеєм. Зміна вивчених заклинань безкоштовна.")
        chants.forEachIndexed{i,t->
            ReadingBlock(t){
                Passage(chantEffects[i])
                val learned=s.known and (1 shl i)!=0
                if(s.prepared==i+1)Passage("Підготовлено",Gold)
                else LifeButton(if(learned)"Підготувати" else "Вивчити й підготувати · 150 зол.",Modifier.fillMaxWidth(),learned || g.gear.gold>=150){
                    g.cityAction(s,CityOrder(Service.SPELL,i))
                }
            }
        }
    }
    3->Bestiary(w.bestiary)
    4->{
        ReadingBlock("Мистецтво бою"){
            Passage("Бос дає два ходи на відповідь, Чаклун — один. Торкнися попередження, щоб оглянути ціль. Ультимативна навичка не витрачає хід.")
            Passage("Влучання у слабке місце під час підготовки додає 30% шкоди й зриває удар. Для боса це блискавка, у другій фазі вода, у третій світло. Для Чаклуна — вогонь.")
            Passage("Проти щита всі класи мають «Пробиття» у навичках за 15 MP. Зламаний щит перериває підготовку й знижує захист і магічний опір на 40% на два ходи ворога.")
            Passage("Коли ворог без щита має 15% HP або менше, базова атака стає завершальною й завдає на 45% більше шкоди.")
        }
        ReactionGuide()
    }
    5->{
        Text("Знайдені фрагменти",color=Gold,fontSize=16.sp,fontWeight=FontWeight.SemiBold)
        Text("Збирайте фрагменти в розломах. Вони можуть підказати невідомі шляхи розвитку.",color=Dim)
        if(w.records.hints.isEmpty()) Panel { Text("Поки що немає знайдених фрагментів.",color=Dim) }
        w.records.hints.sorted().forEach { index -> SkillBook.hints.getOrNull(index)?.let { hint -> Panel { Text(hint,color=NeonSoft) } } }
    }
}

}

@Composable
private fun Tavern(g:Game,day:Long,now:Long,index:Int){
    val s=g.battleWorld.district
    val event=worldCycle(now).event
    val rumors=listOf("Чула, у саду з місячної лілії отримують есенцію. Вона розквітає всього за дві години.",
        "У гільдії кажуть, що патруль зменшує небезпеку відразу на 50 пунктів.",
        "Бран гартує навіть старі речі. Для зброї прихопи ікла, а для броні — пластини.")
    if(index==0){
        event?.let { Text(it.title,color=Gold,fontWeight=FontWeight.SemiBold,fontSize=16.sp) }
        Text("«"+(event?.effect ?: rumors[(day%3).toInt()])+"»",
            color=Ivory,fontSize=17.sp,lineHeight=24.sp)
        return
    }
    if(s.jobDay==day && s.job==null){Passage("Сьогодні платню вже отримано. Заходь завтра!",Gold);return}
    Passage(if(s.jobDay==day)"Забери платню до опівночі." else "Обери одне доручення. Встигни виконати його й забрати платню до опівночі.",NeonSoft)
    Errand.values().forEach { j->
        val active=s.jobDay==day && s.job==j
        if(active || s.jobDay<day)ReadingBlock(j.who){
            Passage(j.task,Color.White)
            Passage("Платня   ·   ${j.gold} золота   ·   ${j.mat.title} ×2",Gold)
            when {
                active && s.done->LifeButton("Забрати платню",Modifier.fillMaxWidth()){g.cityAction(s,CityOrder(Service.CLAIM))}
                active->Passage("Доручення прийнято",Color(0xffa5ebcd))
                j==Errand.DUEL && s.score(day)==3->Passage("Кубок уже здобуто")
                else->LifeButton("Взяти доручення",Modifier.fillMaxWidth()){g.cityAction(s,CityOrder(Service.TAKE,j.ordinal))}
            }
        }
    }
}

@Composable
private fun Bank(g:Game){
    val s=g.battleWorld.district
    var amount by rememberSaveable { mutableStateOf("") }
    val n=amount.toIntOrNull()?:0
    fun apply(service:Service){g.cityAction(s,CityOrder(service,n));amount=""}
    DistrictCard("На рахунку · ${s.bank}"){
        LifeCaption("У гаманці · ${g.gear.gold}. Відкладене золото не витрачається під час покупок.")
        OutlinedTextField(value=amount,onValueChange={ if(it.length<=10 && it.all{c->c in '0'..'9'})amount=it },
            modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Сума в золоті")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            LifeButton("Внести",Modifier.weight(1f),n in 1..g.gear.gold){apply(Service.DEPOSIT)}
            LifeButton("Зняти",Modifier.weight(1f),n in 1..s.bank){apply(Service.WITHDRAW)}
        }
    }
    DistrictCard("Ціль накопичення"){
        if(s.goal>0){
            LifeCaption("${s.bank} / ${s.goal}",Color.White)
            Bar(s.bank.toFloat()/s.goal)
            LifeCaption(if(s.bank>=s.goal)"Цілі досягнуто!" else "Залишилось ${s.goal-s.bank} золота")
        } else LifeCaption("Введи бажану суму вище й збережи ціль.")
        LifeButton(if(n>0)"Ціль · $n зол." else "Задати ціль",Modifier.fillMaxWidth(),n>0){apply(Service.GOAL)}
        if(s.goal>0)TextButton(onClick={g.cityAction(s,CityOrder(Service.GOAL))}){Text("Скинути ціль",color=NeonSoft)}
    }
}

@Composable
private fun Garden(g:Game,now:Long,index:Int){
    val s=g.battleWorld.district
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val crop=Crop.values()[selected]
    DistrictCard("Насіння"){
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            Crop.values().forEachIndexed {i,c->LifeOption(c.title,i==selected,Modifier){selected=i}}
        }
        LifeCaption("${crop.hours} год · ${crop.mat.title} ×3",Color.White)
    }
    s.beds.forEachIndexed {i,b->
        if(i!=index)return@forEachIndexed
        DistrictCard("Грядка ${i+1} · "+(b?.crop?.title?:"вільна")){
            if(b==null)LifeButton("Посадити · ${crop.cost} зол.",Modifier.fillMaxWidth(),g.gear.gold>=crop.cost){
                g.cityAction(s,CityOrder(Service.PLANT,i,crop))
            } else {
                LifeCaption(b.crop.mat.title+" ×3")
                if(now>=b.ready)LifeButton("Зібрати врожай",Modifier.fillMaxWidth()){g.cityAction(s,CityOrder(Service.HARVEST,i))}
                else {
                    Bar(1f-(b.ready-now).toFloat()/(b.crop.hours*HOUR))
                    LifeCaption("До збору · "+duration(b.ready-now))
                }
            }
        }
    }
}

@Composable
private fun Temple(g:Game,index:Int){
    val s=g.battleWorld.district
    if(index==1)DistrictCard("Очищення"){
        if(s.curse==0)LifeCaption("На тобі немає проклять.")
        else {
            LifeCaption("Тінь арени · −5% до атаки й магії. Залишилося боїв · ${s.curse}")
            LifeButton("Зняти прокляття · 25 зол.",Modifier.fillMaxWidth(),g.gear.gold>=25){g.cityAction(s,CityOrder(Service.CLEANSE))}
        }
    }
    if(index==1)return
    LifeCaption("Одна молитва діє на три наступні бої. Благословення та прокляття не діють у Колізеї.")
    prayers.forEachIndexed {i,title->
        DistrictCard(title){
            LifeCaption(if(i==0)"+5% до атаки й магії" else "Початковий щит на 10% HP")
            if(s.prayer==i+1)LifeCaption("Діє ще боїв · ${s.charges}",Gold)
            else if(s.charges==0)LifeButton("Благословення · 45 зол.",Modifier.fillMaxWidth(),g.gear.gold>=45){g.cityAction(s,CityOrder(Service.PRAY,i))}
        }
    }
}

@Composable
internal fun MasterForge(g:Game){
    val gear=g.gear
    val items=remember(gear.items){gear.items.sortedByDescending { it.eq }}
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    var picker by remember { mutableStateOf(false) }
    val item=items.firstOrNull { it.id==selected }?:items.firstOrNull()
    val w=g.battleWorld
    DistrictCard("Майстерне гартування"){
        LifeCaption("Бран підвищує якість на 5 пунктів за раз, щонайбільше до 120%. Рівень покращення зберігається.")
        if(item==null)LifeCaption("У тебе ще немає спорядження.")
        else {
            Row(verticalAlignment=Alignment.CenterVertically){
                GearArt(item,Modifier.size(56.dp))
                Column(Modifier.weight(1f).padding(start=8.dp)){
                    LifeCaption(item.name,Color.White)
                    LifeCaption("${item.quality}% · "+item.statText())
                }
            }
            LifeButton("Вибрати річ",Modifier.fillMaxWidth()){picker=true}
            val mat=MaterialDrop.forSlot(item.slot)
            val need=item.tier+2
            val have=w.materials.countOf(mat)
            when {
                item.quality>=120 ->LifeCaption("Найвища якість",Gold)
                item.broken ->LifeCaption("Спершу відремонтуй річ.")
                g.level<GearInfo.minLevel[item.tier]->LifeCaption("Потрібен рівень ${GearInfo.minLevel[item.tier]}")
                else->{
                    LifeCaption("Після гартування · ${item.polished.quality}%\n${item.polished.statText()}",Gold)
                    LifeCaption("${mat.title} · $have/$need")
                    LifeButton("Загартувати · ${item.polishCost} зол.",Modifier.fillMaxWidth(),gear.gold>=item.polishCost && have>=need){
                        g.cityAction(w.district,CityOrder(Service.POLISH,item=item))
                    }
                }
            }
        }
    }
    if(picker)GameAlertDialog(onDismissRequest={picker=false},title={Glow("Спорядження")},containerColor=Color(0xff170d29),
        text={LazyColumn(Modifier.heightIn(max=420.dp)){
            items(items,key={it.id}){it->
                Row(Modifier.fillMaxWidth().clickable{selected=it.id;picker=false}.padding(vertical=7.dp),verticalAlignment=Alignment.CenterVertically){
                    GearArt(it,Modifier.size(48.dp))
                    Column(Modifier.weight(1f).padding(start=8.dp)){
                        LifeCaption(it.name,if(it.eq)Gold else Color.White)
                        LifeCaption("${it.quality}% · +${it.upg}"+if(it.eq)" · на герої" else "")
                    }
                }
            }
        }},confirmButton={TextButton(onClick={picker=false}){Text("Закрити",color=Gold)}})
}

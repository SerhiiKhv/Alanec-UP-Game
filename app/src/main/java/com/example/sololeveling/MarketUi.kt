package com.example.sololeveling

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

private data class Merchant(
    val shop: String, val person: String, val art: Int, val accent: Color,
    val lines: List<String>, val soldOut: List<String>
)

private val merchants = listOf(
    Merchant("Кузня", "Коваль Бран", R.drawable.plaza_room_4, Color(0xFFFFB46B),
        listOf(
            "Приміряй руків’я. Добрий клинок має лягати в руку.",
            "Чуєш цей дзвін? Оце добра сталь.",
            "Не квапся. Зваж зброю в долоні.",
            "Цей клинок я гартував тричі.",
            "Дід навчив мене слухати метал."
        ),
        listOf("Розібрали все до останнього клинка.", "Час знову розпалювати горно.")),
    Merchant("Вежа магії", "Чаклунка Еліра", R.drawable.plaza_room_5, Color(0xFFE0B1FF),
        listOf(
            "Посох чи амулет? Поглянь, який відгукнеться на твою магію.",
            "Он той кристал світиться, коли ти поруч.",
            "Уночі руни читаються легше.",
            "Якщо почуєш шепіт, то це мої книги.",
            "Відчуваєш, як тремтить повітря?"
        ),
        listOf("Сьогодні всі чари знайшли господарів.", "Зазирни ще. Нові руни вже зріють.")),
    Merchant("Бронярня", "Бронярка Міра", R.drawable.plaza_room_6, Color(0xFF8CE8CD),
        listOf(
            "Від легких рукавиць до важких лат. Що підберемо?",
            "Підніми руку. Ремінь не тисне?",
            "Міцний шов часом рятує краще за сталь.",
            "Тихі кроки теж бувають зброєю.",
            "Ці лати я полірувала до самого світанку."
        ),
        listOf("Усі обладунки вже в дорозі.", "Трохи часу, і вітрина знову буде повна.")),
    Merchant("Ювелір", "Ювелір Каїр", R.drawable.plaza_room_7, Color(0xFFFFDA7E),
        listOf(
            "Спробуй цей перстень. А ось і підвіски з останнього каравану.",
            "Бірюза любить сонце. Підійди ближче до вікна.",
            "Піднеси камінь до світла. Бачиш іскру?",
            "У кожної прикраси є своя історія.",
            "Справжній блиск видно й при свічках."
        ),
        listOf("Остання прикраса щойно знайшла дім.", "Чекаю на караван. Заходь пізніше."))
)

/** A single animated caption above the lower edge of each shop portrait. */
@Composable
private fun MerchantSpeech(merchant: Merchant, soldOut: Boolean) {
    val lines = if (soldOut) merchant.soldOut else merchant.lines
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var resumed by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, _ ->
            resumed = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val entrance = remember(merchant, soldOut) { Animatable(0f) }
    var index by remember(merchant, soldOut) { mutableIntStateOf(0) }
    LaunchedEffect(merchant, soldOut, resumed) {
        entrance.snapTo(0f)
        if (!resumed) return@LaunchedEffect
        delay(350L)
        while (true) {
            entrance.animateTo(1f, tween(380))
            delay(7_000L)
            entrance.animateTo(0f, tween(460))
            delay(3_000L)
            index = (index + 1) % lines.size
        }
    }
    Text(lines[index],Modifier.graphicsLayer { alpha=entrance.value }
        .background(Color(0xC911091A),RoundedCornerShape(9.dp)).padding(8.dp),
        color=Color.White,fontSize=13.sp,lineHeight=17.sp,textAlign=TextAlign.Center)
}

private val parchment = Color(0xFFF6E6CC)
private val subtext = Color(0xFFD4C9DE)
private val shopInk = Color(0xFF141120)
private val marketDate = DateTimeFormatter.ofPattern("dd.MM.yyyy")
private fun restock(day: LocalDate, weekly: Boolean) =
    (if(weekly) day.with(TemporalAdjusters.next(DayOfWeek.MONDAY)) else day.plusDays(1)).format(marketDate) + " · 00:00"

@Composable
internal fun ShopTab(g:Game,vendor:Int,back:()->Unit,workshop:()->Unit) {
    val now=LocalWorldTime.current
    val air=climate(now)
    val caravan=vendor==4
    val m=merchants.getOrNull(vendor)
    val date=LocalDate.parse(g.day)
    val stock=remember(g,g.day,g.level,air.cycle,vendor){g.shopOffersNow(now).filter{it.vendor==vendor}}
    var weekly by rememberSaveable(vendor,g.day){mutableStateOf(stock.none{it.tier<2})}
    val display=stock.filter { caravan || (it.tier>=2)==weekly }
    var polish by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(g){while(true){g.refreshMarketDay();delay(15_000L)}}
    if(m==null && (!caravan || air.cycle.event!=Omen.CARAVAN)){
        LaunchedEffect(Unit){back()}
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val layout=ShopLayout(maxWidth.value,maxHeight.value,if(caravan)3 else vendor)
        val shelf=maxHeight-layout.top.dp
        val w=maxWidth
        val h=maxHeight
        Image(painterResource(m?.art ?: R.drawable.plaza_room_7),null,Modifier.matchParentSize(),
            contentScale=ContentScale.Crop,alignment=Alignment.BottomCenter)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to shopInk.copy(.56f),.23f to Color.Transparent,.82f to Color.Transparent,1f to shopInk.copy(.65f))))
        SceneTitle(m?.person ?: "Караван",back) {
            Box(Modifier.widthIn(max=128.dp).folio().padding(6.dp)){Wallet(g)}
            Marker("Майстерня",null,workshop)
        }
        if(m!=null) {
            Box(Modifier.align(Alignment.TopStart).padding(start=10.dp,top=50.dp).width(maxWidth*.29f).heightIn(max=(h-shelf-94.dp).coerceAtLeast(40.dp))){
                MerchantSpeech(m,stock.all {it.key in g.gear.shopBought})
            }
            Column(Modifier.align(Alignment.TopEnd).padding(top=49.dp,end=9.dp).width(maxWidth*.26f)
                .heightIn(max=(h-shelf-93.dp).coerceAtLeast(44.dp)).verticalScroll(rememberScrollState()),
                horizontalAlignment=Alignment.End) {
                if(vendor==0)Marker("Гартування"){polish=true}
                if(air.cycle.event==Omen.FAIR)Text("Свято · −15%",color=Gold,modifier=Modifier.folio().padding(5.dp))
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom=shelf+3.dp,start=10.dp,end=10.dp)
            .horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp),
            verticalAlignment=Alignment.CenterVertically){
            if(!caravan) {
                Chip("Сьогодні · "+stock.count{it.tier<2},!weekly){weekly=false}
                Chip("Тиждень · "+stock.count{it.tier>=2},weekly){weekly=true}
            }
            Text(if(caravan)"Від’їзд через "+duration(air.cycle.until-now)+" · −20%"
                 else "Оновлення · "+restock(date,weekly),Modifier.background(shopInk.copy(.85f),RoundedCornerShape(7.dp))
                .padding(5.dp),color=parchment,fontSize=11.sp)
        }
        key(vendor,weekly,g.day) {
            Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(shelf)
                .horizontalScroll(rememberScrollState()).widthIn(min=w).padding(horizontal=12.dp),
                horizontalArrangement=Arrangement.spacedBy(7.dp,Alignment.CenterHorizontally),verticalAlignment=Alignment.Top){
                if(display.isEmpty())Text("На цій полиці поки порожньо",color=parchment,modifier=Modifier.folio().padding(7.dp))
                val width=((w-24.dp)/display.size.coerceAtLeast(1)-7.dp).coerceIn(90.dp,147.dp)
                display.forEach { o -> key(o.key){
                    Box(Modifier.width(width).fillMaxHeight()){MarketOffer(g,o,m?.accent ?: Gold,layout.icon.dp,layout.labelGap.dp)}
                }}
            }
        }
        if(polish)InteriorSheet("Майстерне гартування",{polish=false}){ MasterForge(g) }
    }
}

@Composable
private fun MarketOffer(g:Game,o:Offer,accent:Color,icon:Dp,gap:Dp) {
    val item=o.preview
    val price=offerPrice(o,g.saleDiscount(LocalWorldTime.current))
    val sold=o.key in g.gear.shopBought
    val locked=g.level<o.minLevel
    val canBuy = !sold && !locked && g.gear.gold>=price
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().clickable(role=Role.Button,onClickLabel="Переглянути предмет"){open=true},
        horizontalAlignment=Alignment.CenterHorizontally){
        Box(Modifier.height(icon).fillMaxWidth(),contentAlignment=Alignment.BottomCenter){
            Box(Modifier.width(icon*.84f).height(icon*.12f).offset(y=icon*.045f)
                .background(Color(0x990A060E),androidx.compose.foundation.shape.CircleShape))
            GearArt(item,Modifier.size(icon),if(sold).4f else 1f,onCounter=true)
        }
        Spacer(Modifier.height(gap))
        Column(Modifier.fillMaxWidth().background(shopInk.copy(.91f),RoundedCornerShape(8.dp))
            .border(1.dp,tierColors[o.tier],RoundedCornerShape(8.dp)).padding(2.dp),
            horizontalAlignment=Alignment.CenterHorizontally){
            Text(item.name.substringBefore(" ·"),color=parchment,fontSize=11.sp,lineHeight=13.sp,
                maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Row(verticalAlignment=Alignment.CenterVertically) {
                if(!sold) Pic(R.drawable.ic_gold,14)
                Text(if(sold)"Продано" else " $price"+if(locked)" · Рів. ${o.minLevel}" else "",
                    color=if(sold)Dim else Gold,fontSize=11.sp,lineHeight=14.sp,maxLines=1)
            }
        }
    }
    if(open) AlertDialog(
        onDismissRequest={open=false},containerColor=shopInk,
        title={Text(item.name,color=parchment,fontSize=18.sp,fontWeight=FontWeight.Bold)},
        text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)) {
            GearArt(item,Modifier.size(104.dp).align(Alignment.CenterHorizontally))
            Text("${GearInfo.tierNames[o.tier]} · ${GearInfo.slotNames[o.slot]} · Якість 100%",color=subtext,fontSize=13.sp)
            Text(item.statText(),color=Color.White,fontWeight=FontWeight.Bold)
            SetDescription(g,item)
            item.passiveText()?.let { Text(it,color=NeonSoft,fontSize=13.sp) }
            if(g.level<GearInfo.minLevel[o.tier]) Text("Екіпірувати можна з рівня ${GearInfo.minLevel[o.tier]}.",color=Gold,fontSize=13.sp)
            Text(when {
                sold -> "Цей товар уже продано."
                locked -> "Купівля з рівня ${o.minLevel}."
                !canBuy -> "Бракує ${price-g.gear.gold} золота."
                else -> "Після купівлі залишиться ${g.gear.gold-price} золота."
            },color=parchment,fontSize=13.sp)
        }},
        dismissButton={ TextButton(onClick={open=false}) { Text("Назад",color=subtext) } },
        confirmButton={ Button(enabled=canBuy,onClick={g.buy(o,price);open=false},
            colors=ButtonDefaults.buttonColors(containerColor=accent,contentColor=shopInk,
                disabledContainerColor=Color(0xFF373044),disabledContentColor=subtext)) {
            Text(if(sold) "Продано" else "Купити за $price",fontWeight=FontWeight.Bold)
        }}
    )
}

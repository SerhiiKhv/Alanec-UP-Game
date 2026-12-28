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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import android.graphics.BitmapFactory
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    Merchant("Кузня", "Коваль Бран", R.drawable.market_vendor_0, Color(0xFFFFB46B),
        listOf(
            "Приміряй руків’я. Добрий клинок має лягати в руку.",
            "Чуєш цей дзвін? Оце добра сталь.",
            "Не квапся. Зваж зброю в долоні.",
            "Цей клинок я гартував тричі.",
            "Дід навчив мене слухати метал."
        ),
        listOf("Розібрали все до останнього клинка.", "Час знову розпалювати горно.")),
    Merchant("Вежа магії", "Чаклунка Еліра", R.drawable.market_vendor_1, Color(0xFFE0B1FF),
        listOf(
            "Посох чи амулет? Поглянь, який відгукнеться на твою магію.",
            "Он той кристал світиться, коли ти поруч.",
            "Уночі руни читаються легше.",
            "Якщо почуєш шепіт, то це мої книги.",
            "Відчуваєш, як тремтить повітря?"
        ),
        listOf("Сьогодні всі чари знайшли господарів.", "Зазирни ще. Нові руни вже зріють.")),
    Merchant("Бронярня", "Бронярка Міра", R.drawable.market_vendor_2, Color(0xFF8CE8CD),
        listOf(
            "Від легких рукавиць до важких лат. Що підберемо?",
            "Підніми руку. Ремінь не тисне?",
            "Міцний шов часом рятує краще за сталь.",
            "Тихі кроки теж бувають зброєю.",
            "Ці лати я полірувала до самого світанку."
        ),
        listOf("Усі обладунки вже в дорозі.", "Трохи часу, і вітрина знову буде повна.")),
    Merchant("Ювелір", "Ювелір Каїр", R.drawable.market_vendor_3, Color(0xFFFFDA7E),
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
private fun MerchantPortrait(merchant: Merchant, soldOut: Boolean) {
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
    var leaving by remember(merchant, soldOut) { mutableStateOf(false) }
    LaunchedEffect(merchant, soldOut, resumed) {
        entrance.snapTo(0f)
        if (!resumed) return@LaunchedEffect
        delay(350L)
        while (true) {
            leaving = false
            entrance.animateTo(1f, tween(380))
            delay(7_000L)
            leaving = true
            entrance.animateTo(0f, tween(460))
            delay(3_000L)
            index = (index + 1) % lines.size
        }
    }
    val frame = RoundedCornerShape(15.dp)
    val subtitleStyle = TextStyle(
        color = Color.White, fontSize = 16.sp, lineHeight = 21.sp,
        fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
        lineBreak = LineBreak.Heading
    )
    val side = 14.dp
    val fade = 24.dp
    val bottom = 10.dp
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val backdrop = Brush.verticalGradient(
        colors = listOf(Color(0x00090710), Color(0xC4090710)),
        endY = with(density) { fade.toPx() }
    )
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Keep the shop still as lines change, even with a large system font.
        val available = (constraints.maxWidth - 2 * with(density) { side.roundToPx() }).coerceAtLeast(1)
        val tallest = remember(merchant, measurer, available, subtitleStyle) {
            (merchant.lines + merchant.soldOut).maxOf { line ->
                measurer.measure(AnnotatedString(line), style = subtitleStyle,
                    constraints = Constraints(maxWidth = available)).size.height
            }
        }
        val height = maxOf(maxWidth / 2, with(density) { tallest.toDp() } + fade + bottom + 32.dp)
        Box(Modifier.fillMaxWidth().height(height).clip(frame)
            .border(1.dp, merchant.accent.copy(alpha = .55f), frame)) {
            Image(painterResource(merchant.art), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            // One glyph pass. Fade just the lower edge of the art while the line is visible.
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .graphicsLayer { alpha = entrance.value }
                .background(backdrop)
                .padding(start = side, end = side, top = fade, bottom = bottom)) {
                BasicText(
                    text = lines[index], style = subtitleStyle,
                    modifier = Modifier.fillMaxWidth().offset {
                        val travel = if (leaving) (-4).dp else 10.dp
                        IntOffset(0, (travel * (1f - entrance.value)).roundToPx())
                    }
                )
            }
        }
    }
}

private val parchment = Color(0xFFF6E6CC)
private val subtext = Color(0xFFD4C9DE)
private val shopInk = Color(0xFF141120)
private val marketDate = DateTimeFormatter.ofPattern("dd.MM.yyyy")
private fun restock(day: LocalDate, weekly: Boolean) =
    (if(weekly) day.with(TemporalAdjusters.next(DayOfWeek.MONDAY)) else day.plusDays(1)).format(marketDate) + " · 00:00"

@Composable
fun ShopTab(g: Game,direct:Int=-1,back:()->Unit={}) {
    var vendor by rememberSaveable(direct) { mutableIntStateOf(direct) }
    val leave:()->Unit={ if(direct in merchants.indices)back() else vendor=-1 }
    val resources = LocalContext.current.resources
    val now=LocalWorldTime.current
    val air=climate(now)
    val visitor=air.cycle.event==Omen.CARAVAN
    val square = remember(resources,air.daylight) {
        requireNotNull(BitmapFactory.decodeResource(resources,if(air.daylight) R.drawable.market_square_day else R.drawable.market_square))
    }
    val date = LocalDate.parse(g.day)
    val offers = remember(g,g.day,g.level,air.cycle) { g.shopOffersNow(now) }
    LaunchedEffect(g) {
        while(true) {
            g.refreshMarketDay()
            delay(15_000L)
        }
    }
    BackHandler(enabled = vendor >= 0,onBack=leave)
    if(vendor==4 && visitor) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
            TextButton(onClick={vendor=-1}) { Text("‹  До ринку",color=Gold) }
            Glow("Мандрівний торговець",19)
            Text("Караван вирушає через ${duration(air.cycle.until-now)} · Знижка 20%",color=Gold,fontSize=13.sp)
            offers.filter { it.vendor==4 }.forEach { o -> key(o.key){ MarketOffer(g,o,Gold) } }
        }
        return
    }
    LaunchedEffect(visitor) { if(!visitor && vendor==4)vendor=-1 }
    if(vendor !in merchants.indices) {
        Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
        IllustratedMap(painting={ size ->
            key(air.daylight) {
                AndroidView(factory={ context -> MarketSceneView(context,square) },modifier=size)
            }
            WorldSky(air,Modifier.fillMaxSize())
        }) {
            if(visitor)MapSpot(.5f,.491f,"Караван","Мандрівний торговець","Відкрити караван",{vendor=4},accent=Gold,compact=true)
            ShopSite.values().forEachIndexed { id,site ->
                val shop=merchants[id].shop
                MapSpot(site.x,site.y,shop,shop,"Відвідати крамницю",{ vendor=id },building=true)
            }
        }
        }
        Column(Modifier.weight(.85f).verticalScroll(rememberScrollState()).padding(10.dp),
            verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Glow("Ринкова площа",19)
            if(visitor) FightButton("Караван",modifier=Modifier.fillMaxWidth()){vendor=4}
            ShopSite.values().forEachIndexed { i,_ ->
                Row(Modifier.fillMaxWidth().folio().clickable {vendor=i}.padding(7.dp),
                    verticalAlignment=Alignment.CenterVertically) {
                    Pic(listOf(R.drawable.pin_smith,R.drawable.pin_magic,R.drawable.pin_armor,R.drawable.pin_jewel)[i],35)
                    Column(Modifier.weight(1f).padding(start=7.dp)) {
                        Glow(merchants[i].shop,15)
                        Text(merchants[i].person,color=parchment,fontSize=12.sp)
                    }
                }
            }
        }
        }
        return
    }
    key(vendor,g.day) {
        Box(Modifier.fillMaxSize().padding(horizontal=10.dp)) {
            val id=vendor
            val m=merchants[id]
            val stock=offers.filter { it.vendor==id }
            ReadingPanes(.42f,first={
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                TextButton(onClick=leave) { Text(if(direct>=0)"‹  До площі" else "‹  До ринку",color=Gold,fontSize=15.sp) }
                Text(m.person, modifier=Modifier.weight(1f), textAlign=TextAlign.End,
                    color=parchment,fontWeight=FontWeight.Bold,fontSize=18.sp,lineHeight=21.sp)
            }
            if(air.cycle.event==Omen.FAIR)Text("Свято міста · знижка 15%",color=Gold,fontSize=14.sp)
            MerchantPortrait(m, stock.all { it.key in g.gear.shopBought })
            }) {
            if(id==0) {
                var smith by rememberSaveable { mutableStateOf(false) }
                LifeButton(if(smith)"Згорнути кузню" else "Майстерне гартування",Modifier.fillMaxWidth()){smith=!smith}
                if(smith)MasterForge(g)
            }
            for(weekly in listOf(false,true)) {
                val group=stock.filter { (it.tier>=2)==weekly }
                Column(Modifier.fillMaxWidth().padding(top=4.dp)) {
                    Text(if(weekly) "Вітрина тижня" else "Сьогодні у продажу",color=m.accent,fontSize=16.sp,fontWeight=FontWeight.Bold)
                    Text("Оновлення  ·  ${restock(date,weekly)}",color=subtext,fontSize=12.sp)
                }
                for(o in group) key(o.key) { MarketOffer(g,o,m.accent) }
            }
            }
        }
    }
}

@Composable
private fun MarketOffer(g:Game,o:Offer,accent:Color) {
    val item=o.preview
    val price=offerPrice(o,g.saleDiscount(LocalWorldTime.current))
    val sold=o.key in g.gear.shopBought
    val locked=g.level<o.minLevel
    val canBuy = !sold && !locked && g.gear.gold>=price
    var open by remember { mutableStateOf(false) }
    val shape=RoundedCornerShape(12.dp)
    Row(Modifier.fillMaxWidth().clip(shape).background(shopInk).border(1.dp,accent.copy(alpha=.35f),shape)
        .clickable(role=Role.Button,onClickLabel="Переглянути предмет") { open=true }.padding(9.dp),
        horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.CenterVertically) {
        GearArt(item,Modifier.size(57.dp),if(sold) .45f else 1f)
        Column(Modifier.weight(1f)) {
            Text(item.name,color=parchment,fontWeight=FontWeight.SemiBold,fontSize=14.sp,lineHeight=18.sp)
            Text(GearInfo.tierNames[o.tier],color=tierColors[o.tier],fontSize=12.sp)
            Text(item.statText(),color=subtext,fontSize=11.sp,lineHeight=15.sp)
        }
        Column(horizontalAlignment=Alignment.End) {
            if(sold) Text("Продано",color=subtext,fontSize=12.sp)
            else {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Pic(R.drawable.ic_gold,16)
                    Text(" $price",color=Gold,fontWeight=FontWeight.Bold,fontSize=13.sp)
                }
                Text(if(locked) "Рів. ${o.minLevel}" else "Огляд  ›",color=accent,fontSize=12.sp)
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

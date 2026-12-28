package com.example.sololeveling

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlin.math.roundToInt

private val dusk=Color(0xFF110C1F)
private val plum=Color(0xFF483264)

@Composable
internal fun CityScreen(g:Game, cityPage:MutableState<String>) {
    var page by cityPage
    val home=g.battleWorld.estate.home
    val mapState=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    var quote by rememberSaveable { mutableStateOf<HomeTier?>(null) }
    quote?.let { previous ->
        previous.next?.let { next ->
            RenovationDialog(next,g.gear.gold,{quote=null}){
                quote=null
                g.upgradeHome(previous)
            }
        }
    }
    val up:()->Unit={ page=when(page) {
        "chronicle" -> "library"
        "pets","journeys","hall","armory" -> "home"
        else -> ""
    } }
    BackHandler(page.isNotEmpty(),up)
    val world = g.arenaWorld
    if(world.inCity){
        LaunchedEffect(world.battle?.rift?.id){ page=if(world.battle?.rift?.onBridge == true)"chronicle" else "coliseum" }
        world.battle?.let { FightScreen(g,it) }
        world.result?.let { ResultScreen(g,it) }
        return
    }
    var listOpen by rememberSaveable { mutableStateOf(false) }
    if(listOpen)CityDirectory({listOpen=false}){listOpen=false;page=it}
    if(page=="chronicle") { ChronicleScreen(g,up); return }
    districts[page]?.let { DistrictView(g,page,it,up){ page="chronicle" }; return }
    if(page=="market" || page.startsWith("stall")) {
        MarketScreen(g,up,stallSites.indexOfFirst { it.id==page })
        return
    }
    Column(Modifier.fillMaxSize().background(dusk)) {
        Row(Modifier.fillMaxWidth().padding(horizontal=10.dp,vertical=4.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
            if(page.isNotEmpty())TextButton(onClick=up) {
                Text(if(page=="home" || page=="guild")"‹  Столиця" else "‹  Маєток",color=Gold)
            }
            Box(Modifier.weight(1f).heightIn(min=45.dp),contentAlignment=Alignment.CenterStart){
                Glow(when(page){
                    "guild"->"Гільдія авантюристів"
                    "home"->"Маєток · ${home.level}"
                    "hall"->"Зала трофеїв"
                    "armory"->"Збройна палата"
                    "pets"->"Фамільяри"
                    "journeys"->"Експедиції"
                    else->"Столиця"
                },if(page=="home")16 else 20)
            }
            if(page.isEmpty()){ Wallet(g); FightButton("Місця",tone=plum){listOpen=true} }
            if(page=="home" && home.next!=null)
                FightButton("Покращити",tone=plum){quote=home}
        }
        when(page){
            "guild"->GuildHall(g)
            ""->mapState.SaveableStateProvider("capital"){ Capital(g){page=it} }
            "armory"->ArmoryHall(g)
            "home"->GreatHall(g.battleWorld.estate){ page=it }
            else->key(page){
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
                    verticalArrangement=Arrangement.spacedBy(10.dp)){
                    when(page){
                        "pets"->Familiars(g)
                        "journeys"->Journeys(g)
                        "hall"->Gallery(g)
                    }
                }
            }
        }
    }
}

@Composable
private fun GreatHall(e:Estate,open:(String)->Unit) {
    val trip=e.trip
    val now=LocalWorldTime.current
    Row(Modifier.fillMaxSize().padding(horizontal=10.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),
        verticalAlignment=Alignment.CenterVertically) {
        val home=e.home
        Box(Modifier.weight(1f).fillMaxHeight().folio(true),contentAlignment=Alignment.Center) {
            Image(painterResource(home.interior),null,Modifier.matchParentSize(),contentScale=ContentScale.Crop,alpha=.38f)
            BoxWithConstraints(Modifier.fillMaxHeight().aspectRatio(.56f,matchHeightConstraintsFirst=true)) {
        val w=maxWidth
        val h=maxHeight
        Image(painterResource(home.interior),home.title,Modifier.matchParentSize(),contentScale=ContentScale.FillBounds)
        Hearth(Modifier.matchParentSize(),home)
        e.display?.let { i ->
            val size=minOf(w*.194f,h*.111f)
            Image(painterResource(keepsakes[i]),keepsakeNames[i],
                Modifier.offset(w*home.nicheX-size/2,h*home.nicheY-size/2).size(size)
                    .background(Brush.radialGradient(listOf(Gold.copy(alpha=.29f),Color.Transparent)))
                    .clickable { open("hall") })
        }
        e.companion?.let { pet ->
            val size=minOf(w*.43f,h*.27f)
            Image(painterResource(pet.art),pet.title,Modifier.align(Alignment.TopCenter)
                .offset(y=h*.775f-size).size(size).clickable{open("pets")})
        }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical=8.dp),
            verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Glow(home.title+if(home.next==null)"  ·  Макс." else "",18)
            e.companion?.let { LifeCaption(it.title,Gold) }
            FightButton("Збройна палата",modifier=Modifier.fillMaxWidth(),tone=plum){open("armory")}
            if(trip!=null) {
                Text(trip.pet.title+" · "+if(now>=trip.end)"Повернення з експедиції!" else duration(trip.end-now),
                    color=Gold,fontSize=13.sp,modifier=Modifier.align(Alignment.CenterHorizontally)
                        .background(dusk.copy(alpha=.87f),RoundedCornerShape(9.dp)).padding(6.dp))
            }
            FightButton("Фамільяри",modifier=Modifier.fillMaxWidth(),tone=plum){ open("pets") }
            FightButton(if(trip!=null && now>=trip.end)"Забрати" else "Експедиції",modifier=Modifier.fillMaxWidth()){ open("journeys") }
            FightButton("Трофеї",modifier=Modifier.fillMaxWidth(),tone=plum){ open("hall") }
        }
    }
}

// Separate light layer anchored to the firebox and the tiny lantern beside the rug.
@Composable
private fun Hearth(modifier:Modifier,home:HomeTier) {
    if(!android.animation.ValueAnimator.areAnimatorsEnabled())return
    val cycle=rememberInfiniteTransition(label="Вогонь")
    val pulse=cycle.animateFloat(.07f,.20f,infiniteRepeatable(tween(960),RepeatMode.Reverse),label="Тепле світло")
    Canvas(modifier) {
        fun lamp(x:Float,y:Float,r:Float){
            val p=Offset(size.width*x,size.height*y)
            val radius=size.width*r
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFB642).copy(alpha=pulse.value),Color.Transparent),p,radius),
                radius,p)
        }
        lamp(home.nicheX,home.fireY,if(home==HomeTier.HUT).11f else .21f)
        if(home==HomeTier.MANOR)lamp(.261f,.912f,.124f)
    }
}


@Composable
private fun RenovationDialog(next:HomeTier,gold:Int,dismiss:()->Unit,confirm:()->Unit) {
    val balance=gold-next.price
    fun coins(n:Int)=n.toString().reversed().chunked(3).joinToString(" ").reversed()
    AlertDialog(onDismissRequest=dismiss,containerColor=dusk,
        title={ Glow("Рівень ${next.level} · ${next.title}",18) },
        text={
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
                val height=androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp
                Image(painterResource(next.interior),next.title,
                    Modifier.fillMaxWidth().height(minOf(height*.38f,310.dp)),contentScale=ContentScale.Fit)
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    Pic(R.drawable.ic_gold,22)
                    Text("Золото · ${coins(gold)} / ${coins(next.price)}",color=Gold,fontSize=15.sp)
                }
                Text(if(balance>=0)"Після оплати залишиться ${coins(balance)}" else "Бракує ${coins(-balance)} золота",
                    color=if(balance>=0)NeonSoft else Color(0xFFFFAD99),fontSize=14.sp)
            }
        },
        confirmButton={FightButton("Покращити за ${coins(next.price)}",balance>=0,icon=R.drawable.ic_gold,click=confirm)},
        dismissButton={TextButton(onClick=dismiss){Text("Назад",color=NeonSoft)}})
}

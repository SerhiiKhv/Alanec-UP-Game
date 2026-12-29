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
    Box(Modifier.fillMaxSize().sceneChange(page)) city@{
    if(page=="chronicle") { ChronicleScreen(g,up); return@city }
    districts[page]?.let { DistrictView(g,page,it,up){ page="chronicle" }; return@city }
    if(page=="guild"){GuildHall(g,up);return@city}
    if(page=="home"){GreatHall(g.battleWorld.estate,{page=it},up){quote=home};return@city}
    if(page=="caravan" || page.startsWith("stall")) {
        MarketScreen(g,up,if(page=="caravan")4 else stallSites.indexOfFirst { it.id==page })
        return@city
    }
    if(page.isNotEmpty()){
        Box(Modifier.fillMaxSize()){
            InteriorArt(if(page=="armory")R.drawable.armory_hall else home.interior)
            val title=when(page){
                "hall"->"Зала трофеїв"
                "armory"->"Збройна палата"
                "pets"->"Фамільяри"
                else->"Експедиції"
            }
            SceneTitle(title,up)
            if(page=="armory"){
                Box(Modifier.fillMaxSize().padding(top=48.dp)){ArmoryHall(g)}
            }else key(page){
                Column(Modifier.align(Alignment.CenterEnd).fillMaxWidth(.62f).padding(top=50.dp,end=10.dp,bottom=9.dp)
                    .folio().verticalScroll(rememberScrollState()).padding(10.dp),
                    verticalArrangement=Arrangement.spacedBy(10.dp)){
                    when(page){
                        "pets"->Familiars(g)
                        "journeys"->Journeys(g)
                        "hall"->Gallery(g)
                        else->LaunchedEffect(page){page=""}
                    }
                }
            }
        }
        return@city
    }
    mapState.SaveableStateProvider("capital"){
        Capital(g,{page=it}){
            Row(Modifier.fillMaxWidth().padding(horizontal=10.dp,vertical=3.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
                MapHeading("Столиця")
                Spacer(Modifier.weight(1f))
                Box(Modifier.widthIn(max=136.dp).background(dusk.copy(.72f),RoundedCornerShape(9.dp)).padding(6.dp)){Wallet(g)}
                FightButton("Місця",tone=plum){listOpen=true}
            }
        }
    }
    }
}

@Composable
private fun GreatHall(e:Estate,open:(String)->Unit,back:()->Unit,upgrade:()->Unit) {
    val home=e.home
    val trip=e.trip
    val now=LocalWorldTime.current
    BoxWithConstraints(Modifier.fillMaxSize()){
        InteriorArt(home.interior)
        // Use the same centre crop as the single background for the niche and fire.
        val artH=maxOf(maxHeight,maxWidth*(623f/1254f))
        val top=(maxHeight-artH)/2
        val badgeSize=minOf(artH*.145f,maxHeight*.18f)
        val glow=rememberInfiniteTransition(label="Вогнище")
        val flicker by glow.animateFloat(.08f,.23f,infiniteRepeatable(tween(930),RepeatMode.Reverse),label="Жар")
        Canvas(Modifier.matchParentSize()){
            val p=Offset(size.width/2,(top+artH*home.fireY).toPx())
            val r=artH.toPx()*.21f
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFA444).copy(alpha=flicker),Color.Transparent),p,r),r,p)
        }
        e.display?.let { index->
            Image(painterResource(keepsakes[index]),keepsakeNames[index],
                Modifier.align(Alignment.TopCenter).offset(y=top+artH*home.nicheY-badgeSize/2).size(badgeSize)
                    .clickable {open("hall")})
        }
        e.companion?.let { pet ->
            Image(painterResource(pet.art),pet.title,Modifier.align(Alignment.BottomCenter)
                .padding(bottom=maxHeight*.13f).size(maxHeight*.26f).clickable {open("pets")})
        }
        SceneTitle(home.title+" · "+home.level,back){
            if(home.next!=null) Marker("Покращити",R.drawable.ic_upgrade,upgrade)
        }
        Spot(.08f,.52f,"Збройна палата",R.drawable.pin_armor){open("armory")}
        Spot(.92f,.52f,"Трофеї",R.drawable.nav_achievements){open("hall")}
        Spot(.12f,.94f,e.companion?.let{"Фамільяри · "+it.title}?:"Фамільяри"){open("pets")}
        val label=if(trip==null)"Експедиції" else if(now>=trip.end)"Забрати · "+trip.pet.title else duration(trip.end-now)
        Spot(.92f,.94f,label,R.drawable.ic_atlas){open("journeys")}
    }
}

@Composable
private fun RenovationDialog(next:HomeTier,gold:Int,dismiss:()->Unit,confirm:()->Unit) {
    val balance=gold-next.price
    fun coins(n:Int)=n.toString().reversed().chunked(3).joinToString(" ").reversed()
    GameAlertDialog(onDismissRequest=dismiss,containerColor=dusk,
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

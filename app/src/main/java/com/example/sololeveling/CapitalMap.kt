package com.example.sololeveling

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val cameraSaver=listSaver<CityCamera,Float>(
    save={listOf(it.scale,it.dx,it.dy)},restore={CityCamera(it[0],it[1],it[2])})
private val ink=Color(0xf7110d20)
private val brass=Color(0xffefca8a)
private val leaf=Color(0xff9df783)
private fun eveningFilter(d:Float)=ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
    1f-.26f*d,0f,0f,0f,d, 0f,1f-.29f*d,0f,0f,2f*d,
    0f,0f,1f-.05f*d,0f,9f*d, 0f,0f,0f,1f,0f
)))
internal val nightFilter=eveningFilter(1f)

@Composable
private fun CapitalScene(plan:CapitalPlan,cam:CityCamera,air:Climate,home:HomeTier){
    if(plan.wide) {
        val painting=ImageBitmap.imageResource(R.drawable.wide_capital)
        val house=ImageBitmap.imageResource(when(home) {
            HomeTier.HUT -> R.drawable.wide_house0
            HomeTier.COTTAGE -> R.drawable.wide_house1
            HomeTier.HOUSE -> R.drawable.wide_house2
            HomeTier.MANOR -> R.drawable.wide_house3
        })
        val filter=remember(air){Skyline.CAPITAL.skyFilter(air)}
        Canvas(Modifier.fillMaxSize()) {
            val origin=plan.point(cam,0f,0f)
            val w=plan.width*density*cam.scale
            val h=w*.5f
            panorama(painting,Skyline.CAPITAL,filter,
                IntOffset((origin.x*density).roundToInt(),(origin.y*density).roundToInt()),
                IntSize(w.roundToInt(),h.roundToInt()))
            val foot=plan.point(cam,.618f,.770f)
            val size=w*(.077f+.013f*home.ordinal)
            val tall=size*house.height/house.width
            drawOval(Color(0x730F0919),androidx.compose.ui.geometry.Offset(foot.x*density-size*.54f,foot.y*density-size*.14f),
                androidx.compose.ui.geometry.Size(size*1.08f,size*.22f))
            drawImage(house,dstOffset=IntOffset((foot.x*density-size/2).roundToInt(),(foot.y*density-tall).roundToInt()),
                dstSize=IntSize(size.roundToInt(),tall.roundToInt()))
        }
        return
    }
    CapitalPainting(plan,cam,air,home)
}

@Composable
private fun CapitalPainting(plan:CapitalPlan,cam:CityCamera,air:Climate,home:HomeTier){
    val day=air.lighting.dayPainting
    val filter=remember(air){Skyline.TALL_CAPITAL.skyFilter(air)}
    val art=ImageBitmap.imageResource(if(day)R.drawable.capital_day else R.drawable.capital)
    val plot=when(home) {
        HomeTier.HUT -> if(day)R.drawable.plot_1 else R.drawable.plot_0
        HomeTier.COTTAGE -> if(day)R.drawable.plot_3 else R.drawable.plot_2
        HomeTier.HOUSE -> if(day)R.drawable.plot_5 else R.drawable.plot_4
        HomeTier.MANOR -> null
    }?.let { ImageBitmap.imageResource(it) }
    val landmarks=mapOf(
        "stable" to ImageBitmap.imageResource(R.drawable.plaza_stable),
        "guild" to ImageBitmap.imageResource(R.drawable.plaza_guild),
        "tavern" to ImageBitmap.imageResource(R.drawable.plaza_tavern),
        "bank" to ImageBitmap.imageResource(R.drawable.plaza_bank))
    val sky=if(day)Color(0xff3967a6) else Color(0xff180f36)
    Canvas(Modifier.fillMaxSize().background(sky)) {
        val top=plan.point(cam,0f,0f)
        val start=top.y*density
        val width=plan.width*cam.scale*density
        val height=plan.height*cam.scale*density
        fun paint(b:ImageBitmap,x:Float,y:Float,w:Float,h:Float,tint:ColorFilter?=null) {
            drawImage(b,dstOffset=IntOffset((top.x*density+width*x).roundToInt(),(start+height*y).roundToInt()),
                dstSize=IntSize((width*w).roundToInt(),(height*h).roundToInt()),
                colorFilter=tint,filterQuality=FilterQuality.Low)
        }
        if(start>0){
            // Continue the sky above the spires, in the same camera space as the painting.
            drawImage(art,srcSize=IntSize(art.width,12),
                dstOffset=IntOffset((top.x*density).roundToInt(),0),
                dstSize=IntSize(width.roundToInt(),start.roundToInt()+1),colorFilter=filter)
        }
        panorama(art,Skyline.TALL_CAPITAL,filter,IntOffset((top.x*density).roundToInt(),start.roundToInt()),
            IntSize(width.roundToInt(),height.roundToInt()))
        if(plot!=null)paint(plot,592f/1122,636f/1402,490f/1122,412f/1402)
        cityBuildings.forEach { b->
            paint(landmarks.getValue(b.id),b.x-b.width/2,b.bottom-b.height,b.width,b.height,if(day)null else nightFilter)
        }
    }
}

private fun pinArt(id:String,ripe:Boolean)=when(id){
    "library"->R.drawable.pin_library
    "stable"->R.drawable.pin_stable
    "dark"->R.drawable.pin_dark
    "bank"->R.drawable.pin_bank
    "tavern"->R.drawable.pin_tavern
    "garden"->if(ripe)R.drawable.pin_harvest else R.drawable.pin_garden
    "stall0"->R.drawable.pin_smith
    "stall1"->R.drawable.pin_magic
    "stall2"->R.drawable.pin_armor
    "stall3"->R.drawable.pin_jewel
    else->error("Unknown capital pin $id")
}

@Composable
private fun Cartouche(title:String,color:Color,compact:Boolean=false){
    val shape=RoundedCornerShape(if(compact)6.dp else 9.dp)
    Text(title,Modifier.background(ink,shape).border(1.dp,color,shape)
        .padding(horizontal=if(compact)6.dp else 8.dp,vertical=if(compact)3.dp else 5.dp),
        fontSize=if(compact)11.sp else 12.sp,fontWeight=FontWeight.SemiBold,
        lineHeight=15.sp,color=Color.White,softWrap=false,maxLines=1)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CityPin(site:TownSite,at:CityPoint,plan:CapitalPlan,ripe:Boolean,ready:Boolean,near:Boolean,
                    enabled:Boolean,showName:Boolean,hold:()->Unit,go:()->Unit){
    val stall=site.id.startsWith("stall")
    val harvest=site.id=="garden" && ripe
    val action=if(harvest)"Сад алхіміка · зібрати врожай" else site.title
    val rim=when {
        harvest->leaf
        ready || stall || site.id in listOf("market","coliseum","temple","bank")->brass
        site.id=="dark" || site.id=="palace"->Color(0xffc5bdcf)
        else->NeonSoft
    }
    val centerY=at.y-if(site.label)16f else 0f
    val width=when{
        site.id=="palace"->184f
        site.id=="market"->134f
        site.label->100f
        stall->104f
        else->48f
    }
    if(at.x< -width/2 || at.x>plan.w+width/2 || centerY< -44 || centerY>plan.h+44)return
    // Reserve enough room for the title near the left edge, but never park a distant pin at the edge during a pan.
    val x=if(!plan.wide && site.id=="coliseum")at.x+(42f-plan.point(CityCamera(),site.x,site.y).x).coerceAtLeast(0f) else at.x
    val touchHeight=if(stall)70.dp else 48.dp
    Box(Modifier.offset((x-width/2).dp,(centerY-24).dp).size(width.dp,touchHeight),contentAlignment=Alignment.TopCenter){
        val target=if(stall)Modifier.fillMaxSize() else Modifier.height(48.dp).widthIn(min=48.dp)
        Box(target.combinedClickable(enabled=enabled,
            role=Role.Button,onLongClick=if(site.label || stall)null else hold,onClick=go)
            .semantics {contentDescription=action},contentAlignment=if(stall)Alignment.TopCenter else Alignment.Center){
            if(site.label)Cartouche(site.title,rim,compact=!near && plan.w<700f)
            else {
                val diameter=if(stall)44.dp else if(harvest)39.dp else 33.dp
                Box(Modifier.size(diameter).background(Brush.radialGradient(listOf(Color(0xff513466),ink)),CircleShape)
                    .border(if(harvest)2.dp else 1.dp,rim,CircleShape).padding(5.dp)){
                    Image(painterResource(pinArt(site.id,harvest)),null,Modifier.fillMaxSize())
                }
            }
            if(ready || harvest)Box(Modifier.align(Alignment.TopEnd).offset((-2).dp,4.dp)
                .size(10.dp).background(if(harvest)leaf else Gold,CircleShape).border(1.dp,ink,CircleShape))
        }
        if(stall)Box(Modifier.align(Alignment.BottomCenter)){
            Cartouche(site.title,brass,true)
        }
    }
    if(showName && !site.label && !stall && x in 0f..plan.w && centerY in 0f..plan.h){
        val w=minOf(154f,plan.w)
        val y=if(centerY<52f)centerY+21f else centerY-49f
        Box(Modifier.offset((x-w/2).coerceIn(0f,plan.w-w).dp,y.dp)
            .size(w.dp,27.dp),contentAlignment=Alignment.Center){Cartouche(site.title,rim,true)}
    }
}

@Composable
internal fun Capital(g:Game,open:(String)->Unit,header:@Composable (()->Unit,@Composable ()->Unit)->Unit){
    val now=LocalWorldTime.current
    val air=climate(now)
    val world=g.battleWorld
    val e=world.estate
    val district=world.district
    val ripe=district.beds.any { it!=null && it.ready<=now }
    var camera by rememberSaveable(stateSaver=cameraSaver){mutableStateOf(CityCamera())}
    var market by rememberSaveable { mutableStateOf(false) }
    var directory by rememberSaveable { mutableStateOf(false) }
    var meetings by rememberSaveable { mutableStateOf(false) }
    val people=world.people.forDay(remember(now,g){g.cityDay})
    // Save only a completed departure. A restored map must never open a shop again.
    var returning by rememberSaveable { mutableStateOf("") }
    var entering by remember { mutableStateOf("") }
    val travel=remember { Animatable(if(returning.isEmpty())0f else 1f) }
    val latestOpen by rememberUpdatedState(open)
    LaunchedEffect(entering){
        if(entering.isNotEmpty()){
            travel.animateTo(1f,tween(390,easing=FastOutSlowInEasing))
            returning=entering
            latestOpen(entering)
        }else if(returning.isNotEmpty() || travel.value>0f){
            travel.animateTo(0f,tween(350,easing=FastOutSlowInEasing))
            returning=""
        }
    }
    val time=sceneTime(directory || meetings)
    var scatter by remember { mutableLongStateOf(-5000L) }
    var hint by remember { mutableStateOf("") }
    LaunchedEffect(hint){ if(hint.isNotEmpty()){delay(1800);hint=""} }
    val mix by animateFloatAsState(if(market)1f else 0f,tween(500,easing=FastOutSlowInEasing),label="Ринкова площа")
    val destination=entering.ifEmpty { returning }
    val transitioning=destination.isNotEmpty() || mix!=(if(market)1f else 0f)
    val density=LocalDensity.current.density
    fun close(){
        if(entering.isNotEmpty()){
            returning=entering
            entering=""
        }else if(returning.isEmpty()){
            if(market)market=false else camera=CityCamera()
        }
        hint=""
    }
    BackHandler(transitioning || market || camera!=CityCamera()){close()}
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()){
        val plan=remember(maxWidth,maxHeight){CapitalPlan(maxWidth.value,maxHeight.value)}
        if(plan.w<=0 || plan.h<=0)return@BoxWithConstraints
        val normal=plan.clamp(camera)
        val base=normal.towards(plan.market(normal),mix)
        val cam=if(destination.isEmpty())base else base.towards(plan.approach(base,destination),travel.value)
        fun visit(id:String,fromMenu:Boolean=false){
            if(transitioning || entering.isNotEmpty())return
            hint=""
            when{
                id=="meetings"->meetings=true
                id=="market"->market=true
                !fromMenu && id=="garden" && ripe && world.battle==null && world.result==null->
                    g.cityAction(district,CityOrder(Service.HARVEST_READY))
                else->entering=id
            }
        }
        if(directory)CityDirectory({directory=false}){id->directory=false;visit(id,true)}
        if(meetings)SquareGuests(g){meetings=false}
        Box(Modifier.fillMaxSize().pointerInput(plan,market,transitioning,density){
            if(!transitioning)detectTransformGestures {focus,pan,factor,_->
                if(market){
                    if(factor<.997f)close()
                    return@detectTransformGestures
                }
                hint=""
                camera=plan.gesture(plan.clamp(camera),focus.x/density,focus.y/density,pan.x/density,pan.y/density,factor)
                if(plan.reachesMarket(camera,if(factor>1f) CityPoint(focus.x/density,focus.y/density) else null)) market=true
            }
        }){
            CapitalScene(plan,cam,air,e.home)
            CapitalLife(plan,cam,air,time,scatter)
            if(mix==0f && !market){
                // The architecture itself is tappable as well as its title or pin.
                val areas=if(plan.wide) plan.sites.map { site ->
                    val cy=if(site.id=="home").69f else if(site.label)site.y-.075f else site.y
                    Landmark(site.id,site.x,cy+.085f,if(site.id=="bank").13f else .155f,.17f)
                } else cityBuildings+marketFountain
                for(b in areas){
                    val corner=plan.point(cam,b.x-b.width/2,b.bottom-b.height)
                    Box(Modifier.offset(corner.x.dp,corner.y.dp)
                        .size((plan.width*cam.scale*b.width).dp,(plan.height*cam.scale*b.height).dp)
                        .clickable {visit(b.id)}.clearAndSetSemantics{})
                }
            }
            if(market && !transitioning){
                val fountain=plan.entrance("market")
                val point=plan.point(cam,fountain.x,fountain.y)
                val diameter=minOf(92f,plan.width*cam.scale*.073f).coerceAtLeast(44f)
                Box(Modifier.offset((point.x-diameter/2).dp,(point.y-diameter/2).dp).size(diameter.dp)
                    .semantics { contentDescription="Фонтан · торкнутися води" }
                    .clickable(role=Role.Button){scatter=time.longValue})
            }
            val sites=if(market)plan.shops else plan.sites
            val fade=(if(market)((mix-.6f)*2.5f).coerceIn(0f,1f) else (1f-mix*3f).coerceIn(0f,1f))*
                (1f-travel.value*3f).coerceIn(0f,1f)
            val near=plan.namesAt(cam.scale)
            if(fade>0f)Box(Modifier.matchParentSize().graphicsLayer { alpha=fade }){
                for(s in sites){
                    val ready=when(s.id){
                        "home"->e.trip?.let{it.end<=now}==true
                        "guild"->world.guild.pending.isNotEmpty()
                        "tavern"->district.done && district.jobDay==g.cityDay
                        else->false
                    }
                    CityPin(s,plan.point(cam,s.x,s.y),plan,ripe,ready,near,!transitioning,near || hint==s.id,
                        {hint=s.id},{visit(s.id)})
                }
            }
        }
        if(!market && !transitioning)header({directory=true}){
            if(plan.w>=450f)MeetButton(people,plan.w<630f){meetings=true}
        }
        if(market && !transitioning){
            FightButton("‹ Столиця",modifier=Modifier.align(Alignment.TopStart).padding(5.dp),tone=ink){close()}
            Row(Modifier.align(Alignment.TopEnd).padding(5.dp),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(5.dp)){
                if(plan.w>=540f)MeetButton(people,plan.w<700f){meetings=true}
                FightButton("Місця",tone=ink){directory=true}
            }
            if(air.cycle.event==Omen.CARAVAN)FightButton("Караван",true,
                Modifier.align(Alignment.TopCenter).padding(5.dp),tone=ink,icon=R.drawable.pin_bag){visit("caravan")}
        }else if(!transitioning && plan.wide){
            Row(Modifier.align(Alignment.BottomStart).padding(7.dp).background(ink,RoundedCornerShape(10.dp))
                .border(1.dp,brass.copy(alpha=.65f),RoundedCornerShape(10.dp)).padding(horizontal=4.dp),
                verticalAlignment=Alignment.CenterVertically) {
                fun scale(factor:Float) {
                    camera=plan.gesture(normal,plan.w*.5f,plan.h*.5f,0f,0f,factor)
                    if(factor>1f && plan.reachesMarket(camera))market=true
                }
                @Composable fun keycap(title:String,action:String,run:()->Unit) {
                    Box(Modifier.height(44.dp).widthIn(min=44.dp).clickable(role=Role.Button,onClickLabel=action,onClick=run),
                        contentAlignment=Alignment.Center) {Text(title,color=brass,fontSize=19.sp)}
                }
                keycap("−","Віддалити"){scale(.8f)}
                if(camera==CityCamera())Text("Огляд",fontSize=11.sp,color=Color.White)
                else keycap("⌖","До центру"){close()}
                keycap("+","Наблизити"){scale(1.25f)}
            }
        }else if(!transitioning && camera!=CityCamera()){
            FightButton("До центру",modifier=Modifier.align(Alignment.TopEnd).padding(8.dp),tone=ink){close()}
        }
    }
}

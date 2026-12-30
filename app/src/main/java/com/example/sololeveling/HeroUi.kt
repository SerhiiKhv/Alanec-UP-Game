package com.example.sololeveling

import androidx.compose.animation.core.animateFloatAsState

import androidx.compose.ui.res.imageResource
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val midnight = Bg1
private val lilac = NeonSoft
private val frameLine = Color(0xFF655586)
private val gilded = Gold
private enum class HeroPage { HOME, ATTRIBUTES, INVENTORY, PROGRESS, JOURNAL, SKILLS, PERSONAL }

@Composable
internal fun HeroScreen(g: Game, onDaily: () -> Unit, settings:()->Unit, report:()->Unit, manor:()->Unit, navigate:(Int)->Unit) {
    var page by rememberSaveable { mutableStateOf(HeroPage.HOME) }
    val home: () -> Unit = { page = HeroPage.HOME }
    BackHandler(enabled = page != HeroPage.HOME, onBack = home)
    Box(Modifier.fillMaxSize().sceneChange(page)){
    when (page) {
        HeroPage.HOME -> HeroHome(g, onDaily, { page = it }, settings, report, manor, navigate)
        HeroPage.SKILLS -> SkillsScreen(g,home)
        HeroPage.INVENTORY -> InventoryScreen(g, home)
        HeroPage.JOURNAL -> JournalScreen(g, home)
        HeroPage.ATTRIBUTES -> HeroDetails("Вроджені характеристики", home) {
            Text("Виконуй реальні завдання, щоб підвищувати характеристики.",color=lilac,fontSize=13.sp)
            DetailPair({ StatRow("Сила",g.cStr,R.drawable.stat_str) },
                { StatRow("Витривалість",g.cEnd,R.drawable.stat_end) })
            DetailPair({ StatRow("Інтелект",g.cInt,R.drawable.stat_int) },
                { StatRow("Дисципліна",g.cDisc,R.drawable.stat_disc) })
        }
        HeroPage.PERSONAL -> PersonalPage(g){page=HeroPage.PROGRESS}
        HeroPage.PROGRESS -> HeroDetails("Прогрес", home) {
            val next=g.nextRankLevel
            DetailPair({
                ChapterHeading(R.drawable.gem_crystal,"Розвиток")
                ProgressEntry(R.drawable.ic_xp,"Рівень ${g.level}","${g.xpInLevel} / ${g.xpNeed} XP")
                Bar(g.xpInLevel.toFloat()/g.xpNeed)
                ProgressEntry(rankIcon(g.rank),"Ранг ${g.rank}",when{
                    g.examAvailable -> "Іспит на ранг ${g.examTarget}"
                    next!=null -> "До наступного ще ${next-g.level} рів."
                    else -> "Найвищий ранг"
                })
                ProgressEntry(R.drawable.gem_swords,"Бойовий рівень ${g.combatLevel}","${g.combatXpInLevel} / ${g.combatXpNeed} XP")
                Bar(g.combatXpInLevel.toFloat()/g.combatXpNeed.coerceAtLeast(1),battleXpSurface)
                Text("Усього бойового XP · ${g.combatXp}",color=Dim,fontSize=12.sp)
                Wallet(g)
            },{
                ChapterHeading(R.drawable.gem_scroll,"Активність")
                ProgressEntry(R.drawable.ic_streak,"Серія днів","${g.streak}  ·  Рекорд ${g.bestStreak}")
                ProgressEntry(R.drawable.ach_perfect_day,"Ідеальні дні",g.perfectDays.toString())
                ProgressEntry(R.drawable.gem_scroll,"Виконано квестів",g.questsDone.toString())
                ProgressEntry(R.drawable.ach_boss_hunter,"Реальні випробування",g.bossWins.toString())
                LifeButton("Цілі й майстерність ›",Modifier.fillMaxWidth()){page=HeroPage.PERSONAL}
            })
        }
    }
    }
}

@Composable
private fun HeroDetails(title: String, back: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal=10.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Row(Modifier.widthIn(max=720.dp).fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            HeroBack(back)
            Glow(title,18)
        }
        Column(Modifier.widthIn(max=720.dp).fillMaxWidth().weight(1f)
            .verticalScroll(rememberScrollState()).padding(bottom=10.dp),
            verticalArrangement=Arrangement.spacedBy(9.dp),content=content)
    }
}

@Composable
private fun DetailPair(first:@Composable ColumnScope.()->Unit,second:@Composable ColumnScope.()->Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()){
        if(maxWidth.value/LocalDensity.current.fontScale>=458f){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
                Column(Modifier.weight(1f).folio().padding(12.dp),content=first)
                Column(Modifier.weight(1f).folio().padding(12.dp),content=second)
            }
        } else Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Panel(first)
            Panel(second)
        }
    }
}

@Composable
private fun ProgressEntry(icon: Int, label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
        Pic(icon,28)
        Column(Modifier.weight(1f).padding(start=9.dp)){
            Text(label,color=lilac,fontSize=13.sp,lineHeight=16.sp)
            Text(value,color=Color.White,fontSize=15.sp,lineHeight=18.sp,fontWeight=FontWeight.SemiBold)
        }
    }
}

@Composable
private fun HeroHome(
    g: Game, onDaily: () -> Unit, open: (HeroPage) -> Unit,
    onSettings: () -> Unit, onReport: () -> Unit, manor:()->Unit, navigate:(Int)->Unit
) {
    // Use the same day rollover as the market when the app stays open past midnight.
    LaunchedEffect(g) {
        while (true) {
            g.refreshMarketDay()
            delay(30_000L)
        }
    }
    val air=climate(LocalWorldTime.current)
    val look=g.armory.display(g.gear.items)
    val world=g.battleWorld
    val title=world.activeTitle
    BoxWithConstraints(Modifier.fillMaxSize().background(midnight)) {
        if(maxWidth>maxHeight && maxWidth>=436.dp) {
            Terrace(g,air,look,open,onDaily,onSettings,onReport,manor,navigate)
            return@BoxWithConstraints
        }
        val small=maxWidth.value / LocalDensity.current.fontScale < 315f
        val viewport=maxHeight
        // Measure text first. Only the figure shrinks on short displays, and once it
        // reaches the minimum height the whole page can scroll.
        Layout(modifier=Modifier.fillMaxSize().verticalScroll(rememberScrollState()).clipToBounds(),content={
            Image(painterResource(if(air.lighting.dayPainting)R.drawable.terrace_day else R.drawable.terrace_night),
                null,contentScale=ContentScale.FillBounds)
            WorldSky(air,onlyWonders=true)
            HeroFigure(look,world.artisan.form)
            HeroIdentity(g,look,small,onSettings)
            HeroStats(g,onDaily,small){open(HeroPage.PROGRESS)}
            Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {
                if(title!=null)Text(title,Modifier.padding(bottom=7.dp)
                    .background(midnight.copy(alpha=.84f),RoundedCornerShape(15.dp))
                    .padding(horizontal=14.dp,vertical=5.dp),
                    color=if(world.stage==2)gilded else NeonSoft,fontSize=13.sp,fontWeight=FontWeight.Bold)
            }
            HeroShortcuts(open,onReport)
        }) { nodes, constraints ->
            val w=constraints.maxWidth
            val wrap=Constraints(minWidth=w,maxWidth=w)
            val identity=nodes[3].measure(wrap)
            val stats=nodes[4].measure(wrap)
            val badge=nodes[5].measure(wrap)
            val buttons=nodes[6].measure(wrap)
            val frame=HeroFrame(w,viewport.roundToPx()-identity.height,stats.height,buttons.height,
                badge.height,8.dp.roundToPx(),minOf(245.dp.roundToPx(),(w*.83f).toInt()))
            val terrace=nodes[0].measure(Constraints.fixed(frame.artWidth,frame.artHeight))
            val sky=nodes[1].measure(Constraints.fixed(w,frame.height))
            val figure=nodes[2].measure(Constraints.fixed(w,frame.figureHeight))
            val y=identity.height
            layout(w,y+frame.height) {
                terrace.place(frame.artX,y+frame.artY)
                sky.place(0,y)
                figure.place(0,y+frame.figureY)
                identity.place(0,0)
                stats.place(0,y)
                badge.place(0,y+frame.titleY)
                buttons.place(0,y+frame.controlsY)
            }
        }
    }
}

@Composable
internal fun HeroIdentity(g: Game, look:SetLook, small:Boolean, onSettings:(()->Unit)?) {
    val tile=RoundedCornerShape(13.dp)
    Row(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF241341),midnight)))
        .padding(horizontal=14.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
        val accent=badgeColors.getOrNull(g.life.path.badge)
        val frame=if(accent==null)Modifier.border(1.dp,gilded,tile)
            else Modifier.border(3.dp,Brush.sweepGradient(listOf(accent,Color.White,accent,gilded,accent)),tile)
        Box(Modifier.size(56.dp).clip(tile).background(Color(0xFF38205D)).then(frame)) {
            Image(painterResource(look.face),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        }
        Column(Modifier.weight(1f).padding(horizontal=10.dp)) {
            Text(g.displayName,fontSize=if(small)16.sp else 19.sp,lineHeight=22.sp,
                fontWeight=FontWeight.Bold,color=Color.White,maxLines=2,overflow=TextOverflow.Ellipsis)
            Text(g.title,fontSize=13.sp,lineHeight=16.sp,color=NeonSoft,maxLines=2,overflow=TextOverflow.Ellipsis)
        }
        if(onSettings!=null)IconButton(onClick=onSettings) {
            Image(painterResource(R.drawable.gem_gear),"Налаштування",Modifier.size(30.dp))
        }
    }
}

@Composable
private fun HeroStats(g:Game,onDaily:()->Unit,small:Boolean,showQuest:Boolean=true,onProgress:()->Unit) {
    val remaining=g.quests().count { it.id !in g.done }
    val xpLeft=(g.xpNeed-g.xpInLevel).coerceAtLeast(0)
    val accent=if(remaining==0)Color(0xFF96F2C3) else gilded
    val tile=RoundedCornerShape(13.dp)
    val side=if(small)56.dp else 76.dp
    Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(
        0f to Color(0xD6100C25),.61f to Color(0x96100C25),1f to Color.Transparent))
        .padding(horizontal=12.dp).padding(top=4.dp,bottom=10.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Row(Modifier.width(side).heightIn(min=48.dp).clip(tile)
                .semantics { contentDescription="Ранг ${g.rank}" }
                .clickable(role=Role.Button,onClick=onProgress),verticalAlignment=Alignment.CenterVertically) {
                if(!small)Text("Ранг ",color=gilded,fontSize=12.sp,fontWeight=FontWeight.Bold)
                Box(Modifier.size(36.dp),contentAlignment=Alignment.Center) {
                    Pic(rankIcon(g.rank),36)
                    if(g.rank!="S")Text(g.rank,color=gilded,fontWeight=FontWeight.Bold,fontSize=12.sp,lineHeight=14.sp)
                }
            }
            Column(Modifier.weight(1f).padding(horizontal=3.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                Text("Рівень ${g.level}",color=Color.White,fontSize=if(small)17.sp else 21.sp,
                    fontWeight=FontWeight.Bold,textAlign=TextAlign.Center)
                if(!g.levelCapped)Text("Ще $xpLeft XP до рівня ${g.level+1}",
                    color=Color.White,fontSize=12.sp,lineHeight=16.sp,textAlign=TextAlign.Center)
            }
            if(showQuest)Row(Modifier.width(side).heightIn(min=48.dp).clip(tile)
                .semantics { contentDescription="Залишилося щоденних квестів — $remaining" }
                .clickable(role=Role.Button,onClickLabel="Щоденні квести",onClick=onDaily),
                horizontalArrangement=Arrangement.End,verticalAlignment=Alignment.CenterVertically) {
                Row(Modifier.background(midnight.copy(alpha=.70f),tile).border(1.dp,frameLine,tile)
                    .padding(horizontal=if(small)4.dp else 9.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically) {
                    Pic(R.drawable.gem_scroll,if(small)22 else 26)
                    Spacer(Modifier.width(4.dp))
                    Text(remaining.toString(),color=accent,fontSize=17.sp,fontWeight=FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(Color(0xFF382D55))
            .semantics { contentDescription = "${g.xpInLevel} з ${g.xpNeed} XP розвитку" }) {
            Box(Modifier.fillMaxHeight().fillMaxWidth((g.xpInLevel.toFloat() / g.xpNeed).coerceIn(0f,1f))
                .clip(CircleShape).background(Brush.horizontalGradient(listOf(Color(0xFF9143FA),Color(0xFFCF8DFF),Color(0xFFACE7FF)))))
        }
        if (g.examAvailable) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(tile)
                .clickable(role = Role.Button, onClick = onDaily), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center) {
                Pic(examGateIcon(g.examTarget), 34)
                Text("Іспит на ранг ${g.examTarget}  ›", Modifier.padding(start=8.dp), color = gilded, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun HeroFigure(look:SetLook,form:PathForm?) {
    Box(Modifier.fillMaxSize().drawWithCache {
        val mid=Offset(size.width*.5f,size.height*.52f)
        val halo=form?.let { Brush.radialGradient(listOf(Color(it.color).copy(alpha=.21f),
            Color.Transparent),mid,size.minDimension*.52f) }
        val foot=Offset(size.width*.5f,size.height*.986f)
        val shade=Brush.radialGradient(listOf(Color(0xAB0C071B),Color.Transparent),foot,size.minDimension*.235f)
        onDrawBehind {
            if(halo!=null)drawRect(halo)
            scale(1f,.11f,foot){drawCircle(shade,size.minDimension*.235f,foot)}
        }
    },contentAlignment=Alignment.BottomCenter) {
        Image(androidx.compose.ui.graphics.ImageBitmap.imageResource(look.idle),look.title,Modifier.fillMaxSize(),
            contentScale=ContentScale.Fit,alignment=Alignment.BottomCenter,
            filterQuality=androidx.compose.ui.graphics.FilterQuality.High)
    }
}

@Composable
private fun HeroShortcuts(open: (HeroPage) -> Unit, onReport: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().background(Brush.verticalGradient(
        0f to Color.Transparent,.49f to Color(0x81100C25),1f to Color(0xCC100C25)))
        .padding(horizontal = 10.dp)) {
        val short = maxWidth.value / LocalDensity.current.fontScale < 435f
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                HeroShortcut(if (short) "Показники" else "Характеристики", R.drawable.stat_str, Modifier.weight(1.2f)) {
                    open(HeroPage.ATTRIBUTES)
                }
                HeroShortcut("Інвентар", R.drawable.gem_bag, Modifier.weight(1f)) { open(HeroPage.INVENTORY) }
                HeroShortcut("Навички", R.drawable.skill_awakening, Modifier.weight(1f)) { open(HeroPage.SKILLS) }
                HeroShortcut("Прогрес", R.drawable.gem_book, Modifier.weight(1f)) { open(HeroPage.PROGRESS) }
            }
            Spacer(Modifier.height(6.dp))
            Spacer(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(
                listOf(Color.Transparent, frameLine, Color.Transparent))))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                HeroLink("Тижневий звіт", R.drawable.ic_streak, Modifier.weight(1f), onReport)
                Spacer(Modifier.width(1.dp).height(18.dp).background(frameLine))
                HeroLink("Журнал тіла", R.drawable.gem_body, Modifier.weight(1f)) { open(HeroPage.JOURNAL) }
            }
        }
    }
}

@Composable
private fun HeroShortcut(label: String, icon: Int, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick)
        .padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(52.dp)
            .background(Brush.radialGradient(listOf(Color(0xFF663B99), Color(0xFF291D47))), CircleShape)
            .border(1.dp, frameLine, CircleShape), contentAlignment = Alignment.Center) {
            Pic(icon, 41)
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
            lineHeight = 16.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun HeroLink(label: String, icon: Int, modifier: Modifier, click: () -> Unit) {
    Row(modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = click)
        .padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center) {
        Pic(icon, 20)
        Spacer(Modifier.width(6.dp))
        Text(label, color = Color.White, fontSize = 13.sp, lineHeight = 17.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun TerracePreview(look:SetLook,air:Climate,show:(SetLook)->Unit,change:(Climate)->Unit,
                           close:()->Unit,modifier:Modifier){
    val looks=SetLook.values()
    val phases=Sun.values()
    val skies=Sky.values().filterNot { it==Sky.FOG }
    val events=listOf(null)+Wonder.values()
    Column(modifier.amethyst(RoundedCornerShape(17.dp)).verticalScroll(rememberScrollState())
        .padding(vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally){
        Text("Огляд  ·  ${look.ordinal+1} / ${looks.size}",color=gilded,fontSize=14.sp)
        Text("Без зміни спорядження",color=Ivory,fontSize=11.sp)
        Text("Торкнись сцени для зміни масштабу",Modifier.padding(horizontal=8.dp),
            color=Ivory,fontSize=11.sp,lineHeight=13.sp,textAlign=TextAlign.Center)
        @Composable fun picker(label:String,kind:String,step:(Int)->Unit){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                @Composable fun arrow(delta:Int){
                    val hint=if(delta<0)"Назад · $kind" else "Далі · $kind"
                    IconButton({step(delta)},Modifier.semantics { contentDescription=hint }){
                        Text(if(delta<0)"‹" else "›",color=gilded,fontSize=26.sp)
                    }
                }
                arrow(-1)
                Text(label,Modifier.weight(1f),color=Ivory,fontSize=13.sp,lineHeight=16.sp,textAlign=TextAlign.Center)
                arrow(1)
            }
        }
        picker(look.title,"образ"){show(looks[(look.ordinal+it+looks.size)%looks.size])}
        picker(air.sun.label,"час доби"){
            change(air.preview(phases[(air.sun.ordinal+it+phases.size)%phases.size],air.sky,air.wonder))
        }
        picker(air.sky.label,"погода"){
            change(air.preview(air.sun,skies[(skies.indexOf(air.sky)+it+skies.size)%skies.size],air.wonder))
        }
        picker(air.wonder?.title ?: "Без події","явище"){
            val next=events[(events.indexOf(air.wonder)+it+events.size)%events.size]
            val phase=when(next){Wonder.METEORS->Sun.NIGHT;Wonder.RAINBOW->Sun.MORNING;else->air.sun}
            change(air.preview(phase,if(next==Wonder.RAINBOW)Sky.RAIN else Sky.CLEAR,next))
        }
        TextButton(close){Text("Завершити огляд",color=gilded,fontSize=13.sp)}
    }
}

@Composable
private fun Terrace(
    g:Game, air:Climate, look:SetLook, open:(HeroPage)->Unit, daily:()->Unit,
    settings:()->Unit, report:()->Unit, manor:()->Unit, navigate:(Int)->Unit
) {
    var viewing by rememberSaveable { mutableStateOf(false) }
    var telescope by rememberSaveable { mutableStateOf(false) }
    var gallery by rememberSaveable { mutableStateOf(false) }
    var hints by rememberSaveable { mutableStateOf(false) }
    var details by rememberSaveable { mutableStateOf(false) }
    var heraldry by rememberSaveable { mutableStateOf(false) }
    var preview by remember { mutableStateOf<SetLook?>(null) }
    var sampleAir by remember { mutableStateOf<Climate?>(null) }
    BackHandler(!details && !gallery && !heraldry && (viewing || hints || preview!=null)) {
        if(preview!=null)preview=null else if(viewing)viewing=false else hints=false
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w=maxWidth
        val h=maxHeight
        val world=g.battleWorld
        val display=world.estate.display?.takeIf { it in keepsakes.indices &&
            (it in world.estate.relics || world.estate.hasTrophy(it,world.records)) }
        val flags=earnedPennants(world.estate,world.records,g.perfectDays)
        val sample=preview
        val weather=if(sample==null)air else sampleAir ?: air
        DisposableEffect(g,sample!=null,weather){
            g.audio.preview=if(sample==null)null else weather
            onDispose { g.audio.preview=null }
        }
        TerraceScene(weather,sample ?: look,world.artisan.form,display,flags,details || gallery || heraldry,
            viewing || sample!=null,telescope,sample!=null){viewing=false}
        if(sample!=null){
            TerracePreview(sample,weather,{preview=it},{sampleAir=it},{preview=null},
                Modifier.align(Alignment.CenterEnd).padding(8.dp).width((w*.31f).coerceIn(170.dp,250.dp)))
            return@BoxWithConstraints
        }
        if(viewing)return@BoxWithConstraints
        // Positions are fractions of the artwork, independent of screen density.
        @Composable fun spot(x:Float,y:Float,width:Float,height:Float,label:String,action:()->Unit) {
            Box(Modifier.offset(w*x,h*y).size(w*width,h*height)
                .semantics { contentDescription=label }.clickable(role=Role.Button,onClick=action),
                contentAlignment=Alignment.Center) {
                if(hints) {
                    Box(Modifier.matchParentSize().background(Brush.radialGradient(
                        listOf(Color(0xAAFFE09B),Color(0x555B1397),Color.Transparent))))
                    Box(Modifier.size(26.dp).windowArrival().amethyst(),contentAlignment=Alignment.Center) {
                        Text("✦",color=gilded,fontSize=17.sp,lineHeight=18.sp)
                    }
                }
            }
        }
        spot(.25f,.13f,.23f,.77f,"Профіль героя"){details=true}
        spot(.02f,.49f,.19f,.20f,"Книга завдань",daily)
        spot(.01f,.33f,.12f,.16f,"Стійка зі зброєю"){open(HeroPage.INVENTORY)}
        spot(.14f,.22f,.09f,.23f,"Герб і досягнення"){navigate(4)}
        spot(.67f,.73f,.25f,.26f,"Карта світу"){navigate(2)}
        spot(.71f,.16f,.19f,.33f,"Столиця"){navigate(3)}
        spot(.531f,.369f,.09f,.198f,"Підзорна труба · огляд столиці"){telescope=true;viewing=true}
        spot(.82f,.57f,.068f,.16f,"Ліхтар · образи, погода та явища"){
            sampleAir=air.preview(air.sun,if(air.sky==Sky.FOG)Sky.CLEAR else air.sky,null)
            preview=look
        }
        if(flags.isNotEmpty())spot(.484f,.568f,.124f,.15f,"Здобуті прапори"){heraldry=true}
        if(display!=null)spot(.683f,.647f,.074f,.14f,"Зала трофеїв · ${keepsakeNames[display]}"){gallery=true}

        val quests=g.quests()
        val done=quests.count { it.id in g.done }
        val side=(h*.155f).coerceIn(48.dp,76.dp)
        Row(Modifier.padding(6.dp).width((w*.28f).coerceIn(185.dp,320.dp))
            .amethyst(RoundedCornerShape(40,18,18,40)).clickable(role=Role.Button,
                onClickLabel="Профіль героя"){details=true},verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(side).amethyst()) {
                Image(painterResource(look.face),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
            }
            Column(Modifier.weight(1f).padding(horizontal=6.dp,vertical=4.dp),
                verticalArrangement=Arrangement.spacedBy(3.dp)) {
                Text("${g.displayName} · ${g.level}",color=gilded,fontWeight=FontWeight.Bold,
                    fontFamily=androidx.compose.ui.text.font.FontFamily.Serif,fontSize=14.sp,
                    maxLines=1,overflow=TextOverflow.Ellipsis)
                @Composable fun gauge(name:String,current:Int,need:Int,tint:Color) {
                    val value=(current.toFloat()/need.coerceAtLeast(1)).coerceIn(0f,1f)
                    val progress by animateFloatAsState(value,label="Шкала тераси")
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Text(name,color=gilded,fontSize=10.sp,lineHeight=11.sp,maxLines=1,
                            modifier=Modifier.width(69.dp))
                        Box(Modifier.weight(1f).height(7.dp).clip(CircleShape).background(midnight)
                            .border(.6.dp,gilded,CircleShape).semantics { contentDescription="$current з $need XP" }) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth(progress)
                                .background(Brush.verticalGradient(listOf(Color.White,tint,tint))))
                        }
                    }
                }
                gauge("Бойовий XP",g.combatXpInLevel,g.combatXpNeed,Color(0xFFEF5144))
                gauge("Основний XP",g.xpInLevel,g.xpNeed,Color(0xFFA246FF))
            }
        }
        @Composable fun orb(label:String,icon:Int,go:()->Unit) {
            Box(Modifier.size((h/7).coerceIn(48.dp,68.dp)).padding(3.dp).amethyst()
                .jewelTap(action=go),contentAlignment=Alignment.Center) {
                Image(painterResource(icon),label,Modifier.fillMaxSize(.68f))
            }
        }
        Row(Modifier.align(Alignment.TopEnd).padding(end=4.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.widthIn(max=w*.31f).amethyst().padding(horizontal=10.dp,vertical=4.dp)){Wallet(g)}
            orb("Налаштування",R.drawable.gem_gear,settings)
        }
        Column(Modifier.align(Alignment.TopEnd).padding(top=(h/7).coerceIn(48.dp,68.dp),end=4.dp)
            .verticalScroll(rememberScrollState())) {
            Box {
                orb("Квести, залишилося ${quests.size-done}",R.drawable.gem_scroll,daily)
                Text((quests.size-done).toString(),Modifier.align(Alignment.BottomEnd)
                    .amethyst().padding(horizontal=5.dp),color=gilded,fontSize=11.sp)
            }
            orb("Інвентар",R.drawable.gem_bag){open(HeroPage.INVENTORY)}
            orb("Навички",R.drawable.gem_swords){open(HeroPage.SKILLS)}
            orb("Прогрес",R.drawable.gem_book){open(HeroPage.PROGRESS)}
            orb("Місто",R.drawable.gem_castle){navigate(3)}
            orb("Локації",R.drawable.gem_compass){navigate(2)}
        }
        Box(Modifier.align(Alignment.BottomStart).size(48.dp).padding(6.dp).amethyst()
            .semantics { contentDescription="Приховати інтерфейс" }
            .jewelTap{telescope=false;viewing=true},contentAlignment=Alignment.Center) {
            Pic(R.drawable.gem_eye,25)
        }
        Box(Modifier.align(Alignment.BottomStart).offset(x=48.dp).size(48.dp).padding(6.dp)
            .amethyst().semantics {
                contentDescription=if(hints)"Сховати підсвічування" else "Підсвітити інтерактивні об’єкти"
            }.jewelTap{hints=!hints},contentAlignment=Alignment.Center) {
            Pic(R.drawable.gem_spark,if(hints)29 else 23)
        }
        Box(Modifier.align(Alignment.BottomStart).offset(x=96.dp).size(48.dp).padding(6.dp)
            .amethyst().semantics {contentDescription="Маєток"}
            .jewelTap(action=manor),contentAlignment=Alignment.Center){
            Pic(R.drawable.gem_manor,26)
        }
        if(heraldry) LandscapeDialog("Прапори тераси",{heraldry=false},440.dp){
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp),
                verticalArrangement=Arrangement.spacedBy(12.dp)){
                Pennant.values().forEach { flag->
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Box(Modifier.size(17.dp).background(flag.silk,CircleShape).border(1.dp,gilded,CircleShape))
                        Column(Modifier.weight(1f).padding(start=10.dp)){
                            Text(flag.title+if(flag in flags)"  ·  Здобуто" else "",color=gilded,fontSize=16.sp)
                            Text(flag.goal,color=Ivory,fontSize=13.sp)
                        }
                    }
                }
            }
        }
        if(gallery)InteriorSheet("Зала трофеїв",{gallery=false}){Gallery(g)}
        if(details) LandscapeDialog("Профіль героя",{details=false}) {
            ReadingPanes(.39f,first={
                HeroStage(look,Modifier.fillMaxWidth().height(193.dp),g.battleWorld.artisan.form)
                LifeButton(look.title,Modifier.fillMaxWidth(),icon=R.drawable.gem_bag){open(HeroPage.INVENTORY)}
            }) {
                Column(Modifier.fillMaxWidth().folio()){
                    HeroIdentity(g,look,true,null)
                    g.battleWorld.activeTitle?.let {
                        Text(it,Modifier.padding(horizontal=14.dp,vertical=4.dp),color=gilded,fontSize=14.sp)
                    }
                    HeroStats(g,daily,true){open(HeroPage.PROGRESS)}
                }
                ChapterHeading(R.drawable.gem_swords,"Бойовий рівень ${g.combatLevel}")
                Text("${g.combatXpInLevel} / ${g.combatXpNeed} бойового XP",color=Ivory,fontSize=13.sp)
                Bar(g.combatXpInLevel.toFloat()/g.combatXpNeed.coerceAtLeast(1),battleXpSurface)
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    LifeButton("Показники",Modifier.weight(1f),icon=R.drawable.gem_crystal){open(HeroPage.ATTRIBUTES)}
                    LifeButton("Навички",Modifier.weight(1f),icon=R.drawable.gem_swords){open(HeroPage.SKILLS)}
                }
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    LifeButton("Прогрес",Modifier.weight(1f),icon=R.drawable.gem_hero){open(HeroPage.PROGRESS)}
                    LifeButton("Досягнення",Modifier.weight(1f),icon=R.drawable.gem_trophy){navigate(4)}
                }
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    LifeButton("Журнал тіла",Modifier.weight(1f),icon=R.drawable.gem_body){open(HeroPage.JOURNAL)}
                    LifeButton("Звіт",Modifier.weight(1f),icon=R.drawable.gem_report){details=false; report()}
                }
            }
        }
    }
}

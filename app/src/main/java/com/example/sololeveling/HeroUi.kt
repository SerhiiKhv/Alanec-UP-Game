package com.example.sololeveling

import androidx.compose.ui.res.imageResource

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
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

private val midnight = Color(0xFF100C25)
private val lilac = Color(0xFFE0D2FF)
private val frameLine = Color(0xFF655586)
private val gilded = Color(0xFFFFD990)
private enum class HeroPage { HOME, ATTRIBUTES, INVENTORY, PROGRESS, JOURNAL, SKILLS, PERSONAL }

@Composable
internal fun HeroScreen(g: Game, onDaily: () -> Unit) {
    var page by rememberSaveable { mutableStateOf(HeroPage.HOME) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var report by rememberSaveable { mutableStateOf(false) }
    val home: () -> Unit = { page = HeroPage.HOME }
    BackHandler(enabled = page != HeroPage.HOME, onBack = home)
    when (page) {
        HeroPage.HOME -> HeroHome(g, onDaily, { page = it }, { settings = true }, { report = true })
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
                Glow("Розвиток",16)
                ProgressEntry(R.drawable.ic_xp,"Рівень ${g.level}","${g.xpInLevel} / ${g.xpNeed} XP")
                Bar(g.xpInLevel.toFloat()/g.xpNeed)
                ProgressEntry(rankIcon(g.rank),"Ранг ${g.rank}",when{
                    g.examAvailable -> "Іспит на ранг ${g.examTarget}"
                    next!=null -> "До наступного ще ${next-g.level} рів."
                    else -> "Найвищий ранг"
                })
                ProgressEntry(R.drawable.nav_boss,"Бойовий рівень ${g.combatLevel}","${g.combatXp} бойового XP")
                Wallet(g)
            },{
                Glow("Активність",16)
                ProgressEntry(R.drawable.ic_streak,"Серія днів","${g.streak}  ·  Рекорд ${g.bestStreak}")
                ProgressEntry(R.drawable.ach_perfect_day,"Ідеальні дні",g.perfectDays.toString())
                ProgressEntry(R.drawable.nav_quests,"Виконано квестів",g.questsDone.toString())
                ProgressEntry(R.drawable.ach_boss_hunter,"Реальні випробування",g.bossWins.toString())
                LifeButton("Цілі й майстерність ›",Modifier.fillMaxWidth()){page=HeroPage.PERSONAL}
            })
        }
    }
    if (settings) SettingsDialog(g) { settings = false }
    if (report) ReportDialog(g) { report = false }
}

@Composable
private fun HeroDetails(title: String, back: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal=10.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Row(Modifier.widthIn(max=720.dp).fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            TextButton(onClick=back){Text("‹ Герой",color=Gold)}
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
    onSettings: () -> Unit, onReport: () -> Unit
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
            Image(painterResource(if(air.daylight)R.drawable.wide_terrace0 else R.drawable.wide_terrace1),
                null,Modifier.matchParentSize(),contentScale=ContentScale.Crop)
            WorldSky(air,Modifier.matchParentSize())
            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
                0f to Color(0xBD10091E),.4f to Color.Transparent,.68f to Color.Transparent,1f to Color(0xB310091E))))
            val pane=(maxWidth*.342f).coerceIn(192.dp,360.dp)
            val actions=(maxWidth*.222f).coerceIn(112.dp,200.dp)
            Box(Modifier.align(Alignment.Center).offset(x=(pane-actions)*.14f)
                .width(maxWidth-pane-actions+34.dp).fillMaxHeight().padding(top=maxHeight*.055f,bottom=maxHeight*.125f)) {
                HeroFigure(look,world.artisan.form)
            }
            Column(Modifier.align(Alignment.TopStart).width(pane).padding(7.dp)
                .verticalScroll(rememberScrollState()).folio(true)){
                HeroIdentity(g,look,true,null)
                HeroStats(g,onDaily,true,false){open(HeroPage.PROGRESS)}
                if(title!=null)Text(title,Modifier.padding(start=11.dp,end=11.dp,bottom=8.dp),color=gilded,fontSize=13.sp)
            }
            val remaining=g.quests().count{it.id !in g.done}
            val cell=((maxHeight-85.dp)/6).coerceIn(44.dp,58.dp)
            Column(Modifier.align(Alignment.TopEnd).width(actions.coerceAtLeast(136.dp)).fillMaxHeight().padding(6.dp),
                verticalArrangement=Arrangement.spacedBy(6.dp)){
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp,Alignment.End),
                    verticalAlignment=Alignment.CenterVertically){
                    Row(Modifier.weight(1f).height(46.dp).folio().semantics {
                        contentDescription="Залишилося щоденних квестів — $remaining"
                    }.clickable(role=Role.Button,onClick=onDaily),horizontalArrangement=Arrangement.Center,
                        verticalAlignment=Alignment.CenterVertically){
                        Pic(R.drawable.nav_quests,25)
                        Text(" $remaining",color=if(remaining==0)MintLife else gilded,fontWeight=FontWeight.Bold,fontSize=16.sp)
                    }
                    IconButton(onClick=onSettings,modifier=Modifier.size(46.dp).folio()){
                        Image(painterResource(R.drawable.ic_settings_gear),"Налаштування",Modifier.size(28.dp))
                    }
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement=Arrangement.spacedBy(5.dp)){
                    @Composable fun entry(label:String,icon:Int,go:()->Unit) {
                        Row(Modifier.fillMaxWidth().folio().clickable(role=Role.Button,onClick=go)
                            .heightIn(min=cell).padding(horizontal=7.dp,vertical=3.dp),verticalAlignment=Alignment.CenterVertically) {
                            Pic(icon,if(actions<146.dp)24 else 30)
                            Text(label,Modifier.weight(1f).padding(start=6.dp),color=gilded,fontWeight=FontWeight.Bold,
                                fontFamily=androidx.compose.ui.text.font.FontFamily.Serif,fontSize=if(actions<146.dp)12.sp else 14.sp,lineHeight=16.sp)
                        }
                    }
                    entry("Показники",R.drawable.stat_str){open(HeroPage.ATTRIBUTES)}
                    entry("Інвентар",R.drawable.ic_bag){open(HeroPage.INVENTORY)}
                    entry("Навички",R.drawable.skill_awakening){open(HeroPage.SKILLS)}
                    entry("Прогрес",R.drawable.ic_upgrade){open(HeroPage.PROGRESS)}
                    entry("Звіт",R.drawable.ic_streak,onReport)
                    entry("Журнал тіла",R.drawable.eng_writing){open(HeroPage.JOURNAL)}
                }
            }
            return@BoxWithConstraints
        }
        val small=maxWidth.value / LocalDensity.current.fontScale < 315f
        val viewport=maxHeight
        // Measure text first. Only the figure shrinks on short displays, and once it
        // reaches the minimum height the whole page can scroll.
        Layout(modifier=Modifier.fillMaxSize().verticalScroll(rememberScrollState()).clipToBounds(),content={
            Image(painterResource(if(air.daylight)R.drawable.terrace_day else R.drawable.terrace_night),
                null,contentScale=ContentScale.FillBounds)
            WorldSky(air)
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
private fun HeroIdentity(g: Game, look:SetLook, small:Boolean, onSettings:(()->Unit)?) {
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
            Image(painterResource(R.drawable.ic_settings_gear),"Налаштування",Modifier.size(30.dp))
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
                    Pic(R.drawable.nav_quests,if(small)22 else 26)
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

// The novice has a dedicated transparent illustration. Awakened looks without
// standalone art retain the correct standing pose from their combat sheets.
@Composable
private fun HeroFigure(look:SetLook,form:PathForm?) {
    val res=LocalContext.current.resources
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
        if(look==SetLook.NOVICE) {
            Image(androidx.compose.ui.graphics.ImageBitmap.imageResource(R.drawable.terrace_blade),"Герой на терасі міста",
                Modifier.fillMaxSize(),contentScale=ContentScale.Fit,alignment=Alignment.BottomCenter,
                filterQuality=androidx.compose.ui.graphics.FilterQuality.High)
        }else if(look.idle!=0) {
            Image(androidx.compose.ui.graphics.ImageBitmap.imageResource(look.idle),"Герой на терасі міста",Modifier.fillMaxSize(),
                contentScale=ContentScale.Fit,alignment=Alignment.BottomCenter,
                filterQuality=androidx.compose.ui.graphics.FilterQuality.High)
        }else{
            val sprite=remember(look,res){ArenaArt().apply {preparePreview(res,look.role)}}
            Canvas(Modifier.fillMaxSize().semantics { contentDescription="Герой на терасі міста" }) {
                val h=minOf(size.height,size.width*.94f)
                drawIntoCanvas { sprite.draw(it.nativeCanvas,look.role,ArenaMotion.READY,size.width*.5f,size.height,h,1f,0f) }
            }
        }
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
                HeroShortcut("Інвентар", R.drawable.ic_bag, Modifier.weight(1f)) { open(HeroPage.INVENTORY) }
                HeroShortcut("Навички", R.drawable.skill_awakening, Modifier.weight(1f)) { open(HeroPage.SKILLS) }
                HeroShortcut("Прогрес", R.drawable.ic_upgrade, Modifier.weight(1f)) { open(HeroPage.PROGRESS) }
            }
            Spacer(Modifier.height(6.dp))
            Spacer(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(
                listOf(Color.Transparent, frameLine, Color.Transparent))))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                HeroLink("Тижневий звіт", R.drawable.ic_streak, Modifier.weight(1f), onReport)
                Spacer(Modifier.width(1.dp).height(18.dp).background(frameLine))
                HeroLink("Журнал тіла", R.drawable.eng_writing, Modifier.weight(1f)) { open(HeroPage.JOURNAL) }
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

package com.example.sololeveling

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay

private val poses=listOf("Стійка","Захист","Замах","Удар","Віддача","Чари")

@Composable
private fun LookPanel(look:SetLook,style:HeroStyle,pose:Int,label:String,mod:Modifier){
    val shape=RoundedCornerShape(12.dp)
    Column(mod.clip(shape).background(Twilight).border(gameEdge(false),shape)){
        Text(label,Modifier.padding(horizontal=8.dp,vertical=4.dp),color=Gold,fontSize=13.sp,fontWeight=FontWeight.Bold)
        val box=Modifier.fillMaxWidth().weight(1f)
        if(pose<0)HeroStage(look,box,style) else Box(box){
            Image(scenePainter(R.drawable.arena_grove),null,Modifier.matchParentSize(),contentScale=ContentScale.Crop)
            val art=remember(look){ArenaArt()}
            val marks=remember(style,look){style.marks(look)}
            val id=ArenaArt.resource(look.role)
            val body=sceneBitmap(id)
            val helmet=if(marks.helm!=0)sceneBitmap(marks.helm) else null
            SideEffect { art.style(mapOf(id to body,marks.helm to helmet),look.role,marks) }
            val clock=sceneTime(!style.effects)
            Canvas(Modifier.fillMaxSize()){
                if(body==null)return@Canvas
                val h=minOf(size.height*.77f,size.width*.76f)
                val feet=(size.height+h)*.5f
                val x=size.width*(if(pose==ArenaMotion.STRIKE).43f else .5f)
                drawIntoCanvas {
                    marks.circle(it.nativeCanvas,x,feet,h,clock.longValue/1000f,1f)
                    art.draw(it.nativeCanvas,look.role,pose,x,feet,h,1f,0f)
                    if(pose==ArenaMotion.READY)marks.ready(it.nativeCanvas,x,feet,h,clock.longValue/1000f)
                }
            }
        }
        Text(look.title,Modifier.padding(horizontal=8.dp,vertical=5.dp),color=Ivory,fontSize=13.sp,
            lineHeight=16.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
    }
}

@Composable
internal fun FittingPreview(look:SetLook,style:HeroStyle){
    var pose by rememberSaveable { mutableIntStateOf(-1) }
    LookPanel(look,style,pose,poses.getOrNull(pose) ?: "Тераса",Modifier.fillMaxWidth().height(239.dp))
    LifeButton(if(pose<0)"Показати в бою" else "До тераси",Modifier.fillMaxWidth()){
        pose=if(pose<0)0 else -1
    }
    if(pose>=0)LaunchedEffect(look){
        for(p in listOf(0,1,2,3,4,5,0)){
            pose=p
            delay(630)
        }
        pose=-1
    }
}

/** Preview is a draft. Only the explicit actions below write to the armory or equip a kit. */
@Composable
internal fun FittingRoom(g:Game,initial:SetLook?=null){
    val a=g.armory
    val current=a.display(g.gear.items)
    var selected by rememberSaveable { mutableStateOf(initial ?: current) }
    var helmet by rememberSaveable { mutableStateOf(a.showHelm) }
    var comparing by rememberSaveable { mutableStateOf(true) }
    var kits by rememberSaveable { mutableStateOf(false) }
    var manage by rememberSaveable { mutableStateOf(false) }
    var index by rememberSaveable { mutableIntStateOf(a.kits.keys.minOrNull() ?: 0) }
    var pose by rememberSaveable { mutableIntStateOf(-1) }
    val kit=a.kits[index]
    val trial=if(kits && kit!=null)a.applyKit(index,g.gear,g.level) else null
    val worn=(trial?.g ?: g.gear).items.worn()
    val style=g.battleWorld.heroStyle(worn,a).copy(helmet=if(kits)a.showHelm else helmet)
    val look=if(kits)a.display(worn) else selected
    val strip=rememberLazyListState()
    val looks=SetLook.values().toList()
    val unlocked=selected==SetLook.PLAIN || a.complete(selected)
    if(manage)KitDialog(g){manage=false}
    Row(Modifier.fillMaxSize().padding(vertical=5.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
        Column(Modifier.weight(1.2f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                if(comparing)LookPanel(current,g.style,pose,"Зараз",Modifier.weight(1f).fillMaxHeight())
                LookPanel(look,style,pose,"Примірка",Modifier.weight(1f).fillMaxHeight())
            }
            Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                LifeOption("Тераса",pose<0,Modifier.weight(1f)){pose=-1}
                LifeOption("Бій",pose>=0,Modifier.weight(1f)){pose=0}
                LifeOption("Порівняти",comparing,Modifier.weight(1.35f)){comparing=!comparing}
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement=Arrangement.spacedBy(7.dp)){
            if(pose>=0)Row(verticalAlignment=Alignment.CenterVertically){
                SmallBtn("‹",Modifier.width(48.dp)){pose=Math.floorMod(pose-1,poses.size)}
                Box(Modifier.weight(1f),contentAlignment=Alignment.Center){Text(poses[pose],color=Gold)}
                SmallBtn("›",Modifier.width(48.dp)){pose=(pose+1)%poses.size}
            }
            ChoiceStrip(listOf("Образи","Набори"),if(kits)1 else 0){kits=it==1}
            if(!kits){
                LaunchedEffect(selected){strip.scrollToItem((selected.ordinal-1).coerceAtLeast(0))}
                LazyRow(state=strip,horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    items(looks,key={it.name}){ set->
                        val chosen=selected==set
                        Column(Modifier.width(62.dp).folio(chosen).clickable { selected=set }.padding(4.dp),
                            horizontalAlignment=Alignment.CenterHorizontally){
                            Image(painterResource(set.face),set.title,Modifier.size(47.dp))
                            Text(if(set==SetLook.PLAIN)"База" else "${a.collected(set).size}/8",
                                color=if(chosen)Gold else Ivory,fontSize=12.sp)
                        }
                    }
                }
                Text(look.title,color=Gold,fontWeight=FontWeight.Bold,fontSize=16.sp)
                SwitchRow("Показувати шолом",helmet){helmet=it}
                if(helmet!=a.showHelm)LifeButton("Зберегти шолом",Modifier.fillMaxWidth()){
                    g.updateArmory(a.copy(showHelm=helmet))
                }
                if(selected!=SetLook.PLAIN){
                    val fixed=a.skin==selected
                    LifeButton(when{fixed->"Образ закріплено";unlocked->"Закріпити образ";else->"Знайди всі 8 частин"},
                        Modifier.fillMaxWidth(),unlocked && !fixed){
                        g.updateArmory(a.copy(skin=selected,showHelm=helmet))
                    }
                }
                if(a.skin!=null)LifeButton("Вигляд за спорядженням",Modifier.fillMaxWidth()){
                    g.updateArmory(a.copy(skin=null,showHelm=helmet))
                    selected=g.gear.items.activeLook()
                }
                Passage("Чотири одягнені частини змінюють образ. Збери всі вісім, щоб закріпити його незалежно від спорядження. Образ і шолом не змінюють показників.",NeonSoft)
            }else{
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                    repeat(5){i->LifeOption("${i+1}",index==i,Modifier.width(46.dp)){index=i}}
                }
                Passage(kit?.name ?: "Порожній набір",Gold)
                if(trial!=null && trial.msg==null){
                    val before=g.gear.items.worn()
                    Row(Modifier.fillMaxWidth()){
                        worn.forEach { item->GearArt(item,Modifier.weight(1f).height(40.dp)) }
                    }
                    GearDifferences("Зміна показників",compareWorn(before,worn,g.streak,g.battleWorld.build))
                    a.skin?.let { Passage("Закріплено образ «${it.title}».",NeonSoft) }
                    val busy=g.battleWorld.battle!=null
                    LifeButton(if(busy)"Доступно після бою" else if(before==worn)"Уже одягнено" else "Одягнути набір",
                        Modifier.fillMaxWidth(),!busy && before!=worn){g.applyKit(index)}
                }else trial?.msg?.let { Passage(it,Gold) }
                LifeButton("Зберегти або змінити набори",Modifier.fillMaxWidth()){manage=true}
            }
            ReadingBlock("Майстерність · ${style.title}"){
                Passage("Відзнаки з’являються за навичку рівня 1, 3 і 5. Пробудження також підвищує відзнаку.",NeonSoft)
                if(style.runes.isNotEmpty())Passage(style.runes.joinToString(" · "){it.label},Gold)
                SwitchRow("Декоративні ефекти",a.effects){g.updateArmory(a.copy(effects=it))}
            }
        }
    }
}

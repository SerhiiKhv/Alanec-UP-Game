package com.example.sololeveling

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

private val gilt=Color(0xffc7a373)
private val tile=RoundedCornerShape(10.dp)
private val ink=Color(0xe3130d21)
private val pale=Color(0xffd3c5df)

@Composable
internal fun ArmoryHall(g:Game) {
    val a=g.armory
    val counts=remember(a.catalog) { wardrobe.associateWith { a.collected(it).size } }
    var selected by rememberSaveable { mutableStateOf(a.skin ?: g.gear.items.activeLook().takeUnless { it==SetLook.PLAIN }
        ?: wardrobe.maxBy { counts.getValue(it) }) }
    val index=wardrobe.indexOf(selected)
    val strip=rememberLazyListState()
    LaunchedEffect(index){strip.animateScrollToItem((index-2).coerceAtLeast(0))}
    fun step(delta:Int){selected=wardrobe[Math.floorMod(index+delta,wardrobe.size)]}
    val pieces=a.collected(selected)
    val models=modelsByLook.getValue(selected)
    val active=a.skin==selected
    val full=pieces.size==8
    var slot by remember(selected) { mutableIntStateOf(-1) }
    val res=LocalContext.current.resources
    val art=remember(res,selected){ArenaArt().apply { preparePreview(res,selected.role) }}
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)){
        Box(Modifier.fillMaxWidth().aspectRatio(1.5f).pointerInput(index) {
            var dx=0f
            detectHorizontalDragGestures(onDragStart={dx=0f},onDragEnd={
                if(kotlin.math.abs(dx)>48.dp.toPx())step(if(dx<0)1 else -1)
            }) { change,move->change.consume();dx+=move }
        }) {
            Image(painterResource(R.drawable.armory_hall),null,Modifier.matchParentSize(),contentScale=ContentScale.FillBounds)
            Canvas(Modifier.matchParentSize().semantics{contentDescription=selected.title}) {
                drawIntoCanvas { art.draw(it.nativeCanvas,selected.role,ArenaMotion.READY,size.width*.50f,
                    size.height*.831f,size.height*.733f,if(pieces.isEmpty()).33f else 1f,0f) }
            }
            for(dir in listOf(-1,1)){
                Box(Modifier.align(if(dir<0) Alignment.CenterStart else Alignment.CenterEnd).padding(7.dp)
                    .size(44.dp).clip(tile).background(ink).border(1.dp,gilt.copy(alpha=.58f),tile)
                    .clickable(onClickLabel=if(dir<0)"Попередній комплект" else "Наступний комплект"){step(dir)},
                    contentAlignment=Alignment.Center){Text(if(dir<0)"‹" else "›",color=Gold,fontSize=28.sp)}
            }
            Text("${selected.title}   ${pieces.size}/8",Modifier.align(Alignment.BottomCenter)
                .padding(bottom=5.dp).background(ink,tile).padding(horizontal=14.dp,vertical=4.dp),
                color=if(full)Gold else Color.White,fontSize=16.sp,fontWeight=FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),horizontalArrangement=Arrangement.SpaceBetween){
            Text("Комплекти  ${counts.values.count { it==8 }}/${wardrobe.size}",color=Gold,fontSize=13.sp)
            Text("Варіанти  ${a.catalog.size}/${modelsByLook.values.sumOf { it.size }}",color=NeonSoft,fontSize=13.sp)
        }
        LazyRow(state=strip,contentPadding=PaddingValues(horizontal=10.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            items(wardrobe,key={it.name}){ look->
                val count=counts.getValue(look)
                Column(Modifier.width(60.dp).clip(tile).background(if(selected==look) Color(0xff51306f) else ink)
                    .border(if(selected==look)2.dp else 1.dp,when { selected==look->NeonSoft;count==8->gilt;else->Color(0xff473657) },tile)
                    .clickable { selected=look }.padding(3.dp),horizontalAlignment=Alignment.CenterHorizontally){
                    Image(painterResource(look.face),look.title,Modifier.size(49.dp),alpha=if(count==0).40f else 1f)
                    Text("$count/8",color=if(count==8)Gold else pale,fontSize=11.sp)
                }
            }
        }
        Column(Modifier.padding(horizontal=12.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                Text("${if(selected.family!=null)GearCatalog.familyName(selected.family!!) else if(selected.tier!=null)"Класичний" else "Універсальний"} · ${models.count { it.modelKey in a.catalog }}/${models.size} варіантів",color=NeonSoft,fontSize=13.sp)
                Text(if(active)"Обрано" else if(full)"Відкрито" else "Ще ${8-pieces.size} з 8",color=Gold,fontSize=12.sp)
            }
            for(row in listOf(listOf(0,1,2,3),listOf(7,4,5,6))){
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    for(i in row){
                        val variants=models.filter { it.slot==i }
                        val seen=variants.filter { it.modelKey in a.catalog }
                        val item=seen.lastOrNull() ?: variants.first()
                        Column(Modifier.weight(1f).clip(tile).background(if(i==slot)Color(0xff43295e) else ink)
                            .border(1.dp,if(i==slot)NeonSoft else if(i in pieces)gilt else Color(0xff473657),tile)
                            .clickable { slot=if(slot==i)-1 else i }.padding(3.dp),horizontalAlignment=Alignment.CenterHorizontally){
                            GearArt(item,Modifier.size(41.dp),if(seen.isEmpty()).27f else 1f)
                            Text(GearInfo.slotNames[i],color=if(i in pieces)Gold else pale,fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                            Text("${seen.size}/${variants.size}",color=pale,fontSize=10.sp)
                        }
                    }
                }
            }
            if(slot>=0) {
                Panel {
                    for((tier,group) in models.filter { it.slot==slot }.groupBy { it.tier }){
                        Text(GearInfo.tierNames[tier],color=tierColors[tier],fontSize=12.sp)
                        for(piece in group) {
                            val known=piece.modelKey in a.catalog
                            Text((if(known)"✓  " else "○  ")+piece.name.substringBefore(" · "),
                                color=if(known)Gold else pale,fontSize=13.sp)
                        }
                    }
                }
            }
            if(full) {
                FightButton(if(active)"Повернути вигляд спорядження" else "Обрати образ",modifier=Modifier.fillMaxWidth()){
                    g.updateArmory(a.copy(skin=if(active)null else selected))
                }
            } else {
                val target=selected
                val focus=target.universal?.let { GearCatalog.FOCUS_BASE+it } ?: target.family ?: GearCatalog.LEGACY
                val available=target.family==null || focus in g.availableGearFamilies()
                SmallBtn(when{
                    !available -> "Спочатку відкрий клас"
                    g.gearFocus==focus -> "Бажана здобич обрана"
                    target.tier!=null -> "Шукати класичні комплекти"
                    else -> "Зробити бажаною здобиччю"
                },Modifier.fillMaxWidth(),available && g.gearFocus!=focus){g.selectGearFocus(focus)}
                if(target.tier!=null)Text("Рідкість знахідки залежить від рівня героя й нагороди.",color=pale,fontSize=12.sp)
            }
            a.skin?.takeUnless { active }?.let { fixed->
                TextButton(onClick={g.updateArmory(a.copy(skin=null))}){Text("Зняти образ «${fixed.title}»",color=Gold)}
            }
            Text("4 споряджені речі змінюють вигляд автоматично. Знайди всі 8 слотів, щоб носити образ окремо від спорядження. Продаж не стирає знахідку.",
                color=pale,fontSize=12.sp,lineHeight=17.sp)
            Spacer(Modifier.height(8.dp))
        }
    }
}

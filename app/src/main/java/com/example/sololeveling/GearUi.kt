package com.example.sololeveling
import androidx.compose.runtime.DisposableEffect

import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.roundToInt

private val universalFilters=(1..10).map { GearCatalog.FOCUS_BASE+it }
private val familyCrests = listOf("w1","m1","x1","g1","h1","t1","q1","s1","l1","k1","b1","z1","y1")
private val familyArtColors = listOf(
    Color(0xFFAAADB9), // universal
    Color(0xFFE3A369), // warrior
    Color(0xFF70A8FF), // mage
    Color(0xFF46DFC0), // assassin
    Color(0xFF9BB5D8), // guard
    Color(0xFFFFE9A2), // healer
    Color(0xFFD7BF6C), // tactician
    Color(0xFF58D8FF), // spellblade
    Color(0xFFA778FF), // shadow
    Color(0xFFFFC36B), // paladin
    Color(0xFF9FE86A), // alchemist
    Color(0xFFFF6656), // berserker
    Color(0xFF6DE2D8), // time
    Color(0xFFE65BEF)  // abyss
)

// Shift the violet accents of class armor and weapons while keeping neutral
// silver and dark materials close to the original. Named gemstones stay true
// to their original colors (rings and amulets are not hue-shifted).
private val familyHueShift = floatArrayOf(
    0f, 87f, -46f, -119f, -52f, 103f, 91f,
    -82f, 0f, 92f, -173f, 117f, -106f, 29f
)
internal fun familyMatrix(family: Int): FloatArray? {
    val degrees = familyHueShift.getOrElse(family - 1) { 0f }
    if (degrees == 0f) return null
    val radians = degrees * (Math.PI.toFloat() / 180f)
    val c = cos(radians)
    val s = sin(radians)
    // Standard luminance-preserving hue rotation, softened to retain metal tone.
    val m = floatArrayOf(
        .213f + c * .787f - s * .213f, .715f - c * .715f - s * .715f, .072f - c * .072f + s * .928f, 0f, 0f,
        .213f - c * .213f + s * .143f, .715f + c * .285f + s * .140f, .072f - c * .072f - s * .283f, 0f, 0f,
        .213f - c * .213f - s * .787f, .715f - c * .715f + s * .715f, .072f + c * .928f + s * .072f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )
    for (row in 0..2) for (col in 0..2) {
        val index = row * 5 + col
        m[index] = m[index] * .85f + if (row == col) .15f else 0f
    }
    return m
}

@Composable
internal fun GearArt(item: Item, modifier: Modifier = Modifier, opacity: Float = 1f, onCounter:Boolean=false) {
    val tier = item.tier
    val accent = familyArtColors.getOrElse((item.family-1).coerceAtLeast(0)) { familyArtColors[0] }
    val rarity = tierColors[tier]
    val frame = RoundedCornerShape(8.dp)
    val art = item.artResource()
    val artFilter = remember(item.family,item.slot,tier) {
        when {
            tier==1 && item.slot !in 5..6 -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                .98f,0f,0f,0f,0f, 0f,1.10f,0f,0f,6f, 0f,0f,1.19f,0f,15f, 0f,0f,0f,1f,0f)))
            tier>=2 && item.family>=2 && item.slot !in 5..6 -> familyMatrix(item.family)?.let { ColorFilter.colorMatrix(ColorMatrix(it)) }
            else -> null
        }
    }
    if(onCounter){
        Image(painterResource(art),contentDescription=item.name,modifier=modifier.alpha(opacity),
            colorFilter=artFilter,contentScale=ContentScale.Fit,alignment=Alignment.BottomCenter)
        return
    }
    Box(modifier.alpha(opacity), contentAlignment = Alignment.Center) {
        if(tier>0) {
            val light = if(tier==2 && item.family>=2) accent else rarity
            Box(Modifier.fillMaxSize().clip(frame).background(
                Brush.radialGradient(listOf(light.copy(alpha=.14f*tier),light.copy(alpha=.045f*tier),Color.Transparent))
            ))
        }
        if(tier>=3) {
            Canvas(Modifier.fillMaxSize()) {
                val d=size.minDimension
                val tint=if(tier==4) Color(0xFFFFD890) else rarity
                drawCircle(tint.copy(alpha=.62f),d*.395f,style=Stroke(d*.011f))
                drawCircle(rarity.copy(alpha=.56f),d*.35f,style=Stroke(d*.006f))
                val rays=if(tier==4) 16 else 8
                repeat(rays) { i ->
                    val angle=(i*Math.PI*2/rays).toFloat()
                    val dir=Offset(cos(angle),sin(angle))
                    drawLine(tint.copy(alpha=.78f),center+dir*(d*.365f),
                        center+dir*(d*(if(i%2==0) .465f else .414f)),d*.013f)
                }
            }
        }
        Image(painterResource(art),contentDescription=item.name,
            modifier=Modifier.fillMaxSize(when(tier){0->.84f;1->.89f;else->.96f}),
            colorFilter=artFilter,contentScale=ContentScale.Fit)
        if(tier>0) {
            Box(Modifier.fillMaxSize(.98f).border(if(tier>=3) 1.5.dp else 1.dp,
                rarity.copy(alpha=if(tier>=3) .9f else .55f),frame))
        }
        if(tier==4) Canvas(Modifier.fillMaxSize()) {
            val d=size.minDimension
            for((x,y) in listOf(.15f to .18f,.84f to .70f,.76f to .12f)) {
                val star=Offset(x*d,y*d)
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFCC69),Color.Transparent),star,d*.10f),d*.10f,star)
                drawLine(Color.White,star-Offset(0f,.066f*d),star+Offset(0f,.066f*d),.019f*d)
                drawLine(Color.White,star-Offset(.049f*d,0f),star+Offset(.049f*d,0f),.014f*d)
            }
        }
        if (item.family >= 2) {
            Pic(skillIconResource(familyCrests[item.family-2]),15,
                Modifier.align(Alignment.BottomStart).background(Color(0xDD190F27),RoundedCornerShape(4.dp))
                    .border(.5.dp,accent.copy(alpha=.7f),RoundedCornerShape(4.dp)))
        }
    }
}

@Composable
internal fun SetDescription(g: Game, item: Item) {
    val family=item.family
    val muted=Color(0xFFCCC1DB)
    Text(item.familyLabel,color=NeonSoft,fontSize=13.sp,fontWeight=FontWeight.SemiBold)
    val look=SetLook.of(item) ?: return
    val count=g.gear.items.lookCounts()[look] ?: 0
    Text(when {
        count<LOOK_THRESHOLD -> "Образ · $count/$LOOK_THRESHOLD справних речей"
        g.armory.skin==look -> "Образ закріплено"
        g.armory.skin!=null -> "Закріплено образ «${g.armory.skin?.title}»"
        look==g.gear.items.activeLook() -> "Образ активний"
        else -> "4 + 4 · показано комплект зі зброєю"
    },color=if(count>=LOOK_THRESHOLD) NeonSoft else muted,fontSize=12.sp)
    val next=listOf(3,5,7).firstOrNull { it>count }
    Text("$count/8 споряджено" + (if(next==null) " · усі бонуси активні" else " · до бонусу ще ${next-count}"),
        color=Gold,fontSize=12.sp)
    if(family==GearCatalog.LEGACY) {
        val amount=pct((item.tier+2)/100.0)
        val effects=listOf("+$amount золота"+if(item.tier==3) " і +5% удачі" else "",
            "+$amount бойового XP",listOf("Додатковий матеріал щотижня","Матеріали й уламок за випробування тижня",
                "Матеріали й уламок за 5 ідеальних днів на тиждень","+50% золота за ідеальний день",
                "+10% бойового XP та щотижня артефакт і матеріали")[item.tier])
        listOf(3,5,7).forEachIndexed { i,n ->
            Text("$n шт. · ${effects[i]}",color=if(count>=n) Gold else muted,fontSize=12.sp)
        }
        return
    }
    if(family==GearCatalog.UNIVERSAL) {
        Text("Бонус до характеристик речей цього комплекту",color=muted,fontSize=12.sp)
        for(n in listOf(3,5,7)){
            val active=count>=n && (n==7 || count<n+2)
            Text("$n шт. · +${pct(GearCatalog.universalBonus(item.variant,n))}",
                color=if(active) Gold else muted,fontSize=12.sp)
        }
        Text("Діє найвищий поріг. Можна поєднувати різну рідкість.",color=muted,fontSize=11.sp)
        return
    }
    val talent=setTalent(family)
    val trained=g.battleWorld.build.trained(family)
    val stats=(0..1).joinToString(" і ") { CombatStat.values()[GearCatalog.classFocus(family,it)].label }
    Text("Характеристики комплекту · $stats",color=muted,fontSize=12.sp)
    Text("«${talent.title}» · " + if(!trained) "вивчи навичку гілки «${GearCatalog.familyName(family)}», щоб отримати класовий ефект."
        else if(count<3) "потрібні 3 справні частини." else "активно з наступного бою",
        color=if(trained && count>=3) Gold else muted,fontSize=12.sp)
    for(n in listOf(3,5,7)) {
        val active=count>=n && (n==7 || count<n+2)
        Text("$n шт. · +${pct(GearCatalog.setBonus(n))} до характеристик · ${talent.description(n)}",
            color=if(active) Color.White else muted,fontWeight=if(active) FontWeight.Bold else FontWeight.Normal,
            fontSize=12.sp,lineHeight=17.sp)
    }
    Text("Діє найвищий поріг. Можна поєднувати різну рідкість.",color=muted,fontSize=11.sp)
}

val tierColors = listOf(
    Color(0xFF9A9A9A), Color(0xFF5C8DFF), Color(0xFFB44DFF), Color(0xFFFFB020), Color(0xFFFF7BE5)
)

@Composable
fun Chip(text: String, sel: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .folio(sel)
            .jewelTap(action=onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun SmallBtn(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val touch=remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource=touch,
        modifier = modifier.pressResponse(touch).folio(enabled),
        shape=RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Ivory,
            disabledContainerColor = Color(0xFF30283F),
            disabledContentColor = Color(0xFFBDB3CA)
        )
    ) {
        Text(text, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
fun ItemActions(g: Game, item: Item) {
    val up = upgradeCost(item)
    val rc = repairCost(item)
    val a=g.armory
    val locked=item.id in a.locks
    val protected=a.protected(item.id)
    if(a.reserved(item.id))Text("Захищено набором · "+a.kits.values.filter {item.id in it.ids}.joinToString { it.name },color=Gold,fontSize=12.sp)
    TextButton(onClick={g.updateArmory(a.copy(locks=if(locked)a.locks-item.id else a.locks+item.id))},contentPadding=PaddingValues(0.dp)) {
        Text(if(locked)"Зняти особистий захист" else "Захистити від продажу й розбирання",color=if(locked)Gold else NeonSoft,fontSize=12.sp)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SmallBtn(if (item.eq) "Зняти" else "Одягнути", Modifier.weight(1f)) {
            if (item.eq) g.unequip(item.id) else g.equip(item.id)
        }
        SmallBtn(if (up == null) "Максимум" else "Покращити", Modifier.weight(1f), enabled = up != null) {
            g.upgrade(item.id)
        }
        SmallBtn("Ремонт", Modifier.weight(1f), enabled = rc > 0) { g.repair(item.id) }
    }
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SmallBtn(
            if (item.tier >= 4) "Не продається" else "Продати +${sellValue(item)}",
            Modifier.weight(1f),
            enabled = !item.eq && !protected && item.tier < 4
        ) { g.sell(item.id) }
        SmallBtn("Розібрати +${shardValue(item)} ул.", Modifier.weight(1f), enabled = !item.eq && !protected) {
            g.dismantle(item.id)
        }
    }
    if (up != null) {
        Spacer(Modifier.height(4.dp))
        Text("Покращення: ${up.first} золота + ${up.second} уламків", color = Dim, fontSize = 11.sp)
        temperRecipe(item)?.let { recipe ->
            Spacer(Modifier.height(8.dp))
            RecipeButton(g,recipe)
        }
    }
    if (rc > 0) {
        Text("Ремонт: $rc золота", color = Dim, fontSize = 11.sp)
    }
}

@Composable
fun ItemCard(g: Game, item: Item) {
    val col = tierColors[item.tier]
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GearArt(item, Modifier.size(64.dp), if (item.broken) 0.5f else 1f)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, color = col, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    "${GearInfo.tierNames[item.tier]} • ${GearInfo.slotNames[item.slot]}" +
                        (if (item.eq) " • одягнено" else ""),
                    color = Dim,
                    fontSize = 12.sp
                )
                Text(
                    "Якість ${item.quality}%" + (if (item.upg > 0) "  •  покращення +${item.upg}" else ""),
                    color = Dim,
                    fontSize = 12.sp
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(item.statText(), color = Color.White, fontSize = 14.sp)
        Comparison(g,item)
        SetDescription(g,item)
        val pt = item.passiveText()
        if (pt != null) {
            Text(pt, color = NeonSoft, fontSize = 12.sp)
        }
        if (item.tier >= 1) {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pic(if (item.broken) R.drawable.ic_broken else R.drawable.ic_repair, 18)
                Spacer(Modifier.width(6.dp))
                Box(Modifier.weight(1f)) { Bar(item.dur / 100f) }
                Spacer(Modifier.width(6.dp))
                Text(if (item.broken) "зламано" else "${item.dur}%", color = Dim, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        ItemActions(g, item)
    }
}

/** Coordinates are kept in the same Compose root for accurate touch/drop hit testing. */
private class EquipDrag {
    var item by mutableStateOf<Item?>(null)
    var point by mutableStateOf(Offset.Zero)
    var origin by mutableStateOf(Offset.Zero)
    val slots=mutableStateMapOf<Int,Rect>()
    fun clear() { item=null;point=Offset.Zero }
}

@Composable
private fun EquipmentSlot(g: Game,slot:Int,drag:EquipDrag,onSelect:(Int)->Unit) {
    val equipped=g.gear.items.firstOrNull { it.slot==slot && it.eq }
    val holding=drag.item
    val match=holding?.slot==slot
    val hover=match && drag.slots[slot]?.contains(drag.point)==true
    val frame=when {
        match -> if(hover)Color(0xFFEFFFBB) else Color(0xFF7EF3A7)
        holding!=null -> Color(0xFF372A49)
        equipped!=null -> tierColors[equipped.tier]
        else -> Color(0xFF68517D)
    }
    val shape=RoundedCornerShape(10.dp)
    Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(2.dp)) {
        Box(Modifier.size(49.dp).onGloballyPositioned { drag.slots[slot]=it.boundsInRoot() }
            .clip(shape).then(if(match)Modifier.background(Color(0xFF214833)) else Modifier.background(slotSurface))
            .border(if(match)3.dp else 1.5.dp,frame,shape)
            .semantics { contentDescription=GearInfo.slotNames[slot]+": "+(equipped?.name ?: "Порожній слот") }
            .clickable(enabled=equipped!=null && holding==null) { equipped?.let { onSelect(it.id) } },
            contentAlignment=Alignment.Center) {
            if(equipped==null) Pic(itemImgs[0][slot],54,Modifier.alpha(if(match).55f else .25f))
            else GearArt(equipped,Modifier.size(57.dp),if(equipped.broken).4f else 1f)
            if(equipped?.broken==true) Pic(R.drawable.ic_broken,24,Modifier.align(Alignment.BottomEnd))
            if(equipped!=null && equipped.upg>0) Text("+${equipped.upg}",Modifier.align(Alignment.TopEnd).background(Color(0xE91A1027),RoundedCornerShape(5.dp)).padding(horizontal=4.dp),color=Gold,fontSize=10.sp)
        }
        Text(GearInfo.slotNames[slot],fontSize=10.sp,color=if(match)Color(0xFFB2FFD0) else Color(0xFFD3C6E3),maxLines=1)
    }
}

@Composable
private fun GearFilter(label:String,values:List<String>,selected:Int,modifier:Modifier=Modifier,onSelect:(Int)->Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        Box(Modifier.fillMaxWidth().heightIn(min=42.dp).clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF312044)).border(1.dp,Color(0xFF80629B),RoundedCornerShape(8.dp))
            .clickable { expanded=true }.padding(horizontal=9.dp,vertical=6.dp),
            contentAlignment=Alignment.CenterStart) {
            Column {
                Text(label,color=Color(0xFFCCB5E6),fontSize=10.sp)
                Text(values[selected]+" ▾",color=Color.White,fontSize=12.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
            }
        }
        DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) {
            values.forEachIndexed { i,v ->
                DropdownMenuItem(text={Text(v,color=if(i==selected)NeonSoft else Color.White)},onClick={onSelect(i);expanded=false})
            }
        }
    }
}

@Composable
private fun InventoryIcon(g:Game,item:Item,drag:EquipDrag,onSelect:(Int)->Unit) {
    var coordinates by remember(item.id) { mutableStateOf<LayoutCoordinates?>(null) }
    val eligible=g.level>=GearInfo.minLevel[item.tier]
    val shape=RoundedCornerShape(9.dp)
    val carrying=drag.item?.id==item.id
    val touch=if(eligible) Modifier.pointerInput(item.id,eligible) {
        detectDragGesturesAfterLongPress(
            onDragStart={ local ->
                val c=coordinates
                if(c!=null && c.isAttached) { drag.item=item;drag.point=c.localToRoot(local) }
            },
            onDragEnd={
                val chosen=drag.item
                val inside=chosen!=null && drag.slots[chosen.slot]?.contains(drag.point)==true
                if(chosen!=null && chosen.id==item.id && inside) g.equip(chosen.id)
                drag.clear()
            },
            onDragCancel={drag.clear()},
            onDrag={ change,_ ->
                change.consume()
                val c=coordinates
                if(drag.item?.id==item.id && c!=null && c.isAttached) drag.point=c.localToRoot(change.position)
            }
        )
    } else Modifier
    Box(Modifier.fillMaxWidth().aspectRatio(1f).onGloballyPositioned { coordinates=it }
        .clip(shape).background(Color(0xFF1B112A))
        .border(1.5.dp,tierColors[item.tier],shape)
        .then(touch)
        .semantics { contentDescription=item.name+(if(eligible)". Утримайте для перетягування." else ". Потрібен рівень ${GearInfo.minLevel[item.tier]}.") }
        .clickable { if(drag.item==null)onSelect(item.id) },
        contentAlignment=Alignment.Center) {
        GearArt(item,Modifier.fillMaxSize(.95f),if(carrying).18f else if(!eligible || item.broken).42f else 1f)
        if(item.upg>0) Text("+${item.upg}",Modifier.align(Alignment.TopEnd).padding(4.dp),color=Gold,fontSize=10.sp,fontWeight=FontWeight.Bold)
        Text("${item.quality}%",Modifier.align(Alignment.BottomEnd).background(Color(0xE9181024),RoundedCornerShape(4.dp)).padding(horizontal=4.dp),
            color=Color.White,fontSize=10.sp)
        if(!eligible) Text("Lv.${GearInfo.minLevel[item.tier]}",Modifier.align(Alignment.BottomStart).background(Color(0xFF211730),RoundedCornerShape(4.dp)).padding(3.dp),color=Gold,fontSize=9.sp)
        if(item.id in g.armory.fresh)Text("Нова",Modifier.align(Alignment.TopStart).background(Color(0xff583086),RoundedCornerShape(4.dp)).padding(horizontal=3.dp),color=Color.White,fontSize=9.sp)
        if(g.armory.protected(item.id))Text("🔒",Modifier.align(Alignment.CenterStart).background(Color(0xbb170d26)),fontSize=11.sp)
        if(item.broken) Pic(R.drawable.ic_broken,20,Modifier.align(Alignment.CenterEnd))
    }
}

/** A single workspace: equipment slots stay visible as the bag scrolls below. */
@Composable
private fun EquipmentWorkspace(g:Game,modifier:Modifier=Modifier,onSelect:(Int)->Unit) {
    val drag=remember { EquipDrag() }
    var bulk by remember { mutableStateOf(false) }
    var kits by remember { mutableStateOf(false) }
    var filters by remember { mutableStateOf(false) }
    var slotFilter by remember { mutableIntStateOf(0) }
    var rarityFilter by remember { mutableIntStateOf(0) }
    var statusFilter by remember { mutableIntStateOf(0) }
    var familyFilter by remember { mutableIntStateOf(GearCatalog.ANY) }
    val all=g.gear.items.filter { !it.eq }
    val families=listOf(GearCatalog.ANY,GearCatalog.LEGACY,GearCatalog.UNIVERSAL)+
        universalFilters.filter { id -> all.any { it.variant==id-GearCatalog.FOCUS_BASE } }+g.availableGearFamilies().toList()+
        all.map { it.family }.filter { it>=2 && it !in g.availableGearFamilies() }.distinct().sorted()
    val familyIndex=families.indexOf(familyFilter).coerceAtLeast(0)
    val list=all.filter { item ->
        (families[familyIndex]==GearCatalog.ANY || item.family==families[familyIndex] ||
            (GearCatalog.universalFocus(families[familyIndex]) && item.variant==families[familyIndex]-GearCatalog.FOCUS_BASE)) &&
            (slotFilter==0 || item.slot==slotFilter-1) &&
            (rarityFilter==0 || item.tier==rarityFilter-1) &&
            when(statusFilter) {
                1 -> g.level>=GearInfo.minLevel[item.tier] && !item.broken
                2 -> item.broken || (item.tier>=1 && item.dur<100)
                3 -> item.id in g.armory.fresh
                4 -> g.armory.protected(item.id)
                else -> true
            }
    }.let { g.armory.orderOf(it) }
    fun resetFilters(){
        slotFilter=0
        familyFilter=GearCatalog.ANY
        rarityFilter=0
        statusFilter=0
    }
    if(kits)KitDialog(g){kits=false}
    if(bulk)BulkDialog(g,list){bulk=false}
    val density=LocalDensity.current
    Box(modifier.onGloballyPositioned { drag.origin=it.positionInRoot() }) {
        Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Column(Modifier.fillMaxWidth(.417f).verticalScroll(rememberScrollState()),
                verticalArrangement=Arrangement.spacedBy(6.dp)) {
            val worn=g.gear.items.worn()
            val look=g.armory.display(g.gear.items)
            val leading=worn.lookCounts().maxByOrNull { it.value }
            Row(Modifier.fillMaxWidth().folio().padding(6.dp),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Image(painterResource(look.face),null,Modifier.size(44.dp).amethyst())
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                    Text(look.title,color=Gold,fontSize=14.sp,fontWeight=FontWeight.Bold)
                    Text(if(g.armory.skin==look)"Закріплено · ${worn.size}/8" else "Споряджено · ${worn.size}/8",
                        color=Ivory,fontSize=12.sp)
                    Milestones(worn.size,8)
                }
            }
            Column(Modifier.fillMaxWidth().folio().padding(6.dp),
                verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
                    (0..3).forEach { Box(Modifier.weight(1f),contentAlignment=Alignment.Center){ EquipmentSlot(g,it,drag,onSelect) } }
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
                    listOf(7,4,5,6).forEach { Box(Modifier.weight(1f),contentAlignment=Alignment.Center){ EquipmentSlot(g,it,drag,onSelect) } }
                }
            }
            if(worn.any { it.broken })Text("Потребують ремонту · ${worn.count { it.broken }}",color=Danger,fontSize=13.sp)
            if(look==SetLook.PLAIN) {
                Text("${leading?.key?.title ?: "До зміни образу"} · ${leading?.value ?: 0}/$LOOK_THRESHOLD",
                    color=NeonSoft,fontSize=12.sp)
                Milestones(leading?.value ?: 0,LOOK_THRESHOLD,AmethystLight)
            }
            }
            Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(5.dp)){
            val holding=drag.item
            val filtered=slotFilter!=0 || familyIndex!=0 || rarityFilter!=0 || statusFilter!=0
            if(holding!=null) Box(Modifier.height(48.dp),contentAlignment=Alignment.CenterStart){ Text("Перенеси в слот «${GearInfo.slotNames[holding.slot]}»",color=Gold,fontSize=12.sp) }
            else Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp),verticalAlignment=Alignment.CenterVertically){
                SmallBtn("Набори",Modifier.weight(1f)){ kits=true }
                SmallBtn((if(filtered)"• " else "")+"Фільтри ${list.size}",Modifier.weight(1.25f)){ filters=!filters }
                SmallBtn("Розібрати",Modifier.weight(1f),list.isNotEmpty()){bulk=true}
            }
            if(filters) {
            GameAlertDialog(onDismissRequest={filters=false},title={Glow("Фільтри")},
                dismissButton={if(filtered)TextButton(onClick={resetFilters()}){Text("Скинути",color=NeonSoft)}},confirmButton={
                FightButton("Показати · ${list.size}"){filters=false}
            },text={
            Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                GearFilter("Сортування",BagOrder.values().map { it.label },g.armory.order.ordinal,Modifier.weight(1f)) {
                    g.updateArmory(g.armory.copy(order=BagOrder.values()[it]))
                }
            GearFilter("Комплект",families.map { GearCatalog.familyName(it) },familyIndex,Modifier.weight(1f)) {
                if(drag.item==null) familyFilter=families[it]
            }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                GearFilter("Тип",listOf("Усі")+GearInfo.slotNames,slotFilter,Modifier.weight(1f)) { if(drag.item==null)slotFilter=it }
                GearFilter("Рідкість",listOf("Усі")+GearInfo.tierNames,rarityFilter,Modifier.weight(1f)) { if(drag.item==null)rarityFilter=it }
                GearFilter("Стан",listOf("Усі","Доступні","Ремонт","Нові","Захищені"),statusFilter,Modifier.weight(1f)) { if(drag.item==null)statusFilter=it }
            }
            }
            })
            }
            if(list.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center) {
                    Column(horizontalAlignment=Alignment.CenterHorizontally){
                        Pic(R.drawable.gem_bag,34)
                        Text(if(all.isEmpty())"Інвентар порожній" else "Немає предметів за цими фільтрами",color=Dim,fontSize=13.sp)
                        if(filtered)TextButton(onClick={resetFilters()}){Text("Скинути фільтри",color=Gold)}
                    }
                }
            } else LazyVerticalGrid(columns=GridCells.Adaptive(70.dp),modifier=Modifier.weight(1f).fillMaxWidth(),
                contentPadding=PaddingValues(bottom=8.dp),horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                items(list,key={it.id}) { item -> InventoryIcon(g,item,drag,onSelect) }
            }
        }
        }
        drag.item?.let { held ->
            val size=with(density){62.dp.toPx()}
            val p=drag.point-drag.origin
            Box(Modifier.offset { IntOffset((p.x-size/2).roundToInt(),(p.y-size*.75f).roundToInt()) }
                .size(62.dp).zIndex(10f).clip(RoundedCornerShape(9.dp)).background(Color(0xEB2C1A3D)).border(2.dp,Color(0xFFB2FFD0),RoundedCornerShape(9.dp)),
                contentAlignment=Alignment.Center) { GearArt(held,Modifier.size(56.dp)) }
        }
    }
}

@Composable
private fun GearEffects(g:Game) {
    val b=g.bonuses()
    Panel {
        Glow("ІГРОВІ ХАРАКТЕРИСТИКИ",16)
        Text("Атака +${f1(b.combat.attack)}   Захист +${f1(b.combat.defense)}",color=Color.White,fontSize=14.sp)
        Text("Мана +${f1(b.combat.mana)}   Удача +${f1(b.combat.luck)}",color=Color.White,fontSize=14.sp)
        Text("Спорядження збільшує бойову шкоду, HP та захист. Для складних розломів потрібні атака або мана та захист.",color=Dim,fontSize=12.sp)
    }
    Panel {
        Glow("ЕФЕКТИ",14)
        Text("Бойовий XP: ${g.combatXp}",color=NeonSoft,fontSize=14.sp)
        Text("Бонус бойового XP: +${pct(b.combatXpBonus(false))}; проти ігрових босів +${pct(b.combatXpBonus(true))} (до 30%)",color=Color.White,fontSize=13.sp)
        Text("Золото +${pct(b.gold)} (до 40%)   Удача +${pct(b.luck)} (до 20%)",color=Color.White,fontSize=13.sp)
        b.lines.forEach { Text(it,color=NeonSoft,fontSize=12.sp) }
        for((family,count) in activeSetCounts(g.gear.items)) {
            val t=setTalent(family)
            val effect=when {
                count<3 -> "потрібно ще ${3-count} част."
                !g.battleWorld.build.trained(family) -> "вивчи навичку гілки «${GearCatalog.familyName(family)}»"
                else -> t.description(count)
            }
            Text("«${t.title}» · $effect",color=Gold,fontSize=13.sp)
        }
        if(b.lines.isEmpty()) Text("Комплект активується від 3 справних деталей. Пасивні ефекти доступні з епічної рідкості.",color=Dim,fontSize=12.sp)
        Text("Основний XP розвитку від речей не залежить.",color=Dim,fontSize=12.sp)
    }
}

@Composable
private fun LootFocus(g: Game) {
    val families=listOf(GearCatalog.ANY,GearCatalog.UNIVERSAL,GearCatalog.LEGACY)+universalFilters+g.availableGearFamilies().toList()
    val selected=families.indexOf(g.gearFocus).coerceAtLeast(0)
    GearFilter("Бажана здобич",families.map { GearCatalog.familyName(it) },selected,Modifier.fillMaxWidth()) {
        g.selectGearFocus(families[it])
    }
    Text("Комплект для прямих знахідок. Зараз доступна рідкість до «${GearInfo.tierNames[eligibleTier(g.level)]}».",color=Dim,fontSize=11.sp)
}

@Composable
internal fun Wallet(g: Game) {
    Row(Modifier.horizontalScroll(rememberScrollState()),verticalAlignment=Alignment.CenterVertically) {
        Pic(R.drawable.gem_coin,20,Modifier.semantics { contentDescription = "Золото" })
        Text(" ${g.gear.gold}",color=Gold,fontWeight=FontWeight.Bold,fontSize=13.sp)
        Spacer(Modifier.width(9.dp))
        Pic(R.drawable.gem_shards,20,Modifier.semantics { contentDescription = "Уламки" })
        Text(" ${g.gear.shards}",color=NeonSoft,fontWeight=FontWeight.Bold,fontSize=13.sp)
    }
}

@Composable
internal fun InventoryScreen(g: Game, onBack: () -> Unit) {
    var section by rememberSaveable { mutableIntStateOf(0) }
    var sel by rememberSaveable { mutableIntStateOf(-1) }
    Column(Modifier.fillMaxSize().padding(horizontal=12.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            HeroBack(onBack)
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            Chip("Спорядження",section==0){ section=0 }
            Chip("Примірочна",section==4){ section=4 }
            Chip("Палата",section==3){ section=3 }
            Chip("Матеріали",section==1){ section=1 }
            Chip("Ефекти",section==2){ section=2 }
            }
            Box(Modifier.widthIn(max=118.dp).padding(start=6.dp)){Wallet(g)}
        }
        Box(Modifier.weight(1f).fillMaxWidth().sceneChange(section)){
        if (section==0) EquipmentWorkspace(g,Modifier.fillMaxSize()) { g.inspect(it);sel=it }
        else if(section==4)FittingRoom(g)
        else if(section==3)ArmoryHall(g)
        else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            if (section==1) Workshop(g) else GearEffects(g)
        }
        }
    }

    val si = g.gear.items.firstOrNull { it.id == sel }
    if (si != null) {
        var preview by remember(si.id) { mutableStateOf(false) }
        GameAlertDialog(
            onDismissRequest = { if(preview)preview=false else sel = -1 },
            containerColor = Bg2,
            title = { Glow(if(preview)"ПРИМІРКА" else "ПРЕДМЕТ", 18) },
            dismissButton = {
                TextButton(onClick={preview=!preview}) {
                    Text(if(preview)"Опис" else if(si.eq)"Огляд без речі" else "Приміряти",color=NeonSoft)
                }
            },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                if(preview) {
                    Text(si.name,color=Gold,fontWeight=FontWeight.Bold)
                    val worn=if(si.eq)g.gear.items.worn().filterNot { it.id==si.id } else g.gear.items.previewWith(si)
                    val result=g.armory.display(worn)
                    val trial=SetLook.of(si)
                    val n=trial?.let { worn.lookCounts()[it] } ?: 0
                    val current=g.armory.display(g.gear.items)
                    Row(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically,
                        horizontalArrangement=Arrangement.spacedBy(7.dp)){
                        Image(painterResource(current.face),current.title,Modifier.size(36.dp).amethyst())
                        Text("→",color=Gold)
                        Image(painterResource(result.face),result.title,Modifier.size(36.dp).amethyst())
                        Text(if(current==result)"Без зміни образу" else result.title,Modifier.weight(1f),color=NeonSoft,fontSize=14.sp)
                    }
                    if(trial!=null && n<LOOK_THRESHOLD)Milestones(n,LOOK_THRESHOLD,AmethystLight)
                    if(trial!=null && trial!=result) Text(when {
                        g.armory.skin!=null -> "Образ закріплено в Збройній палаті"
                        si.broken -> "Спочатку полагодь предмет"
                        n>=LOOK_THRESHOLD -> "4 + 4 · пріоритет має комплект зі зброєю"
                        else -> "${trial.title} · $n/$LOOK_THRESHOLD для зміни образу"
                    },color=Dim,fontSize=12.sp)
                    FittingPreview(result,g.battleWorld.heroStyle(worn,g.armory))
                    Comparison(g,si)
                } else ItemCard(g, si)
            } },
            confirmButton = {
                TextButton(onClick = { sel = -1 }) { Text("Закрити", color = Gold) }
            }
        )
    }

}

@Composable
internal fun MarketScreen(g:Game,back:()->Unit,direct:Int) {
    var workshop by rememberSaveable(direct) { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        ShopTab(g,direct,back,workshop){workshop=true}
        if(workshop) InteriorSheet("Майстерня",{workshop=false}) { Workshop(g) }
    }
}

private val MaterialDrop.icon: Int get() = when (this) {
    MaterialDrop.FANG -> R.drawable.mat_fang
    MaterialDrop.PLATE -> R.drawable.mat_plate
    MaterialDrop.ESSENCE -> R.drawable.mat_essence
}

@Composable
internal fun MaterialList(pouch:Pouch, onlyDrops:Boolean=false) {
    MaterialDrop.values().forEach { mat ->
        val amount = pouch.countOf(mat)
        if (!onlyDrops || amount>0) {
            Row(Modifier.fillMaxWidth().padding(vertical=3.dp),verticalAlignment=Alignment.CenterVertically) {
                Pic(mat.icon,if(onlyDrops) 26 else 42)
                Column(Modifier.weight(1f).padding(horizontal=8.dp)) {
                    Text(mat.title,color=Color.White,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
                    if (!onlyDrops) {
                        Text(mat.source,color=NeonSoft,fontSize=12.sp)
                        Text(mat.use,color=Color(0xFFCBC0D9),fontSize=12.sp)
                    }
                }
                Text(if (onlyDrops) "+$amount" else amount.toString(),color=Gold,fontWeight=FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun Workshop(g:Game) {
    DisposableEffect(g){
        g.audio.forge=true
        onDispose { g.audio.forge=false }
    }
    var slot by rememberSaveable { mutableIntStateOf(0) }
    var tier by rememberSaveable { mutableIntStateOf(0) }
    var section by rememberSaveable { mutableIntStateOf(0) }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
        listOf("Кузня","Алхімія","Руни").forEachIndexed { index,title ->
            FightButton(title,modifier=Modifier.weight(1f),tone=if(section==index)Color(0xff753cab) else Color(0xff34264e)){section=index}
        }
    }
    if(section!=0){ FormulaList(g,section==2);return }
    val families=g.availableGearFamilies().toList()
    var family by rememberSaveable { mutableIntStateOf(0) }
    var model by rememberSaveable { mutableIntStateOf(0) }
    val choice=family.takeIf { it in families } ?: 0
    var universal by rememberSaveable { mutableIntStateOf(1) }
    val recipe=if(choice==0)craftRecipe(g.gear,slot,tier,universal) else masterRecipe(g.gear,slot,tier,choice,model)
    Panel {
        Glow("Матеріали",17)
        Text("За ідеальний день, випробування й бої. У нашесті кожен ворог дає 2 матеріали за перемогу над зграєю.",
            color=NeonSoft,fontSize=12.sp)
        MaterialList(g.battleWorld.materials)
        LootFocus(g)
        Text("Для покращення відкрий предмет у сумці. Матеріали можуть замінити уламки.",color=NeonSoft,fontSize=12.sp)
    }
    Panel {
        Glow("Створити предмет",17)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            GearFilter("Слот",GearInfo.slotNames,slot,Modifier.weight(1f)) { slot=it }
            GearFilter("Рідкість",GearInfo.tierNames,tier,Modifier.weight(1f)) { tier=it }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            GearFilter("Комплект",listOf("Універсальний")+families.map { GearCatalog.familyName(it) },
                families.indexOf(choice)+1,Modifier.weight(1.5f)){family=if(it==0)0 else families[it-1]}
            if(choice==0) GearFilter("Назва",(1..10).map { GearCatalog.universalName(it) },universal-1,
                Modifier.weight(1.5f)){universal=it+1}
            else GearFilter("Зразок",listOf("I","II","III"),model,Modifier.weight(1f)){model=it}
        }
        Row(Modifier.padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically) {
            GearArt(recipe.item,Modifier.size(65.dp))
            Column(Modifier.weight(1f).padding(start=8.dp)) {
                Text(recipe.item.name,color=Color.White,fontWeight=FontWeight.Bold)
                Text(recipe.item.statText(),color=NeonSoft,fontSize=13.sp)
                Text("${recipe.item.familyLabel} · якість ${recipe.item.quality}%",color=Color(0xFFCBC0D9),fontSize=12.sp)
            }
        }
        RecipeButton(g,recipe)
    }
}

@Composable
private fun RecipeButton(g:Game,recipe:ForgeRecipe) {
    val count = g.battleWorld.materials.countOf(recipe.material)
    val need = GearInfo.minLevel[recipe.item.tier]
    var infuse by remember(recipe){mutableStateOf(false)}
    if(!recipe.upgrade && recipe.item.tier==3){
        Row(Modifier.fillMaxWidth().clickable{infuse=!infuse},verticalAlignment=Alignment.CenterVertically){
            androidx.compose.material3.Checkbox(checked=infuse,onCheckedChange={infuse=it})
            Column{
                LifeCaption("Кування волі · якість 120%",Gold)
                LifeCaption("Есенція волі · ${g.will.balance}/$WILL_FORGE")
            }
        }
    }
    val enabled = recipe.available(g.gear,g.level,g.battleWorld.materials) && (!infuse || g.will.balance>=WILL_FORGE)
    var confirming by remember(recipe) { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Pic(recipe.material.icon,26)
        Text("${recipe.material.title}  $count/${recipe.quantity}",Modifier.weight(1f).padding(start=5.dp),
            color=if(count>=recipe.quantity) NeonSoft else Color(0xFFFFB19F),fontSize=12.sp)
    }
    if(recipe.shards>0)Text("Уламки · ${g.gear.shards}/${recipe.shards}",color=if(g.gear.shards>=recipe.shards) NeonSoft else Color(0xffffaa99),fontSize=13.sp)
    val action=if(recipe.upgrade) "Покращити без уламків" else "Створити"
    val label=if (g.level<need) "Доступно з рівня $need" else "$action · ${recipe.gold} зол."
    FightButton(label,enabled,Modifier.fillMaxWidth(),tone=Color(0xFF355B7F)) { confirming=true }
    if(confirming) {
        GameAlertDialog(onDismissRequest={confirming=false},containerColor=Bg2,
            title={ Text(action,color=Gold,fontWeight=FontWeight.Bold) },
            text={
                Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    val output = if(infuse)recipe.item.copy(quality=120) else if (recipe.upgrade) recipe.item.copy(upg=recipe.item.upg+1) else recipe.item
                    Text(output.name + if (recipe.upgrade) " +${output.upg}" else "",color=Color.White)
                    Text(output.statText(),color=NeonSoft)
                    if(infuse)Text("Якість 120% · $WILL_FORGE есенції волі",color=MintLife)
                    Text("Витрати · ${recipe.gold} золота",color=Gold)
                    if(recipe.shards>0)Text("Уламки × ${recipe.shards}",color=NeonSoft)
                    Text("${recipe.material.title} × ${recipe.quantity}",color=Color.White)
                }
            },
            confirmButton={TextButton(enabled=enabled,onClick={ confirming=false;g.useRecipe(recipe,infuse) }) {
                Text("Підтвердити",color=Gold)
            }},
            dismissButton={TextButton(onClick={ confirming=false }) { Text("Скасувати",color=NeonSoft) }})
    }
}

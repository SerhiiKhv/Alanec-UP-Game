package com.example.sololeveling

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache

import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.dp

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

internal val TitleFont = FontFamily(Font(R.font.alegreya, FontWeight.Normal))

// Compose surfaces, text, metals and accents. Opacity belongs to the layer.
val Bg1 = Color(0xFF100819)
val Bg2 = Color(0xFF241036)
val Plum = Color(0xFF39194F)
val Mulberry = Color(0xFF522565)
val Stone = Color(0xFF443653)
val AmethystCore = Color(0xFF632795)
val Raised = Color(0xFF6D338E)
val AmethystLight = Color(0xFFB966FF)
val Neon = Color(0xFFCA91F8)
val NeonSoft = Color(0xFFE6D2F5)
val Dim = Color(0xFFDECFEA)
val Ivory = Color(0xFFF7EEDB)
val Gold = Color(0xFFFFE0A0)
val AntiqueGold = Color(0xFFD6A957)
val Bronze = Color(0xFF987156)
val Umber = Color(0xFF603923)
val Rosewood = Color(0xFF461F32)
val Wine = Color(0xFF922C46)
val Danger = Color(0xFFFF6277)
val Ember = Color(0xFFF14F39)
val Peach = Color(0xFFFFAC8B)
val Honey = Color(0xFFFFAC42)
val Frost = Color(0xFFB7E7FF)
val Azure = Color(0xFF68BFFF)
val Sapphire = Color(0xFF355787)
val Pine = Color(0xFF206457)
val MintLeaf = Color(0xFF80E8B5)
val Orchid = Color(0xFFF097D4)
val SlateBlue = Color(0xFF28243D)
val Twilight = Color(0xFF161022)
val PanelBg = Bg2.copy(alpha=.90f)

internal val leafEdge = Brush.linearGradient(listOf(Gold, AntiqueGold, Bronze, Gold))
private val stoneEdge = Brush.linearGradient(listOf(Bronze,Raised,Bronze))
private val panelSurface = Brush.verticalGradient(listOf(Plum.copy(alpha=.949f),Bg2.copy(alpha=.941f),Twilight.copy(alpha=.957f)))
private val raisedSurface = Brush.verticalGradient(listOf(Raised,AmethystCore,Plum))
private val jewelSurface = Brush.verticalGradient(listOf(
    Raised,Mulberry,Bg2,AmethystCore))
private val panelShape = RoundedCornerShape(12.dp)

internal fun gameEdge(active:Boolean)=BorderStroke(1.dp,if(active)leafEdge else stoneEdge)
internal fun Modifier.amethyst(shape:Shape=CircleShape) =
    clip(shape).background(jewelSurface).border(1.3.dp,leafEdge,shape)

internal fun Modifier.folio(active:Boolean=false):Modifier =
    clip(panelShape).background(if(active)raisedSurface else panelSurface)
        .border(gameEdge(active),panelShape)

// Keep the ornaments in the margins of large panels, outside the text area.
internal fun Modifier.giltCorners()=drawWithCache {
    val inset=6.dp.toPx()
    val arm=10.dp.toPx()
    val stroke=1.dp.toPx()
    val corners=Path()
    for(dx in listOf(1,-1)) for(dy in listOf(1,-1)) {
        val x=if(dx==1)inset else size.width-inset
        val y=if(dy==1)inset else size.height-inset
        corners.moveTo(x+dx*arm,y)
        corners.lineTo(x+dx*arm*.38f,y)
        corners.lineTo(x,y+dy*arm*.38f)
        corners.lineTo(x,y+dy*arm)
    }
    onDrawBehind {
        if(size.width>60.dp.toPx() && size.height>44.dp.toPx())
            drawPath(corners,AntiqueGold,style=androidx.compose.ui.graphics.drawscope.Stroke(stroke))
    }
}

internal val slotSurface=Brush.radialGradient(listOf(Mulberry,Twilight))
internal val xpSurface=Brush.horizontalGradient(listOf(AmethystCore,AmethystLight,NeonSoft))
internal val battleXpSurface=Brush.horizontalGradient(listOf(Wine,Ember,Peach))

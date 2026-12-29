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

internal val Ivory = Color(0xFFF7EEDB)
internal val AntiqueGold = Color(0xFFD6A957)
internal val AmethystLight = Color(0xFFB966FF)
internal val AmethystCore = Color(0xFF632795)
internal val leafEdge = Brush.linearGradient(listOf(Gold, AntiqueGold, Color(0xFF8F562B), Gold))
private val stoneEdge = Brush.linearGradient(listOf(Color(0xFFB38965),Color(0xFF624076),Color(0xFF987156)))
private val panelSurface = Brush.verticalGradient(listOf(Color(0xF238194F),Color(0xF0241036),Color(0xF4170C27)))
private val raisedSurface = Brush.verticalGradient(listOf(Color(0xFF8043AB),AmethystCore,Color(0xFF391258)))
private val jewelSurface = Brush.verticalGradient(listOf(
    Color(0xFF934ED4),Color(0xFF481567),Color(0xFF200A34),Color(0xFF571B83)))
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

internal val slotSurface=Brush.radialGradient(listOf(Color(0xFF48245A),Color(0xFF180B25)))
internal val xpSurface=Brush.horizontalGradient(listOf(AmethystCore,AmethystLight,Color(0xFFEAC9FF)))
internal val battleXpSurface=Brush.horizontalGradient(listOf(Color(0xFF96273C),Color(0xFFEF5144),Color(0xFFFFB78B)))

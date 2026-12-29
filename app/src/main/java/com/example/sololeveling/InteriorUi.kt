package com.example.sololeveling

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

private val shade=Color(0xEE100A1B)
@Composable
internal fun BoxScope.InteriorArt(art:Int) {
    Image(painterResource(art),null,Modifier.matchParentSize(),contentScale=ContentScale.Crop)
    Box(Modifier.matchParentSize().background(Brush.verticalGradient(
        0f to shade.copy(.72f),.23f to Color.Transparent,.72f to Color.Transparent,1f to shade.copy(.62f))))
}

@Composable
internal fun BoxScope.SceneTitle(title:String,back:()->Unit,extras:@Composable RowScope.()->Unit={}) {
    Row(Modifier.align(Alignment.TopStart).fillMaxWidth().padding(horizontal=9.dp,vertical=3.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
        Marker("‹  $title",null,back)
        Spacer(Modifier.weight(1f))
        extras()
    }
}

@Composable
internal fun Marker(title:String,icon:Int?=null,action:()->Unit) {
    val shape=RoundedCornerShape(11.dp)
    Row(Modifier.heightIn(min=44.dp).widthIn(max=214.dp).clip(shape)
        .clickable(role=Role.Button,onClick=action).padding(vertical=3.dp)
        .background(shade,shape).border(gameEdge(true),shape).padding(horizontal=10.dp,vertical=6.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
        if(icon!=null)Pic(icon,22)
        Text(title,fontSize=14.sp,lineHeight=16.sp,fontFamily=FontFamily.Serif,fontWeight=FontWeight.Bold,
            color=Gold,maxLines=2,overflow=TextOverflow.Ellipsis)
    }
}

/** Positions a target by its centre, retaining the full tap area on small phones. */
@Composable
internal fun BoxScope.Spot(x:Float,y:Float,label:String,icon:Int?=null,action:()->Unit) {
    Box(Modifier.matchParentSize(),contentAlignment=BiasAlignment(x*2-1,y*2-1)) {
        Marker(label,icon,action)
    }
}

@Composable
internal fun InteriorSheet(title:String,close:()->Unit,body:@Composable ColumnScope.()->Unit) {
    BackHandler(onBack=close)
    Box(Modifier.fillMaxSize().background(shade.copy(.78f)).clickable(interactionSource=remember{androidx.compose.foundation.interaction.MutableInteractionSource()},indication=null){}.padding(9.dp),contentAlignment=Alignment.Center){
        Column(Modifier.widthIn(max=650.dp).fillMaxSize().windowArrival().folio(true).padding(horizontal=13.dp,vertical=5.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Box(Modifier.weight(1f)){Glow(title,18)}
                TextButton(onClick=close){Text("Закрити  ×",color=Gold)}
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom=10.dp),
                verticalArrangement=Arrangement.spacedBy(9.dp),content=body)
        }
    }
}

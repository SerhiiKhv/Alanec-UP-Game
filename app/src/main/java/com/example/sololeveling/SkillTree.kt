package com.example.sololeveling

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SkillTree(graph:AtlasGraph,selected:String,modifier:Modifier,choose:(String)->Unit) {
    val list=rememberLazyListState()
    val initial=graph.groups.maxByOrNull { g -> g.nodes.sumOf { it.level } }?.branch?.name.orEmpty()
    var expanded by rememberSaveable { mutableStateOf(initial) }
    var scrollTo by remember { mutableStateOf(-1) }
    LaunchedEffect(scrollTo) {
        if(scrollTo>=0) {
            list.scrollToItem(scrollTo)
            scrollTo=-1
        }
    }
    LazyColumn(modifier,state=list,verticalArrangement=Arrangement.spacedBy(6.dp)) {
        items(graph.groups,key={ it.branch.name }) { group ->
            val open=expanded==group.branch.name
            val color=Color(group.color)
            val frame=RoundedCornerShape(16.dp)
            val learned=group.nodes.count { it.level>0 }
            Column(Modifier.fillMaxWidth().clip(frame).background(Color(0xff110c20))
                .border(1.dp,color.copy(alpha=if(open) .6f else .27f),frame)) {
                Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(color.copy(alpha=.22f),
                    Color(0xff241934),color.copy(alpha=.08f))))
                    .clickable(role=Role.Button,onClickLabel=if(open)"Згорнути" else "Розгорнути") {
                        expanded=if(open) "" else group.branch.name
                        if(!open) scrollTo=graph.groups.indexOf(group)
                    }.padding(horizontal=12.dp,vertical=7.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Pic(skillIconResource(group.nodes.first().id),38)
                    Text(group.branch.label,Modifier.weight(1f),color=color,fontSize=16.sp,fontWeight=FontWeight.Bold)
                    Text("$learned / ${group.nodes.size}",color=Color(0xffe3d8f1),fontSize=12.sp)
                    Text(if(open)"−" else "+",color=color,fontSize=21.sp)
                }
                if(open) {
                    Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(color.copy(alpha=.09f),
                        Color.Transparent,Color(0x182c2059))))) {
                        Canvas(Modifier.matchParentSize()) {
                            repeat(65) { i ->
                                val at=Offset(((i*137)%251)/251f*size.width,((i*i*7+13*i)%257)/257f*size.height)
                                drawCircle(color.copy(alpha=if(i%5==0).39f else .16f),if(i%5==0)1.dp.toPx() else .6.dp.toPx(),at)
                            }
                        }
                        Column(Modifier.fillMaxWidth().padding(bottom=10.dp)) {
                            group.paths.chunked(3).forEach { paths ->
                                // Independent discoveries have no invented prerequisites.
                                if(group.branch!=Branch.SECRET) Fork(paths.size,color)
                                else Spacer(Modifier.height(12.dp))
                                Row(Modifier.fillMaxWidth()) {
                                    paths.forEach { path ->
                                        Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                                            path.forEachIndexed { i,node ->
                                                if(i>0) Link(color,path[i-1].level>0)
                                                SkillJewel(node,color,node.id==selected,choose)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Fork(count:Int,color:Color) {
    Canvas(Modifier.fillMaxWidth().height(25.dp)) {
        val x=size.width/2
        val y=size.height
        repeat(count) { i ->
            val end=size.width*(i+.5f)/count
            val line=Path().apply {
                moveTo(x,0f)
                cubicTo(x,.55f*y,end,.28f*y,end,y)
            }
            drawPath(line,color.copy(alpha=.14f),style=Stroke(5.dp.toPx()))
            drawPath(line,color.copy(alpha=.85f),style=Stroke(1.dp.toPx()))
        }
        drawCircle(color,3.dp.toPx(),Offset(x,2.dp.toPx()))
    }
}

@Composable
private fun Link(color:Color,lit:Boolean) {
    Canvas(Modifier.width(18.dp).height(19.dp)) {
        val c=if(lit)color else Color(0xff665779)
        val x=center.x
        val y=center.y
        val r=3.dp.toPx()
        drawLine(c,Offset(x,0f),Offset(x,size.height),1.3.dp.toPx())
        drawPath(Path().apply { moveTo(x,y-r*1.5f);lineTo(x+r,y);lineTo(x,y+r*1.5f);lineTo(x-r,y);close() },c)
    }
}

@Composable
private fun SkillJewel(node:TreeNode,color:Color,selected:Boolean,choose:(String)->Unit) {
    val learned=node.level>0
    val rim=when { selected || learned -> Gold; node.ready -> color; else -> Color(0xff756487) }
    val state=when { learned -> "Рівень ${node.level}";node.ready -> "Доступна";else -> "Закрита" }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
        .clickable(role=Role.Button,onClickLabel="$state. Деталі") { choose(node.id) }
        .padding(horizontal=2.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Box(Modifier.size(58.dp),contentAlignment=Alignment.Center) {
            Canvas(Modifier.matchParentSize()) {
                val radius=size.minDimension*.43f
                if(learned || node.ready || selected)
                    drawCircle(Brush.radialGradient(listOf(rim.copy(alpha=.52f),Color.Transparent)))
                drawCircle(Color(0xff1b122b),radius)
                drawCircle(rim,radius,style=Stroke((if(selected) 2.5f else 1.25f).dp.toPx()))
                drawCircle(rim.copy(alpha=.5f),radius-3.dp.toPx(),style=Stroke(.7.dp.toPx()))
                if(node.skill.kind==SkillKind.ULTIMATE) {
                    val x=center.x
                    drawPath(Path().apply { moveTo(x,0f);lineTo(size.width,x);lineTo(x,size.height);lineTo(0f,x);close() },
                        rim,style=Stroke(1.4.dp.toPx()))
                }
            }
            Pic(skillIconResource(node.id),40,Modifier.alpha(if(learned || node.ready)1f else .52f))
            Text(if(learned)node.level.toString() else if(node.ready)"+" else "◇",
                Modifier.align(Alignment.BottomEnd).background(Color(0xff21152d),CircleShape)
                    .border(1.dp,rim,CircleShape).size(18.dp),textAlign=TextAlign.Center,
                color=if(learned || node.ready)rim else Color.White,fontWeight=FontWeight.Bold,fontSize=11.sp,lineHeight=16.sp)
            if(node.equipped) Text("✓",Modifier.align(Alignment.TopStart).background(Color(0xff143529),CircleShape)
                .size(18.dp),color=Color(0xff9bfacb),fontSize=12.sp,textAlign=TextAlign.Center,lineHeight=16.sp)
        }
        Text(node.skill.name,Modifier.fillMaxWidth(),textAlign=TextAlign.Center,minLines=2,
            color=if(learned)Gold else if(node.ready)Color.White else Color(0xffc9badb),
            fontSize=12.sp,lineHeight=14.sp,fontWeight=if(learned)FontWeight.Bold else FontWeight.Medium)
    }
}

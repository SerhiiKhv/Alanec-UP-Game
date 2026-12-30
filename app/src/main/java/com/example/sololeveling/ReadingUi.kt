package com.example.sololeveling

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

private val binding=RoundedCornerShape(14.dp)
private val pageColor=Color(0xff171020)

@Composable
internal fun Passage(text:String,color:Color=Ivory) {
    Text(text,color=color,fontSize=15.sp,lineHeight=22.sp)
}

@Composable
internal fun ReadingBlock(title:String,content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxWidth().background(Color(0xff271c35),binding)
        .padding(horizontal=14.dp,vertical=11.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
        Text(title,color=Gold,fontSize=17.sp,lineHeight=22.sp,fontWeight=FontWeight.Bold)
        content()
    }
}

/** Keep navigation outside the scroll area. Short conversations only need a strip of the room. */
@Composable
internal fun ReadingSheet(title:String,close:()->Unit,width:Dp=540.dp,atTable:Boolean=false,
                          sections:List<String> = emptyList(),selected:Int=0,select:(Int)->Unit={},
                          body:@Composable ColumnScope.()->Unit) {
    BackHandler(onBack=close)
    Box(Modifier.fillMaxSize().background(Color(0xff0b0615).copy(if(atTable).27f else .66f))
        .clickable(interactionSource=remember{MutableInteractionSource()},indication=null){}
        .padding(10.dp),contentAlignment=if(atTable)Alignment.BottomCenter else Alignment.Center){
        Column(Modifier.widthIn(max=width).fillMaxWidth().windowArrival().clip(binding)
            .background(pageColor).border(gameEdge(true),binding).padding(horizontal=13.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Text(title,Modifier.weight(1f),color=Gold,fontFamily=FontFamily.Serif,
                    fontSize=19.sp,lineHeight=23.sp,fontWeight=FontWeight.Bold)
                TextButton(onClick=close){Text("Закрити  ×",color=Ivory,fontSize=14.sp)}
            }
            HorizontalDivider(color=AntiqueGold.copy(.4f))
            val indexed=sections.isNotEmpty()
            Row(Modifier.weight(1f,fill=indexed).fillMaxWidth().padding(vertical=10.dp),
                horizontalArrangement=Arrangement.spacedBy(12.dp)){
                key(selected) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement=Arrangement.spacedBy(10.dp),content=body)
                }
                if(indexed){
                    Column(Modifier.widthIn(max=130.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement=Arrangement.spacedBy(4.dp)){
                        sections.forEachIndexed { i,name->
                            LifeOption(name,i==selected,Modifier.fillMaxWidth()){select(i)}
                        }
                    }
                }
            }
        }
    }
}

package com.example.sololeveling

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.math.*

internal data class Curio(val title:String,val x:Float,val y:Float,val text:String)
internal val stallCurios=listOf(
    listOf(
        Curio("Молот Брана",.583f,.30f,"На робочій грані видно дрібні вм’ятини. Бран зберіг їх від першого меча, який викував сам."),
        Curio("Вогонь горна",.136f,.41f,"Коли вугілля біліє, коваль стишує міхи. Далі він стежить за кольором самої сталі."),
        Curio("Клинки варти",.86f,.29f,"Однакові гарди й різний баланс. У міській варті кожному добирають клинок до руки.")),
    listOf(
        Curio("Куля сузір’їв",.344f,.229f,"Кільця обертаються назустріч одне одному. Щойно долоня Еліри завмирає, в центрі спалахує маленька зоря."),
        Curio("Аметистова друза",.061f,.52f,"У глибині кристалів мерехтить світло. Чаклунка читає при ньому, коли вежа засинає."),
        Curio("Книга на підставці",.902f,.514f,"На полях виписано назви зірок. Одне місце лишилося порожнім.")),
    listOf(
        Curio("Наплічник Міри",.407f,.45f,"Під верхньою пластиною ховаються рухомі з’єднання. Вони дають змогу підняти руку над головою."),
        Curio("Чорні лати",.083f,.296f,"На темній сталі добре видно кожну заклепку. Краї пластин загорнуті всередину."),
        Curio("Щит із золотим листям",.915f,.35f,"Узор повторює гілку над майстернею. Міра вирізає такий листок на кожному щиті своєї родини.")),
    listOf(
        Curio("Крапля бірюзи",.438f,.413f,"Каїр повертає підвіску до лампи. На мить крізь блакитний камінь проступає срібна жилка."),
        Curio("Овальне дзеркало",.207f,.292f,"Ювелір перевіряє в ньому симетрію прикрас. На рамі помітні крихітні золоті квіти."),
        Curio("Зоряний глобус",.794f,.335f,"Кільця відкидають тінь просто на вітрину. Опівдні вона торкається найбільшого каменя.")),
    listOf(
        Curio("Дорожній оберіг",.438f,.413f,"Купці звіряють відтінок каменя з небом над перевалом. Кажуть, перед бурею він темніє."),
        Curio("Скарби каравану",.896f,.459f,"У кожного каменя свій шлях до столиці. Коли караван рушить далі, вітрину знову складуть у скриню."))
)

private data class RoomAccent(val objectOfInterest:Curio,val color:Color,val radius:Float)
private val honey=Color(0xffffb551)
private val violet=Color(0xffbc83ff)
private val interiors=mapOf(
    "home" to RoomAccent(Curio("Домашнє вогнище",.5f,.62f,"На камені біля вогню лишилися сліди кіптяви. Навіть після довгого походу тут пахне сухими дровами й домом."),honey,.21f),
    "tavern" to RoomAccent(Curio("Вогнище таверни",.867f,.389f,"Над жаром сохнуть поліна. Біля цього вогню мандрівники діляться новинами з далеких шляхів."),honey,.22f),
    "bank" to RoomAccent(Curio("Замок сховища",.805f,.323f,"Бронзові кола сходяться на одній осі. Кожне з них тримає окремий засув."),honey,.2f),
    "library" to RoomAccent(Curio("Книга під склепінням",.49f,.433f,"Над розгорнутими сторінками проступають небесні кола. Їхні лінії повторюють візерунок вітража."),violet,.29f),
    "temple" to RoomAccent(Curio("Сонячна розета",.615f,.128f,"Золоті промені розходяться від центру вітража й тягнуться до сходів вівтаря."),honey,.33f),
    "garden" to RoomAccent(Curio("Алхімічна колба",.281f,.55f,"У склі відбивається бузковий цвіт. На шийці колби лишилася смужка пилку."),violet,.14f),
    "stable" to RoomAccent(Curio("Ліхтар стаєнь",.284f,.34f,"Мідна заслінка відводить світло від очей коней. Стайничий лишає тут вогник до світанку."),honey,.17f),
    "guild" to RoomAccent(Curio("Перо літописця",.669f,.64f,"На кінчику пера ще блищить чорнило. У розгорнутому реєстрі записують звіти патрулів."),honey,.18f),
    "coliseum" to RoomAccent(Curio("Смолоскип арени",.215f,.41f,"Перед початком кубка чаші запалюють по черзі від західної брами до східної."),honey,.15f),
    "dark" to RoomAccent(Curio("Золотий замок",.5f,.602f,"Масивний замок тримає обидві стулки. Крізь ґрати видно тіні торгових наметів."),violet,.16f),
    "palace" to RoomAccent(Curio("Королівська брама",.514f,.2f,"У високих вікнах над брамою горить світло. Вартові ще не відчиняють двері палацу."),honey,.18f),
    "forge" to RoomAccent(Curio("Ковадло",.235f,.68f,"Сотні ударів відполірували сталь до блиску."),honey,.18f)
)

@Composable
internal fun InspectPoint(detail:Curio,x:Dp,y:Dp,action:()->Unit){
    InspectButton(detail,Modifier.offset(x-22.dp,y-22.dp),action)
}

@Composable
internal fun InspectButton(detail:Curio,modifier:Modifier=Modifier,action:()->Unit){
    Box(modifier.size(44.dp)
        .semantics { contentDescription="Оглянути · ${detail.title}" }
        .clickable(role=Role.Button,onClick=action),contentAlignment=Alignment.Center){
        Canvas(Modifier.size(20.dp).background(Color(0xdc261339),CircleShape)
            .border(1.dp,AntiqueGold,CircleShape)){
            val r=size.minDimension*.255f
            val p=center-Offset(r*.21f,r*.21f)
            drawCircle(Ivory,r,p,style=Stroke(1.6.dp.toPx()))
            drawLine(Gold,p+Offset(r*.72f,r*.72f),p+Offset(r*1.48f,r*1.48f),2.dp.toPx(),StrokeCap.Round)
        }
    }
}

@Composable
internal fun InspectArt(art:Int,items:List<Curio>,index:Int,select:(Int)->Unit,close:()->Unit){
    val picture=ImageBitmap.imageResource(art)
    val item=items[index]
    GameDialog(close){
        Row(Modifier.padding(12.dp).widthIn(max=610.dp).heightIn(max=330.dp).fillMaxSize()
            .folio().giltCorners().padding(13.dp),horizontalArrangement=Arrangement.spacedBy(13.dp)){
            Canvas(Modifier.weight(.43f).fillMaxHeight().clip(RoundedCornerShape(10.dp))
                .border(1.dp,AntiqueGold,RoundedCornerShape(10.dp)).sceneChange(item)){
                val fit=min(picture.width*.34f/size.width,picture.height*.56f/size.height)
                val sw=(size.width*fit).roundToInt().coerceIn(1,picture.width)
                val sh=(size.height*fit).roundToInt().coerceIn(1,picture.height)
                val x=(picture.width*item.x-sw/2).roundToInt().coerceIn(0,picture.width-sw)
                val y=(picture.height*item.y-sh/2).roundToInt().coerceIn(0,picture.height-sh)
                drawImage(picture,IntOffset(x,y),IntSize(sw,sh),IntOffset.Zero,
                    IntSize(size.width.roundToInt(),size.height.roundToInt()),filterQuality=FilterQuality.Medium)
            }
            Column(Modifier.weight(.57f).fillMaxHeight()){
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())){
                    Text(item.title,color=Gold,fontWeight=FontWeight.Bold,fontSize=18.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(item.text,color=Ivory,fontSize=14.sp,lineHeight=19.sp)
                }
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    if(items.size>1)TextButton({select((index+1)%items.size)}){
                        Text("${index+1} / ${items.size}   ›",color=Gold)
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(close){Text("Закрити",color=Ivory)}
                }
            }
        }
    }
}

/** The painting is centred and cropped by InteriorArt. Project light and touch together. */
@Composable
internal fun RoomLife(id:String,art:Int,paused:Boolean=false,fireY:Float?=null){
    val accent=interiors[id] ?: return
    val detail=if(fireY!=null)accent.objectOfInterest.copy(y=fireY) else accent.objectOfInterest
    var reading by rememberSaveable(id){mutableStateOf(false)}
    val artImage=painterResource(art).intrinsicSize
    val time=sceneTime(paused || reading)
    val dark=1f-climate(LocalWorldTime.current).lighting.light
    val glow=remember(accent){Brush.radialGradient(listOf(accent.color,Color.Transparent),Offset.Zero,1f)}
    BoxWithConstraints(Modifier.fillMaxSize()){
        val scale=max(maxWidth.value/artImage.width,maxHeight.value/artImage.height)
        val x=maxWidth/2+(scale*artImage.width*(detail.x-.5f)).dp
        val y=maxHeight/2+(scale*artImage.height*(detail.y-.5f)).dp
        Canvas(Modifier.matchParentSize()){
            val t=time.longValue/1000f
            val r=scale*artImage.height*accent.radius*density
            val p=Offset(x.toPx(),y.toPx())
            drawRect(Color(0xff211438).copy(.18f*dark))
            lightPool(glow,p.x,p.y,r,.19f+.13f*dark+.045f*sin(3f*t)+.027f*cos(7f*t))
            repeat(13){i->
                val f=(t*.13f+i*.617f)%1f
                val particle=p+Offset(sin(i*7f+t*.94f)*.49f,.25f-1.13f*f)*r
                drawCircle(accent.color.copy(.67f*sin(f*PI.toFloat()).coerceAtLeast(0f)),.95f*density,particle)
            }
        }
        // Leave room for the pet in front of the hearth, the guild board and the locked gate.
        val px=when(id){
            "home"->x+maxHeight*.13f+24.dp
            "guild"->maxOf(x,maxWidth*.63f+31.dp)
            "dark"->x-64.dp
            else->x
        }.coerceIn(24.dp,(maxWidth-24.dp).coerceAtLeast(24.dp))
        val py=(if(id=="guild")minOf(y,maxHeight*.48f) else y)
            .coerceIn(72.dp,(maxHeight-26.dp).coerceAtLeast(72.dp))
        InspectPoint(detail,px,py){reading=true}
    }
    if(reading)InspectArt(art,listOf(detail),0,{}){reading=false}
}

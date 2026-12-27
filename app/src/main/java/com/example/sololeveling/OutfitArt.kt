package com.example.sololeveling

import android.content.res.Resources
import android.graphics.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.Canvas as PreviewCanvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Changing pieces within a look does not rebuild the terrace or decode any item icons. */
@Composable
internal fun rememberPortrait(look:SetLook,day:Boolean,form:PathForm?):ImageBitmap {
    val res=LocalContext.current.resources
    return remember(look,day,form,res) { terrace(res,look,day,form).asImageBitmap() }
}

private fun terrace(res:Resources,look:SetLook,day:Boolean,form:PathForm?):Bitmap {
    fun art(id:Int)=BitmapFactory.decodeResource(res,id)
    look.scene?.let { return art(it.scene(day)) }
    if(look==SetLook.NOVICE) return art(if(day) R.drawable.hero_balcony_day else R.drawable.hero_balcony)
    val output=Bitmap.createBitmap(720,1080,Bitmap.Config.ARGB_8888)
    val canvas=Canvas(output)
    val ink=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    canvas.drawBitmap(art(if(day)R.drawable.wear_day else R.drawable.wear_night),null,Rect(0,0,720,1080),ink)
    if(form!=null) {
        val tint=(form.color and 0xffffff) or 0x62000000
        ink.shader=RadialGradient(360f,510f,380f,tint,Color.TRANSPARENT,Shader.TileMode.CLAMP)
        canvas.drawRect(0f,0f,720f,1080f,ink)
        ink.shader=null
    }
    val body=art(look.idle)
    val scale=minOf(844f/body.height,690f/body.width)
    val w=body.width*scale
    val h=body.height*scale
    val feet=937f
    ink.color=0x87090315.toInt()
    canvas.drawOval(188f,feet-24,532f,feet+6,ink)
    ink.color=Color.WHITE
    canvas.drawBitmap(body,null,RectF(360-w/2,feet-h,360+w/2,feet),ink)
    return output
}

/** Replay on demand using the arena's own sprite, registration points and frame sizes. */
@Composable
internal fun FittingPreview(look:SetLook,portrait:ImageBitmap) {
    var playing by remember(look) { mutableStateOf(false) }
    val res=LocalContext.current.resources
    TextButton(onClick={playing=!playing}) {
        Text(if(playing) "До портрета" else "Показати в бою", color=NeonSoft)
    }
    val box=Modifier.fillMaxWidth().heightIn(max=360.dp).aspectRatio(2f/3f)
    if(!playing) {
        Image(portrait,look.title,box)
        return
    }
    val art=remember(res,look) { ArenaArt().apply { preparePreview(res,look.role) } }
    var frame by remember(look) { mutableIntStateOf(ArenaMotion.READY) }
    LaunchedEffect(look) {
        for((pose,ms) in listOf(0 to 600L,1 to 440L,2 to 330L,3 to 310L,1 to 250L,
                               0 to 360L,4 to 390L,1 to 330L,5 to 660L,0 to 480L)) {
            frame=pose
            delay(ms)
        }
        playing=false
    }
    Box(box) {
        Image(painterResource(R.drawable.arena_grove),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        PreviewCanvas(Modifier.fillMaxSize()) {
            val pose=frame
            val h=minOf(size.height*.62f,size.width*.76f)
            drawIntoCanvas { art.draw(it.nativeCanvas,look.role,pose,size.width*.47f,size.height*.82f,h,1f,0f) }
        }
    }
}

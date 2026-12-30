package com.example.sololeveling

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Only nodpi artwork. Entries still in use by a Canvas must never be recycled on eviction. */
internal object SceneImages {
    private val budget=(Runtime.getRuntime().maxMemory()/8).coerceAtMost(32L*1024*1024).toInt()
    private val cache=object:LruCache<Int,Bitmap>(budget) {
        override fun sizeOf(key:Int,value:Bitmap)=value.allocationByteCount
    }
    // At most two simultaneous decodes. Recheck under the lock so identical requests share one bitmap.
    private val lanes=Array(2){ Mutex() }
    fun peek(id:Int):Bitmap?=cache.get(id)
    fun clear()=cache.evictAll()
    suspend fun load(res:Resources,id:Int):Bitmap=withContext(Dispatchers.Default) {
        lanes[id and 1].withLock {
            peek(id) ?: requireNotNull(BitmapFactory.decodeResource(res,id)).also {
                it.prepareToDraw()
                cache.put(id,it)
            }
        }
    }
}

@Composable
internal fun sceneBitmap(id:Int):Bitmap?=key(id) {
    val res=LocalContext.current.resources
    val initial=remember { SceneImages.peek(id) }
    initial ?: produceState<Bitmap?>(null,res) { value=SceneImages.load(res,id) }.value
}

@Composable
internal fun sceneImage(id:Int):ImageBitmap? {
    val bitmap=sceneBitmap(id)
    return remember(bitmap){bitmap?.asImageBitmap()}
}

@Composable
internal fun scenePainter(id:Int):Painter {
    val image=sceneImage(id)
    return remember(image){if(image!=null)BitmapPainter(image) else ColorPainter(Twilight)}
}

@Composable
internal fun actorImages(actors:List<BattleArenaView.Actor>,cinema:Boolean,marks:HeroMarks):Map<Int,Bitmap> {
    val ids=actors.map { a ->
        if(cinema && BattleArenaView.cutout(a)) R.drawable.cinema_foes else ArenaArt.resource(a.artwork)
    }.toMutableSet()
    if(marks.helm!=0)ids.add(marks.helm)
    val images=mutableMapOf<Int,Bitmap>()
    for(id in ids)if(id!=0)sceneBitmap(id)?.let { images[id]=it }
    return images
}

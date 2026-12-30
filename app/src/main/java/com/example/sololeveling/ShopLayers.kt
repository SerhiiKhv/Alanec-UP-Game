package com.example.sololeveling

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.PathParser

// Silhouettes in the original 1254 x 623 illustrations. Keep the gaps between
// the seller's fingers, the window and the counter on the stationary plane.
private val silhouettes=listOf(
    // Bran, folded arms and hammer
    """M466 436 Q471 414 496 411 L485 394 Q441 387 440 347 Q437 325 455 310
    Q451 291 470 278 Q490 236 535 235 L570 225 L573 217 L558 210 L572 194
    L560 195 L574 181 L567 161 L565 151 L555 156 L562 139 L549 140 L567 125
    L557 117 L571 118 L575 101 L581 111 L594 96 L606 95 L627 90 L625 97
    L655 97 L646 103 L662 109 L660 117 L674 126 L670 130 L686 148 L677 150
    L688 163 L681 164 L688 178 L675 175 L685 188 L672 188 L689 207
    L688 164 L714 144 Q718 141 724 144 L772 165 L776 170 L774 213 L760 227
    Q795 244 797 292 Q808 307 803 323 Q817 357 791 382 Q775 411 734 404
    L738 427 L724 436 Z""",
    // Elira. The light of the orb stays on the window behind the raised hand.
    """M375 422 Q395 367 430 320 L454 280 L444 247 L405 234 L401 228 L386 222
    L369 200 Q374 195 389 211 L394 213 L386 191 Q392 185 398 198 L410 217
    L406 190 Q411 183 414 201 L421 214 L425 196 Q429 193 430 210 L432 215
    Q456 217 461 225 L474 254 L485 267 L504 290 L521 289 L533 285
    Q508 271 547 248 Q497 219 565 214 Q560 204 588 191 L577 180 L569 188
    Q551 183 553 172 L544 169 L543 155 C477 120 461 26 530 36 L606 55
    Q661 -32 765 29 Q791 55 794 105 L764 97 L779 126 C848 161 825 217 774 230
    L776 245 L816 341 L815 359 L848 422 Z""",
    // Mira with the pauldron and polishing cloth
    """M444 425 Q427 404 447 377 L453 365 Q431 362 458 338 L460 329
    Q440 338 457 305 L457 282 Q469 248 500 229 Q516 202 563 226
    L585 218 L599 221 Q604 207 634 205 L610 192 L603 204 L591 193
    L592 207 L574 175 Q540 199 565 146 L552 148 L579 103 Q591 89 600 88
    Q648 50 698 116 L715 133 L716 154 L728 169 L728 185 L735 197 L731 215
    Q759 225 757 236 Q778 248 781 289 L801 425 L536 425 L550 390 L538 382
    L536 349 L519 410 L518 425 Z""",
    // Kair and the caravan. The chain spans a hole through to the night sky.
    """M439 421 L439 412 Q394 376 405 331 L418 278 L446 238 L449 206
    L463 157 L469 151 L473 141 L493 138 L511 125 L538 144 L540 152
    L531 154 L531 170 L524 173 L508 183 L492 201 L483 204 L481 249
    L497 277 L515 267 L531 246 L544 230 L565 209 Q581 191 623 192
    L621 185 L647 174 L642 168 L631 165 L608 147 L606 159 L588 149
    L579 140 L562 133 L567 120 L554 118 L558 98 L571 86 L556 87
    L573 62 L583 57 L579 47 L592 49 L600 37 L616 38 L636 26 L646 32
    L663 36 L685 38 L707 61 L720 67 L713 71 L729 97 L724 113 L722 139
    L713 151 L748 169 L757 194 L808 218 Q821 229 818 285 L830 421 Z
    M524 168 L529 168 Q546 208 567 205 L567 211 Q545 216 524 168 Z
    M522 168 L528 168 Q528 225 546 235 L542 241 Q520 229 522 168 Z"""
)

/** Split once on entry. Only the transparent foreground is passed to the pose renderer. */
internal class ShopLayers(source:Bitmap,vendor:Int){
    val room:Bitmap=source.copy(Bitmap.Config.ARGB_8888,true)
    val seller:Bitmap
    init {
        val w=MerchantPose.WIDTH
        val h=MerchantPose.HEIGHT
        val x=MerchantPose.LEFT
        seller=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
        val shape=PathParser.createPathFromPathData(silhouettes[minOf(vendor,3)].trimIndent().replace('\n',' '))!!
        val ink=Paint(Paint.ANTI_ALIAS_FLAG).apply{
            shader=BitmapShader(source,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP)
        }
        Canvas(seller).apply { translate(-x.toFloat(),0f);drawPath(shape,ink) }
        val pixels=IntArray(w*h)
        val mask=IntArray(w*h)
        room.getPixels(pixels,0,w,x,0,w,h)
        seller.getPixels(mask,0,w,0,0,w,h)
        extendShopWall(pixels,mask,w)
        room.setPixels(pixels,0,w,x,0,w,h)
        room.prepareToDraw()
        seller.prepareToDraw()
    }
}

/** Static wall, two side panels and the lower apron. No animation clock. */
internal class RoomProjection(layout:ShopLayout){
    private val xs=intArrayOf(0,377,877,1254)
    private val ys=intArrayOf(0,layout.counterY,623)
    private val panels=List(6){index->
        val col=index%3
        val row=index/3
        val src=Rect(xs[col],ys[row],xs[col+1],ys[row+1])
        src to RectF(layout.x(src.left.toFloat()),layout.y(src.top.toFloat()),
            layout.x(src.right.toFloat()),layout.y(src.bottom.toFloat()))
    }
    fun draw(canvas:Canvas,room:Bitmap,paint:Paint){
        for((src,dst) in panels)canvas.drawBitmap(room,src,dst,paint)
    }
}

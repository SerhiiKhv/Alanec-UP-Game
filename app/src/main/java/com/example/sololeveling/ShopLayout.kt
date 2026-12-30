package com.example.sololeveling

import java.time.LocalDate
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters

/** Keep the four daily lots together, followed by the longer-lived offer. */
internal fun counterOffers(offers:List<Offer>,vendor:Int):List<Offer> =
    offers.filter { it.vendor==vendor }.sortedBy { it.key.startsWith("mw") }

internal fun restockDate(day:LocalDate,weekly:Boolean):LocalDate =
    if(weekly)day.with(TemporalAdjusters.next(DayOfWeek.MONDAY)) else day.plusDays(1)

/** Counter plane in each 1254 × 623 interior. Keep the front apron in view on wide phones. */
internal class ShopLayout(val width:Float,val height:Float,val vendor:Int) {
    private val base=when(vendor){0->.791f;1->.786f;2->.773f;else->.779f}
    val counterY=(base*623f+.5f).toInt()
    private val artHeight=maxOf(height,width*623f/1254f)
    val contact=height-artHeight*(1f-base)
    val icon=minOf((height*.174f).coerceAtLeast(36f),82f,(contact-94f).coerceAtLeast(36f))
    val top=contact-icon
    val labelGap=minOf(12f,((height-contact)-36f).coerceAtLeast(0f))
    // At large system font sizes the full name and level remain in the offer dialog.
    fun compactTag(fontScale:Float)=height-contact<27f*fontScale+7f
    fun tagGap(fontScale:Float):Float {
        val lines=if(compactTag(fontScale))14f else 27f
        return minOf(labelGap,(height-contact-lines*fontScale-7f).coerceAtLeast(0f))
    }
    // The counter edge stays fixed. On long phones fit the head above it instead
    // of cropping the seller's eyes off the top of the picture.
    private val bodyScale=contact/(623f*base)
    private val actorScale=minOf(artHeight/623f,bodyScale*1.09f)
    private val wingScale=maxOf(actorScale,(width*.5f-actorScale*250f)/377f)
    fun x(px:Float):Float {
        val d=px-627f
        val center=d.coerceIn(-250f,250f)
        return width*.5f+center*actorScale+(d-center)*wingScale
    }
    fun y(py:Float)=if(py<623f*base)py*bodyScale else height-(623f-py)*artHeight/623f
}

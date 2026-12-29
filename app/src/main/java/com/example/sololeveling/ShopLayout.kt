package com.example.sololeveling

/** Counter plane in each 1254 × 623 interior. Keep the front apron in view on wide phones. */
internal class ShopLayout(width:Float,height:Float,vendor:Int) {
    private val base=when(vendor){0->.791f;1->.786f;2->.773f;else->.779f}
    private val artHeight=maxOf(height,width*623f/1254f)
    val contact=height-artHeight*(1f-base)
    val icon=minOf((height*.174f).coerceAtLeast(36f),82f,(contact-94f).coerceAtLeast(36f))
    val top=contact-icon
    val labelGap=minOf(12f,((height-contact)-36f).coerceAtLeast(0f))
}

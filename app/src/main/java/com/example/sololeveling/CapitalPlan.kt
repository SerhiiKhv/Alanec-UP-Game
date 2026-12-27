package com.example.sololeveling

import kotlin.math.max
import kotlin.math.min

/** Coordinates in the original capital painting. The extra sky above it is outside this grid. */
internal data class CityPoint(val x:Float,val y:Float)
internal data class TownSite(val id:String,val title:String,val x:Float,val y:Float,val label:Boolean=false)
internal data class Landmark(val id:String,val x:Float,val bottom:Float,val width:Float,val height:Float)
internal val cityBuildings=listOf(
    Landmark("guild",.463f,.282f,.155f,.108f),
    Landmark("bank",.754f,.514f,.147f,.099f),
    Landmark("tavern",.164f,.669f,.161f,.105f),
    Landmark("stable",.644f,.993f,.166f,.100f)
)
internal val marketFountain=Landmark("market",.295f,.492f,.150f,.10f)
internal val capitalSites=listOf(
    TownSite("palace","Королівський палац",.502f,.008f,true),
    TownSite("coliseum","Колізей",.134f,.214f,true),
    TownSite("temple","Храм",.697f,.128f,true),
    TownSite("guild","Гільдія",.463f,.174f,true),
    TownSite("market","Ринкова площа",.295f,.532f,true),
    TownSite("home","Маєток",.719f,.702f,true),
    TownSite("library","Бібліотека",.396f,.348f),
    TownSite("garden","Сад алхіміка",.876f,.314f),
    TownSite("bank","Банк",.817f,.450f),
    TownSite("tavern","Таверна",.118f,.591f),
    TownSite("dark","Чорний ринок",.266f,.775f),
    TownSite("stable","Стійла",.732f,.919f)
)
// In the same order as the four permanent stalls in MarketUi.
internal val stallSites=listOf(
    TownSite("stall0","Кузня",.194f,.382f),
    TownSite("stall1","Вежа магії",.393f,.378f),
    TownSite("stall2","Бронярня",.204f,.491f),
    TownSite("stall3","Ювелір",.389f,.486f)
)
internal data class CityCamera(val scale:Float=1f,val dx:Float=0f,val dy:Float=0f) {
    fun towards(end:CityCamera,t:Float)=CityCamera(
        scale+(end.scale-scale)*t,dx+(end.dx-dx)*t,dy+(end.dy-dy)*t)
}
internal class CapitalPlan(val w:Float,val h:Float) {
    val sky=34f
    val width=max(w,min((h-sky)*.8f,w*1.075f))
    val height=max(h-sky,max(456f,min(w*1.25f,840f)))
    private fun limit(value:Float,extra:Float)=value.coerceIn(-extra/2,extra/2)
    fun clamp(c:CityCamera):CityCamera {
        val z=c.scale.coerceIn(1f,3.4f)
        return CityCamera(z,limit(c.dx,width*z-w),limit(c.dy,(height+sky)*z-h))
    }
    fun point(c:CityCamera,x:Float,y:Float)=CityPoint(
        w/2+c.dx+(x-.5f)*width*c.scale,h/2+c.dy+((y-.5f)*height+sky/2)*c.scale)
    fun gesture(c:CityCamera,x:Float,y:Float,panX:Float,panY:Float,factor:Float):CityCamera {
        val z=(c.scale*factor).coerceIn(1f,3.4f)
        return clamp(CityCamera(z,c.dx+panX+(x-w/2-c.dx)*(1-z/c.scale),
            c.dy+panY+(y-h/2-c.dy)*(1-z/c.scale)))
    }
    fun market(from:CityCamera):CityCamera {
        val zoom=min(max(2.58f,from.scale),min(w/(width*.315f),h/(height*.31f)))
        val target=point(CityCamera(zoom),.295f,.435f)
        return clamp(CityCamera(zoom,w/2-target.x,h/2-target.y))
    }
}

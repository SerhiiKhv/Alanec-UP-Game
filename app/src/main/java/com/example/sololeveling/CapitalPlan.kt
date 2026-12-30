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
    val wide=w>h
    // The same camera projects scenery, building hit boxes and labels.
    val sites=if(wide) panoramaSites else capitalSites
    val shops=if(wide) panoramaStalls else stallSites
    val sky=if(wide)0f else 34f
    val width=if(wide) maxOf(576f,w,h*2f) else max(w,min((h-sky)*.8f,w*1.075f))
    val height=if(wide)width/2 else max(h-sky,max(456f,min(w*1.25f,840f)))
    private fun limit(value:Float,extra:Float)=value.coerceIn(-extra/2,extra/2)
    fun clamp(c:CityCamera):CityCamera {
        val z=c.scale.coerceIn(1f,3.4f)
        return CityCamera(z,limit(c.dx,width*z-w),limit(c.dy,(height+sky)*z-h))
    }
    fun point(c:CityCamera,x:Float,y:Float)=CityPoint(
        w/2+c.dx+(x-.5f)*width*c.scale,h/2+c.dy+((y-.5f)*height+sky/2)*c.scale)
    // Doors are lower than the roof labels on the original paintings.
    fun entrance(id:String):CityPoint {
        val stall=shops.find { it.id==id }
        if(stall!=null)return CityPoint(stall.x,stall.y+if(wide).023f else .012f)
        if(id=="caravan")return if(wide)CityPoint(.306f,.475f) else CityPoint(.296f,.436f)
        val site=sites.first { it.id==id }
        val y=if(wide)when(id){
            "palace"->.205f
            "home"->.75f
            "market"->.47f
            "guild"->.51f
            "coliseum","temple"->.25f
            else->site.y+.04f
        }else when(id){
            "palace"->.108f
            "market"->.435f
            "home"->.638f
            "guild"->.258f
            "temple"->.215f
            else->site.y+.028f
        }
        return CityPoint(site.x,y)
    }
    fun approach(from:CityCamera,id:String):CityCamera{
        val target=entrance(id)
        val scale=maxOf(if(id.startsWith("stall") || id=="caravan")3.3f else 2.08f,from.scale*1.32f)
            .coerceAtMost(3.4f)
        val p=point(CityCamera(scale),target.x,target.y)
        return clamp(CityCamera(scale,w/2-p.x,h*.54f-p.y))
    }
    fun namesAt(scale:Float)=scale>=if(wide)1.56f else 1.82f
    fun gesture(c:CityCamera,x:Float,y:Float,panX:Float,panY:Float,factor:Float):CityCamera {
        val z=(c.scale*factor).coerceIn(1f,3.4f)
        return clamp(CityCamera(z,c.dx+panX+(x-w/2-c.dx)*(1-z/c.scale),
            c.dy+panY+(y-h/2-c.dy)*(1-z/c.scale)))
    }
    // Trigger only when the gesture targets the stalls or the camera centres the fountain.
    fun reachesMarket(c:CityCamera,focus:CityPoint?=null):Boolean {
        if(!wide || c.scale<1.36f) return false
        val fountain=point(c,.307f,.469f)
        fun inside(p:CityPoint,dx:Float,dy:Float)=
            kotlin.math.abs(fountain.x-p.x)<=dx && kotlin.math.abs(fountain.y-p.y)<=dy
        val centered=inside(CityPoint(w/2,h/2),w*.126f,h*.24f)
        return centered || (focus!=null && inside(focus,width*c.scale*.084f,height*c.scale*.108f))
    }
    fun market(from:CityCamera):CityCamera {
        if(wide) {
            val zoom=minOf(3f,w/(width*.265f),h/(height*.262f)).coerceAtLeast(1f)
            val anchor=point(CityCamera(zoom),.307f,.469f)
            return clamp(CityCamera(zoom,w/2-anchor.x,h*.446f-anchor.y))
        }
        val zoom=min(max(2.58f,from.scale),min(w/(width*.315f),h/(height*.31f)))
        val target=point(CityCamera(zoom),.295f,.435f)
        return clamp(CityCamera(zoom,w/2-target.x,h/2-target.y))
    }
}

// Anchors in wide_capital (1774 × 887), independent of the original vertical canvas.
private fun atSite(id:String,x:Float,y:Float)=capitalSites.first {it.id==id}.copy(x=x,y=y)
private val panoramaSites=listOf(
    atSite("palace",.517f,.242f),atSite("coliseum",.201f,.269f),atSite("temple",.853f,.269f),
    atSite("library",.100f,.438f),atSite("market",.306f,.563f),atSite("guild",.54f,.537f),
    atSite("bank",.716f,.459f),atSite("garden",.912f,.477f),atSite("tavern",.122f,.718f),
    atSite("dark",.372f,.714f),atSite("home",.619f,.846f),atSite("stable",.881f,.720f))
private val panoramaStalls=listOf(stallSites[0].copy(x=.245f,y=.412f),stallSites[1].copy(x=.363f,y=.412f),
    stallSites[2].copy(x=.245f,y=.530f),stallSites[3].copy(x=.369f,y=.530f))

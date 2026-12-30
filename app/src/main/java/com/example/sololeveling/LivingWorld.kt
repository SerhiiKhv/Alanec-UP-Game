package com.example.sololeveling

import java.time.Instant
import java.time.ZoneId
import java.util.Random

internal enum class Omen(val title:String,val story:String,val effect:String) {
    STARS("Зорепад","Над цитаделлю розсипалося срібло. Уламки зірок осідають на краях порталів.","За перемогу в розломі чи нашесті додатково 2 уламки."),
    BLOOD("Кривавий місяць","Криваве сяйво будить лють навіть у найменших потвор.","Атака й магія ворогів +8%. За перемогу додатково по 1 матеріалу кожного виду."),
    CARAVAN("Мандрівний торговець","Караван перетнув перевал. Шукай торговця біля міського фонтану.","Три особливі пропозиції за рівнем героя зі знижкою 20%. Кожна доступна один раз."),
    STORM("Магічна буря","У повітрі іскрить мана. Руни відгукуються на кожне закляття.","Пряма магічна шкода героя +10%."),
    MIST("Туман забутих","На стежках зникають сліди. Привиди полюють біля порталів.","У звичайному розломі першим ворогом буде Привид. Додатково 2 ікла за перемогу в такому розломі."),
    FAIR("Свято міста","Над площею майорять стрічки. Ремісники святкують день заснування міста.","Знижка 15% в усіх чотирьох крамницях. Додається до знижки спорядження.")
}

internal data class WorldCycle(val slot:Long,val event:Omen?,val next:Omen,val until:Long)
internal const val CYCLE=96*HOUR
internal val FIRST_WINDOW=Instant.parse("2026-12-26T00:00:00Z").toEpochMilli()
internal fun worldCycle(now:Long):WorldCycle {
    val slot=Math.floorDiv(now-FIRST_WINDOW,CYCLE)
    val start=FIRST_WINDOW+slot*CYCLE
    val events=Omen.values()
    fun at(index:Long)=events[Math.floorMod(index,events.size.toLong()).toInt()]
    val active=now<start+48*HOUR
    return WorldCycle(slot,if(active)at(slot) else null,at(slot+1),start+if(active)48*HOUR else CYCLE)
}
internal enum class Sky(val label:String) {
    CLEAR("Ясно"), RAIN("Дощ"), SNOW("Сніг"), FOG("Туман"), THUNDER("Гроза"), CLOUDS("Хмарно")
}
internal enum class Wonder(val title:String){
    METEORS("Зорепад"), RAINBOW("Веселка"), DRAGON("Дракон")
}
internal enum class Sun(val label:String,val previewHour:Float) {
    DAWN("Світанок",6.25f), MORNING("Ранок",7.75f), DAY("День",13f),
    DUSK("Захід сонця",18.25f), EVENING("Вечір",19.75f), NIGHT("Ніч",23f)
}
internal data class Sunlight(val phase:Sun,val light:Float,val gold:Float,val violet:Float,val shadow:Float)

// The two hand-painted town skylines differ slightly. Choose exactly one
// painting, retaining continuous brightness for lamps, shadows and reflections.
internal val Sunlight.dayPainting get()=light>=.25f

// Sample local wall time. All lighting channels meet continuously, including at midnight.
internal fun sunlight(hour:Float):Sunlight {
    fun ramp(begin:Float,end:Float):Float {
        val x=((hour-begin)/(end-begin)).coerceIn(0f,1f)
        return x*x*(3f-2f*x)
    }
    val phase=when {
        hour<5f -> Sun.NIGHT
        hour<7f -> Sun.DAWN
        hour<9f -> Sun.MORNING
        hour<17f -> Sun.DAY
        hour<19f -> Sun.DUSK
        hour<21f -> Sun.EVENING
        else -> Sun.NIGHT
    }
    val light=ramp(5f,8.5f)-ramp(17f,20.75f)
    val gold=.8f*(ramp(5f,6.5f)-ramp(6.5f,9.5f))+ramp(16f,18.25f)-ramp(18.25f,19.75f)
    val violet=ramp(17.5f,19.5f)-ramp(19.5f,21f)
    val shadow=-.09f+light*(.24f-.30f*ramp(7f,18f))
    return Sunlight(phase,light,gold,violet,shadow)
}
internal data class Climate(val lighting:Sunlight,val sky:Sky,val season:Int,val cycle:WorldCycle,
                            val previous:Sky=sky,val blend:Float=1f,val wonder:Wonder?=null) {
    val sun get()=lighting.phase
    val daylight get()=lighting.light>=.5f
    fun weight(type:Sky)=(if(sky==type)blend else 0f)+(if(previous==type)1f-blend else 0f)
    fun preview(phase:Sun,type:Sky,sight:Wonder?)=copy(lighting=sunlight(phase.previewHour),
        sky=type,previous=type,blend=1f,wonder=sight)
}
private fun forecast(t:java.time.ZonedDateTime,event:Omen?):Sky {
    val season=t.monthValue%12/3
    val roll=Random((t.toLocalDate().toEpochDay()*8+t.hour/3)*104729L).nextInt(100)
    return when {
        event==Omen.MIST -> Sky.FOG
        event==Omen.STORM -> Sky.THUNDER
        roll<12 -> Sky.FOG
        season==0 && roll<55 -> Sky.SNOW
        roll<22 && season==2 -> Sky.THUNDER
        roll<(if(season==3) 52 else 36) -> Sky.RAIN
        roll<73 -> Sky.CLOUDS
        else -> Sky.CLEAR
    }
}

// A brief purely visual visitor, shared by every view of the same sky.
internal fun visitor(now:Long,sky:Sky,sun:Sunlight):Wonder? {
    val interval=20*60_000L
    val rng=Random(Math.floorDiv(now,interval)*982451653L)
    val elapsed=Math.floorMod(now,interval)-rng.nextInt(1_130_000)
    if(elapsed !in 0L..59_999L)return null
    return when {
        sky==Sky.RAIN && sun.light>.55f -> Wonder.RAINBOW
        sky==Sky.CLEAR && sun.light<.25f -> Wonder.METEORS
        sky==Sky.CLEAR || sky==Sky.CLOUDS -> Wonder.DRAGON
        else -> null
    }
}

internal fun climate(now:Long,zone:ZoneId=ZoneId.systemDefault()):Climate {
    val t=Instant.ofEpochMilli(now).atZone(zone)
    val cycle=worldCycle(now)
    val sun=sunlight(t.toLocalTime().toSecondOfDay()/3600f)
    val sky=forecast(t,cycle.event)
    // A clock change can skip the local 03:00 forecast boundary entirely.
    // Compare the actual preceding instant at local and UTC hour boundaries.
    val elapsed=minOf(t.minute*60+t.second,Math.floorMod(now,HOUR).toInt()/1000)
    val before=now-(elapsed+1)*1000L
    val past=if(elapsed<180)forecast(Instant.ofEpochMilli(before).atZone(zone),worldCycle(before).event) else sky
    val f=if(past==sky)1f else elapsed/180f
    return Climate(sun,sky,t.monthValue%12/3,cycle,past,f*f*(3f-2f*f),visitor(now,sky,sun))
}

internal fun eligibleTier(level:Int)=GearInfo.minLevel.indexOfLast { it<=level }.coerceAtLeast(0)
internal fun caravanOffers(cycle:WorldCycle,level:Int):List<Offer> {
    if(cycle.event!=Omen.CARAVAN)return emptyList()
    val tier=eligibleTier(level)
    val rng=Random(cycle.slot*17047L)
    return listOf(0,2,6).map { slot ->
        Offer("caravan_${cycle.slot}_$slot",tier,slot,GearInfo.price[tier]*4/5,GearInfo.minLevel[tier],
            GearCatalog.variantFor(GearCatalog.UNIVERSAL,rng.nextInt(10)),4)
    }
}
internal fun Game.saleDiscount(now:Long)=(bonuses().discount+if(worldCycle(now).event==Omen.FAIR).15 else 0.0).coerceAtMost(.5)

// One research credit per species per victorious encounter, including earlier waves.
internal fun Fight.species()=previousSpecies+foes.map { it.role.name }
internal fun Map<String,Int>.observe(f:Fight):Map<String,Int> {
    if(f.rift.type==RiftType.TRAINING)return this
    return this+f.species().associateWith { name ->
        (getOrDefault(name,0).coerceIn(0,9999999)+if(f.status==FightStatus.WON)1 else 0)
    }
}
internal fun Fight.worldFactor(a:Fighter,b:Fighter,magic:Boolean):Double {
    if(a.role!=EnemyRole.HERO)return if(omen==Omen.BLOOD)1.08 else 1.0
    return (if(magic && omen==Omen.STORM)1.10 else 1.0)*(if(b.role.name in mastered)1.03 else 1.0)
}

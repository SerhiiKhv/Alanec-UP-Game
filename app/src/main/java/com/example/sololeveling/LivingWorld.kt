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
internal enum class Sky(val label:String) { CLEAR("Ясно"), RAIN("Дощ"), SNOW("Сніг"), FOG("Туман"), THUNDER("Гроза") }
internal enum class Sun(val label:String) { DAWN("Світанок"), DAY("День"), DUSK("Сутінки"), NIGHT("Ніч") }
internal data class Climate(val sun:Sun,val sky:Sky,val season:Int,val cycle:WorldCycle) {
    val daylight get()=sun==Sun.DAWN || sun==Sun.DAY
}
internal fun climate(now:Long,zone:ZoneId=ZoneId.systemDefault()):Climate {
    val t=Instant.ofEpochMilli(now).atZone(zone)
    val season=t.monthValue%12/3
    val cycle=worldCycle(now)
    val sun=when(t.hour){ in 6..8->Sun.DAWN; in 9..17->Sun.DAY; in 18..20->Sun.DUSK;else->Sun.NIGHT }
    val roll=Random((t.toLocalDate().toEpochDay()*8+t.hour/3)*104729L).nextInt(100)
    val sky=when {
        cycle.event==Omen.MIST -> Sky.FOG
        cycle.event==Omen.STORM -> Sky.THUNDER
        roll<12 -> Sky.FOG
        season==0 && roll<55 -> Sky.SNOW
        roll<22 && season==2 -> Sky.THUNDER
        roll<(if(season==3) 52 else 36) -> Sky.RAIN
        else -> Sky.CLEAR
    }
    return Climate(sun,sky,season,cycle)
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

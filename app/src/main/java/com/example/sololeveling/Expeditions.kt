package com.example.sololeveling

import kotlin.math.roundToInt
import java.util.Random

internal enum class Familiar(val title:String,val kind:String,val condition:String) {
    LUNA("Луна","Місячна кішка","Супроводжує від початку"),
    OWL("Орін","Лісовий пугач","Заверши першу експедицію"),
    FOX("Іній","Двохвоста лисиця","Переможи на Крижаному перевалі"),
    DRAKE("Іскра","Вогняний дракон","Переможи в Попелястій кузні");

    fun benefit(rank:Int)=when(this) {
        LUNA -> "+${4+rank*2} енергії на початку бою"
        OWL -> "+${4+rank*2}% до запасу мани"
        FOX -> "Щит на ${3+rank}% від HP на початку бою"
        DRAKE -> "+${1+rank}% до фізичної та магічної атаки"
    }
}
internal enum class Route(val title:String,val hours:Int,val material:MaterialDrop,val prize:Int,val first:Int,val setTitle:String) {
    GROVE("Срібний гай",6,MaterialDrop.FANG,1,7,"Серце лісу"),
    RIDGE("Стежка льоду",12,MaterialDrop.ESSENCE,2,10,"Полярне сяйво"),
    CRATER("Вогняна ущелина",24,MaterialDrop.PLATE,4,13,"Дихання вулкана");
    val pieces get()=first..first+2
}
internal data class Trip(val pet:Familiar,val route:Route,val start:Long){
    val end get()=start+route.hours*HOUR
}
internal enum class Trail(val title:String,val gate:Int,val scene:Int) {
    TOWER("Вежа випробувань",0,R.drawable.trail_tower),
    ICE("Крижаний перевал",1,R.drawable.trail_ice),
    FIRE("Попеляста кузня",3,R.drawable.trail_fire)
}
internal data class Trial(val trail:Trail,val step:Int){
    val title get()=when(trail){
        Trail.TOWER -> "Вежа · поверх $step"
        else -> "${trail.title} · $step"
    }
    val unlock get()=when {
        trail==Trail.TOWER && step==1 -> "Відкрито Крижаний перевал"
        trail==Trail.TOWER && step==3 -> "Відкрито Попелясту кузню"
        trail==Trail.TOWER && step==5 -> "Новий трофей · Шпиль вежі"
        trail==Trail.ICE && step==1 -> "У маєтку на тебе чекає Іній"
        trail==Trail.FIRE && step==1 -> "У маєтку на тебе чекає Іскра"
        else -> null
    }
    val boss get()=step%5==0
    val level get()=minOf(100,1+(step-1)/2+trail.gate)
    // Past the standard level cap, continue to raise the challenge without indexing past level 100.
    val pressure get()=1.0+((step-199).coerceIn(0,2000))*.01
    fun lineup():List<EnemyRole>{
        if(boss)return listOf(EnemyRole.BOSS)
        val pack=when(trail) {
            Trail.ICE -> listOf(EnemyRole.FROST,EnemyRole.TANK,EnemyRole.ASSASSIN)
            Trail.FIRE -> listOf(EnemyRole.EMBER,EnemyRole.BERSERK,EnemyRole.MAGE)
            Trail.TOWER -> listOf(EnemyRole.GRUNT,EnemyRole.ASSASSIN,EnemyRole.TANK,EnemyRole.MAGE,
                EnemyRole.FROST,EnemyRole.HEALER,EnemyRole.EMBER,EnemyRole.BERSERK)
        }
        val size=when { step%5==4 -> 3;step%5==3 -> 2;else -> 1 }
        return List(size){ pack[(step-1+it)%pack.size] }
    }
    fun rift(now:Long,attempts:Int):Rift {
        val type=when { boss -> RiftType.BOSS; step%5==4 -> RiftType.RARE;else -> RiftType.NORMAL }
        return Rift("trial_${trail.name}_$step",type,level,now,Long.MAX_VALUE,
            trail.ordinal*2314141L+step*9973L,attempts,this)
    }
}
internal const val TRIAL_LIMIT=3
internal data class Estate(
    val chosen:Familiar=Familiar.LUNA, val trip:Trip?=null,
    val journeys:Map<String,Int> = emptyMap(), val relics:Set<Int> = emptySet(),
    val display:Int?=null, val cleared:Map<String,Int> = emptyMap(),
    val stamp:Long=0, val attempts:Int=0, val home:HomeTier=HomeTier.HUT
) {
    fun done(trail:Trail)=cleared[trail.name] ?: 0
    val floor get()=done(Trail.TOWER)
    val trips get()=journeys.values.sum()
    fun rank(p:Familiar)=when(journeys[p.name] ?: 0) { 0,1 -> 1;in 2..4 -> 2;else -> 3 }
    fun owns(p:Familiar)=when(p) {
        Familiar.LUNA->true
        Familiar.OWL->trips>0
        Familiar.FOX->done(Trail.ICE)>0
        Familiar.DRAKE->done(Trail.FIRE)>0
    }
    val companion get()=chosen.takeIf { owns(it) && it!=trip?.pet }
    fun choose(p:Familiar)=if(owns(p) && p!=trip?.pet)copy(chosen=p) else this
    fun dispatch(p:Familiar,route:Route,now:Long):Estate {
        if(trip!=null || !owns(p))return this
        return copy(trip=Trip(p,route,now))
    }
    fun remaining(day:Long)=if(day>stamp)TRIAL_LIMIT else (TRIAL_LIMIT-attempts).coerceIn(0,TRIAL_LIMIT)
    fun next(t:Trail)=Trial(t,done(t)+1)
    fun enter(trial:Trial,day:Long):Estate? {
        if(day<stamp || remaining(day)==0 || floor<trial.trail.gate || next(trial.trail)!=trial)return null
        return copy(stamp=day,attempts=TRIAL_LIMIT-remaining(day)+1)
    }
    fun advance(t:Trial):Estate {
        if(next(t.trail)!=t || floor<t.trail.gate)return this
        return copy(cleared=cleared+(t.trail.name to t.step))
    }
    fun hasTrophy(index:Int,r:CombatRecords)=when(index) {
        0 -> r.wins>0
        1 -> trips>=1
        2 -> r.bosses>0
        3 -> floor>=5
        4 -> done(Trail.ICE)>=1
        5 -> done(Trail.FIRE)>=1
        6 -> Route.values().all { relics.containsAll(it.pieces.toList()) }
        else -> false
    }
    fun exhibit(index:Int?,r:CombatRecords)=if(index==null || hasTrophy(index,r) || index in relics)copy(display=index) else this
}
internal val keepsakeNames=listOf("Кубок перемоги","Місяць мандрівника","Грифон мисливця","Шпиль вежі",
    "Крижана корона","Шолом горна","Небесна сфера","Нефритовий листок","Амулет діброви","Смарагдова нічниця",
    "Компас півночі","Перо інею","Сапфірова зірка","Луска дракона","Магмова троянда","Яйце фенікса","Крила варти")
internal val trophyRules=listOf("Здобудь перемогу в бою","Заверши експедицію","Здолай ігрового боса",
    "Здолай п’ятий поверх","Переможи на перевалі","Переможи в кузні","Збери всі дев’ять реліквій")

internal data class ReturnTrip(val world:BattleWorld,val loot:Loot,val relic:Int?,val completed:Boolean)
internal fun BattleWorld.collect(now:Long):ReturnTrip? {
    val t=estate.trip ?: return null
    if(now<t.end)return null
    val route=t.route
    val relic=route.pieces.firstOrNull { it !in estate.relics }
    val count=(estate.journeys[t.pet.name] ?: 0)+1
    val next=estate.copy(trip=null,journeys=estate.journeys+(t.pet.name to count),
        relics=if(relic==null)estate.relics else estate.relics+relic)
    val complete=relic!=null && route.pieces.all { it in next.relics }
    val n=route.prize+estate.rank(t.pet)-1
    val loot=Loot(mapOf(route.material.name to n),shards=(if(complete)5 else 0)+route.hours/12)
    return ReturnTrip(copy(estate=next,materials=materials.mergeLoot(loot.materials)),loot,relic,complete)
}

internal fun Loadout.withPet(e:Estate)=copy(pet=e.companion,petRank=e.companion?.let(e::rank) ?: 0)
internal fun Loadout.petBonus(hero:Fighter):Fighter {
    val rank=petRank.coerceIn(1,3)
    return when(pet){
        Familiar.OWL -> {
            val mp=(hero.maxMp*(.04+.02*rank)).roundToInt()
            hero.copy(mp=hero.mp+mp,maxMp=hero.maxMp+mp)
        }
        Familiar.FOX -> hero.copy(shield=hero.shield+(hero.maxHp*(.03+.01*rank)).roundToInt())
        Familiar.DRAKE -> hero.copy(atk=hero.atk*(1.01+.01*rank),magic=hero.magic*(1.01+.01*rank))
        else -> hero
    }
}
internal val Loadout.startingEnergy get()=(if(potion==Formula.SPARK)30 else 0)+(if(pet==Familiar.LUNA)4+2*petRank else 0)

internal fun Fight.pathLoot(g:GearData,level:Int,focus:Int,available:IntArray):Loot {
    val t=requireNotNull(rift.trial)
    require(status==FightStatus.WON)
    val items=if(t.boss)allMaterials(1) else foes.groupingBy { MaterialDrop.fromRole(it.role).name }.eachCount()
    return Loot(items,if(t.boss)3 else 1,
        if(t.boss)artifact(g,level,2,Random(rift.seed),focus,available) else null)
}

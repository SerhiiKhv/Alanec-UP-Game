package com.example.sololeveling

import org.json.JSONObject

internal const val WILL_GATE=35
internal const val WILL_TRIP=15
internal const val WILL_FORGE=100
internal const val WILL_ALTAR=10
internal const val WILL_GOAL_CAP=50
internal const val VAULT="Сховище відлунь"
internal val Rift.vault get()=type==RiftType.DUNGEON && id.startsWith("will:")
internal enum class Shrine(val title:String,val effect:String){
    SHIELD("Вівтар захисту","Щит на 20% здоров’я"),
    SPARK("Вівтар іскри","+30 енергії пробудження")
}
internal enum class SecretLand(val title:String,val region:Region,val cost:Int,val material:MaterialDrop,val story:String){
    LAKE("Озеро забутих імен",Region.WOOD,60,MaterialDrop.ESSENCE,
        "За місячним деревом озеро відбиває зорі навіть удень. На березі кристалізуються краплі світла."),
    MINE("Копальні варти",Region.CAVE,90,MaterialDrop.PLATE,
        "Сходи під кристалами ведуть у покинуті штольні. На стінах досі видно клеймо королівської варти.")
}
internal data class EchoTrip(val route:Route,val start:Long){
    val end get()=start+4*HOUR
    val cargo get()=mapOf(route.material.name to 3)
}
internal data class Will(
    val net:Int=0,val day:Long=0,val tasks:Int=0,val perfect:Boolean=false,val weekly:Boolean=false,
    val goalPaid:Int=0,val gateDay:Long=0,val shrine:Shrine?=null,val trip:EchoTrip?=null,
    val lands:Map<SecretLand,Long> = emptyMap()
){
    // An undo after spending offsets the next earnings. Clamping the ledger would duplicate currency.
    val balance get()=net.coerceAtLeast(0)
    val daily get()=tasks*5+if(perfect)10 else 0
    fun sync(today:Long,count:Int,full:Boolean,weekDone:Boolean):Will{
        if(today<day)return this
        val sameWeek=day>0 && startOfWeek(today)==startOfWeek(day)
        val next=copy(day=today,tasks=count.coerceIn(0,5),perfect=full,weekly=weekDone,
            goalPaid=if(sameWeek)goalPaid else 0)
        val oldDaily=if(today==day)daily else 0
        val oldWeekly=if(sameWeek && weekly)15 else 0
        return next.copy(net=net+next.daily-oldDaily+(if(weekDone)15 else 0)-oldWeekly)
    }
    fun goalBonus(goal:PersonalGoal):Int{
        val step=when(goal.aim){
            Aim.WORDS->10
            Aim.WEIGHT->10 // tenths of a kg
            Aim.SET->if(allEx[goal.key]?.unitName=="с")10 else 3
            else->3
        }
        val units=(goal.target-goal.start)/step
        val reward=when{units>=5->50;units>=2->30;units>=1->20;else->0}
        return minOf(reward,WILL_GOAL_CAP-goalPaid).takeIf{it>=20}?:0
    }
    fun pay(amount:Int):Will?=if(amount in 1..balance)copy(net=net-amount) else null
    fun light(s:Shrine)=if(shrine==null)pay(WILL_ALTAR)?.copy(shrine=s) else null
    fun send(route:Route,now:Long)=if(trip==null)pay(WILL_TRIP)?.copy(trip=EchoTrip(route,now)) else null
    fun discover(land:SecretLand)=if(land !in lands)pay(land.cost)?.copy(lands=lands+(land to 0L)) else null
}
internal fun BattleWorld.openVault(today:Long,now:Long,level:Int):BattleWorld?{
    if(today<=will.gateDay || battle!=null || result!=null || rifts.any{it.vault && it.ends>now})return null
    val paid=will.pay(WILL_GATE)?:return null
    val r=Rift("will:$today",RiftType.DUNGEON,level.coerceIn(1,100),now,now+24*HOUR,now xor 731L)
    return copy(rifts=rifts.filterNot{it.vault}+r,will=paid.copy(gateDay=today))
}
internal fun BattleWorld.harvest(land:SecretLand,today:Long):BattleWorld?{
    val last=will.lands[land]?:return null
    if(today<=last)return null
    return copy(will=will.copy(lands=will.lands+(land to today)),materials=materials.mergeLoot(mapOf(land.material.name to 1)))
}
internal fun BattleWorld.collectEcho(now:Long):BattleWorld?{
    val t=will.trip?:return null
    if(now<t.end)return null
    return copy(will=will.copy(trip=null),materials=materials.mergeLoot(t.cargo))
}
internal fun Fight.withShrine(s:Shrine?):Fight{
    if(s==null || rift.type==RiftType.TRAINING)return this
    val active=copy(log=log+(s.title+" · "+s.effect))
    return when(s){
        Shrine.SHIELD->active.copy(units=listOf(hero.copy(shield=hero.shield+hero.maxHp/5))+foes)
        Shrine.SPARK->active.copy(energy=minOf(100,energy+30))
    }
}
internal fun Loot.withVaultBonus(r:Rift)=if(!r.vault)this else
    copy(shards=shards+3,materials=materials.mergeLoot(allMaterials(2)))

internal object WillCodec {
    fun write(w:Will)=JSONObject().apply{
        put("net",w.net)
        put("day",w.day)
        put("tasks",w.tasks)
        put("perfect",w.perfect)
        put("week",w.weekly)
        put("paid",w.goalPaid)
        put("gate",w.gateDay)
        put("shrine",w.shrine?.name.orEmpty())
        put("lands",JSONObject().apply{ w.lands.forEach{(key,last)->put(key.name,last)} })
        w.trip?.let{put("trip",JSONObject().put("route",it.route.name).put("start",it.start))}
    }
    fun read(root:JSONObject):Will{
        if(!root.has("will"))return Will()
        val o=root.getJSONObject("will")
        val t=if(o.has("trip"))o.getJSONObject("trip").let{
            EchoTrip(Route.valueOf(it.getString("route")),it.getLong("start").also{n->require(n in 1..Long.MAX_VALUE-4*HOUR)})
        }else null
        val lands=o.getJSONObject("lands")
        val dates=lands.keys().asSequence().associate{SecretLand.valueOf(it) to lands.getLong(it)}
        val s=o.getString("shrine").takeIf{it.isNotEmpty()}?.let{Shrine.valueOf(it)}
        return Will(o.getInt("net"),o.getLong("day"),o.getInt("tasks"),o.getBoolean("perfect"),
            o.getBoolean("week"),o.getInt("paid"),o.getLong("gate"),s,t,dates).also{
            require(it.day in 0..4000000 && it.tasks in 0..5 && it.goalPaid in listOf(0,20,30,40,50) &&
                it.net in -50..500000000 && it.gateDay in 0..it.day && dates.values.all{v->v in 0..it.day})
        }
    }
}

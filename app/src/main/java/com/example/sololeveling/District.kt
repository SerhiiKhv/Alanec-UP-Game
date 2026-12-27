package com.example.sololeveling

internal enum class Crop(val title:String,val hours:Int,val cost:Int,val mat:MaterialDrop) {
    MOON("Місячна лілія",2,14,MaterialDrop.ESSENCE),
    THORN("Вовчий терен",4,18,MaterialDrop.FANG),
    BARK("Залізна кора",6,22,MaterialDrop.PLATE)
}
internal data class Bed(val crop:Crop,val ready:Long)
internal enum class Errand(val who:String,val task:String,val gold:Int,val mat:MaterialDrop) {
    GARDEN("Лада · травниця","Збери врожай з однієї грядки",55,MaterialDrop.ESSENCE),
    FIELD("Орест · розвідник","Переможи в бою на карті світу",75,MaterialDrop.PLATE),
    DUEL("Яр · гладіатор","Виграй раунд серії Колізею",65,MaterialDrop.FANG)
}
internal val chants=listOf("Іскра пробудження","Зоряна завіса","Знак гостроти")
internal val chantEffects=listOf("+15 енергії на старті","Початковий щит на 6% HP","+4% до атаки й магії")
internal val steeds=listOf("Гнідий кінь · Буревій","Біла кобила · Зірка","Вороний кінь · Морок")
internal val stablePrices=listOf(0,500,1200)
internal val prayers=listOf("Сила світанку","Святе заступництво")
internal val roundRules=listOf("Берсерк · без зілля","Голем і чаклун · вороги зі щитом 12%, ти з +30 енергії","Вогонь і лід · усі отримують +15% до атаки й магії")
internal data class DistrictState(
    val bank:Int=0,val goal:Int=0,val beds:List<Bed?> = List(3){null},
    val jobDay:Long=0,val job:Errand?=null,val done:Boolean=false,
    val prayer:Int=0,val charges:Int=0,val curse:Int=0,
    val known:Int=0,val prepared:Int=0,val owned:Int=1,val mount:Int=0,
    val arenaDay:Long=0,val wins:Int=0
) {
    fun report(day:Long,kind:Errand)=if(day==jobDay && job==kind) copy(done=true) else this
    fun score(day:Long)=if(day>arenaDay)0 else wins
    fun challenge(day:Long,level:Int,now:Long):Rift? {
        val round=score(day)+1
        if(day<arenaDay || round>3)return null
        return Rift("col:$day:$round",RiftType.TRAINING,level.coerceIn(1,100),now,Long.MAX_VALUE,day*31+round)
    }
    fun spend(r:Rift)=if(r.type==RiftType.TRAINING)this else copy(
        charges=(charges-1).coerceAtLeast(0), prayer=if(charges>1)prayer else 0, curse=(curse-1).coerceAtLeast(0))
}
internal enum class Service { DEPOSIT,WITHDRAW,GOAL,PLANT,HARVEST,HARVEST_READY,TAKE,CLAIM,PRAY,CLEANSE,SPELL,MOUNT,POLISH }
internal data class CityOrder(val service:Service,val n:Int=0,val crop:Crop?=null,val item:Item?=null)
internal data class CityReceipt(val world:BattleWorld,val gear:GearData,val message:String)
internal val Item.polished get()=copy(quality=minOf(120,quality+5))
internal val Item.polishCost get()=60+40*tier+maxOf(0,quality-100)*4

internal fun BattleWorld.transact(g:GearData,level:Int,day:Long,now:Long,order:CityOrder):CityReceipt? {
    if(battle!=null || result!=null)return null
    val s=district
    var stock=materials
    var wallet=g
    val n=order.n
    fun pay(amount:Int):Boolean {
        if(amount>g.gold)return false
        wallet=g.copy(gold=g.gold-amount)
        return true
    }
    var msg=""
    val next=when(order.service) {
        Service.DEPOSIT -> {
            if(n<=0 || n>Int.MAX_VALUE-s.bank || !pay(n))return null
            msg="На рахунку +$n"
            s.copy(bank=s.bank+n)
        }
        Service.WITHDRAW -> {
            if(n<=0 || n>s.bank || n>Int.MAX_VALUE-g.gold)return null
            wallet=g.copy(gold=g.gold+n)
            msg="У гаманці +$n"
            s.copy(bank=s.bank-n)
        }
        Service.GOAL -> if(n>=0)s.copy(goal=n) else return null
        Service.PLANT -> {
            val crop=order.crop?:return null
            if(n !in s.beds.indices || s.beds[n]!=null || !pay(crop.cost))return null
            s.copy(beds=s.beds.toMutableList().apply { set(n,Bed(crop,now+crop.hours*3600000L)) })
        }
        Service.HARVEST_READY -> {
            val ripe=s.beds.filterNotNull().filter { it.ready<=now }
            if(ripe.isEmpty())return null
            val drops=ripe.groupingBy { it.crop.mat }.eachCount()
            stock=stock.mergeLoot(drops.mapKeys { it.key.name }.mapValues { it.value*3 })
            msg=drops.entries.joinToString("\n") { it.key.title+"  +"+it.value*3 }
            s.copy(beds=s.beds.map { it?.takeIf { b -> b.ready>now } }).report(day,Errand.GARDEN)
        }
        Service.HARVEST -> {
            val bed=s.beds.getOrNull(n)?:return null
            if(now<bed.ready)return null
            stock=stock.mergeLoot(mapOf(bed.crop.mat.name to 3))
            msg=bed.crop.mat.title+"  +3"
            s.copy(beds=s.beds.toMutableList().apply { set(n,null) }).report(day,Errand.GARDEN)
        }
        Service.TAKE -> {
            if(day<=s.jobDay || n !in Errand.values().indices || n==2 && s.score(day)==3)return null
            s.copy(jobDay=day,job=Errand.values()[n],done=false)
        }
        Service.CLAIM -> {
            val j=s.job?:return null
            if(day!=s.jobDay || !s.done)return null
            stock=stock.mergeLoot(mapOf(j.mat.name to 2))
            wallet=g.copy(gold=g.gold.plusSafe(j.gold.toLong()))
            msg="+${j.gold} золота · ${j.mat.title} +2"
            s.copy(job=null,done=false)
        }
        Service.PRAY -> {
            if(n !in prayers.indices || s.charges>0 || !pay(45))return null
            s.copy(prayer=n+1,charges=3)
        }
        Service.CLEANSE -> if(s.curse>0 && pay(25))s.copy(curse=0) else return null
        Service.SPELL -> {
            if(n !in chants.indices || s.prepared==n+1)return null
            val bit=1 shl n
            if(s.known and bit==0 && !pay(150))return null
            s.copy(known=s.known or bit,prepared=n+1)
        }
        Service.MOUNT -> {
            if(n !in steeds.indices || n==s.mount)return null
            val bit=1 shl n
            if(s.owned and bit==0 && !pay(stablePrices[n]))return null
            s.copy(owned=s.owned or bit,mount=n)
        }
        Service.POLISH -> {
            val item=order.item?:return null
            if(item !in g.items || item.broken || level<GearInfo.minLevel[item.tier] || item.quality>=120)return null
            val mat=MaterialDrop.forSlot(item.slot)
            val left=stock.countOf(mat)-2-item.tier
            if(left<0 || !pay(item.polishCost))return null
            stock=stock+(mat.name to left)
            wallet=wallet.copy(items=g.items.map { if(it==item)it.polished else it })
            msg="Якість · ${item.polished.quality}%"
            s
        }
    }
    return CityReceipt(copy(district=next,materials=stock),wallet,msg)
}

internal val Rift.colRound:Int get()=if(type==RiftType.TRAINING && id.startsWith("col:"))
    id.substringAfterLast(':').toIntOrNull()?.takeIf { it in 1..3 }?:0 else 0

internal fun Fight.withCityRules(s:DistrictState):Fight {
    fun Fighter.empower(factor:Double)=copy(atk=atk*factor,magic=magic*factor)
    if(rift.type==RiftType.TRAINING){
        val round=rift.colRound
        val rule=roundRules.getOrNull(round-1)?:return this
        val base=copy(log=log+rule)
        return when(round){
            1->base.copy(potions=0,manaPotions=0)
            2->base.copy(units=listOf(hero)+foes.map{it.copy(shield=it.shield+it.maxHp*12/100)},energy=minOf(100,energy+30))
            else->base.copy(units=units.map { it.empower(1.15) })
        }
    }
    val factor=1.0+(if(s.prayer==1).05 else .0)+(if(s.prepared==3).04 else .0)-(if(s.curse>0).05 else .0)
    val percent=(if(s.prayer==2)10 else 0)+(if(s.prepared==2)6 else 0)
    val buffs=listOfNotNull(prayers.getOrNull(s.prayer-1),chants.getOrNull(s.prepared-1),"Тінь арени".takeIf {s.curse>0})
    return copy(units=listOf(hero.empower(factor).copy(shield=hero.shield+hero.maxHp*percent/100))+foes,
        energy=if(s.prepared==1)minOf(100,energy+15) else energy,log=log+buffs)
}

internal fun BattleWorld.settleRound(f:Fight,day:Long):BattleWorld? {
    if(f.status==FightStatus.ACTIVE || battle?.rift!=f.rift || f.rift.colRound==0)return null
    val win=f.status==FightStatus.WON
    val round=f.rift.colRound
    val valid=district.challenge(day,f.rift.level,f.rift.born)?.id==f.rift.id
    val prize=valid && win && round==3
    val shadow=valid && !win && round==3
    val state=if(!valid)district else district.copy(arenaDay=day,wins=if(win)round else 0,
        curse=if(shadow)3 else district.curse).let { if(win)it.report(day,Errand.DUEL) else it }
    val label=when {
        !valid -> "Доба змінилась. Розпочни нову серію."
        prize -> "Серію завершено"
        shadow -> "Серію скинуто · Тінь арени на 3 бої"
        !win -> "Серію скинуто"
        else -> "Раунд $round з 3 пройдено"
    }
    return copy(battle=null,district=state,result=BattleResult(win,true,gold=if(prize)140 else 0,
        shards=if(prize)2 else 0,turns=f.heroTurns,dealt=f.dealt,taken=f.taken,eventName="Колізей · $label"))
}
internal val BattleWorld.inCity get()=battle?.rift?.type==RiftType.TRAINING || result?.training==true

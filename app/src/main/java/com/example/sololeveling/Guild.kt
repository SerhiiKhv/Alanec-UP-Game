package com.example.sololeveling

import java.util.Random

internal const val GUILD_DAY = 24 * HOUR
internal const val THREAT_STEP = 12 * HOUR
internal const val GUILD_CREST = 16
internal fun guildWeek(now:Long) = Math.floorDiv(now+72*HOUR,WEEK_MS)
internal fun guildReset(week:Long) = (week+1)*WEEK_MS-72*HOUR

internal enum class Incident(val zone:Region,val title:String,val story:String,val material:MaterialDrop,
                            val enemies:List<EnemyRole>) {
    WOOD(Region.WOOD,"Захоплений ліс","Привиди вигнали лісників зі старої застави.",MaterialDrop.FANG,
        listOf(EnemyRole.ASSASSIN,EnemyRole.ASSASSIN,EnemyRole.ASSASSIN)),
    MIRE(Region.MIRE,"Отруйний туман","Чаклун затягнув гать отруйним туманом. Кожен третій хід героя туман завдає шкоди в розмірі 3% від максимального HP.",MaterialDrop.ESSENCE,
        listOf(EnemyRole.MAGE,EnemyRole.ASSASSIN)),
    CAVE(Region.CAVE,"Прихована шахта","Обвал відкрив жилу зоряної руди. За нею пильнують големи.",MaterialDrop.PLATE,
        listOf(EnemyRole.TANK,EnemyRole.TANK)),
    RUINS(Region.RUINS,"Пробудження хранителя","Кам’яний хранитель знову стереже руїни. Він починає бій зі щитом.",MaterialDrop.PLATE,
        listOf(EnemyRole.TANK)),
    KEEP(Region.KEEP,"Засідка на караван","Розбійники перекрили шлях до міста. Врятуй торговців і забери премію.",MaterialDrop.FANG,
        listOf(EnemyRole.BERSERK,EnemyRole.ASSASSIN));
}
internal val Rift.incident get()=if(danger<0)null else Incident.values().first { it.zone==region }
internal val Rift.patrolAmount get()=2+danger/25
internal val Rift.patrolGold get()=20+danger/2+if(incident==Incident.KEEP)40 else 0
internal val Rift.patrolShards get()=1+danger/50+if(incident==Incident.CAVE)3 else 0

internal enum class Contract(val rank:String,val title:String,val instruction:String,val goal:Int,val payout:String,
                            val rep:Int,val reputation:Int=0) {
    PATROL("E","На варті","Заверши патруль гільдії",1,"3 уламки",10),
    GHOST("E","Примарні сліди","Здолай 5 Привидів",5,"80 золота",15),
    RIFTS("D","Закрити пролом","Закрий 2 розломи",2,"По 3 матеріали кожного виду",20),
    ELITE("C","Небезпечна здобич","Здолай ворога елітного розлому",1,"Зоряний пил для обміну на еліксир",25),
    PURE("B","Чисте випробування","Пройди підземелля без зіль здоров’я, мани й еліксирів",1,"Нова руна або 10 уламків, якщо зібрані всі",30),
    WORLD("A","Виклик титану","Здолай світового боса",1,"Артефакт за твоїм рівнем",40),
    CREST("S","Вартовий п’яти земель","Переможи в кожній з п’яти локацій",5,"Реліквія «Крила варти» · повторно 20 уламків",50),
    WATCH("E","Нічна варта","Заверши 3 патрулі за тиждень",3,"6 уламків і 2 есенції",20,20),
    RESCUE("E","Тривога на кордоні","Відбий нашестя і заверши патруль",2,"6 уламків і 2 ікла",20,20);

    fun active(week:Long)=when(this) {
        WATCH -> week%2L==0L
        RESCUE -> week%2L!=0L
        else -> true
    }
    fun unlocked(hero:String,rep:Int)=("EDCBAS".indexOf(hero)>= "EDCBAS".indexOf(rank) && rep>=reputation)
}

internal data class Guild(
    val week:Long=-1, val rep:Int=0, val dust:Int=0,
    val progress:Map<String,Int> = emptyMap(), val pending:Map<String,Int> = emptyMap(),
    val tick:Long=-1, val threat:Map<String,Int> = emptyMap(),
    val day:Long=-1, val patrol:Rift?=null
) {
    fun danger(zone:Region)=threat[zone.name] ?: 20
    fun due(c:Contract)=pending[c.name] ?: 0
    fun count(c:Contract):Int {
        val raw=progress[c.name] ?: 0
        return if(c==Contract.CREST || c==Contract.RESCUE)Integer.bitCount(raw) else raw
    }

    fun advance(now:Long,level:Int,held:String?=null):Guild {
        val stamp=guildWeek(now)
        val slot=now/THREAT_STEP
        val today=now/GUILD_DAY
        var state=this
        if(stamp>week)state=state.copy(week=stamp,progress=emptyMap())
        if(slot>tick) {
            val change=if(tick<0)0 else (slot-tick).coerceAtMost(20).toInt()*5
            state=state.copy(tick=slot,threat=Region.values().associate { it.name to (danger(it)+change).coerceAtMost(100) })
        }
        if(patrol!=null && patrol.id==held)return state
        if(today>day){
            val board=Incident.values()
            val zone=board[(today%board.size).toInt()].zone
            val r=Rift("p$today",RiftType.NORMAL,level.coerceIn(1,100),today*GUILD_DAY,(today+1)*GUILD_DAY,
                today*Region.values().size+zone.ordinal,danger=state.danger(zone))
            state=state.copy(day=today,patrol=r)
        } else if(patrol!=null && patrol.danger!=state.danger(patrol.region)) {
            state=state.copy(patrol=patrol.copy(danger=state.danger(patrol.region)))
        }
        return state
    }

    // Called only while consuming a won event. The board is automatic and completed payouts survive Monday.
    fun record(f:Fight,rank:String,now:Long):Guild {
        val r=f.rift
        if(f.status!=FightStatus.WON || r.type==RiftType.TRAINING || r.trial!=null)return this
        val zone=r.region
        val board=advance(now,r.level,r.id)
        val scores=board.progress.toMutableMap()
        val mail=board.pending.toMutableMap()
        val hunt=r.type==RiftType.INVASION
        val local=r.incident!=null
        val portal=!hunt && !local
        for(c in Contract.values()){
            if(!c.active(board.week) || !c.unlocked(rank,rep) || board.count(c)>=c.goal)continue
            val old=scores[c.name] ?: 0
            val score=when(c) {
                Contract.CREST -> old or (1 shl zone.ordinal)
                Contract.RESCUE -> old or (if(local)1 else if(hunt)2 else 0)
                Contract.GHOST -> old+f.foes.count { it.role==EnemyRole.ASSASSIN }+
                    (if(f.wave>1)BattleEngine.enemies(r,1,f.omen).count { it.role==EnemyRole.ASSASSIN } else 0)
                else -> old+if(when(c){
                    Contract.PATROL,Contract.WATCH -> local
                    Contract.RIFTS -> portal
                    Contract.ELITE -> r.type==RiftType.ELITE
                    Contract.PURE -> r.type==RiftType.DUNGEON && f.kit.potion==null && f.potions==2 && f.manaPotions==1
                    Contract.WORLD -> r.type==RiftType.WORLD
                    else -> false
                })1 else 0
            }
            if(score==old)continue
            val bits=c==Contract.CREST || c==Contract.RESCUE
            scores[c.name]=if(bits)score else minOf(score,c.goal)
            if((if(bits)Integer.bitCount(score) else score)>=c.goal)mail[c.name]=board.due(c).plusSafe(1)
        }
        val reduced=(board.danger(zone)-if(local)50 else 20).coerceAtLeast(0)
        return board.copy(progress=scores,pending=mail,threat=board.threat+(zone.name to reduced),
            patrol=board.patrol?.takeUnless{it.id==r.id}?.let { if(it.region==zone)it.copy(danger=reduced) else it })
    }
}

internal data class Payment(val world:BattleWorld,val gear:GearData,val message:String)
internal fun BattleWorld.claimContract(c:Contract,g:GearData,level:Int,focus:Int,families:IntArray):Payment? {
    val due=guild.due(c)
    if(due<=0 || battle!=null)return null
    val mail=if(due==1)guild.pending-c.name else guild.pending+(c.name to due-1)
    var board=guild.copy(pending=mail,rep=guild.rep.plusSafe(c.rep.toLong()))
    var kit=artisan
    var home=estate
    var gold=0
    var extra=""
    val loot=when(c){
        Contract.PATROL -> Loot(shards=3)
        Contract.GHOST -> { gold=80;extra="80 золота";Loot() }
        Contract.RIFTS -> Loot(allMaterials(3))
        Contract.ELITE -> { board=board.copy(dust=guild.dust.plusSafe(1));extra="Зоряний пил +1";Loot() }
        Contract.PURE -> {
            val rune=Formula.values().firstOrNull { it.rune && kit.count(it)==0 }
            if(rune==null)Loot(shards=10) else {
                kit=kit.copy(stock=kit.stock+(rune.name to 1))
                extra=rune.title
                Loot()
            }
        }
        Contract.WORLD -> Loot(item=artifact(g,level,3,Random(guild.week xor g.nextId.toLong()),focus,families))
        Contract.CREST -> if(GUILD_CREST in home.relics)Loot(shards=20) else {
            home=home.copy(relics=home.relics+GUILD_CREST)
            extra=keepsakeNames[GUILD_CREST]
            Loot()
        }
        Contract.WATCH -> Loot(mapOf(MaterialDrop.ESSENCE.name to 2),6)
        Contract.RESCUE -> Loot(mapOf(MaterialDrop.FANG.name to 2),6)
    }
    val updated=copy(guild=board,artisan=kit,estate=home,materials=materials.mergeLoot(loot.materials))
    return Payment(updated,loot.applyTo(g.copy(gold=g.gold.plusSafe(gold.toLong()))),
        extra.ifBlank { loot.summary() }+"  ·  +${c.rep} репутації")
}
internal fun BattleWorld.exchangeDust(formula:Formula):BattleWorld? {
    if(battle!=null || guild.dust<=0 || formula.rune || artisan.count(formula)>=20)return null
    return copy(guild=guild.copy(dust=guild.dust-1),artisan=artisan.copy(stock=artisan.stock+(formula.name to artisan.count(formula)+1)))
}

internal fun BattleWorld.withGuild(now:Long,level:Int):BattleWorld {
    val board=guild.advance(now,level,battle?.rift?.id)
    return if(board==guild)this else copy(guild=board)
}

internal fun BattleWorld.report(f:Fight,rank:String,now:Long):BattleWorld {
    val receipt=result ?: return this
    if(!receipt.won || f.status!=FightStatus.WON || f.rift.trial!=null || receipt.training)return this
    val board=guild.record(f,rank,now)
    val completed=Contract.values().filter { board.due(it)>guild.due(it) }
    val message=listOf(receipt.eventName,"${f.rift.region.shortName} · небезпека ${board.danger(f.rift.region)}%")+
        completed.map { "Виконано · ${it.title}" }
    return copy(guild=board,result=receipt.copy(eventName=message.filter { it.isNotBlank() }.joinToString("\n")))
}

internal fun BattleWorld.finishPatrol(f:Fight,rank:String,now:Long):BattleWorld? {
    val r=guild.patrol ?: return null
    val incident=r.incident ?: return null
    if(battle?.rift!=r || f.rift!=r || f.status==FightStatus.ACTIVE || result!=null)return null
    val won=f.status==FightStatus.WON
    if(won && (!f.hero.alive || f.foes.any { it.alive } || f.foes.map { it.role }!=incident.enemies))return null
    val left=if(won || now>=r.ends)0 else (r.attempts-1).coerceAtLeast(0)
    val drops=if(won)mapOf(incident.material.name to r.patrolAmount) else emptyMap()
    val receipt=BattleResult(won,false,gold=if(won)r.patrolGold else 0,turns=f.heroTurns,dealt=f.dealt,taken=f.taken,
        attempts=left,materials=drops,shards=if(won)r.patrolShards else 0,eventName=incident.title,patrol=true)
    return copy(battle=null,result=receipt,materials=materials.mergeLoot(drops),bestiary=bestiary.observe(f),
        guild=guild.copy(patrol=if(left>0)r.copy(attempts=left) else null))
        .report(f,rank,now)
}

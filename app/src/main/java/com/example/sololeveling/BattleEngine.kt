package com.example.sololeveling

import java.util.Random
import kotlin.math.*

internal enum class EnemyRole(val label: String) {
    HERO("Герой"), GRUNT("Тінь"), TANK("Голем"), ASSASSIN("Привид"), MAGE("Чаклун"),
    HEALER("Жрець"), BERSERK("Берсерк"), BOSS("Вартовий"), FROST("Мара"), EMBER("Таур")
}
internal enum class FightStatus { ACTIVE, WON, LOST, RETREATED }
internal data class Status(val effect: Effect, val power: Double, val turns: Int)
internal data class Fighter(
    val id: String, val role: EnemyRole, val maxHp: Int, val hp: Int, val maxMp: Int=0, val mp: Int=0,
    val atk: Double, val magic: Double, val defense: Double, val resist: Double, val speed: Double,
    val crit: Double=.05, val critDamage: Double=1.5, val dodge: Double=.02, val accuracy: Double=.97,
    val resistance: Double=0.0, val gauge: Double=0.0, val shield: Int=0,
    val statuses: List<Status> = emptyList(), val turns: Int=0, val mark:DamageType?=null,val markTurns:Int=0,val furyStart:Int=0, val charge:Int=-1, val nextCast:Int=1
) {
    fun effect(e: Effect) = statuses.firstOrNull { it.effect==e }?.power ?: 0.0
    fun has(e: Effect) = statuses.any { it.effect==e }
    val effectiveSpeed get() = (speed*(1+effect(Effect.HASTE)-effect(Effect.SLOW))).coerceIn(45.0,330.0)
    val alive get() = hp>0
}
internal data class Fight(
    val rift: Rift, val units: List<Fighter>, val skills: Map<String,Int>, val wave: Int=1,
    val status: FightStatus=FightStatus.ACTIVE, val current: String="", val sequence: Int=0,
    val heroTurns: Int=0, val energy: Int=0, val potions: Int=2, val manaPotions: Int=1,
    val cooldowns: Map<String,Int> = emptyMap(), val log: List<String> = emptyList(),
    val defends: Int=0, val dodges: Int=0, val dealt: Int=0, val taken: Int=0,
    val survived: Boolean=false, val xpBonus: Double=0.0, val lootLuck: Double=0.0, val goldBonus: Double=0.0,
    val ultimateUsedAt: Int=-1,
    val omen:Omen?=null, val mastered:Set<String> = emptySet(), val previousSpecies:Set<String> = emptySet(),val kit:Loadout=Loadout(),
    val depths: Depths? = null
) {
    val hero get() = units.first()
    val foes get() = units.drop(1)
    val heroTurn get() = status==FightStatus.ACTIVE && current=="hero"
    val activeSkills get() = skills.keys.mapNotNull { SkillBook.byId[it] }.filter { it.kind==SkillKind.ACTIVE }
    val ultimate get() = skills.keys.mapNotNull { SkillBook.byId[it] }.firstOrNull { it.kind==SkillKind.ULTIMATE }
    fun passive(p: Passive) = skills.entries.sumOf { (id, lv) ->
        val s=SkillBook.byId[id]; if(s?.passive==p) s.power(lv) else 0.0
    }
    fun remaining(s: Skill) = ((cooldowns[s.id] ?: 0)-heroTurns).coerceAtLeast(0)
    fun canSkill(s: Skill) = heroTurn && s.id in skills && s.kind==SkillKind.ACTIVE &&
        !hero.has(Effect.SILENCE) && hero.mp>=s.mp(skills.getValue(s.id)) && remaining(s)==0
    fun canUltimate() = !inChamber && status==FightStatus.ACTIVE && hero.alive && energy>=100 && !hero.has(Effect.SILENCE) &&
        !hero.immobile && ultimateUsedAt!=heroTurns
}
internal object BattleEngine {
    private const val READY=10000.0
    private const val MAX_TURNS=35
    private val negative=setOf(Effect.FREEZE,Effect.BREACH,Effect.BURN,Effect.BLEED,Effect.POISON,Effect.STUN,Effect.SLOW,Effect.VULNERABLE,Effect.SILENCE,Effect.WEAK)
    private fun newHero(source: HeroSource, skills: Map<String,Int>,rift: Rift): Fighter {
        fun p(x: Passive)=(source.setTalents[x] ?: 0.0) + skills.entries.sumOf { (id,lv)-> val s=SkillBook.byId[id];if(s?.passive==x) s.power(lv) else 0.0 }
        val b=source.gear
        val preparation=riftPreparation(rift,b)
        val all=1+p(Passive.ALL).coerceAtMost(.20)
        val level=source.level.coerceIn(1,100)
        val hp=((100+source.end*12.0+level*8+b.defense*10.0)*all*(1+p(Passive.HP))).roundToInt().coerceIn(1,1000000)
        val mp=((40+source.int*6.0+level*2+b.mana*4)*all*(1+p(Passive.MP))).roundToInt().coerceIn(1,100000)
        return Fighter("hero",EnemyRole.HERO,hp,hp,mp,mp,
            (10+source.str*2.5+b.attack*4.5)*all*(1+p(Passive.PHYSICAL))*preparation.damageFactor,
            (10+source.int*2.5+b.attack*3.0+b.mana*2.0)*all*(1+p(Passive.MAGIC))*preparation.damageFactor,
            (source.end*1.5+b.defense*5.0)*all*(1+p(Passive.DEFENSE)),
            (source.int*.8+source.end*.5+b.defense*3.8)*all*(1+p(Passive.DEFENSE)),
            ((100+source.agi*2)*all*(1+p(Passive.SPEED))).coerceAtMost(280.0),
            (.05+.003*source.per+.002*source.luk+p(Passive.CRIT)).coerceIn(.0,.65),
            (1.5+.005*source.per+p(Passive.CRIT_DAMAGE)).coerceIn(1.0,3.0),
            (.02+.002*source.agi+p(Passive.DODGE)).coerceIn(.0,.35),
            (.95+.002*source.per).coerceAtMost(1.0),
            (.002*source.disc+p(Passive.RESIST)).coerceIn(.0,.75))
    }
    internal fun enemies(r: Rift, wave: Int, omen:Omen?=null, path:Descent?=null): List<Fighter> {
        val rng=Random(r.seed+wave*73)
        val l=r.level
        val initial=r.incident?.enemies ?: r.trial?.lineup() ?: when {
            path != null && r.isDepths -> if (wave == 1) path.guard else path.keepers
            r.onBridge -> listOf(EnemyRole.ASSASSIN)
            r.colRound==1 -> listOf(EnemyRole.BERSERK)
            r.colRound==2 -> listOf(EnemyRole.TANK,EnemyRole.MAGE)
            r.colRound==3 -> listOf(EnemyRole.EMBER,EnemyRole.FROST)
            r.vault -> if(wave==1)listOf(EnemyRole.FROST) else listOf(EnemyRole.TANK,EnemyRole.EMBER)
            r.type==RiftType.INVASION -> r.region.pack
            r.type.boss -> if(l>=15 && r.type!=RiftType.WORLD) listOf(EnemyRole.BOSS,EnemyRole.GRUNT) else listOf(EnemyRole.BOSS)
            r.type==RiftType.DUNGEON && wave==2 -> listOf(EnemyRole.TANK,EnemyRole.MAGE)
            r.type==RiftType.ELITE -> listOf(listOf(EnemyRole.TANK,EnemyRole.ASSASSIN,EnemyRole.BERSERK)[rng.nextInt(3)])
            r.type==RiftType.RARE -> listOf(EnemyRole.EMBER,EnemyRole.FROST)
            r.type in listOf(RiftType.NORMAL,RiftType.DUNGEON,RiftType.TRAINING) && l>=3 && rng.nextInt(4)==0 ->
                listOf(if(rng.nextBoolean())EnemyRole.FROST else EnemyRole.EMBER)
            else -> {
                val n=if(l<=3) 1+rng.nextInt(2) else 1+rng.nextInt(if(l<15) 3 else 5)
                List(n) { if(l<=3) EnemyRole.GRUNT else EnemyRole.values()[1+rng.nextInt(6)] }
            }
        }
        val roles=if(r.incident==null && omen==Omen.MIST && r.type==RiftType.NORMAL) listOf(EnemyRole.ASSASSIN)+initial.drop(1) else initial
        val health = EncounterHealth.allocate(r.type, wave, expectedHeroHp(r), roles.toTypedArray())
        val atkGroup=doubleArrayOf(1.0,.65,.50,.40,.35)
        return roles.mapIndexed { i, role ->
            val modifiers=when(role) {
                EnemyRole.FROST -> doubleArrayOf(.95,.75,1.12)
                EnemyRole.EMBER -> doubleArrayOf(1.02,1.15,.88)
                EnemyRole.TANK -> doubleArrayOf(.7,1.8,.8)
                EnemyRole.ASSASSIN -> doubleArrayOf(1.15,.65,1.4)
                EnemyRole.MAGE -> doubleArrayOf(1.18,.7,1.0)
                EnemyRole.HEALER -> doubleArrayOf(.6,1.0,1.05)
                EnemyRole.BERSERK -> doubleArrayOf(1.15,.8,1.05)
                EnemyRole.BOSS -> doubleArrayOf(if(r.type==RiftType.WORLD) 1.60 else 1.35,1.4,.90)
                else -> doubleArrayOf(1.0,1.0,1.0)
            }
            val difficulty=RiftDifficulty.of(r.type)
            // Fixed tier multipliers; bosses still telegraph heavy moves.
            // Starting bosses get extra pressure; the gentler late curve keeps geared endgame viable.
            val early=((25-l)/24.0).coerceIn(0.0,1.0)
            val earlyAtk=when(r.type) { RiftType.BOSS->.35; RiftType.WORLD->.60; RiftType.ANOMALY->.80; else->0.0 }
            val baseAtk=(14+2.1*l+.010*l*l)*(1+early*earlyAtk)
            val pressure=r.trial?.pressure ?: (1.0+r.danger.coerceAtLeast(0)*.004)
            val cup=when(r.colRound){1->1.18; 2->1.48; 3->1.80; else->1.0}
            val hp=(health[i]*pressure*cup).roundToInt()
            val atk=baseAtk*cup*kotlin.math.sqrt(pressure)*modifiers[0]*difficulty.atk*atkGroup[roles.size-1]
            val def=(8+l*1.1)*modifiers[1]*difficulty.armor/(1+.008*(l-1))
            Fighter("e${wave}_$i",role,hp,hp,atk=atk,magic=atk,defense=def,resist=def*.9,
                speed=((85+l*.65)*modifiers[2]).coerceAtMost(220.0),crit=(.05+.001*l).coerceAtMost(.25),
                dodge=if(role==EnemyRole.ASSASSIN) .07 else .02, shield=if(r.incident==Incident.RUINS)hp/5 else 0, resistance=if(role==EnemyRole.BOSS) .65 else if(r.type==RiftType.ELITE) .20 else .08)
        }
    }
    fun start(rift: Rift, hero: HeroSource, build: CombatBuild, event:Omen?=null, book:Map<String,Int> = emptyMap(),kit:Loadout=Loadout(), path:Descent?=null): Fight {
        require(path == null || rift.isDepths)
        val omen=event.takeUnless { rift.type==RiftType.TRAINING || rift.trial!=null || rift.incident!=null }
        val mastery=if(rift.type==RiftType.TRAINING) emptySet() else book.filterValues { it>=25 }.keys.toSet()
        val sk=build.equipped.mapNotNull { id -> build.learned[id]?.let { id to it } }.toMap()
        val prep=riftPreparation(rift,hero.gear)
        val lines=if(prep.ready) listOf("Битва розпочалась.") else listOf("Битва розпочалась.","Спорядження недостатнє, атака та магія ${(prep.damageFactor*100).toInt()}%.")
        val active=if(rift.type==RiftType.TRAINING)kit.copy(potion=null) else kit
        return prepare(Fight(rift,listOf(active.petBonus(active.apply(newHero(hero,sk,rift))))+enemies(rift,1,omen,path),sk,depths=path?.let { Depths(it) },omen=omen,mastered=mastery,
            kit=active,energy=active.startingEnergy,
            log=lines+listOfNotNull(omen?.title,active.title,active.potion?.title,active.pet?.let { "Супутник · "+it.title }),xpBonus=hero.xpBonus,lootLuck=hero.lootLuck,goldBonus=hero.goldBonus))
    }
    private fun replace(f: Fight, u: Fighter)=f.copy(units=f.units.map { if(it.id==u.id) u else it })
    private fun unit(f: Fight,id: String)=f.units.firstOrNull { it.id==id }
    private fun log(f: Fight, message: String)=f.copy(log=(f.log+message).takeLast(18))
    private fun energize(f: Fight,n: Int)=f.copy(energy=(f.energy+n).coerceIn(0,100))
    private fun name(u: Fighter)=if(u.id=="hero") u.role.label else "${u.role.label} ${(u.id.substringAfterLast("_").toIntOrNull() ?: 0)+1}"
    private fun rng(f: Fight)=Random(f.rift.seed xor (f.rift.attempts.toLong()*987654321L) xor (f.sequence.toLong()*1099511628211L))
    private fun status(f: Fight): Fight {
        if(!f.hero.alive) return log(f.copy(status=FightStatus.LOST,current=""),"Поразка.")
        if(f.foes.none { it.alive }) {
            if(f.wave < f.rift.waves) {
                val next=f.wave+1
                return log(f.copy(wave=next,units=listOf(f.hero.copy(gauge=0.0))+enemies(f.rift,next,f.omen,f.depths?.path),current="",previousSpecies=f.species()),"Хвиля $next. Ресурси збережено.")
            }
            return log(f.copy(status=FightStatus.WON,current=""),"Перемога!")
        }
        return f
    }
    private fun select(units: List<Fighter>): Pair<String,List<Fighter>> {
        // A release has priority immediately after the last response. Others wait on their own clocks.
        units.firstOrNull { it.alive && it.charge==0 }?.let { return it.id to units }
        val living=units.filter { it.alive && !it.charging }
        val time=living.minOf { (READY-it.gauge).coerceAtLeast(0.0)/it.effectiveSpeed }
        val updated=units.map { if(it.alive && !it.charging) it.copy(gauge=(it.gauge+time*it.effectiveSpeed).coerceAtMost(READY)) else it }
        val pick=updated.filter { it.alive && !it.charging && it.gauge>=READY-1e-6 }
            .sortedWith(compareByDescending<Fighter> { it.effectiveSpeed }.thenBy { it.id!="hero" }.thenBy { it.id }).first()
        return pick.id to updated
    }
    fun queue(f: Fight,n: Int=7): List<Fighter> {
        if(f.status!=FightStatus.ACTIVE || f.inChamber) return emptyList()
        var u=f.units
        fun predict(all:List<Fighter>,id:String)=all.map { u ->
            if(u.id!=id) {
                if(id=="hero")u.afterResponse() else u
            } else {
                val next=when {
                    u.charge==0 -> u.releaseCast()
                    u.canPrepare -> u.copy(charge=u.responseTurns)
                    else -> u
                }
                next.copy(gauge=0.0,turns=u.turns+1,statuses=u.statuses.map { it.copy(turns=it.turns-1) }.filter { it.turns>0 })
            }
        }
        val result=mutableListOf<Fighter>()
        if(f.current.isNotEmpty()) {
            unit(f,f.current)?.let { result+=it }
            u=predict(u,f.current)
        }
        repeat((n-result.size).coerceAtLeast(0)) {
            val (id,next)=select(u)
            result+=next.first { it.id==id }
            u=predict(next,id)
        }
        return result
    }
    private fun harm(f: Fight,target: Fighter,amount: Int): Fight {
        val absorbed=min(target.shield,amount)
        val actual=min(target.hp,(amount-absorbed).coerceAtLeast(0))
        var hp=target.hp-actual
        var survived=f.survived
        if(target.id=="hero" && hp<=0 && !survived && f.passive(Passive.SURVIVE)>0) { hp=1;survived=true }
        val next=target.copy(hp=hp,shield=target.shield-absorbed)
        var out=replace(f.copy(survived=survived,
            dealt=f.dealt+if(target.id!="hero") actual else 0,
            taken=f.taken+if(target.id=="hero") actual else 0),next)
        // A single blow may skip the defensive phase. Never resurrect a defeated boss.
        if(next.alive && next.phase>target.phase) {
            if(next.phase==3)out=replace(out,next.copy(furyStart=next.turns,nextCast=next.turns))
            if(next.phase==2)out=replace(out,next.copy(shield=next.shield+next.maxHp*6/100))
            out=log(out,next.phaseName+if(next.phase==2)" · щит 6% HP" else " · атаки прискорюються")
        }
        if(target.role!=EnemyRole.HERO && target.shield>0 && absorbed==target.shield && next.alive) {
            val broken=unit(out,target.id)!!.breach()
            out=log(replace(out,broken),"${name(target)} · щит зламано, захист і магічний опір −40% на 2 ходи.")
            if(broken.charging)out=interrupt(out,broken)
        }
        return out
    }
    private fun interrupt(f:Fight,u:Fighter)=log(replace(f,u.stopCast()),"${name(u)} · підготовку зірвано!")
    private fun heal(f: Fight,id: String,fraction: Double): Fight {
        val u=unit(f,id) ?: return f
        if(!u.alive) return f
        val amount=(u.maxHp*fraction*(if(id=="hero") 1+f.passive(Passive.HEAL) else 1.0)).roundToInt().coerceAtLeast(0)
        val actual=min(u.maxHp-u.hp,amount)
        return if(actual==0) f else log(replace(f,u.copy(hp=u.hp+actual)),"${name(u)}: +$actual HP.")
    }
    private fun applyEffect(f: Fight,id: String,e: Effect,p: Double,turns: Int,random: Random,self: Boolean=false): Fight {
        val u=unit(f,id) ?: return f
        if(!u.alive) return f
        if(e in negative && random.nextDouble()<u.resistance) return log(f,"${name(u)} чинить опір: ${e.label}.")
        val old=u.statuses.firstOrNull { it.effect==e }
        val duration=turns+if(self && f.current==id) 1 else 0
        val next=Status(e,max(p,old?.power ?: 0.0),max(duration,old?.turns ?: 0))
        val affected=u.copy(statuses=u.statuses.filterNot { it.effect==e }+next)
        val out=log(replace(f,affected),"${name(u)} · ${e.label}.")
        return if(affected.charging && e.disrupts)interrupt(out,affected) else out
    }
    private fun attack(f: Fight,a: Fighter,to: String,mult: Double,magic: Boolean,random: Random,
                       type:DamageType=if(magic) DamageType.ARCANE else DamageType.PHYSICAL, hits:MutableMap<String,Strike>?=null, sunder:Boolean=false): Fight {
        val from=a.id
        val b=unit(f,to) ?: return f
        if(!a.alive || !b.alive) return f
        var out=f
        if(!sunder && random.nextDouble()>= (a.accuracy-b.dodge).coerceIn(.60,1.0)) {
            if(to=="hero") out=out.copy(dodges=out.dodges+1)
            return log(out,"${name(b)} ухиляється.")
        }
        val critical=random.nextDouble()<a.crit
        val power=f.hitPower(a,b,mult,magic,type)
        val base=CombatMath.hit(power,if(critical) a.critDamage else 1.0,random.nextDouble())
        val amount=if(sunder)sunderDamage(base,b.shield) else base
        val weak=b.charging && type==b.weakPoint
        val shattered=type==DamageType.FIRE && b.has(Effect.FREEZE)
        hits?.put(b.id,Strike(critical,weak,shattered))
        val startHp=b.hp
        out=harm(out,b,amount)
        if(weak){
            out=log(out,"Влучання у слабке місце · +30% шкоди.")
            val foe=unit(out,to)!!
            if(foe.charging)out=interrupt(out,foe)
        }
        if(shattered) {
            val thaw=unit(out,to)!!
            out=log(replace(out,thaw.copy(statuses=thaw.statuses.filterNot { it.effect==Effect.FREEZE })),"Розкол льоду · +25% шкоди.")
        }
        val after=unit(out,to)!!
        out=log(out,"${name(a)} → ${name(b)}: $amount${if(critical) " КРИТ" else ""}.")
        if(to=="hero") out=energize(out,5)
        if(from=="hero") {
            val reaction=b.reaction(type)
            out=replace(out,after.imprint(type))
            if(reaction!=null) {
                out=log(out,"${reaction.title} · ${name(b)} +${reaction.bonus}% шкоди.")
                if(reaction==Reaction.STEAM)out=energize(out,5)
                if(reaction==Reaction.CURRENT && after.alive)
                    out=applyEffect(out,to,Effect.SLOW,.15,2,random,true)
            }
            if(!after.alive) out=energize(out,10)
            val ls=f.passive(Passive.LIFESTEAL)
            if(ls>0) out=heal(out,"hero",min(.15,(startHp-after.hp)*ls/out.hero.maxHp))
        }
        return out
    }
    private fun endTurn(f: Fight, id: String): Fight {
        val u=unit(f,id) ?: return f
        return replace(f,u.copy(gauge=0.0,mark=if(u.markTurns<=1)null else u.mark,
            markTurns=(u.markTurns-1).coerceAtLeast(0),statuses=u.statuses.map { it.copy(turns=it.turns-1) }.filter { it.turns>0 },turns=u.turns+1)).copy(current="")
    }
    internal fun resumeDepths(f: Fight): Fight {
        require(f.depths?.room != null && f.wave == 2 && f.current.isEmpty())
        return prepare(f)
    }
    private fun prepare(input: Fight): Fight {
        var f=status(input)
        // Resolve forced skips without needing a user action; ordinary enemy turns still advance separately.
        repeat(80) {
            if(f.status!=FightStatus.ACTIVE || f.inChamber || f.current.isNotEmpty()) return f
            val (id,us)=select(f.units)
            f=f.copy(units=us,current=id,sequence=f.sequence+1)
            var u=unit(f,id)!!
            if(id=="hero") {
                if(f.heroTurns>=MAX_TURNS) return log(f.copy(status=FightStatus.LOST,current=""),if(f.rift.trial!=null || f.rift.incident!=null || f.rift.type==RiftType.INVASION) "Вичерпано ліміт ходів." else "Ліміт ходів. Розлом нестабільний.")
                val recovery=(u.maxMp*(.03+f.passive(Passive.MANA_REGEN))).roundToInt().coerceAtLeast(1)
                u=u.copy(mp=min(u.maxMp,u.mp+recovery),statuses=u.statuses.filterNot { it.effect==Effect.GUARD })
                f=replace(f.copy(heroTurns=f.heroTurns+1),u)
            }
            val fog=if(id=="hero" && f.rift.incident==Incident.MIRE && f.heroTurns%3==0)(u.maxHp*.03).roundToInt() else 0
            if(fog>0)f=log(f,"Отруйний туман · $fog шкоди")
            val amount=f.tickDamage(u)+fog
            if(amount>0) {
                f=log(harm(f,u,amount),"${name(u)}: $amount періодичної шкоди.")
            }
            u=unit(f,id)!!
            if(!u.alive) {
                if(id!="hero") f=energize(f,10)
                f=status(f.copy(current=""))
            } else {
                if(u.has(Effect.REGEN)) f=heal(f,id,u.effect(Effect.REGEN))
                if(u.immobile) f=status(log(endTurn(f,id),"${name(u)} пропускає хід."))
                else return f
            }
        }
        return log(f.copy(status=FightStatus.LOST,current=""),"Битва завершилась через ліміт.")
    }
    private fun after(f: Fight,id: String): Fight {
        if(f.status!=FightStatus.ACTIVE) return f
        return prepare(endTurn(f,id))
    }
    private fun reply(f:Fight)=if(f.foes.any { it.charge>0 })f.copy(units=f.units.map { it.afterResponse() }) else f
    fun action(f: Fight, action: String, targetId: String="",hits:MutableMap<String,Strike> = mutableMapOf()): Fight {
        if(f.status!=FightStatus.ACTIVE) return f
        hits.clear()
        if(action=="retreat") return log(f.copy(status=FightStatus.RETREATED,current=""),"Відступ.")
        if (f.inChamber) return f
        val ult=action=="ultimate"
        if(ult && !f.canUltimate() || !ult && !f.heroTurn) return f
        val target=f.foes.firstOrNull { it.id==targetId && it.alive } ?: f.foes.firstOrNull { it.alive } ?: return f
        val random=rng(f)
        var out=f.copy(sequence=f.sequence+1)
        when(action) {
            "attack" -> {
                if(target.finishable)out=log(out,"Завершальний удар · +45% шкоди.")
                out=attack(energize(out,15),f.hero,target.id,target.basicMultiplier(),false,random,f.basicType,hits)
                if(out.dealt>f.dealt || unit(out,target.id)!!.shield<target.shield)out=out.rotateRunes()
            }
            BREAK_ACTION -> {
                if(f.breakReason(target)!=null)return f
                out=replace(out,f.hero.copy(mp=f.hero.mp-BREAK_COST))
                out=out.copy(cooldowns=out.cooldowns+(BREAK_ACTION to f.heroTurns+BREAK_COOLDOWN+1))
                out=attack(energize(out,10),f.hero,target.id,1.15,false,random,DamageType.PHYSICAL,hits,true)
            }
            "defend" -> {
                out=replace(out.copy(defends=out.defends+1),out.hero.copy(mp=min(out.hero.maxMp,out.hero.mp+(out.hero.maxMp*.05).roundToInt().coerceAtLeast(1))))
                out=applyEffect(energize(out,10),"hero",Effect.GUARD,.50,1,random,true)
            }
            "potion" -> { if(out.potions<=0 || out.hero.hp==out.hero.maxHp) return f
                out=heal(out.copy(potions=out.potions-1),"hero",.35) }
            "mana" -> { if(out.manaPotions<=0 || out.hero.mp==out.hero.maxMp) return f
                out=log(replace(out.copy(manaPotions=out.manaPotions-1),out.hero.copy(mp=min(out.hero.maxMp,out.hero.mp+(out.hero.maxMp*.40).roundToInt()))),"Відновлено ману.") }
            else -> {
                val s=if(ult) f.ultimate else SkillBook.byId[action]
                if(ult && s==null) {
                    out=attack(out.copy(energy=0,ultimateUsedAt=out.heroTurns),f.hero,target.id,AWAKENING_MULTIPLIER,false,random,f.basicType,hits)
                } else {
                    if(s==null || (!ult && !f.canSkill(s))) return f
                    val lv=out.skills.getValue(s.id)
                    if(ult) out=out.copy(energy=0,ultimateUsedAt=out.heroTurns)
                    else {
                        out=replace(energize(out,20),out.hero.copy(mp=out.hero.mp-s.mp(lv)))
                        out=out.copy(cooldowns=out.cooldowns+(s.id to (out.heroTurns+s.cd(lv)+1)))
                    }
                    out=log(out,s.name)
                    val before=out.dealt
                    val targets=if(s.all) out.foes.filter { it.alive }.map { it.id } else listOf(target.id)
                    // A single cast snapshots the attacker before any per-target lifesteal.
                    if(s.multiplier>0) for(id in targets) out=attack(out,f.hero,id,s.damage(lv),s.magical,random,s.damageType,hits)
                    s.effect?.let { e ->
                        val beneficial=e !in negative
                        for(id in if(beneficial) listOf("hero") else targets) if(beneficial || s.multiplier<=0 || id in hits)out=applyEffect(out,id,e,s.power(lv),s.duration,random,beneficial)
                    }
                    if(s.heal>0) out=heal(out,"hero",s.heal*(1+.1*(lv-1)))
                    if(s.drain>0) out=heal(out,"hero",min(.35,(out.dealt-before)*s.drain/out.hero.maxHp))
                    if(s.shield>0) out=replace(out,out.hero.copy(shield=min(out.hero.maxHp,(out.hero.shield+out.hero.maxHp*s.shield*(1+.1*(lv-1))).roundToInt())))
                    if(s.cleanse) out=replace(out,out.hero.copy(statuses=out.hero.statuses.filter { it.effect !in negative }))
                    // Advance applied after ending a normal turn, otherwise endTurn would erase it.
                    if(s.advance>0) {
                        if(!ult) {
                            out=endTurn(reply(out),"hero")
                            out=replace(out,out.hero.copy(gauge=READY*s.advance))
                            return prepare(out)
                        } else if(out.current!="hero") out=replace(out,out.hero.copy(gauge=min(READY,out.hero.gauge+READY*s.advance)))
                        else out=replace(out,out.hero.copy(statuses=out.hero.statuses.filterNot { it.effect==Effect.HASTE }+Status(Effect.HASTE,s.advance,2)))
                    }
                }
            }
        }
        if(ult) {
            val resolved=status(out)
            // Ultimate can kill the actor currently waiting to take a turn.
            return if(resolved.status==FightStatus.ACTIVE && (resolved.current.isEmpty() || unit(resolved,resolved.current)?.alive!=true ||
                (!f.heroTurn && (unit(resolved,f.current)?.immobile==true || (unit(f,f.current)?.charging==true && unit(resolved,f.current)?.charging!=true))))) prepare(resolved.copy(current="")) else resolved
        }
        return after(reply(out),"hero")
    }
    fun intent(u: Fighter, f: Fight): String = when {
        u.has(Effect.SILENCE) -> "Атака"
        u.charge==0 -> u.castTitle
        u.charging || u.canPrepare -> "Підготовка"
        u.role==EnemyRole.FROST && u.turns%3==0 -> "Крижана голка"
        u.role==EnemyRole.EMBER && u.turns%3==1 -> "Палаюча сокира"
        u.role==EnemyRole.HEALER && f.foes.any { it.alive && it.hp*2<it.maxHp } && u.turns%2==0 -> "Лікування"
        u.role==EnemyRole.TANK && u.turns%3==1 -> "Щит"
        u.role==EnemyRole.MAGE -> "Магічна атака"
        else -> "Атака"
    }
    fun enemy(f: Fight,hits:MutableMap<String,Strike>?=null): Fight {
        if(f.status!=FightStatus.ACTIVE || f.inChamber || f.heroTurn) return f
        val u=unit(f,f.current) ?: return prepare(f.copy(current=""))
        val random=rng(f)
        var out=f.copy(sequence=f.sequence+1)
        val action=intent(u,f)
        when(action) {
            "Підготовка" -> {
                if(u.charging)return f
                val casting=u.copy(charge=u.responseTurns,shield=u.castShield)
                out=log(replace(out,casting),"${name(u)} · ${u.castTitle} · ходів на відповідь ${u.responseTurns}.")
            }
            "Потужний удар!","Вогняний вибух" -> {
                out=replace(out,u.releaseCast())
                out=attack(out,u,"hero",u.castFactor,u.castMagic,random,u.castType,hits)
            }
            "Лікування" -> { val target=f.foes.filter { it.alive }.minByOrNull { it.hp.toDouble()/it.maxHp }!!
                out=heal(out,target.id,.17) }
            "Щит" -> out=log(replace(out,u.copy(shield=min(u.maxHp/2,u.shield+u.maxHp/5))),"${name(u)} піднімає щит.")
            else -> {
                val mult=if(u.role==EnemyRole.BERSERK && u.hp*2<u.maxHp) 1.35 else 1.0
                val frost=action=="Крижана голка"
                val fire=action=="Палаюча сокира"
                out=attack(out,u,"hero",mult,action=="Магічна атака" || frost,random,
                    when { frost -> DamageType.WATER; fire -> DamageType.FIRE; action=="Магічна атака" -> DamageType.ARCANE; else -> DamageType.PHYSICAL },hits)
                if(out.dodges==f.dodges && frost)out=applyEffect(out,"hero",Effect.SLOW,.15,2,random)
                if(out.dodges==f.dodges && fire)out=applyEffect(out,"hero",Effect.BURN,.025,2,random)
                if(out.dodges==f.dodges && action=="Магічна атака" && u.turns%3==1) out=applyEffect(out,"hero",Effect.BURN,.04,2,random)
            }
        }
        return after(out,u.id)
    }
}

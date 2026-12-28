package com.example.sololeveling

import java.util.Random
import kotlin.math.*

internal const val HOUR = 3_600_000L
internal const val RIFT_INTERVAL = 18 * HOUR
internal const val RIFT_CAP = 3
internal const val RIFT_LIFETIME = 48 * HOUR
internal const val WEEK_MS = 168 * HOUR
internal enum class RiftType(val label: String, val xp: Double, val gold: Double, val artifactChance: Double) {
    NORMAL("Звичайний",1.0,1.0,.12), ELITE("Елітний",1.5,2.0,.28), RARE("Рідкісний",1.75,2.5,.40),
    BOSS("Бос",2.5,4.0,1.0), ANOMALY("Аномальний",3.0,5.0,1.0),
    WORLD("Світовий бос",3.0,4.0,1.0), DUNGEON("Підземелля",2.5,3.0,.60), TRAINING("Тренування",0.0,0.0,0.0),
    INVASION("Нашестя монстрів",0.0,0.0,0.0);
    val boss get() = this in listOf(BOSS, ANOMALY, WORLD)
}
internal data class Rift(val id: String, val type: RiftType, val level: Int, val born: Long, val ends: Long,
                         val seed: Long, val attempts: Int = 3, val trial:Trial?=null, val danger:Int=-1) {
    val waves get() = if (type == RiftType.DUNGEON) 2 else 1
}
internal data class HeroSource(
    val level: Int, val strength: Int, val endurance: Int, val intellect: Int, val discipline: Int,
    val gear: CombatAttributes, val combatLevel: Int, val rank: String, val xpBonus: Double = 0.0,
    val lootLuck: Double = 0.0, val goldBonus: Double = 0.0, val english: Int = 0,
    val physical: Int = 0, val perfect: Int = 0,
    val setTalents: Map<Passive,Double> = emptyMap()
) {
    // Match existing HeroScreen exactly; do not create permanent stats from battle progress.
    val str get() = 10 + strength.coerceAtLeast(0) / 5
    val end get() = 10 + endurance.coerceAtLeast(0) / 5
    val int get() = 10 + intellect.coerceAtLeast(0) / 5
    val disc get() = 10 + discipline.coerceAtLeast(0) / 5
    val agi get() = (str + end + disc) / 3
    val per get() = (int + disc) / 2
    val luk get() = 10.0 + gear.luck.coerceAtLeast(0.0)
    fun stat(b: Branch) = when(b) {
        Branch.WARRIOR, Branch.BERSERKER -> str
        Branch.MAGE, Branch.SHADOW, Branch.TIME, Branch.ABYSS -> int
        Branch.ASSASSIN -> agi
        Branch.GUARD, Branch.PALADIN -> end
        Branch.HEALER, Branch.SPELLBLADE -> min(int,if(b==Branch.HEALER) end else str)
        Branch.TACTIC, Branch.ALCHEMIST -> per
        Branch.SECRET -> 100
    }
}
internal data class CombatRecords(
    val wins: Int = 0, val bosses: Int = 0, val lowHpElite: Int = 0, val defendedBosses: Int = 0,
    val dodges: Int = 0, val anomalyWins: Int = 0, val worldWins: Int = 0, val misses: Int = 0,
    val hints: Set<Int> = emptySet()
)
internal data class CombatBuild(
    val learned: Map<String,Int> = emptyMap(), val equipped: List<String> = emptyList(),
    val revealed: Set<String> = emptySet(), val branches: Set<Branch> = emptySet()
) {
    private val spent get() = learned.entries.sumOf { (id, lv) ->
        val s = SkillBook.byId[id] ?: return@sumOf 0
        s.cost + (1 until lv.coerceIn(1,5)).sumOf { s.upgradeCost(it) }
    }
    fun points(level: Int) = (3 + (level-1) + 2*(level/5) - spent).coerceAtLeast(0)
    fun visible(s: Skill) = when {
        s.secret -> s.id in revealed
        s.branch.hidden -> s.branch in branches
        else -> true
    }
    fun requirements(s: Skill, hero: HeroSource): String? {
        if (!visible(s)) return "Недоступно"
        val lv = learned[s.id] ?: 0
        if (lv >= 5) return "Максимальний рівень"
        if (lv == 0 && s.previous != null && s.previous !in learned) return "Спершу: ${SkillBook.byId[s.previous]?.name}"
        val need = s.requiredLevel + lv * 2
        if(hero.combatLevel < need) return "Бойовий рівень $need"
        val stat = s.requiredStat + lv
        if(hero.stat(s.branch) < stat) return "Показник гілки $stat"
        if(points(hero.combatLevel) < if(lv==0) s.cost else s.upgradeCost(lv)) return "Недостатньо SP"
        return null
    }
    fun learn(id: String, hero: HeroSource): CombatBuild {
        val s = SkillBook.byId[id] ?: return this
        if(requirements(s,hero)!=null) return this
        val next = copy(learned=learned + (id to ((learned[id] ?: 0)+1)))
        return if(id !in equipped && (learned[id] ?: 0)==0) next.equip(id) else next
    }
    fun equip(id: String): CombatBuild {
        val s = SkillBook.byId[id] ?: return this
        if(id !in learned || !visible(s)) return this
        if(id in equipped) return copy(equipped=equipped-id)
        val cap = when(s.kind) { SkillKind.ACTIVE->4; SkillKind.PASSIVE->2; SkillKind.ULTIMATE->1 }
        return if(equipped.count { SkillBook.byId[it]?.kind==s.kind } >= cap) this else copy(equipped=equipped+id)
    }
    fun discover(hero: HeroSource, r: CombatRecords): CombatBuild {
        val known = revealed.toMutableSet()
        if(r.bosses>=1) known += "warden_mark"
        if(r.worldWins>=1) known += "world_echo"
        if(r.lowHpElite>=3) known += "blood_will"
        if(hero.english>=100 && hero.int>=30) known += "mind"
        if(hero.end>=25 && hero.physical>=60 && r.defendedBosses>=1) known += "unyielding"
        if(r.anomalyWins>=1 && hero.int>=40 && hero.end>=30) known += "abyss"
        if(r.dodges>=50 && hero.agi>=25) known += "shadow_step"
        if(hero.perfect>=100) known += "will"
        val unlocked = branches.toMutableSet()
        fun mastered(b: Branch) = learned.keys.count { SkillBook.byId[it]?.branch==b } >=3
        if(hero.str>=20 && hero.int>=20 && mastered(Branch.WARRIOR) && mastered(Branch.MAGE)) unlocked += Branch.SPELLBLADE
        if(hero.agi>=20 && hero.int>=20 && mastered(Branch.ASSASSIN) && mastered(Branch.MAGE)) unlocked += Branch.SHADOW
        if(hero.end>=25 && hero.int>=20 && mastered(Branch.GUARD) && mastered(Branch.HEALER)) unlocked += Branch.PALADIN
        if(hero.int>=20 && hero.per>=25 && mastered(Branch.HEALER) && mastered(Branch.TACTIC)) unlocked += Branch.ALCHEMIST
        if(hero.str>=30 && hero.end>=25 && "blood_will" in known) unlocked += Branch.BERSERKER
        if(hero.agi>=35 && hero.int>=35 && r.anomalyWins>=1) unlocked += Branch.TIME
        if(hero.rank in listOf("A","S") && "abyss" in known && r.worldWins>=1) unlocked += Branch.ABYSS
        return copy(revealed=known,branches=unlocked)
    }
}

internal data class BattleWorld(
    val next: Long = 0, val weekly: Long = -1, val rifts: List<Rift> = emptyList(),
    val build: CombatBuild = CombatBuild(), val records: CombatRecords = CombatRecords(),
    val battle: Fight? = null, val result: BattleResult? = null,
    val interval: Long = RIFT_INTERVAL,
    val nextInvasion: Long = 0, val invasion: Rift? = null, val materials: Pouch = emptyMap(),
    val bestiary:Map<String,Int> = emptyMap(), val artisan:Artisan=Artisan(),
    val estate:Estate=Estate(),val guild:Guild=Guild(),val district:DistrictState=DistrictState(),
    val will:Will=Will(), val chronicle:Chronicle=Chronicle(),
    val storyTest: Chronicle? = null
) {
    val events: List<Rift> get() = rifts + listOfNotNull(invasion,guild.patrol)
    fun refresh(now: Long, level: Int): BattleWorld {
        val live = rifts.filter { it.ends > now || it.id == battle?.rift?.id }
        val normal = live.toMutableList()
        // Migrate the old 8-hour clock from its last scheduled spawn, without resetting live rifts.
        var n = if(next<=0) now else if(interval!=RIFT_INTERVAL) next-interval.coerceIn(HOUR,7*24*HOUR)+RIFT_INTERVAL else next
        // No endless offline regeneration: only slots from the last 48 hours.
        if(n < now-RIFT_LIFETIME) n += ((now-RIFT_LIFETIME-n)/RIFT_INTERVAL)*RIFT_INTERVAL
        while(n<=now) {
            if(n+RIFT_LIFETIME>now && normal.count { it.type !in listOf(RiftType.WORLD,RiftType.DUNGEON) }<RIFT_CAP) {
                val rng=Random(n xor 0x414C414E4543L)
                val roll=rng.nextDouble()*100
                val type=when { roll<65->RiftType.NORMAL;roll<88->RiftType.ELITE;roll<97->RiftType.RARE;roll<99.5->RiftType.BOSS;else->RiftType.ANOMALY }
                val lv=(level + if(type==RiftType.ELITE || type.boss) 1 else 0).coerceIn(1,100)
                normal += Rift("r$n",type,lv,n,n+RIFT_LIFETIME,rng.nextLong())
            }
            n+=RIFT_INTERVAL
        }
        val week = Math.floorDiv(now + 72*HOUR,WEEK_MS) // Monday 00:00 UTC
        var wk=weekly
        if(week>wk) {
            val start=week*WEEK_MS-72*HOUR
            for(type in listOf(RiftType.WORLD,RiftType.DUNGEON)) {
                normal += Rift("w${week}_${type.name}",type,level.coerceIn(1,100),start,start+WEEK_MS, Random(start+type.ordinal).nextLong())
            }
            wk=week
        }
        return copy(next=n,weekly=wk,rifts=normal,interval=RIFT_INTERVAL).refreshInvasion(now,level)
    }
}
internal data class BattleResult(val won: Boolean, val training: Boolean, val xp: Int=0, val gold: Int=0,
                                 val turns: Int=0, val dealt: Int=0,
                                 val taken: Int=0, val attempts: Int=0, val droppedHint: Int=-1,
                                 val invasion: Boolean=false, val materials: Pouch=emptyMap(),
                                 val shards:Int=0,val artifact:Item?=null,val eventName:String="",val patrol:Boolean=false)
internal data class Reward(val baseXp: Int, val gold: Int, val artifact:Boolean, val hint: Int, val records: CombatRecords)
internal fun rewardFor(f: Fight, old: CombatRecords): Reward {
    require(f.status==FightStatus.WON && f.rift.type!=RiftType.TRAINING && f.rift.type!=RiftType.INVASION)
    val r=f.rift
    val rng=Random(r.seed xor 0x21ACF19L)
    val luck=f.lootLuck.coerceIn(0.0,.5)
    val drop = rng.nextDouble() < (r.type.artifactChance*(1+luck)).coerceAtMost(1.0) || old.misses>=10
    val unused=SkillBook.hints.indices.filter { it !in old.hints }
    val hint=if(unused.isNotEmpty() && (r.type.boss || rng.nextDouble()<.12)) unused[rng.nextInt(unused.size)] else -1
    val rec=old.copy(wins=old.wins+1,bosses=old.bosses+if(r.type.boss) 1 else 0,
        lowHpElite=old.lowHpElite+if(r.type==RiftType.ELITE && f.hero.hp*4<=f.hero.maxHp) 1 else 0,
        defendedBosses=old.defendedBosses+if(r.type.boss && f.defends>=3) 1 else 0,
        dodges=old.dodges+f.dodges, anomalyWins=old.anomalyWins+if(r.type==RiftType.ANOMALY) 1 else 0,
        worldWins=old.worldWins+if(r.type==RiftType.WORLD) 1 else 0,
        misses=if(drop) 0 else old.misses+1, hints=if(hint>=0) old.hints+hint else old.hints)
    val reward=Reward(((20+5*r.level.toDouble().pow(1.2))*r.type.xp).roundToInt(),
        ((20+10*r.level)*r.type.gold*(1+f.goldBonus.coerceIn(0.0,.5))).roundToInt(),drop,hint,rec)
    // Frontier rewards never spend a guaranteed rift drop or reveal a rift secret.
    return if(r.trial==null)reward else reward.copy(baseXp=reward.baseXp/3,gold=reward.gold/3,
        records=rec.copy(hints=old.hints,misses=old.misses),hint=-1,artifact=r.trial.boss)
}

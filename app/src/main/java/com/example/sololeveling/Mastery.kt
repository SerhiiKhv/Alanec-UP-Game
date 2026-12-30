package com.example.sololeveling

import kotlin.math.roundToInt

// An imprint belongs to one target, never to the whole wave.
internal enum class Reaction(val title:String,val a:DamageType,val b:DamageType,val bonus:Int) {
    STEAM("Пара",DamageType.FIRE,DamageType.WATER,25),
    CURRENT("Провідність",DamageType.WATER,DamageType.LIGHTNING,20),
    BLAST("Перевантаження",DamageType.LIGHTNING,DamageType.FIRE,30),
    ECLIPSE("Затемнення",DamageType.LIGHT,DamageType.DARK,30),
    VENOM("Спалах отрути",DamageType.POISON,DamageType.FIRE,25);
    val detail get()=when(this){
        CURRENT -> " · −15% швидкості на 2 ходи"
        STEAM -> " · +5 енергії"
        else -> ""
    }
}
internal fun Fighter.reaction(type:DamageType)=Reaction.values().firstOrNull {
    markTurns>0 && ((mark==it.a && type==it.b) || (mark==it.b && type==it.a))
}
internal fun Fighter.imprint(type:DamageType):Fighter {
    if(!alive || type==DamageType.PHYSICAL || type==DamageType.ARCANE)return this
    return if(reaction(type)!=null) copy(mark=null,markTurns=0) else copy(mark=type,markTurns=3)
}
internal val Fighter.phase:Int get()=when {
    role!=EnemyRole.BOSS -> 0
    hp*100<=maxHp*30 -> 3
    hp*100<=maxHp*65 -> 2
    else -> 1
}
internal val Fighter.phaseName get()=when(phase){
    1 -> "I · Вартовий"
    2 -> "II · Бастіон"
    3 -> "III · Лють"
    else -> ""
}

internal enum class PathForm(val branch:Branch,val title:String,val finalTitle:String,val bonus:String,val color:Int) {
    BLADE(Branch.WARRIOR,"Лицар жару","Володар горна","Фізична атака +6% / +10%",0xffff6145.toInt()),
    STAR(Branch.MAGE,"Зоряний маг","Архімаг сузір’їв","Магічна атака +6% / +10%",0xff6fafff.toInt()),
    VEIL(Branch.ASSASSIN,"Нічний клинок","Примара ночі","Шанс критичного удару +4 / +7 відсоткових пунктів",0xffc476ff.toInt()),
    AEGIS(Branch.GUARD,"Щитоносець","Вартовий світанку","Початковий щит 9% / 15% HP",0xff44f2e8.toInt()),
    LIGHT(Branch.HEALER,"Світоч","Оракул сонця","Регенерація 2% / 3% HP на перші 4 ходи",0xffffd367.toInt()),
    WIND(Branch.TACTIC,"Слідопит","Маршал вітру","Швидкість +5% / +8%",0xff6af3a3.toInt());
    fun ranks(b:CombatBuild)=b.learned.entries.sumOf { (id,n) ->
        if(SkillBook.byId[id]?.branch==branch)n.coerceIn(0,5) else 0
    }
    fun stage(b:CombatBuild,rec:CombatRecords):Int {
        val ranks=ranks(b)
        return when {
            ranks>=5 && rec.wins>=10 && rec.bosses>=1 -> 2
            ranks>=2 && rec.wins>=3 -> 1
            else -> 0
        }
    }
}

internal enum class Formula(val title:String,val icon:String,val cost:Int,val fang:Int,val plate:Int,val essence:Int,
                           val effect:String="",val type:DamageType?=null) {
    RAGE("Еліксир люті","w4",35,2,0,1,"+8% до атаки та магії"),
    BARK("Кам’яна шкіра","g1",30,0,2,1,"Початковий щит на 15% HP"),
    SPARK("Іскра волі","m1",40,1,0,2,"+30 енергії на початку бою"),
    FLAME("Руна жару","m2",90,3,1,1,type=DamageType.FIRE),
    TIDE("Руна припливу","m5",90,1,1,3,type=DamageType.WATER),
    BOLT("Руна грому","m1",90,1,3,1,type=DamageType.LIGHTNING),
    SUN("Руна світанку","h5",120,1,3,3,type=DamageType.LIGHT),
    NIGHT("Руна сутінків","s1",120,3,1,3,type=DamageType.DARK),
    TOXIN("Руна отрути","x6",100,3,2,1,type=DamageType.POISON);
    val ingredients get()=mapOf(MaterialDrop.FANG.name to fang,MaterialDrop.PLATE.name to plate,MaterialDrop.ESSENCE.name to essence).filterValues { it>0 }
    val rune get()=type!=null
}

internal data class Artisan(val stock:Map<String,Int> = emptyMap(),val prepared:Formula?=null,
                            val sockets:List<Formula> = emptyList(),val form:PathForm?=null) {
    fun count(f:Formula)=stock[f.name] ?: 0
    fun toggle(f:Formula):Artisan {
        if(count(f)<=0)return this
        return when {
            !f.rune -> copy(prepared=if(prepared==f)null else f)
            f in sockets -> copy(sockets=sockets-f)
            sockets.size<2 -> copy(sockets=sockets+f)
            else -> this
        }
    }
    fun loadout(type:RiftType,armed:Boolean,b:CombatBuild,r:CombatRecords):Loadout {
        val potion=prepared?.takeIf { !it.rune && count(it)>0 && type!=RiftType.TRAINING }
        val tier=form?.stage(b,r) ?: 0
        return Loadout(if(armed)sockets.mapNotNull { it.type } else emptyList(),potion,form?.takeIf { tier>0 },tier)
    }
    fun consume(potion:Formula?):Artisan {
        if(potion==null || potion!=prepared || count(potion)==0)return this
        return copy(prepared=null,stock=stock+(potion.name to count(potion)-1))
    }
}
internal fun BattleWorld.make(g:GearData,f:Formula):Pair<GearData,BattleWorld>? {
    if(battle!=null || g.gold<f.cost || f.ingredients.any { (k,n)->materials.getOrDefault(k,0)<n })return null
    val n=artisan.count(f)
    if(n>=if(f.rune)1 else 20)return null
    val bag=materials.mapValues { (k,v)->v-f.ingredients.getOrDefault(k,0) }.filterValues{it>0}
    return g.copy(gold=g.gold-f.cost) to copy(materials=bag,artisan=artisan.copy(stock=artisan.stock+(f.name to n+1)))
}

internal data class Loadout(val runes:List<DamageType> = emptyList(),val potion:Formula?=null,val form:PathForm?=null,val tier:Int=0,
                            val pet:Familiar?=null,val petRank:Int=0,
                            // null denotes a fight started before appearance snapshots existed.
                            val outfit:List<Item>?=null,val cosmetic:SetLook?=null,val showHelm:Boolean=false) {
    val title get()=if(tier==2)form?.finalTitle else form?.title
    fun apply(u:Fighter):Fighter {
        val high=tier==2
        val boost=if(high)1.10 else 1.06
        val v=when(form){
            PathForm.BLADE -> u.copy(atk=u.atk*boost)
            PathForm.STAR -> u.copy(magic=u.magic*boost)
            PathForm.VEIL -> u.copy(crit=(u.crit+if(high).07 else .04).coerceAtMost(.70))
            PathForm.AEGIS -> u.copy(shield=(u.maxHp*(if(high).15 else .09)).roundToInt())
            PathForm.LIGHT -> u.copy(statuses=u.statuses+Status(Effect.REGEN,if(high).03 else .02,4))
            PathForm.WIND -> u.copy(speed=u.speed*(if(high)1.08 else 1.05))
            null -> u
        }
        return when(potion) {
            Formula.RAGE -> v.copy(atk=v.atk*1.08,magic=v.magic*1.08)
            Formula.BARK -> v.copy(shield=v.shield+(v.maxHp*.15).roundToInt())
            else -> v
        }
    }
}
internal val Fight.basicType get()=kit.runes.firstOrNull() ?: DamageType.PHYSICAL
internal fun Fight.rotateRunes()=if(kit.runes.size<2)this else copy(kit=kit.copy(runes=kit.runes.reversed()))

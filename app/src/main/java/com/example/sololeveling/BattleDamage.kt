package com.example.sololeveling

internal enum class DamageType(val label:String) {
    PHYSICAL("Фізична"), FIRE("Вогонь"), WATER("Вода й лід"), LIGHTNING("Блискавка"),
    LIGHT("Світло"), DARK("Темрява"), ARCANE("Аркана"), POISON("Отрута")
}

// Positive percentages mitigate damage. Status application is a separate roll.
internal fun Fighter.damageResist(type:DamageType):Int = when(role) {
    EnemyRole.HERO -> 0
    EnemyRole.FROST -> when(type) { DamageType.WATER -> 45; DamageType.FIRE -> -30;else -> 0 }
    EnemyRole.EMBER -> when(type) { DamageType.FIRE -> 45; DamageType.WATER -> -30;else -> 0 }
    EnemyRole.GRUNT -> when(type) {
        DamageType.DARK -> 20
        DamageType.LIGHT -> -15
        else -> 0
    }
    EnemyRole.TANK -> when(type) {
        DamageType.PHYSICAL -> 10
        DamageType.FIRE,DamageType.POISON -> 25
        DamageType.WATER -> -20
        DamageType.ARCANE -> -10
        else -> 0
    }
    EnemyRole.ASSASSIN -> when(type) {
        DamageType.PHYSICAL,DamageType.DARK -> 15
        DamageType.LIGHT,DamageType.LIGHTNING -> -20
        else -> 0
    }
    EnemyRole.MAGE -> when(type) {
        DamageType.WATER -> 25
        DamageType.ARCANE -> 20
        DamageType.FIRE -> -15
        DamageType.POISON -> -10
        else -> 0
    }
    EnemyRole.HEALER -> when(type) {
        DamageType.LIGHT -> 30
        DamageType.POISON -> 10
        DamageType.DARK -> -20
        else -> 0
    }
    EnemyRole.BERSERK -> when(type) {
        DamageType.FIRE -> 30
        DamageType.LIGHTNING -> 10
        DamageType.WATER,DamageType.POISON -> -15
        else -> 0
    }
    EnemyRole.BOSS -> when(type) {
        DamageType.FIRE,DamageType.DARK,DamageType.POISON -> 15
        DamageType.WATER,DamageType.LIGHT -> 10
        DamageType.LIGHTNING -> -10
        else -> 0
    }
}

// The element is independent of the skill's ATK/MAG scaling.
internal val Skill.damageType:DamageType get()=when(id) {
    "m1" -> DamageType.LIGHTNING
    "m2","m4" -> DamageType.FIRE
    "m5","m6","m7","m8" -> DamageType.WATER
    "l3","l4","h5","h6","h8","w12" -> DamageType.LIGHT
    "s1","s3","s4","y1","y3","y4","abyss","shadow_step","x4" -> DamageType.DARK
    "x6","k2" -> DamageType.POISON
    else -> if(magical) DamageType.ARCANE else DamageType.PHYSICAL
}

internal val Effect.tickType:DamageType? get()=when(this) {
    Effect.BURN -> DamageType.FIRE
    Effect.BLEED -> DamageType.PHYSICAL
    Effect.POISON -> DamageType.POISON
    else -> null
}

internal fun Fight.tickDamage(u:Fighter,effects:List<Status> = u.statuses):Int {
    val fraction=effects.sumOf { status ->
        val type=status.effect.tickType
        if(type==null) 0.0 else CombatMath.typed(status.power,u.damageResist(type))
    }
    val scale=when {
        u.role==EnemyRole.BOSS -> .33
        u.role!=EnemyRole.HERO && rift.type==RiftType.ELITE -> .65
        else -> 1.0
    }
    return CombatMath.tick(u.maxHp,fraction,scale)
}

internal fun Fight.hitPower(a:Fighter,b:Fighter,mult:Double,magic:Boolean,type:DamageType):Double {
    val low=if(a.id=="hero" && a.hp*4<=a.maxHp) passive(Passive.LOW_HP) else 0.0
    val weak=if(b.charging && b.weakPoint==type)1.30 else 1.0
    val ice=if(b.has(Effect.FREEZE) && type==DamageType.FIRE)1.25 else 1.0
    val armor=(if(magic)b.resist else b.defense)*(1-b.effect(Effect.BREACH))
    return CombatMath.power(if(magic)a.magic else a.atk,mult*weak*ice*worldFactor(a,b,magic)*(1+(b.reaction(type)?.bonus ?: 0)/100.0),armor,
        a.effect(Effect.POWER)+low,a.effect(Effect.WEAK),b.effect(Effect.VULNERABLE),b.effect(Effect.GUARD),
        b.damageResist(type))
}

internal const val AWAKENING_MULTIPLIER=2.6
internal fun Fight.damageRange(foe:Fighter,skill:Skill?,critical:Boolean=false,base:Double=1.0):IntRange {
    val mult=skill?.let { it.damage(skills.getValue(it.id)) } ?: if(base==1.0)foe.basicMultiplier() else base
    val power=hitPower(hero,foe,mult,skill?.magical==true,skill?.damageType ?: basicType)
    val crit=if(critical)hero.critDamage else 1.0
    return CombatMath.hit(power,crit,0.0)..CombatMath.hit(power,crit,Math.nextDown(1.0))
}
internal fun IntRange.damageText()=if(first==last) first.toString() else "$first–$last"

internal fun Fight.skillText(skill:Skill?,target:String):String {
    val lv=skill?.let { skills.getValue(it.id) } ?: 1
    val extra=skill?.description(lv,inBattle=true).orEmpty()
    if(skill!=null && skill.multiplier<=0) return extra
    val type=skill?.damageType ?: basicType
    val dot=skill?.effect?.takeIf { it.tickType!=null }
    val victims=foes.filter { it.alive && (skill?.all==true || it.id==target) }
    return buildList {
        add(type.label + if(skill?.all==true)" · усі цілі" else "")
        for(u in victims) {
            val normal=damageRange(u,skill,base=AWAKENING_MULTIPLIER).damageText()
            val crit=damageRange(u,skill,true,AWAKENING_MULTIPLIER).damageText()
            add("${fighterLabel(u)} · $normal" + if(hero.crit>0)" · крит $crit" else "")
            u.reaction(type)?.let { add("Реакція · ${it.title}${it.detail}") }
            if(u.charging && u.weakPoint==type)add("Влучання у слабке місце зірве підготовку")
            if(u.shield>0) add("Щит поглине до ${u.shield} од.")
            if(dot!=null) {
                val tick=tickDamage(u,listOf(Status(dot,skill.power(lv),skill.duration)))
                add("${dot.label} при накладенні · $tick за хід × ${skill.duration}")
            }
        }
        if(extra.isNotBlank()) add(extra)
    }.joinToString("\n")
}

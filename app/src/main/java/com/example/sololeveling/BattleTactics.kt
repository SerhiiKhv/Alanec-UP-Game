package com.example.sololeveling

import kotlin.math.roundToInt

// Only paid, regular hero turns advance a cast. Ultimates, animation frames and forced skips do not.
internal const val BREAK_COST=15
internal const val BREAK_ACTION="sunder"
internal const val BREAK_COOLDOWN=3
internal val Effect.disrupts get()=this==Effect.STUN || this==Effect.FREEZE || this==Effect.SILENCE
internal val Fighter.charging get()=alive && charge>=0
internal val Fighter.immobile get()=has(Effect.STUN) || has(Effect.FREEZE)
internal val Fighter.finishable get()=alive && shield==0 && hp*100L<=maxHp*15L
internal val Fighter.weakPoint:DamageType? get()=when {
    role==EnemyRole.MAGE -> DamageType.FIRE
    role!=EnemyRole.BOSS -> null
    phase==3 -> DamageType.LIGHT
    phase==2 -> DamageType.WATER
    else -> DamageType.LIGHTNING
}
internal val Fighter.castTitle get()=if(role==EnemyRole.MAGE)"Вогняний вибух" else "Потужний удар!"
internal val Fighter.castMagic get()=role==EnemyRole.MAGE
internal val Fighter.castFactor get()=when {castMagic->1.8;phase==3->2.5;else->2.15}
internal val Fighter.castType get()=if(castMagic)DamageType.FIRE else DamageType.PHYSICAL
internal val Fighter.responseTurns get()=if(castMagic)1 else 2
internal val Fighter.castShield get()=maxOf(shield,1,(maxHp*(if(castMagic).09 else .045)).roundToInt())
internal val Fighter.canPrepare get()=(role==EnemyRole.BOSS || role==EnemyRole.MAGE) && !charging &&
    turns>=maxOf(nextCast,if(castMagic)2 else 0) &&
    !immobile && !has(Effect.SILENCE)
internal fun Fighter.stopCast()=copy(charge=-1,gauge=0.0,nextCast=turns+if(castMagic)2 else 1)
internal fun Fighter.releaseCast()=copy(charge=-1,nextCast=turns+when {castMagic->3;phase==3->1;else->2})
internal fun Fighter.afterResponse()=if(charge>0)copy(charge=charge-1) else this
internal fun Fighter.breach():Fighter {
    if(!alive || role==EnemyRole.HERO)return this
    return copy(statuses=statuses.filterNot { it.effect==Effect.BREACH }+Status(Effect.BREACH,.40,2))
}

internal val Fight.urgent get()=foes.filter { it.charging }.minByOrNull { it.charge }
internal fun Fight.castRange(enemy:Fighter,guard:Boolean=false,critical:Boolean=false):IntRange {
    val target=if(guard)hero.copy(statuses=hero.statuses.filterNot { it.effect==Effect.GUARD }+Status(Effect.GUARD,.5,1)) else hero
    val power=hitPower(enemy,target,enemy.castFactor,enemy.castMagic,enemy.castType)
    val factor=if(critical)enemy.critDamage else 1.0
    return CombatMath.hit(power,factor,0.0)..CombatMath.hit(power,factor,Math.nextDown(1.0))
}
internal fun Fight.breakWait()=((cooldowns[BREAK_ACTION] ?: 0)-heroTurns).coerceAtLeast(0)
internal fun Fight.breakReason(u:Fighter):String?=when{
    !heroTurn -> "Очікуй свого ходу"
    !u.alive || u.shield<=0 -> "Ціль без щита"
    breakWait()>0 -> "Перезарядка · ${breakWait()} ход."
    hero.mp<BREAK_COST -> "Недостатньо MP"
    else -> null
}
// Extra damage is limited to the shield, so a nearly broken shield cannot amplify a hit against HP.
internal fun sunderDamage(base:Int,shield:Int)=base+minOf(base,shield)
internal fun Fight.sunderRange(u:Fighter):IntRange {
    val power=hitPower(hero,u,1.15,false,DamageType.PHYSICAL)
    fun roll(q:Double)=sunderDamage(CombatMath.hit(power,1.0,q),u.shield)
    return roll(0.0)..roll(Math.nextDown(1.0))
}
internal fun Fighter.basicMultiplier()=if(finishable)1.45 else 1.0

// Ephemeral visual cues are computed in the same roll as the preview, never replayed into a save.
internal data class Strike(val critical:Boolean,val weak:Boolean,val shattered:Boolean)

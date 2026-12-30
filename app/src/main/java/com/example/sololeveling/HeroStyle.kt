package com.example.sololeveling

/** Presentation only. Real attacks, weapon runes and skill costs come from the unchanged loadout. */
internal data class HeroStyle(val helmet:Boolean=false,val effects:Boolean=true,val mastery:Int=0,
                             val aura:Int=0,val runes:List<DamageType> = emptyList()){
    fun marks(look:SetLook):HeroMarks {
        val point=look.weaponPoint()
        return HeroMarks(if(helmet)R.drawable.hero_sallet else 0,mastery,aura,
            runes.getOrNull(0)?.tint ?: 0,runes.getOrNull(1)?.tint ?: 0,effects,point.dx,point.v)
    }
    val title get()=listOf("Мандрівник","Учень","Знавець","Майстер")[mastery]
}

internal fun CombatBuild.style(kit:Loadout,effects:Boolean):HeroStyle {
    val mastery=when(learned.values.maxOrNull() ?: 0){
        5->3
        3,4->2
        1,2->1
        else->0
    }
    return HeroStyle(kit.showHelm,effects,maxOf(mastery,kit.tier),kit.form?.color ?: 0,kit.runes)
}

internal fun BattleWorld.heroStyle(items:List<Item>,armory:Armory):HeroStyle{
    val armed=items.any { it.eq && it.slot==0 && !it.broken }
    val kit=artisan.loadout(RiftType.TRAINING,armed,build,records).copy(showHelm=armory.showHelm)
    return build.style(kit,armory.effects)
}

internal val Game.style get()=battleWorld.heroStyle(gear.items,armory)

// Registered against a 192-unit tall standing figure. Offset from the feet's vertical axis and top.
internal class WeaponPoint(x:Int,y:Int){
    val dx=x/192f
    val v=y/192f
}

internal fun SetLook.weaponPoint()=when(this){
    SetLook.PLAIN->WeaponPoint(-29,105)
    SetLook.NOVICE->WeaponPoint(18,83)
    SetLook.HUNTER->WeaponPoint(23,98)
    SetLook.WARDEN->WeaponPoint(24,94)
    SetLook.NOCTURNE->WeaponPoint(25,96)
    SetLook.MONARCH->WeaponPoint(24,95)
    SetLook.WARRIOR->WeaponPoint(17,87)
    SetLook.MAGE->WeaponPoint(23,21)
    SetLook.ASSASSIN->WeaponPoint(23,99)
    SetLook.GUARD->WeaponPoint(-20,144)
    SetLook.HEALER->WeaponPoint(22,23)
    SetLook.TACTIC->WeaponPoint(8,143)
    SetLook.SPELLBLADE->WeaponPoint(19,84)
    SetLook.SHADOW->WeaponPoint(21,24)
    SetLook.PALADIN->WeaponPoint(29,69)
    SetLook.ALCHEMIST->WeaponPoint(19,57)
    SetLook.BERSERKER->WeaponPoint(23,164)
    SetLook.TIME->WeaponPoint(21,24)
    SetLook.ABYSS->WeaponPoint(21,82)
    SetLook.VOYAGER->WeaponPoint(21,84)
    SetLook.TIMBER->WeaponPoint(21,49)
    SetLook.LANCE->WeaponPoint(17,20)
    SetLook.DUNE->WeaponPoint(23,94)
    SetLook.DUELIST->WeaponPoint(20,91)
    SetLook.FORGE->WeaponPoint(19,173)
    SetLook.SAGE->WeaponPoint(22,24)
    SetLook.FROSTWAND->WeaponPoint(22,22)
    SetLook.VIPER->WeaponPoint(24,102)
    SetLook.SCRIBE->WeaponPoint(15,48)
}

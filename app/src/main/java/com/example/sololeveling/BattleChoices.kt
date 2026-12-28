package com.example.sololeveling

/** A card can be inspected even when the engine would refuse its action. */
internal data class BattleChoice(
    val key:String, val name:String, val icon:Int, val cost:String,
    val details:String, val blocked:String?
)

internal fun Fight.battleChoices(items:Boolean, target:String):List<BattleChoice> = buildList {
    val waiting = "Очікуйте свого ходу"
    if(items) {
        val extras=listOfNotNull(
            kit.pet?.let { it.title+" · "+it.benefit(kit.petRank) },
            kit.title, kit.potion?.let { it.title+" · "+it.effect },
            if(kit.runes.isNotEmpty())"Черга рун · "+kit.runes.joinToString(" → "){it.short} else null
        ).joinToString("\n").let { if(it.isEmpty()) "" else "\n"+it }
        add(BattleChoice("potion","Зілля HP",R.drawable.skill_k1,"× $potions",
            "Відновлює 35% максимального здоров’я"+extras,when {
                potions<=0 -> "Зілля закінчилося"
                hero.hp>=hero.maxHp -> "Здоров’я повне"
                !heroTurn -> waiting
                else -> null
            }))
        add(BattleChoice("mana","Зілля MP",R.drawable.skill_m9,"× $manaPotions",
            "Відновлює 40% максимальної мани"+extras,when {
                manaPotions<=0 -> "Зілля закінчилося"
                hero.mp>=hero.maxMp -> "Мана повна"
                !heroTurn -> waiting
                else -> null
            }))
        return@buildList
    }
    val foe=foes.firstOrNull { it.id==target && it.alive }
    if(foe!=null && foe.shield>0) {
        add(BattleChoice(BREAK_ACTION,"Пробиття щита",R.drawable.skill_w2,"$BREAK_COST MP",
            "${fighterLabel(foe)} · ${sunderRange(foe).damageText()} шкоди · щит ${foe.shield}\nБез промаху. Подвійна шкода по щиту. Злам зриває підготовку. КД $BREAK_COOLDOWN.",
            breakReason(foe)))
    }
    for(s in activeSkills) {
        val level=skills.getValue(s.id)
        val reason=when {
            remaining(s)>0 -> "Перезарядка · ${remaining(s)} х."
            hero.has(Effect.SILENCE) -> "Мовчання"
            hero.mp<s.mp(level) -> "Недостатньо MP"
            !canSkill(s) -> waiting
            else -> null
        }
        add(BattleChoice(s.id,s.name,skillIconResource(s.id),"${s.mp(level)} MP",skillText(s,target),reason))
    }
    val ult=ultimate
    val tip=if(isEmpty())"Активні навички можна спорядити поза боєм.\n" else ""
    add(BattleChoice("ultimate",ult?.name ?: "Пробудження",skillIconResource(ult?.id ?: "awakening"),
        "$energy / 100",tip+skillText(ult,target),when {
            energy<100 -> "Бракує енергії"
            hero.has(Effect.SILENCE) -> "Мовчання"
            !canUltimate() -> "Поки недоступно"
            else -> null
        }))
}

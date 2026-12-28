package com.example.sololeveling


/** One engine roll. Render the transition from before, persist after on acceptance. */
internal data class ArenaCommand(val before: Fight,val after: Fight,val action: String,val target: String,val cue: BattleArenaView.Cue) {
    val sequence get() = before.sequence
    fun resultFor(current: Fight?): Fight? = after.takeIf { current === before }
}
internal fun fighterLabel(u:Fighter): String = if(u.id=="hero") "Герой" else "${u.role.label} ${(u.id.substringAfterLast("_").toIntOrNull() ?: 0)+1}"
internal fun arenaActors(f: Fight, look:SetLook=f.kit.cosmetic ?: f.kit.outfit.orEmpty().activeLook()): List<BattleArenaView.Actor> =
    f.units.map { u ->
        val status = when {
            u.has(Effect.FREEZE) -> "FREEZE"
            u.has(Effect.STUN) -> "STUN"
            u.has(Effect.SILENCE) -> "SILENCE"
            u.has(Effect.BREACH) -> "BREACH"
            u.has(Effect.BLEED) -> "BLEED"
            u.has(Effect.BURN) -> "BURN"
            u.has(Effect.POISON) -> "POISON"
            u.has(Effect.REGEN) -> "REGEN"
            else -> ""
        }
        BattleArenaView.Actor(u.id,u.role.name,fighterLabel(u),u.hp,u.maxHp,u.shield,u.mp,u.maxMp,status).apply {
            if(u.charging){warning=u.charge;weakTint=u.weakPoint?.tint ?: 0}
            if(u.phase>=2)radiance=if(u.phase==3)0xffff4228.toInt() else 0xff70b9ff.toInt()
            if(u.id=="hero")artwork=look.role
            if(u.id=="hero")f.kit.form?.let { form ->
                aura=form.color
                if(f.kit.tier==2)radiance=0xffffd672.toInt()
            }
        }
    }

internal fun arenaArt(type:RiftType): Int = when(type) {
    RiftType.BOSS,RiftType.WORLD,RiftType.ELITE,RiftType.ANOMALY -> R.drawable.rift_crypt
    else -> R.drawable.rift_forest
}
// Keep the original portal art on the rift cards. Combat needs clear ground for the formation.
internal fun battleStage(type: RiftType, wave: Int): Int = when(type) {
    RiftType.ELITE, RiftType.ANOMALY -> R.drawable.arena_vault
    RiftType.BOSS, RiftType.WORLD -> R.drawable.arena_throne
    RiftType.RARE -> R.drawable.arena_stars
    RiftType.DUNGEON -> if (wave == 1) R.drawable.arena_stars else R.drawable.arena_vault
    RiftType.NORMAL, RiftType.TRAINING, RiftType.INVASION -> R.drawable.arena_grove
}
internal fun stageTint(type: RiftType, wave: Int): Int = when(battleStage(type,wave)) {
    R.drawable.arena_throne -> 0xffffb562.toInt()
    R.drawable.arena_vault -> 0xffff7838.toInt()
    R.drawable.arena_stars -> 0xff7ee5ff.toInt()
    else -> 0xffd09cff.toInt()
}

internal fun riftPlace(t:RiftType): String = when(t) {
    RiftType.NORMAL -> "Ліс забутих душ"
    RiftType.ELITE -> "Проклята крипта"
    RiftType.RARE -> "Святилище зірок"
    RiftType.BOSS -> "Тронний зал безодні"
    RiftType.ANOMALY -> "Ворота порожнечі"
    RiftType.WORLD -> "Цитадель вартового"
    RiftType.DUNGEON -> "Загублене святилище"
    RiftType.TRAINING -> "Арена мисливця"
    RiftType.INVASION -> "Нашестя монстрів"
}
internal fun commandFor(f: Fight,action: String,target: String,look:SetLook=f.kit.cosmetic ?: f.kit.outfit.orEmpty().activeLook()): ArenaCommand? {
    val fromEnemy=action=="enemy"
    val hits=mutableMapOf<String,Strike>()
    val after=if(fromEnemy) BattleEngine.enemy(f,hits) else BattleEngine.action(f,action,target,hits)
    if(after==f)return null
    val source=if(fromEnemy) f.current else "hero"
    val actor=f.units.firstOrNull { it.id==source } ?: return null
    val skill=if(action=="ultimate") f.ultimate else SkillBook.byId[action]
    val enemyIntent=if(fromEnemy) BattleEngine.intent(actor,f) else ""
    val kind=when {
        fromEnemy && enemyIntent=="Підготовка" -> "PREPARE"
        fromEnemy && enemyIntent=="Лікування" -> "SUPPORT"
        fromEnemy && enemyIntent=="Щит" -> "GUARD"
        fromEnemy && enemyIntent in listOf("Магічна атака","Крижана голка","Вогняний вибух") -> "MAGIC"
        fromEnemy -> "MELEE"
        action=="attack" && look.ranged -> "MAGIC"
        action=="defend" -> "GUARD"
        action=="potion" || action=="mana" -> "SUPPORT"
        skill!=null && skill.multiplier<=0 && (skill.heal>0 || skill.shield>0 || skill.effect in listOf(Effect.POWER,Effect.REGEN,Effect.HASTE,Effect.GUARD)) -> "SUPPORT"
        action=="ultimate" -> "ULTIMATE"
        skill?.magical==true || (skill?.all==true) || (skill!=null && skill.multiplier<=0) -> "MAGIC"
        else -> "MELEE"
    }
    val hp=mutableMapOf<String,Int>()
    val shields=mutableMapOf<String,Int>()
    val mp=mutableMapOf<String,Int>()
    f.units.forEach { u ->
        val n=after.units.firstOrNull { it.id==u.id }
        // On moving to a new dungeon wave the previous enemies have died.
        hp[u.id]=n?.hp ?: if(u.id!="hero" && after.wave!=f.wave) 0 else u.hp
        shields[u.id]=n?.shield ?: 0
        mp[u.id]=n?.mp ?: u.mp
    }
    val targets: List<String> = when {
        fromEnemy && kind=="SUPPORT" -> f.foes.filter{ (hp[it.id] ?: it.hp)>it.hp }.map{it.id}.ifEmpty{listOf(source)}
        fromEnemy && (kind=="GUARD" || kind=="PREPARE") -> listOf(source)
        fromEnemy -> listOf("hero")
        kind=="GUARD" || kind=="SUPPORT" -> listOf("hero")
        skill?.all==true -> f.foes.filter { it.alive }.map { it.id }
        else -> listOf(f.foes.firstOrNull { it.id==target && it.alive }?.id ?: f.foes.firstOrNull { it.alive }?.id ?: source)
    }
    val finisher=action=="attack" && f.foes.any { it.id in targets && it.finishable }
    val title=if(fromEnemy) enemyIntent else when(action){
        BREAK_ACTION -> "Пробиття щита"
        "attack" -> if(finisher)"Завершальний удар" else when(f.kit.form){
            PathForm.WIND -> "Постріл"
            PathForm.LIGHT,PathForm.STAR -> "Імпульс"
            else -> "Удар клинком"
        }
        "defend" -> "Захист"
        "potion" -> "Зілля здоров'я"
        "mana" -> "Зілля мани"
        "ultimate" -> f.ultimate?.name ?: "Пробудження"
        else -> skill?.name ?: "Здібність"
    }
    val element=skill?.damageType ?: f.basicType
    val reaction=if(!fromEnemy && (action=="attack" || action=="ultimate" || skill!=null) && (skill==null || skill.multiplier>0))
        f.foes.firstOrNull { it.id in targets && it.reaction(element)!=null && (hp[it.id]!!<it.hp || shields[it.id]!!<it.shield) }?.reaction(element) else null
    val finishing=finisher && hits.isNotEmpty()
    val length=if(finishing)1280L else when(kind) { "ULTIMATE"->1450L; "MAGIC"->1200L; "MELEE"->1080L; else->900L }
    val tint = when {
        finishing -> 0xffffc763.toInt()
        action==BREAK_ACTION -> 0xff88eaff.toInt()
        enemyIntent=="Вогняний вибух" -> 0xffff632a.toInt()
        enemyIntent=="Крижана голка" -> 0xff66e3ff.toInt()
        enemyIntent=="Палаюча сокира" -> 0xffff6024.toInt()
        (action=="attack" || skill!=null) && element!=DamageType.PHYSICAL && element!=DamageType.ARCANE -> element.tint
        action == "mana" -> 0xff68bfff.toInt()
        kind == "SUPPORT" -> 0xff69ffc1.toInt()
        kind == "GUARD" -> 0xff85d5ff.toInt()
        kind == "PREPARE" -> 0xffff6c32.toInt()
        skill?.effect == Effect.BURN -> 0xffff882d.toInt()
        skill?.effect == Effect.POISON -> 0xffa7eb51.toInt()
        skill?.effect == Effect.BLEED -> 0xffff5167.toInt()
        skill?.effect == Effect.SLOW -> 0xff68deff.toInt()
        skill != null -> branchColor(skill.branch)
        !fromEnemy && f.kit.form!=null -> f.kit.form.color
        else -> ArenaMotion.tint(actor.role.name)
    }
    val cue=BattleArenaView.Cue(f.sequence.toLong()*2+(if(fromEnemy) 1L else 0L),source,kind,reaction?.title ?: title,targets,hp,shields,mp,length,tint)
    if(kind in listOf("MELEE","MAGIC","ULTIMATE") &&
        (fromEnemy || action=="attack" || skill==null || skill.multiplier>0)) {
        cue.evaded.addAll(targets.filterNot { it in hits })
    }
    cue.afterEnergy=after.energy
    cue.finisher=finishing
    cue.heavy=fromEnemy && actor.charge==0 && hits.isNotEmpty()
    for((id,hit) in hits) {
        if(hit.critical)cue.crits.add(id)
        if(hit.weak)cue.weak.add(id)
        if(hit.shattered)cue.thawed.add(id)
    }
    for(u in f.foes){
        val n=after.foes.firstOrNull { it.id==u.id && it.alive } ?: continue
        if(u.shield>0 && n.has(Effect.BREACH) && n.shield<u.shield)cue.broken.add(u.id)
        if(!fromEnemy && u.charging && !n.charging)cue.interrupted.add(u.id)
    }
    return ArenaCommand(f,after,action,target,cue)
}

private fun branchColor(b:Branch): Int = when(b){
    Branch.WARRIOR -> 0xffed8278.toInt()
    Branch.MAGE -> 0xffbc8cff.toInt()
    Branch.ASSASSIN -> 0xff78c8ff.toInt()
    Branch.GUARD -> 0xff80d7b4.toInt()
    Branch.HEALER -> 0xffeed184.toInt()
    Branch.TACTIC -> 0xffec92d9.toInt()
    Branch.SPELLBLADE -> 0xff79c8ed.toInt()
    Branch.SHADOW -> 0xff9d79e8.toInt()
    Branch.PALADIN -> 0xfff4e2a1.toInt()
    Branch.ALCHEMIST -> 0xff9ee5c3.toInt()
    Branch.BERSERKER -> 0xfff07878.toInt()
    Branch.TIME -> 0xffa3d8f5.toInt()
    Branch.ABYSS -> 0xffdc6bc7.toInt()
    Branch.SECRET -> 0xfff6ce8c.toInt()
}
internal data class TreeNode(val skill:Skill, val level:Int, val ready:Boolean, val equipped:Boolean) {
    val id get()=skill.id
    val parent get()=skill.previous.orEmpty()
}
internal data class TreeGroup(val branch:Branch,val color:Int,val nodes:List<TreeNode>) {
    // Parent links are the same ones that govern learning, independent of skill order and tiers.
    val paths=nodes.filter { it.parent.isEmpty() }.map { root ->
        generateSequence(root) { prev -> nodes.firstOrNull { it.parent==prev.id } }.toList()
    }
}
internal data class AtlasGraph(val groups:List<TreeGroup>) {
    val nodes=groups.flatMap { it.nodes }
}
internal fun atlasGraph(build:CombatBuild,hero:HeroSource):AtlasGraph {
    val visible=SkillBook.skills.filter { build.visible(it) }.groupBy { it.branch }
    return AtlasGraph(visible.map { (branch,skills) ->
        TreeGroup(branch,branchColor(branch),skills.map { skill ->
            TreeNode(skill,build.learned[skill.id] ?: 0,build.requirements(skill,hero)==null,skill.id in build.equipped)
        })
    })
}

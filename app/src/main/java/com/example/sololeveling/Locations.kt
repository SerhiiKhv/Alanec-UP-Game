package com.example.sololeveling

/** Coordinates are fractions of the uncropped world illustration. Keep the rotation order stable. */
internal enum class Region(val title: String, val shortName: String, val x: Float, val y: Float,
                           val scenery: Int, val description: String, val pack: List<EnemyRole>) {
    WOOD("Ліс місячного цвіту","Ліс",.225f,.402f,R.drawable.atlas_wood,
        "Між корінням старого дерева тремтять вогні. За ними хтось іде.",
        listOf(EnemyRole.GRUNT,EnemyRole.ASSASSIN,EnemyRole.MAGE)),
    CAVE("Кришталева печера","Печера",.784f,.426f,R.drawable.atlas_cave,
        "Сині кристали відлунюють кожен крок під склепінням.",
        listOf(EnemyRole.TANK,EnemyRole.MAGE,EnemyRole.GRUNT)),
    MIRE("Туманні болота","Болота",.224f,.662f,R.drawable.atlas_mire,
        "Старі містки ведуть у туман. Над водою блукають зелені вогні.",
        listOf(EnemyRole.BERSERK,EnemyRole.HEALER,EnemyRole.ASSASSIN)),
    RUINS("Руїни світанку","Руїни",.785f,.598f,R.drawable.atlas_ruins,
        "Золотисте світло заливає колони покинутого святилища.",
        listOf(EnemyRole.TANK,EnemyRole.ASSASSIN,EnemyRole.BERSERK)),
    KEEP("Цитадель вартового","Цитадель",.505f,.215f,R.drawable.arena_throne,
        "У тронній залі зачиненої фортеці досі горять смолоскипи.",
        listOf(EnemyRole.MAGE,EnemyRole.BERSERK,EnemyRole.TANK))
}

internal val Rift.region: Region get() = when (type) {
    RiftType.INVASION -> Region.values()[HuntRules.region(born)]
    RiftType.WORLD -> Region.KEEP
    RiftType.DUNGEON -> Region.RUINS
    else -> Region.values()[Math.floorMod(seed, Region.values().size.toLong()).toInt()]
}

internal enum class MaterialDrop(val title:String, val source:String, val use:String) {
    FANG("Ікло хижака","Привид, Берсерк, Таур","Зброя й рукавиці"),
    PLATE("Пластина панцира","Голем, Тінь","Шолом, броня, штани й взуття"),
    ESSENCE("Магічна есенція","Чаклун, Жрець, Мара","Кільце й амулет");

    companion object {
        fun forSlot(slot:Int): MaterialDrop = when(slot) {
            0,3 -> FANG
            1,2,4,7 -> PLATE
            5,6 -> ESSENCE
            else -> error("Invalid slot")
        }
        fun fromRole(role:EnemyRole): MaterialDrop = when(role) {
            EnemyRole.ASSASSIN, EnemyRole.BERSERK, EnemyRole.EMBER -> FANG
            EnemyRole.TANK, EnemyRole.GRUNT -> PLATE
            EnemyRole.MAGE, EnemyRole.HEALER, EnemyRole.FROST -> ESSENCE
            else -> error("Not an invasion monster")
        }
    }
}

internal typealias Pouch = Map<String,Int>
internal fun Pouch.countOf(mat: MaterialDrop) = getOrDefault(mat.name,0)
internal fun dropsFor(roles: List<EnemyRole>): Pouch =
    roles.groupingBy { MaterialDrop.fromRole(it).name }.eachCount().mapValues { it.value * 2 }

internal fun BattleWorld.refreshInvasion(now:Long, level:Int): BattleWorld {
    // A suspended encounter can be finished once. Never replace its identity mid-fight.
    if (invasion != null && invasion.id == battle?.rift?.id) return this
    if (nextInvasion > now) return if (invasion != null && invasion.ends <= now) copy(invasion=null) else this
    val next = HuntRules.nextWindow(nextInvasion,now)
    val start = next - HuntRules.PERIOD
    val end = start + HuntRules.DURATION
    val current = if (now < end) Rift("i$start",RiftType.INVASION,level.coerceIn(1,100),start,end,start) else null
    return copy(nextInvasion=next,invasion=current)
}

internal fun BattleWorld.finishInvasion(f: Fight, now:Long): BattleWorld {
    val event = invasion ?: return this
    if (event != f.rift || battle?.rift != event || event.type != RiftType.INVASION || f.status == FightStatus.ACTIVE) return this
    val won = f.status == FightStatus.WON
    if (won && (!f.hero.alive || f.foes.map { it.role } != event.region.pack || f.foes.any { it.alive })) return this
    val loot = if (won) dropsFor(f.foes.map { it.role }).mergeLoot(f.omenLoot().materials) else emptyMap()
    val tries = if (won || now >= event.ends) 0 else (event.attempts - 1).coerceAtLeast(0)
    val bag = materials.toMutableMap()
    for ((k,v) in loot) bag[k] = (bag.getOrDefault(k,0).toLong()+v).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    return copy(battle=null,bestiary=bestiary.observe(f),invasion=if (tries>0) event.copy(attempts=tries) else null,materials=bag,
        records=if (won) records.copy(wins=records.wins+1,dodges=records.dodges+f.dodges) else records,
        result=BattleResult(won,false,turns=f.heroTurns,dealt=f.dealt,taken=f.taken,attempts=tries,
            invasion=true,materials=loot,shards=if(won)f.omenLoot().shards else 0,eventName=f.omen?.title.orEmpty()))
}

internal data class ForgeRecipe(val item:Item,val material:MaterialDrop,val quantity:Int,val gold:Int,val upgrade:Boolean,val shards:Int=0) {
    fun available(g: GearData, level: Int, pouch: Pouch) = g.shards>=shards && HuntRules.affordable(
        level,GearInfo.minLevel[item.tier],g.gold,gold,pouch.countOf(material),quantity)
}

internal fun craftRecipe(g:GearData, slot:Int, tier:Int, variant:Int=1): ForgeRecipe {
    require(slot in GearInfo.slotNames.indices && tier in 0..4)
    require(variant in 1..10)
    val item = Item(g.nextId,slot,tier,100,variant=variant)
    return ForgeRecipe(item,MaterialDrop.forSlot(slot),HuntRules.craftCost(tier),GearInfo.price[tier]*3/5,false)
}

internal fun masterRecipe(g:GearData,slot:Int,tier:Int,family:Int,model:Int):ForgeRecipe {
    require(family in 2..14 && model in 0..2)
    val basic=craftRecipe(g,slot,tier)
    return basic.copy(item=basic.item.copy(variant=GearCatalog.variantFor(family,model),quality=105),
        quantity=basic.quantity+2+tier,gold=GearInfo.price[tier]*4/5,shards=2+tier*2)
}

internal fun temperRecipe(item: Item): ForgeRecipe? {
    val cost=upgradeCost(item) ?: return null
    return ForgeRecipe(item,MaterialDrop.forSlot(item.slot),HuntRules.upgradeCost(item.tier,item.upg),cost.first,true)
}

internal fun forge(g: GearData, level: Int, pouch:Pouch, request: ForgeRecipe,allowed:IntArray=intArrayOf()): Pair<GearData,Pouch>? {
    val item = request.item
    if (item.slot !in GearInfo.slotNames.indices || item.tier !in 0..4 || item.upg !in 0..5) return null
    val recipe = if (request.upgrade) {
        val held = g.items.firstOrNull { it.id == item.id } ?: return null
        temperRecipe(held) ?: return null
    } else if(item.family in 2..14) {
        if(item.family !in allowed)return null
        masterRecipe(g,item.slot,item.tier,item.family,GearCatalog.variantNumber(item.variant)-1)
    } else if(item.variant in 1..10) craftRecipe(g,item.slot,item.tier,item.variant) else return null
    if (recipe != request || !recipe.available(g,level,pouch)) return null
    val items = if (recipe.upgrade) g.items.map { if(it.id==item.id) it.copy(upg=it.upg+1) else it }
        else g.items + item
    val updated = g.copy(items=items,gold=g.gold-recipe.gold,shards=g.shards-recipe.shards,nextId=if(recipe.upgrade) g.nextId else g.nextId+1)
    val left = pouch.countOf(recipe.material) - recipe.quantity
    val remaining = if (left==0) pouch - recipe.material.name else pouch + (recipe.material.name to left)
    return updated to remaining
}

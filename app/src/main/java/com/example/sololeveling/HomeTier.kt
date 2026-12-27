package com.example.sololeveling

/** The cost belongs to the destination. Stable keys keep existing backups compatible. */
internal enum class HomeTier(val title:String,val price:Int,val interior:Int,
                            val nicheX:Float,val nicheY:Float,val fireY:Float){
    HUT("Хатина авантюриста",0,R.drawable.home_hut,.399f,.333f,.608f),
    COTTAGE("Дерев’яний дім",350,R.drawable.home_cottage,.382f,.333f,.58f),
    HOUSE("Кам’яний будинок",18_000,R.drawable.home_house,.413f,.329f,.58f),
    MANOR("Родинний маєток",250_000,R.drawable.manor,.388f,.349f,.519f);

    val level get()=ordinal+1
    val next get()=values().getOrNull(ordinal+1)
    companion object {
        fun fromSave(key:String)=values().find{it.name==key} ?: HUT
    }
}

// Recheck the original quote so a second tap cannot purchase the following level.
internal fun BattleWorld.renovate(gear:GearData,expected:HomeTier):Pair<GearData,BattleWorld>? {
    if(estate.home!=expected)return null
    val target=expected.next ?: return null
    if(gear.gold<target.price)return null
    return gear.copy(gold=gear.gold-target.price) to copy(estate=estate.copy(home=target))
}

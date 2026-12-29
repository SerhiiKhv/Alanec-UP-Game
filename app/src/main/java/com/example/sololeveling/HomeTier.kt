package com.example.sololeveling

/** The cost belongs to the destination. Stable keys keep existing backups compatible. */
internal enum class HomeTier(val title:String,val price:Int,val interior:Int,
                            val nicheX:Float,val nicheY:Float,val fireY:Float){
    HUT("Хатина авантюриста",0,R.drawable.plaza_room_0,.5f,.308f,.67f),
    COTTAGE("Дерев’яний дім",350,R.drawable.plaza_room_1,.5f,.267f,.61f),
    HOUSE("Кам’яний будинок",18_000,R.drawable.plaza_room_2,.5f,.295f,.62f),
    MANOR("Родинний маєток",250_000,R.drawable.plaza_room_3,.5f,.33f,.62f);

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

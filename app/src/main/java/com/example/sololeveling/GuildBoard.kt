package com.example.sololeveling

/** Fixed nail positions in guild_hall, independent of rank, earned rewards and tap order. */
internal data class Notice(val contract:Contract,val x:Float,val y:Float,val angle:Float){
    val width get()=.075f
    val height get()=if(x>.2f).13f else .148f
}

private val pins=listOf(
    Notice(Contract.PATROL,.067f,.269f,-4f),
    Notice(Contract.GHOST,.151f,.306f,5f),
    Notice(Contract.RIFTS,.236f,.343f,4f),
    Notice(Contract.ELITE,.061f,.433f,2f),
    Notice(Contract.PURE,.148f,.456f,-4f),
    Notice(Contract.WORLD,.237f,.479f,-3f),
    Notice(Contract.CREST,.063f,.604f,-3f),
    Notice(Contract.WATCH,.143f,.61f,3f),
    Notice(Contract.RESCUE,.22f,.616f,-2f)
)

internal fun Guild.notices()=pins.filter { it.contract.active(week) || due(it.contract)>0 }

internal enum class Seal { REWARD, COMPLETE, LOCKED, OPEN }

internal fun Guild.seal(c:Contract,rank:String)=when {
    due(c)>0 -> Seal.REWARD
    count(c)>=c.goal -> Seal.COMPLETE
    !c.unlocked(rank,rep) -> Seal.LOCKED
    else -> Seal.OPEN
}

internal fun Guild.noticeStatus(c:Contract,rank:String)=when(seal(c,rank)){
    Seal.REWARD->"Забрати нагороду · ${due(c)}"
    Seal.COMPLETE->"Нагороду отримано"
    Seal.LOCKED->if(c.reputation>rep)"Потрібно ${c.reputation} репутації" else "Потрібен ранг ${c.rank}"
    Seal.OPEN->"Виконано ${count(c)} з ${c.goal}"
}

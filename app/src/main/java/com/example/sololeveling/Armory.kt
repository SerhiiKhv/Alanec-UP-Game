package com.example.sololeveling

import java.util.Base64

// A model belongs to the catalogue, an id to a single physical copy in the bag.
internal val Item.modelKey get() = variant*40 + tier*8 + slot
internal val wardrobe = SetLook.values().filterNot { it==SetLook.PLAIN }
internal val modelsByLook by lazy {
    (0..GearCatalog.MAX_VARIANT).flatMap { v ->
        (0..4).flatMap { t -> (0..7).map { Item(0,it,t,100,variant=v) } }
    }.groupBy { requireNotNull(SetLook.of(it)) }
}
internal data class KitSlot(val name:String,val ids:Set<Int>)
internal enum class BagOrder(val label:String) {
    POWER("Рідкість"), NEW("Нові"), SLOT("Тип"), SET("Комплект"), QUALITY("Якість")
}
private val priority=compareByDescending<Item> { it.tier }.thenByDescending { it.upg }
    .thenByDescending { it.quality }.thenBy { it.id }

internal data class Armory(
    val catalog:Set<Int> = emptySet(),
    val locks:Set<Int> = emptySet(),
    val fresh:Set<Int> = emptySet(),
    val kits:Map<Int,KitSlot> = emptyMap(),
    val skin:SetLook? = null,
    val order:BagOrder = BagOrder.POWER,
    val next:Int = 1,
    val showHelm:Boolean=false,
    val effects:Boolean=true
) {
    fun scan(gear:GearData,initial:Boolean=false):Armory {
        val ids=gear.items.map { it.id }.toSet()
        val found=gear.items.map { it.modelKey }
        val incoming=if(initial) emptySet() else ids.filter { it>=next }.toSet()
        return copy(catalog=catalog+found,locks=locks.intersect(ids),fresh=fresh.intersect(ids)+incoming,
            next=gear.nextId)
    }
    fun collected(look:SetLook)=modelsByLook.getValue(look).filter { it.modelKey in catalog }.map { it.slot }.toSet()
    fun complete(look:SetLook)=look!=SetLook.PLAIN && collected(look).size==GearInfo.slotNames.size
    private fun unlockedSkin()=skin?.takeIf { complete(it) }
    fun display(items:List<Item>)=unlockedSkin() ?: items.activeLook()
    fun snapshot(kit:Loadout,items:List<Item>)=kit.copy(outfit=items.worn(),cosmetic=unlockedSkin(),showHelm=showHelm)
    fun reserved(id:Int)=kits.values.any { id in it.ids }
    fun protected(id:Int)=id in locks || reserved(id)
    fun orderOf(items:List<Item>):List<Item> = items.sortedWith(when(order) {
        BagOrder.POWER -> priority
        BagOrder.NEW -> compareByDescending<Item>{it.id in fresh}.thenByDescending{it.id}
        BagOrder.SLOT -> compareBy<Item>{it.slot}.then(priority)
        BagOrder.SET -> compareBy<Item>{SetLook.of(it)?.title}.thenBy{it.slot}.then(priority)
        BagOrder.QUALITY -> compareByDescending<Item>{it.quality}.then(priority)
    })
    fun saveKit(index:Int,name:String,items:List<Item>):Armory {
        val ids=items.worn().map { it.id }.toSet()
        if(index !in 0..4 || ids.isEmpty())return this
        val title=name.trim().take(22).ifBlank { "Набір ${index+1}" }
        return copy(kits=kits+(index to KitSlot(title,ids)))
    }
    fun applyKit(index:Int,gear:GearData,level:Int):Res {
        val ids=kits[index]?.ids ?: return Res(gear,"Набір порожній")
        val target=gear.items.filter { it.id in ids }
        if(target.size!=ids.size || target.distinctBy{it.slot}.size!=ids.size)
            return Res(gear,"Бракує речей. Збережи набір знову.")
        if(target.any { it.broken }) return Res(gear,"Спершу полагодь зламані речі набору")
        val need=target.maxOf { GearInfo.minLevel[it.tier] }
        if(need>level)return Res(gear,"Потрібен рівень $need")
        return Res(gear.copy(items=gear.items.map { it.copy(eq=it.id in ids) }))
    }
    fun bulk(gear:GearData,ids:Set<Int>):Res {
        val selected=gear.items.filter { it.id in ids }
        if(ids.isEmpty() || selected.size!=ids.size || selected.any { it.eq || protected(it.id) })
            return Res(gear,"Склад інвентарю змінився. Перевір вибір.")
        val total=gear.shards.toLong()+selected.sumOf { shardValue(it).toLong() }
        if(total>Int.MAX_VALUE)return Res(gear,"Немає місця для уламків")
        return Res(gear.copy(shards=total.toInt(),items=gear.items.filterNot { it.id in ids }))
    }
    fun encode():String {
        val saved=kits.toSortedMap().entries.joinToString(";") { (i,k) ->
            "$i:"+Base64.getEncoder().encodeToString(k.name.toByteArray())+":"+k.ids.sorted().joinToString(",")
        }
        val base=listOf("1",next.toString(),catalog.sorted().joinToString(","),locks.sorted().joinToString(","),
            fresh.sorted().joinToString(","),saved,skin?.name.orEmpty(),order.name).joinToString("|")
        return if(!showHelm && effects)base else "$base|${if(showHelm)1 else 0}|${if(effects)1 else 0}"
    }
    companion object {
        fun read(text:String?,gear:GearData):Armory {
            if(text==null)return Armory().scan(gear,true)
            val p=text.split('|')
            require((p.size==8 || p.size==10 && p.takeLast(2).all { it=="0" || it=="1" }) && p[0]=="1" && p[1].toInt()==gear.nextId)
            val byId=gear.items.associateBy { it.id }
            fun numbers(s:String):Set<Int> = if(s.isEmpty()) emptySet() else s.split(',').map { it.toInt() }.toSet()
            fun refs(s:String)=numbers(s).also { require(byId.keys.containsAll(it)) }
            val kits=mutableMapOf<Int,KitSlot>()
            for(line in p[5].split(';').filter { it.isNotEmpty() }){
                val parts=line.split(':')
                require(parts.size==3)
                val i=parts[0].toInt()
                val name=String(Base64.getDecoder().decode(parts[1]),Charsets.UTF_8)
                val ids=refs(parts[2])
                require(i in 0..4 && !kits.containsKey(i) && name.length in 1..22 &&
                    ids.isNotEmpty() && ids.map{byId.getValue(it).slot}.distinct().size==ids.size)
                kits[i]=KitSlot(name,ids)
            }
            val state=Armory(numbers(p[2]),refs(p[3]),refs(p[4]),kits,p[6].takeIf { it.isNotEmpty() }?.let { SetLook.valueOf(it) },
                BagOrder.valueOf(p[7]),gear.nextId,p.getOrNull(8)=="1",p.getOrNull(9)!="0")
            require(state.catalog.all { it in 0 until (GearCatalog.MAX_VARIANT+1)*40 })
            require(state.skin==null || state.complete(state.skin))
            return state.scan(gear,true)
        }
    }
}

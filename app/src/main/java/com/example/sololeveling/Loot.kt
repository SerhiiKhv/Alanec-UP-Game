package com.example.sololeveling

import java.util.Random

internal fun Int.plusSafe(n:Long)=(toLong()+n).coerceIn(0L,Int.MAX_VALUE.toLong()).toInt()
internal fun Pouch.mergeLoot(other:Pouch):Pouch = toMutableMap().apply {
    for((key,count) in other) this[key]=getOrDefault(key,0).plusSafe(count.toLong())
}
internal fun allMaterials(count:Int)=MaterialDrop.values().associate { it.name to count }
internal data class Loot(val materials:Pouch=emptyMap(),val shards:Int=0,val item:Item?=null) {
    fun applyTo(g:GearData):GearData {
        val updated=g.copy(shards=g.shards.plusSafe(shards.toLong()))
        if(item==null)return updated
        require(item.id==g.nextId)
        return updated.copy(nextId=g.nextId+1,items=g.items+item)
    }
    fun summary()=buildList {
        for(m in MaterialDrop.values()) if(materials.countOf(m)>0)add("${m.title} +${materials.countOf(m)}")
        if(shards>0)add("Уламки +$shards")
        item?.let { add("${it.name} · ${GearInfo.tierNames[it.tier]} · ${it.quality}%") }
    }.joinToString(" · ")
}

// Legacy fields stay in the positional save format. Clearing counts and crediting the
// pouch in the same save makes the conversion safe on restart and backup restore.
internal fun GearData.convertLegacy():Pair<GearData,Loot>? {
    if(chests.none { it>0 } && maxOf(pityE,pityL,pityM)<=0)return null
    val units=chests.take(5).mapIndexed { i,n->n.coerceAtLeast(0).toLong()*intArrayOf(1,2,3,5,9)[i] }.sum()
    val shards=chests.take(5).mapIndexed { i,n->n.coerceAtLeast(0).toLong()*intArrayOf(2,6,12,25,75)[i] }.sum()+
        pityE.coerceIn(0,12)+pityL.coerceIn(0,30)+pityM.coerceIn(0,150)
    val loot=Loot(allMaterials(0.plusSafe(units)).filterValues { it>0 },0.plusSafe(shards))
    return loot.applyTo(copy(chests=List(5){0},pityE=0,pityL=0,pityM=0)) to loot
}

internal fun artifact(g:GearData,level:Int,grade:Int,rng:Random,focus:Int,families:IntArray):Item {
    val cap=eligibleTier(level)
    val tier=when(grade) {
        0 -> (cap-1).coerceIn(0,1)
        1 -> minOf(cap,2)
        2 -> minOf(cap,3)
        else -> cap
    }
    val quality=85+grade.coerceIn(0,4)*6+rng.nextInt(12)
    return Item(g.nextId,rng.nextInt(GearInfo.slotNames.size),tier,quality,variant=GearCatalog.rollVariant(rng,focus,families))
}

internal fun workLoot(g:GearData,level:Int,grade:Int,rng:Random,focus:Int,families:IntArray,difficulty:Int=1):Loot {
    val effort=difficulty.coerceIn(0,2)-1
    val item=if(grade>=2 || rng.nextDouble()<(if(grade==1).35 else .10))
        artifact(g,level,grade,rng,focus,families) else null
    val materials=when(grade) {
        0 -> mapOf(MaterialDrop.values()[rng.nextInt(3)].name to 1)
        else -> allMaterials(grade)
    }
    // The chosen difficulty is captured with the task list, never taken from a live switch.
    val extra=if(effort>0) mapOf(MaterialDrop.values()[rng.nextInt(3)].name to 1) else emptyMap()
    return Loot(materials.mergeLoot(extra),intArrayOf(0,1,3,6,12)[grade],
        item?.copy(quality=(item.quality+4*effort).coerceIn(80,120)))
}

internal fun Fight.omenLoot()=when(omen) {
    Omen.BLOOD -> Loot(allMaterials(1))
    Omen.STARS -> Loot(shards=2)
    Omen.MIST -> if(rift.type==RiftType.NORMAL)Loot(mapOf(MaterialDrop.FANG.name to 2)) else Loot()
    else -> Loot()
}

internal fun Fight.victoryLoot(g:GearData,level:Int,focus:Int,families:IntArray,drop:Boolean):Loot {
    require(status==FightStatus.WON && rift.type !in listOf(RiftType.TRAINING,RiftType.INVASION))
    val rng=Random(rift.seed xor 0xA3D16L)
    val grade=when(rift.type) {
        RiftType.NORMAL -> 0
        RiftType.ELITE,RiftType.RARE -> 1
        RiftType.BOSS,RiftType.DUNGEON -> 2
        RiftType.WORLD -> 3
        else -> 4
    }
    val mat=if(grade>=2) allMaterials(grade-1) else {
        val kind=MaterialDrop.fromRole(foes[rng.nextInt(foes.size)].role)
        mapOf(kind.name to grade+1)
    }
    val bonus=omenLoot()
    val item=if(drop)artifact(g,level,grade,rng,focus,families) else null
    return Loot(mat.mergeLoot(bonus.materials),grade+bonus.shards,item)
}

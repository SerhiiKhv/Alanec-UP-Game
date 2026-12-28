package com.example.sololeveling

/** Combat backgrounds share a ground plane. Atlas and chapter illustrations stay on their own screens. */
internal enum class ArenaScene(val image:Int,val light:Int) {
    WOOD(R.drawable.cinema_wood,0xffffa6db.toInt()),
    CAVE(R.drawable.cinema_cave,0xff7ce7ff.toInt()),
    MIRE(R.drawable.cinema_mire,0xff94f5ad.toInt()),
    RUINS(R.drawable.cinema_ruins,0xffffcd81.toInt()),
    KEEP(R.drawable.cinema_keep,0xffff8451.toInt()),
    TOWER(R.drawable.cinema_tower,0xffffde93.toInt()),
    ICE(R.drawable.cinema_ice,0xffabecff.toInt()),
    ASH(R.drawable.cinema_ash,0xffff672f.toInt()),
    FORGE(R.drawable.cinema_forge,0xffffab51.toInt()),
    TIDE(R.drawable.cinema_tide,0xff78eafe.toInt()),
    VEIL(R.drawable.cinema_veil,0xffcd90ff.toInt()),
    VAULT(R.drawable.cinema_vault,0xffffc346.toInt()),
    BRIDGE(R.drawable.cinema_bridge,0xffffa679.toInt()),
    COLISEUM(R.drawable.cinema_coliseum,0xffffb771.toInt())
}

internal fun Rift.arenaScene(path:Descent?=null):ArenaScene {
    if(onBridge) return ArenaScene.BRIDGE
    if(type==RiftType.TRAINING) return ArenaScene.COLISEUM
    if(vault) return ArenaScene.VAULT
    trial?.let {
        return when(it.trail) {
            Trail.TOWER -> ArenaScene.TOWER
            Trail.ICE -> ArenaScene.ICE
            Trail.FIRE -> ArenaScene.ASH
        }
    }
    if(isDepths && path!=null) return when(path) {
        Descent.FORGE -> ArenaScene.FORGE
        Descent.TIDE -> ArenaScene.TIDE
        Descent.VEIL -> ArenaScene.VEIL
    }
    return when(region) {
        Region.WOOD -> ArenaScene.WOOD
        Region.CAVE -> ArenaScene.CAVE
        Region.MIRE -> ArenaScene.MIRE
        Region.RUINS -> ArenaScene.RUINS
        Region.KEEP -> ArenaScene.KEEP
    }
}

internal val Fight.arenaScene: ArenaScene get() = rift.arenaScene(depths?.path)

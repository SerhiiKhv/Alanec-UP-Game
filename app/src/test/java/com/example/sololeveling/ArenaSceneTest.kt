package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class ArenaSceneTest {
    private val base=Rift("training",RiftType.TRAINING,4,0,Long.MAX_VALUE,42L)

    @Test fun ordinaryFightsAndPatrolsFollowTheirActualRegion() {
        for (zone in Region.values()) {
            for (type in listOf(RiftType.NORMAL,RiftType.BOSS,RiftType.ELITE,RiftType.RARE,RiftType.ANOMALY)) {
                val r=base.copy(type=type,seed=zone.ordinal.toLong())
                assertEquals(zone.name,r.arenaScene().name)
                assertEquals(zone.name,r.copy(danger=1).arenaScene().name)
            }
        }
        for (i in 0..4) {
            val r=base.copy(type=RiftType.INVASION,born=i*72*HOUR)
            assertEquals(r.region.name,r.arenaScene().name)
        }
        assertEquals(ArenaScene.KEEP,base.copy(type=RiftType.WORLD).arenaScene())
    }

    @Test fun specialEncountersOverrideGenericRiftArt() {
        assertEquals(ArenaScene.COLISEUM,base.arenaScene())
        assertEquals(ArenaScene.COLISEUM,base.copy(id="col:1:2").arenaScene())
        assertEquals(ArenaScene.BRIDGE,base.copy(id=BRIDGE_FIGHT).arenaScene())
        val dungeon=base.copy(type=RiftType.DUNGEON)
        assertEquals(ArenaScene.VAULT,dungeon.copy(id="will:1").arenaScene())
        assertEquals(ArenaScene.RUINS,dungeon.arenaScene())
        for(path in Descent.values()) assertEquals(path.name,dungeon.arenaScene(path).name)
        for(step in listOf(1,4,5)) {
            assertEquals(ArenaScene.TOWER,Trial(Trail.TOWER,step).rift(0,1).arenaScene())
            assertEquals(ArenaScene.ICE,Trial(Trail.ICE,step).rift(0,1).arenaScene())
            assertEquals(ArenaScene.ASH,Trial(Trail.FIRE,step).rift(0,1).arenaScene())
        }
    }

    @Test fun allStagesUseDistinctArt() {
        assertEquals(14,ArenaScene.values().map { it.image }.distinct().size)
    }
}

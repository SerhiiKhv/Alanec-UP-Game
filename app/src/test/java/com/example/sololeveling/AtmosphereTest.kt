package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId

class AtmosphereTest {
    @Test fun paintingChangesOnlyAtSunriseAndNightfall(){
        val changes=(1 until 24*60).filter { minute->
            sunlight((minute-1)/60f).dayPainting!=sunlight(minute/60f).dayPainting
        }
        assertEquals(2,changes.size)
        assertTrue(changes.first() in 300..420)
        assertTrue(changes.last() in 1140..1260)
        for(phase in Sun.values())for(sky in Sky.values()){
            val sample=base.preview(phase,sky,null)
            assertEquals(phase !in listOf(Sun.NIGHT,Sun.EVENING),sample.lighting.dayPainting)
            assertEquals(1f,sample.weight(sky),0f)
        }
    }

    private val zone=ZoneId.of("Europe/Kyiv")
    private val base=climate(FIRST_WINDOW,zone)
    @Test fun everyForecastFadesFromPreviousSkyAndHasValidAudio(){
        val skies=mutableSetOf<Sky>()
        var changed=0
        for(hour in 0L until 24*370){
            val start=FIRST_WINDOW+hour*HOUR
            val a=climate(start,zone)
            val before=climate(start-1000L,zone)
            skies+=a.sky
            if(a.sky!=before.sky){
                changed++
                assertEquals(before.sky,a.previous)
                assertEquals(1f,a.weight(before.sky),.0001f)
                val half=climate(start+90_000,zone)
                assertEquals(.5f,half.weight(a.sky),.0001f)
                assertEquals(.5f,half.weight(before.sky),.0001f)
                assertEquals(1f,climate(start+180_000,zone).weight(a.sky),.0001f)
                for(air in listOf(a,half)){
                    val levels=soundPlan(0,"",false,false,air).layers(air)
                    assertTrue(levels.isNotEmpty() && levels.size<=4 && levels.values.all { it in 0f..1f })
                    assertEquals(1f,Sky.values().sumOf { air.weight(it).toDouble() }.toFloat(),.0001f)
                }
            }
        }
        assertTrue(changed>100)
        assertEquals(Sky.values().toSet(),skies)
    }

    @Test fun visitorsAreBriefRepeatableAndDoNotModifyGameEvents(){
        val seen=mutableSetOf<Wonder>()
        var count=0
        // Sample a complete year, including periods when global storms override rain.
        repeat(365*24*6){tick->
            val now=FIRST_WINDOW+tick*600_000L
            val air=climate(now,zone)
            assertEquals(worldCycle(now),air.cycle)
            val event=air.wonder ?: return@repeat
            seen+=event
            count++
            assertEquals(event,climate(now,zone).wonder)
            assertNotEquals(event,climate(now+60_000L,zone).wonder)
            when(event){
                Wonder.METEORS->assertTrue(air.sky==Sky.CLEAR && !air.daylight)
                Wonder.RAINBOW->assertTrue(air.sky==Sky.RAIN && air.daylight)
                Wonder.DRAGON->assertTrue(air.sky in listOf(Sky.CLEAR,Sky.CLOUDS))
            }
        }
        assertEquals(Wonder.values().toSet(),seen)
        assertTrue(count in 1..2628)
        for(sun in Sun.values())for(sky in Sky.values())for(event in Wonder.values()){
            val preview=base.preview(sun,sky,event)
            assertEquals(base.cycle,preview.cycle)
            assertEquals(1f,preview.weight(sky),0f)
            assertEquals(sun,preview.sun)
        }
    }

    @Test fun indoorLocationsAreShelteredAndStoryAndCombatHaveTheirOwnScores(){
        val storm=base.preview(Sun.NIGHT,Sky.THUNDER,null)
        val indoor=mapOf("stall0" to PlaceSound.FORGE,"forge" to PlaceSound.FORGE,
            "tavern" to PlaceSound.INN,"library" to PlaceSound.LIBRARY,"home" to PlaceSound.HEARTH)
        indoor.forEach { (page,clip)->
            assertEquals(mapOf(clip to 1f),soundPlan(3,page,false,false,storm).layers(storm))
        }
        assertTrue(PlaceSound.THUNDER in soundPlan(0,"",false,false,storm).layers(storm))
        assertTrue(PlaceSound.RAIN in soundPlan(3,"",false,false,storm).layers(storm))
        assertEquals(PlaceSound.CAVE,soundPlan(2,"",true,true,storm).place)
        assertEquals(PlaceSound.CAVE,soundPlan(2,"",false,true,storm).place)
        assertEquals(Score.FIGHT,soundPlan(3,"chronicle",true,false,storm).score)
        assertEquals(Score.STORY,soundPlan(3,"chronicle",false,false,storm).score)
        assertEquals(Score.TRAIL,soundPlan(2,"",false,false,storm).score)
        assertEquals(Score.HOME,soundPlan(0,"",false,false,storm).score)
        assertEquals(Score.CITY,soundPlan(3,"",false,false,storm).score)
        assertEquals(4,Channel.values().size)
        for(kind in listOf("ULTIMATE","MAGIC","MELEE","SUPPORT","GUARD","PREPARE"))
            assertTrue(hitSound(kind,false).combat)
    }

    @Test fun quietTabsPlayOnePageOnlyOnEntryAndNeverLoopLibraryAudio(){
        val home=AudioSnapshot(0,"",15,emptyList(),null,null,null)
        for(tab in listOf(1,4)){
            val opened=home.copy(tab=tab)
            assertEquals(listOf(EffectSound.PAPER),opened.changes(home))
            assertTrue(opened.changes(opened).isEmpty())
            assertFalse(EffectSound.PAPER in opened.copy(gold=18).changes(opened))
            assertTrue(home.changes(opened).isEmpty())
            val plan=soundPlan(tab,"",false,false,base)
            assertEquals(Score.HOME,plan.score)
            for(sky in Sky.values())assertTrue(plan.layers(base.preview(Sun.NIGHT,sky,null)).isEmpty())
        }
        assertEquals(PlaceSound.LIBRARY,soundPlan(3,"library",false,false,base).place)
    }

    @Test fun terraceAttenuatesEveryLayerIncludingWeatherButLeavesOtherPlacesAlone(){
        for(sun in Sun.values())for(sky in Sky.values()){
            val air=base.preview(sun,sky,null)
            val plan=soundPlan(0,"",false,false,air)
            val levels=plan.layers(air)
            assertTrue(levels.isNotEmpty())
            val full=SoundPlan(Score.HOME,plan.place,outside=true).layers(air)
            assertEquals(full.keys,levels.keys)
            full.forEach { (layer,gain)->assertEquals(gain*.25f,levels.getValue(layer),.0001f) }
        }
        assertEquals(1f,soundPlan(3,"",false,false,base).ambienceGain,0f)
        assertEquals(1f,soundPlan(2,"",false,false,base).ambienceGain,0f)
        assertEquals(1f,soundPlan(0,"forge",false,false,base).ambienceGain,0f)
    }

    @Test fun onlyNewOutcomesProduceOneShotEffects(){
        val a=AudioSnapshot(0,"",15,emptyList(),null,null,null)
        assertTrue(a.changes(a).isEmpty())
        assertEquals(listOf(EffectSound.DOOR),a.copy(tab=3,page="home").changes(a))
        assertEquals(listOf(EffectSound.PAPER),a.copy(tab=1).changes(a))
        assertEquals(listOf(EffectSound.ARMOR),a.copy(worn=listOf(7)).changes(a))
        assertEquals(listOf(EffectSound.COIN),a.copy(gold=12).changes(a))
        val fight=BattleResult(won=true,training=false,xp=20,gold=4)
        val victory=a.copy(result=fight,gold=19)
        assertEquals(listOf(EffectSound.REWARD),victory.changes(a))
        assertTrue(victory.copy(result=fight.copy()).changes(victory).isEmpty())
        assertTrue(a.copy(result=fight.copy(training=true)).changes(a).isEmpty())
        val start=RewardBalance(0,15,0,0,1)
        val after=start.copy(xp=10,gold=20)
        val done=a.copy(receipt=start.changeTo(after),gold=20)
        assertEquals(listOf(EffectSound.QUEST),done.changes(a))
        assertTrue(done.copy(receipt=null).changes(done).isEmpty())
        assertTrue(a.changes(done).none { it==EffectSound.QUEST || it==EffectSound.REWARD })
        assertEquals(listOf(EffectSound.QUEST),done.copy(receipt=start.changeTo(after)).changes(a))
    }
}

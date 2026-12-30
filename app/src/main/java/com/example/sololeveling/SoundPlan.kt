package com.example.sololeveling

internal enum class Score(val clip:Int,val restMs:Long){
    HOME(R.raw.score_home,16_000), CITY(R.raw.score_city,11_000),
    TRAIL(R.raw.score_trail,14_000), FIGHT(R.raw.score_fight,2_500), STORY(R.raw.score_story,9_000)
}
internal enum class PlaceSound(val clip:Int){
    GARDEN(R.raw.air_morning), NIGHT(R.raw.air_night), WIND(R.raw.air_wind),
    RAIN(R.raw.air_rain), THUNDER(R.raw.air_thunder), TOWN(R.raw.air_town),
    FORGE(R.raw.air_forge), INN(R.raw.air_inn), LIBRARY(R.raw.air_books),
    HEARTH(R.raw.air_hearth), CAVE(R.raw.air_cave), FIELD(R.raw.air_field)
}
internal enum class EffectSound(val clip:Int,val combat:Boolean=false){
    ARMOR(R.raw.fx_armor), COIN(R.raw.fx_coin), PAPER(R.raw.fx_paper), DOOR(R.raw.fx_door),
    QUEST(R.raw.fx_quest), REWARD(R.raw.fx_reward), BLADE(R.raw.fx_blade,true),
    MAGIC(R.raw.fx_magic,true), IMPACT(R.raw.fx_impact,true)
}
internal enum class Channel(val label:String,val initial:Int,val test:EffectSound?=null){
    MUSIC("Музика",32), AMBIENCE("Оточення",42), BATTLE("Бій",55,EffectSound.BLADE),
    UI("Інтерфейс",50,EffectSound.COIN)
}
internal data class SoundPlan(val score:Score,val place:PlaceSound?=null,val outside:Boolean=false,
                             val ambienceGain:Float=1f)

internal fun soundPlan(tab:Int,page:String,arena:Boolean,underground:Boolean,air:Climate):SoundPlan {
    if(arena)return SoundPlan(Score.FIGHT,if(underground)PlaceSound.CAVE else PlaceSound.FIELD)
    if(tab==0 && page=="forge")return SoundPlan(Score.HOME,PlaceSound.FORGE)
    if(tab==2)return SoundPlan(Score.TRAIL,if(underground)PlaceSound.CAVE else PlaceSound.FIELD,!underground)
    if(tab==3)return when(page){
        "chronicle" -> SoundPlan(Score.STORY,PlaceSound.LIBRARY)
        "library" -> SoundPlan(Score.CITY,PlaceSound.LIBRARY)
        "forge","stall0" -> SoundPlan(Score.CITY,PlaceSound.FORGE)
        "tavern" -> SoundPlan(Score.CITY,PlaceSound.INN)
        "home","pets","journeys","hall","armory" -> SoundPlan(Score.HOME,PlaceSound.HEARTH)
        else -> SoundPlan(Score.CITY,PlaceSound.TOWN,page.isEmpty() || page=="market")
    }
    // Quests and achievements keep the music but have no looping room sound.
    if(tab!=0)return SoundPlan(Score.HOME)
    val terrace=when(air.sun){
        Sun.NIGHT,Sun.EVENING->PlaceSound.NIGHT
        Sun.DAWN,Sun.MORNING->PlaceSound.GARDEN
        else->PlaceSound.WIND
    }
    return SoundPlan(Score.HOME,terrace,outside=true,ambienceGain=.25f)
}

internal fun SoundPlan.layers(air:Climate):Map<PlaceSound,Float> {
    val room=place ?: return emptyMap()
    if(!outside)return mapOf(room to ambienceGain)
    val wet=air.weight(Sky.RAIN)+air.weight(Sky.THUNDER)
    val wind=.68f*air.weight(Sky.SNOW)+.39f*air.weight(Sky.CLOUDS)+.22f*air.weight(Sky.FOG)
    val levels=mutableMapOf(room to (1f-.74f*wet-wind))
    if(wind>0f)levels[PlaceSound.WIND]=(levels[PlaceSound.WIND] ?: 0f)+wind
    if(wet>0f){
        levels[PlaceSound.RAIN]=.86f*wet-.5f*air.weight(Sky.THUNDER)
        if(air.weight(Sky.THUNDER)>0f)levels[PlaceSound.THUNDER]=air.weight(Sky.THUNDER)*.72f
    }
    // Attenuate weather together with the location, independently of the saved slider.
    return levels.mapValues { (_,level)->level*ambienceGain }
}

internal fun hitSound(kind:String,heavy:Boolean)=when(kind){
    "MAGIC","SUPPORT","ULTIMATE"->EffectSound.MAGIC
    "PREPARE","GUARD"->EffectSound.IMPACT
    else->if(heavy)EffectSound.IMPACT else EffectSound.BLADE
}

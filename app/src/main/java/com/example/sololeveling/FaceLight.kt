package com.example.sololeveling

import kotlin.math.*

// Pixel landmarks in the source artwork. Lance includes the tip of a spear above the hairline.
internal class FaceLight(val width:Int,val height:Int,eyeX:Int,eyeY:Int,metalX:Int,metalY:Int){
    val eyeU=eyeX.toFloat()/width
    val eyeV=eyeY.toFloat()/height
    val metalU=metalX.toFloat()/width
    val metalV=metalY.toFloat()/height
}

internal fun SetLook.landmarks()=when(this){
    SetLook.PLAIN -> FaceLight(1024,1536,576,90,455,267)
    SetLook.ABYSS -> FaceLight(355,931,219,52,214,189)
    SetLook.ALCHEMIST -> FaceLight(325,986,192,54,142,189)
    SetLook.ASSASSIN -> FaceLight(277,894,162,53,134,206)
    SetLook.BERSERKER -> FaceLight(347,895,184,53,119,190)
    SetLook.DUELIST -> FaceLight(317,927,183,53,181,146)
    SetLook.DUNE -> FaceLight(330,927,205,53,175,172)
    SetLook.FORGE -> FaceLight(317,927,173,54,149,213)
    SetLook.FROSTWAND -> FaceLight(351,969,200,56,145,192)
    SetLook.GUARD -> FaceLight(352,957,199,53,147,185)
    SetLook.HEALER -> FaceLight(361,958,216,53,177,180)
    SetLook.HUNTER -> FaceLight(303,894,188,55,145,178)
    SetLook.LANCE -> FaceLight(316,968,173,94,136,216)
    SetLook.MAGE -> FaceLight(313,894,187,53,130,176)
    SetLook.MONARCH -> FaceLight(350,893,213,55,147,170)
    SetLook.NOCTURNE -> FaceLight(347,893,222,54,151,180)
    SetLook.NOVICE -> FaceLight(365,968,217,56,162,210)
    SetLook.PALADIN -> FaceLight(369,893,224,54,154,171)
    SetLook.SAGE -> FaceLight(377,927,181,53,181,190)
    SetLook.SCRIBE -> FaceLight(372,970,206,56,143,184)
    SetLook.SHADOW -> FaceLight(332,987,191,55,141,183)
    SetLook.SPELLBLADE -> FaceLight(328,986,194,54,152,184)
    SetLook.TACTIC -> FaceLight(347,957,176,53,119,186)
    SetLook.TIMBER -> FaceLight(286,927,159,52,119,187)
    SetLook.TIME -> FaceLight(350,991,186,58,119,184)
    SetLook.VIPER -> FaceLight(308,969,177,57,131,196)
    SetLook.VOYAGER -> FaceLight(299,926,188,52,199,189)
    SetLook.WARDEN -> FaceLight(337,894,203,56,150,175)
    SetLook.WARRIOR -> FaceLight(333,957,205,52,153,186)
}

// Look down at the table, settle, then look up towards the castle.
internal fun gaze(t:Float):Float {
    val p=t%14f
    fun ease(start:Float,duration:Float):Float {
        val f=((p-start)/duration).coerceIn(0f,1f)
        return f*f*(3f-2f*f)
    }
    return ease(2f,.62f)-ease(4.4f,.86f)-.6f*(ease(8f,.55f)-ease(11f,.95f))
}

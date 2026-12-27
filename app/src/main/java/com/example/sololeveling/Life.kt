package com.example.sololeveling

import java.time.LocalDate
import kotlin.math.roundToInt

internal val Ex.moveName get()=title.substringBefore(":")
internal val Ex.unitName get()=when {
    "секунд" in title -> "с"
    "хвилин" in title -> "хв"
    else -> "повт."
}
internal val Ex.side get()=when {
    "руку" in title -> "на кожну руку"
    "ногу" in title -> "на кожну ногу"
    "на бік" in title -> "на кожен бік"
    else -> ""
}
internal val Ex.physical get()=stat=="STR" || stat=="END"
internal val Ex.weighted get()=equipment in listOf(ExerciseEquipment.KETTLEBELL,ExerciseEquipment.DUMBBELL)
internal fun Int.kilos()=if(this%10==0)"${this/10}" else "${this/10},${this%10}"
internal fun String.toWeight():Int? {
    val value=trim().replace(',','.')
    if(value.isEmpty())return 0
    if(!Regex("[0-9]{1,3}([.][0-9])?").matches(value))return null
    return (value.toDouble()*10).roundToInt().takeIf { it in 0..5000 }
}

// Load in tenths of one kilogram. Counts for paired movements are per side.
internal data class WorkSet(val date:Long,val key:String,val count:Int,val load:Int,val session:Long=0)
internal data class Feedback(val date:Long,val key:String,val effort:Int)
internal data class NoteCard(val en:String,val ua:String,val stage:Int=0,val due:Long=0,
    val first:Long=0,val seen:Long=0,val passed:Long=0,val topic:String=PREVIOUS_WORDS){
    val learned get()=stage>=4
    fun review(today:Long,right:Boolean):NoteCard {
        // Extra practice cannot advance or demote an already scheduled card.
        if(due>today || passed==today)return this
        val next=if(right)minOf(5,stage+1) else 0
        return copy(stage=next,due=today+listOf(0,1,3,7,14,30)[next],seen=today,
            first=if(first==0L)today else first,passed=if(right)today else passed)
    }
}
internal data class Life(
    val sets:List<WorkSet> = emptyList(),val feedback:List<Feedback> = emptyList(),
    val adaptive:Boolean=false,val restDays:Set<Long> = emptySet(),
    val pause:Int=60,val until:Long=0,
    val cards:List<NoteCard> = emptyList(),val translationDay:Long=0,val translations:Set<Int> = emptySet(),
    val topics:List<String> = emptyList(),val selectedTopic:String="",
    val book:WorkoutBook=WorkoutBook(),val path:PersonalPath=PersonalPath()
){
    fun freeDays(day:Long):Int {
        val monday=day-LocalDate.ofEpochDay(day).dayOfWeek.value+1
        return (2-restDays.count { it in monday..monday+6 }).coerceAtLeast(0)
    }
    fun toggleRest(day:Long,started:Boolean):Life=when {
        day in restDays -> copy(restDays=restDays-day)
        started || book.run!=null || sets.any { it.date==day } || freeDays(day)==0 -> this
        else -> copy(restDays=(restDays+day).sorted().takeLast(120).toSet(),until=0)
    }
    fun target(e:Ex,tier:Int,diff:Int,day:Long):Int {
        val normal=volScale(valueAt(e.vals,tier),volMult(diff))
        if(!adaptive || !e.physical)return normal
        val ratings=feedback.filter { it.key==e.key && it.date in (day-42) until day }.sortedByDescending { it.date }
        val change=when {
            ratings.firstOrNull()?.effort==2 -> -.1
            ratings.size>=2 && ratings.take(2).all { it.effort==0 } -> .1
            else -> return normal
        }
        return maxOf(1,(normal*(1+change)).roundToInt())
    }
    fun entries(key:String,day:Long)=sets.filter { it.date==day && it.key==key }
    fun add(s:WorkSet,now:Long):Life {
        val ex=allEx[s.key]?:return this
        if(!ex.physical || s.count !in 1..9999 || s.load !in 0..5000 ||
            (!ex.weighted && s.load!=0) || s.date in restDays || sets.count { it.date==s.date }>=200)return this
        val run=book.run
        if(run!=null && run.day!=s.date)return this
        return copy(sets=(sets+s.copy(session=run?.id ?: 0L)).takeLast(12000),until=if(pause==0)0 else now+pause*1000L)
    }
    fun undoSet(key:String,day:Long):Life {
        val i=sets.indexOfLast { it.key==key && it.date==day }
        if(i<0 || sets[i].session!=(book.run?.id ?: 0L))return this
        val rest=sets.toMutableList().apply { removeAt(i) }
        return copy(sets=rest,until=if(i==sets.lastIndex)0 else until,
            feedback=if(rest.any{it.key==key && it.date==day})feedback else feedback.filterNot{it.key==key && it.date==day})
    }
    fun rate(key:String,day:Long,effort:Int):Life {
        if(effort !in 0..2 || entries(key,day).isEmpty())return this
        return copy(feedback=(feedback.filterNot { it.date==day && it.key==key }+Feedback(day,key,effort)).takeLast(2000))
    }
    fun study(old:NoteCard,today:Long,right:Boolean):Life {
        val index=cards.indexOf(old)
        if(index<0)return this
        return copy(cards=cards.toMutableList().apply { set(index,old.review(today,right)) })
    }
    fun due(today:Long)=deck.filter { it.due<=today }.sortedBy {
        when { it.seen==today -> 2;it.first==0L -> 1;else -> 0 }
    }
    fun translated(day:Long)=if(day==translationDay)translations else emptySet()
    fun translate(id:Int,text:String,day:Long):Life {
        if(phrases.getOrNull(id)?.accepts(text)!=true)return this
        return copy(translationDay=day,translations=translated(day)+id)
    }
    fun count(key:String,day:Long)=when(key){
        "L0" -> cards.filter { it.first==day && it.passed==day }.distinctBy { it.en.lowercase() }.size
        "L4" -> cards.filter { it.first in 1 until day && it.passed==day }.distinctBy { it.en.lowercase() }.size
        "L7" -> translated(day).size
        else -> entries(key,day).sumOf { it.count }
    }
    val encoded:String by lazy { LifeCodec.write(this) }
}
internal val Game.epoch get()=LocalDate.parse(day).toEpochDay()
internal val Game.resting get()=epoch in life.restDays
internal fun Game.goal(ex:Ex)=life.target(ex,dayLevel,dayDiff,epoch)
internal fun Game.dailyQuest(id:String):Quest {
    val ex=allEx.getValue(id)
    return questOf(id,dayLevel,volMult(dayDiff)).copy(title=ex.title.replace("{n}",goal(ex).toString()))
}

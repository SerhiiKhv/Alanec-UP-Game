package com.example.sololeveling

import java.time.LocalDate

internal val grades=listOf(0,4,12,30,60,110,200)
internal data class PracticeRecord(val days:Int=0,val points:Int=0,val best:Int=0,val load:Int=0,val plans:Int=0){
    val grade get()=grades.indexOfLast { points>=it }
    val rank get()="FEDCBAS"[grade]
}
internal data class PracticeLog(
    val through:Long=0,val moves:Map<String,PracticeRecord> = emptyMap(),
    val sport:Set<Long> = emptySet(),val english:Set<Long> = emptySet(),
    val repeats:Set<Long> = emptySet(),val sessions:Int=0
){
    fun record(key:String)=moves[key]?:PracticeRecord()
}
internal data class PersonalPath(
    val log:PracticeLog=PracticeLog(),val gymPlan:Int=3,val studyPlan:Int=5,
    val active:List<PersonalGoal> = emptyList(),val medals:List<Medal> = emptyList(),
    val prizes:Set<Int> = emptySet(),val badge:Int=-1,val extraStudy:Long=0
)
internal val Life.masteredWords get()=cards.filter { it.learned }.distinctBy { it.en.trim().lowercase() }.size
internal fun startOfWeek(day:Long)=day-LocalDate.ofEpochDay(day).dayOfWeek.value+1

// Only closed days are persisted. Rebuild the open day so undoing a set also rolls back its record.
internal fun Life.practice(untilDay:Long,questDay:Long,done:Set<String>):PracticeLog {
    val old=path.log
    if(untilDay<=old.through)return old
    val range=(old.through+1)..untilDay
    val moves=old.moves.toMutableMap()
    val sport=old.sport.toMutableSet()
    val english=old.english.toMutableSet()
    val reviews=old.repeats.toMutableSet()
    val reports=book.reports.filter{it.day in range && it.sets>0 && !it.expired}
    val quests=if(questDay in range)done.mapNotNull{allEx[it]} else emptyList()
    val physical=quests.filter{it.physical}.map{it.key}.toSet()
    val rows=sets.filter{it.date in range}.groupBy{it.date}
    val dates=rows.keys.toMutableSet()
    if(physical.isNotEmpty())dates.add(questDay)
    for(day in dates.sorted()){
        val byMove=rows[day].orEmpty().groupBy{it.key}
        val daily=if(day==questDay)physical else emptySet()
        val planned=reports.filter{it.day==day}.flatMap{it.metMoves}
        for(key in byMove.keys+daily){
            val prev=moves[key]?:PracticeRecord()
            val items=byMove[key].orEmpty()
            val best=items.maxOfOrNull{it.count}?:0
            val load=items.maxOfOrNull{it.load}?:0
            val met=key in daily || key in planned || items.sumOf{it.count}>=allEx.getValue(key).vals.first()
            val record=(prev.best>0 && best>prev.best)||(prev.load>0 && load>prev.load)
            val bonus=if(met)1 else 0
            moves[key]=PracticeRecord(prev.days+1,prev.points+3+bonus+(if(record)1 else 0),
                maxOf(prev.best,best),maxOf(prev.load,load),prev.plans+bonus)
        }
        sport.add(day)
    }
    reports.forEach{sport.add(it.day)}
    if(quests.any{it.stat=="INT"})english.add(questDay)
    if(quests.any{it.key=="L4"})reviews.add(questDay)
    if(path.extraStudy in range)english.add(path.extraStudy)
    if(translationDay in range && translations.isNotEmpty())english.add(translationDay)
    for(c in cards){
        listOf(c.first,c.seen,c.passed).filterTo(english){it in range}
        if(c.first in 1 until c.passed && c.passed in range)reviews.add(c.passed)
    }
    return PracticeLog(untilDay,moves,sport,english,reviews,old.sessions+reports.size)
}
internal fun Life.archivePractice(today:Long,previous:Long,done:Set<String>):Life {
    val log=practice(today-1,previous,done)
    return if(log==path.log)this else copy(path=path.copy(log=log))
}
internal enum class Aim(val label:String,val limit:Int=100000,val movement:Boolean=false){
    SET("За один підхід",9999,true),WEIGHT("Робоча вага",5000,true),DAYS("Дні з вправою",100000,true),
    SESSIONS("Завершені тренування"),SPORT("Дні з вправами"),ENGLISH("Дні англійської"),
    WORDS("Засвоєні слова",MAX_CARDS),REVIEWS("Дні успішних повторень");
    fun accepts(key:String)=if(movement)allEx[key]?.let{it.physical && (this!=WEIGHT || it.weighted)}==true else key.isEmpty()
    fun value(key:String,log:PracticeLog,words:Int)=when(this){
        SET->log.record(key).best
        WEIGHT->log.record(key).load
        DAYS->log.record(key).days
        SESSIONS->log.sessions
        SPORT->log.sport.size
        ENGLISH->log.english.size
        WORDS->words
        REVIEWS->log.repeats.size
    }
}
internal data class PersonalGoal(val aim:Aim,val key:String,val start:Int,val target:Int,val since:Long){
    val track get()=aim.name+":"+key
    fun valid()=aim.accepts(key) && start in 0 until target && target<=aim.limit && since in 1..4000000
    fun fraction(value:Int)=((value-start).toFloat()/(target-start)).coerceIn(0f,1f)
}
internal data class Medal(val goal:PersonalGoal,val day:Long)
internal fun PersonalPath.canStart(goal:PersonalGoal)=goal.valid() && active.size<8 &&
    active.none{it.track==goal.track} && medals.none{it.goal.track==goal.track && it.goal.target>=goal.target}
internal fun PersonalPath.finish(goal:PersonalGoal,value:Int,day:Long):PersonalPath {
    if(goal !in active || value<goal.target || day<goal.since)return this
    return copy(active=active-goal,medals=medals.filterNot{it.goal.track==goal.track}+Medal(goal,day))
}
internal data class PersonalPrize(val title:String,val task:String,val target:Int,val shards:Int,
    val score:(PracticeLog,Int)->Int)
internal val personalPrizes=listOf(
    PersonalPrize("Залізний кулак","3 дні з однією вправою",3,1){l,_->l.moves.values.maxOfOrNull{it.days}?:0},
    PersonalPrize("Крила сили","Ранг D у трьох вправах",3,2){l,_->l.moves.values.count{it.grade>=2}},
    PersonalPrize("Серце лева","30 днів з однією вправою",30,5){l,_->l.moves.values.maxOfOrNull{it.days}?:0},
    PersonalPrize("Перо учня","3 дні англійської",3,1){l,_->l.english.size},
    PersonalPrize("Хранитель слів","20 засвоєних слів і 5 днів повторення",25,2){l,w->minOf(w,20)+minOf(l.repeats.size,5)},
    PersonalPrize("Мудрець ночі","100 засвоєних слів і 30 днів англійської",130,5){l,w->minOf(w,100)+minOf(l.english.size,30)}
)

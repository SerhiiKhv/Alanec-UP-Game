package com.example.sololeveling

import java.time.LocalDate

internal const val SET_BONUS = 5
internal const val BONUS_LIMIT = 2
internal const val MAX_PROGRAMS = 24
internal data class MoveGoal(val key:String, val sets:Int, val amount:Int) : java.io.Serializable {
    fun valid() = allEx[key]?.physical == true && sets in 1..20 && amount in 1..9999
    fun reached(rows:List<WorkSet>) = rows.count { it.key==key && it.count>=amount }.coerceAtMost(sets)
}
internal data class Program(val id:Long, val name:String, val days:Set<Int>, val moves:List<MoveGoal>) {
    fun valid() = id>0 && name.isNotBlank() && name.length<=40 && name.none(Char::isISOControl) &&
        days.all { it in 1..7 } && moves.isNotEmpty() && moves.all { it.valid() } &&
        moves.distinctBy { it.key }.size==moves.size && moves.sumOf { it.sets }<=200
}
internal data class TrainingRun(val id:Long,val day:Long,val start:Long,val plan:Program?) {
    val name get()=plan?.name ?: "Вільне тренування"
    fun seconds(now:Long)=((now-start)/1000).coerceIn(0,90000).toInt()
}
internal data class WorkoutResult(val id:Long,val day:Long,val name:String,val seconds:Int,
    val sets:Int,val reps:Int,val volume:Long,val timed:Int,val reached:Int,val planned:Int,
    val awarded:List<String>,val expired:Boolean,val metMoves:List<String> = emptyList()) {
    val xp get()=awarded.size*SET_BONUS
    val weight get()=if(volume%10==0L)"${volume/10}" else "${volume/10},${volume%10}"
}
internal data class WorkoutBook(
    val plans:List<Program> = emptyList(), val next:Long=1,
    val run:TrainingRun?=null, val reports:List<WorkoutResult> = emptyList(),
    val date:Long=0, val reserved:Set<String> = emptySet(), val paid:Set<String> = emptySet()
) {
    fun scheduled(day:Long) = plans.filter { LocalDate.ofEpochDay(day).dayOfWeek.value in it.days }
    fun update(p:Program):WorkoutBook {
        if(!p.valid())return this
        if(plans.any { it.id==p.id })return copy(plans=plans.map { if(it.id==p.id)p else it })
        if(plans.size>=MAX_PROGRAMS || p.id!=next)return this
        return copy(plans=plans+p,next=next+1)
    }
    fun reserve(day:Long,keys:Collection<String>):WorkoutBook {
        val today=if(day==date)this else copy(date=day,reserved=emptySet(),paid=emptySet())
        return today.copy(reserved=today.reserved+keys.filter { allEx[it]?.physical==true })
    }
}
internal fun Life.begin(day:Long, now:Long, plan:Program?, quests:Collection<String>):Life {
    if(book.run!=null || day in restDays || (plan!=null && plan !in book.plans) ||
        sets.count { it.date==day }>=200)return this
    return copy(book=book.reserve(day,quests).copy(next=book.next+1,run=TrainingRun(book.next,day,now,plan)),until=0)
}
internal fun Life.sessionSets():List<WorkSet> {
    val run=book.run ?: return emptyList()
    return sets.filter { it.date==run.day && it.session==run.id }
}

// Only sets recorded between Start and confirmation are eligible. Targets in a
// user program never determine XP. Paired exercises are logged per side.
internal fun Life.finish(id:Long,now:Long,expired:Boolean=false,threshold:(Ex)->Int):Life {
    val run=book.run?.takeIf { it.id==id } ?: return this
    val rows=sessionSets()
    val ended=copy(book=book.copy(run=null),until=0)
    if(rows.isEmpty())return ended
    var reps=0
    var volume=0L
    var timed=0
    for(s in rows){
        val ex=allEx.getValue(s.key)
        val actual=s.count*if(ex.side.isEmpty())1 else 2
        when(ex.unitName){
            "с" -> timed+=actual
            "хв" -> timed+=actual*60
            else -> { reps+=actual; volume+=actual.toLong()*s.load }
        }
    }
    val awards=if(expired || book.date!=run.day) emptyList() else rows.groupBy { it.key }
        .filter { (key,items)-> key !in book.reserved && key !in book.paid &&
            items.sumOf { it.count }>=threshold(allEx.getValue(key)) }
        .keys.take((BONUS_LIMIT-book.paid.size).coerceAtLeast(0))
    val goals=run.plan?.moves.orEmpty()
    val result=WorkoutResult(run.id,run.day,run.name,run.seconds(now),rows.size,reps,volume,timed,
        goals.sumOf { it.reached(rows) },goals.sumOf { it.sets },awards,expired,
        if(expired)emptyList() else goals.filter{it.reached(rows)==it.sets}.map{it.key})
    return ended.copy(book=ended.book.copy(reports=(book.reports+result).takeLast(100),paid=book.paid+awards))
}
internal fun Game.bonusThreshold(ex:Ex)=volScale(valueAt(ex.vals,dayLevel),volMult(dayDiff))

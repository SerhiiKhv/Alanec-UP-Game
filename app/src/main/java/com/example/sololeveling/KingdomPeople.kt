package com.example.sololeveling

internal enum class Resident(val title:String,val role:String,val portrait:Int){
    LIA("Лія","Літописиця гільдії",0),
    BRAN("Бран","Коваль",3)
}
internal enum class Guest(val title:String,val role:String,val portrait:Int,val slot:Int){
    MERCHANT("Саїд","Мандрівний торговець",6,0),
    COURIER("Левко","Королівський гінець",7,1),
    PARTY("Рута й Ян","Шукачі пригод",8,2)
}
internal enum class Trust(val title:String){
    STRANGER("Незнайомець"), ACQUAINTANCE("Знайомий"), FRIEND("Друг"),
    ALLY("Союзник"), CLOSE("Близький союзник")
}

// One permanent answer per chapter. The fifth ends the personal story at maximum trust.
internal data class Bond(val answers:String="",val today:Int=0){
    val trust get()=Trust.values()[minOf(answers.length,4)]
    val complete get()=answers.length==5
    fun reply(choice:Int)=Bond(answers+choice,today+1)
    fun answer(chapter:Int)=answers[chapter].digitToInt()
}

/** The daily allowance is independent for each resident. Bank news even if
 * the player goes to the square before visiting either resident. */
internal data class KingdomPeople(
    val day:Long=Long.MIN_VALUE,
    val lia:Bond=Bond(),val bran:Bond=Bond(),
    val guests:String="---",val news:Int=0,val victory:String=""
){
    fun bond(who:Resident)=if(who==Resident.LIA)lia else bran
    fun visit(guest:Guest)=guests[guest.slot].digitToIntOrNull()
    val available get()=guests.count { it=='-' }
    val allowance get()=minOf(5,1+news+3-available)
    fun ready(who:Resident)=!bond(who).complete && bond(who).today<allowance
    fun forDay(date:Long)=if(date<=day)this else copy(day=date,lia=lia.copy(today=0),
        bran=bran.copy(today=0),guests="---",news=0)
    fun answer(who:Resident,chapter:Int,choice:Int):KingdomPeople{
        if(choice !in 0..1 || chapter!=bond(who).answers.length || !ready(who))return this
        val next=bond(who).reply(choice)
        return if(who==Resident.LIA)copy(lia=next) else copy(bran=next)
    }
    fun meet(guest:Guest,choice:Int):KingdomPeople{
        if(choice !in 0..1 || visit(guest)!=null)return this
        return copy(guests=guests.replaceRange(guest.slot,guest.slot+1,choice.toString()))
    }

    // Keep the latest confirmed victory for the next visit, even after midnight.
    fun freshNews(date:Long,win:String=victory):KingdomPeople{
        val current=forDay(date)
        return current.copy(news=minOf(4,current.news+1),victory=win)
    }

    // The enclosing field is versioned. Its absence is an untouched pre-06 save.
    fun encode()=listOf(day,lia.answers,lia.today,bran.answers,bran.today,guests,news,victory).joinToString("|")
    companion object{
        fun decode(raw:String):KingdomPeople{
            if(raw.isEmpty())return KingdomPeople()
            val p=raw.split('|')
            require(p.size==8 && p[5].length==3 && p[5].all{it in "-01"})
            fun read(at:Int):Bond{
                val answers=p[at]
                val today=p[at+1].toInt()
                require(answers.length<=5 && answers.all { it in "01" } && today in 0..answers.length)
                return Bond(answers,today)
            }
            val state=KingdomPeople(p[0].toLong(),read(1),read(3),p[5],p[6].toInt(),p[7])
            require(state.news in 0..4 && state.victory.length<=120 && state.victory.none { it.isISOControl() })
            require(state.lia.today<=state.allowance && state.bran.today<=state.allowance)
            require(state.day in java.time.LocalDate.MIN.toEpochDay()..java.time.LocalDate.MAX.toEpochDay() || state==KingdomPeople())
            return state
        }
    }
}

// Called only after the corresponding settlement has accepted the fight.
// Ordinary practice and the isolated test version of the chronicle never count.
internal fun BattleWorld.hearVictory(r:Rift,date:Long):BattleWorld{
    if(result?.won!=true || battle!=null)return this
    val title=when{
        r.colRound>0 && district.arenaDay==date && district.wins==r.colRound->"Колізей · раунд ${r.colRound} із 3"
        r.type==RiftType.TRAINING->return this
        r.incident!=null->"Патруль · ${r.incident!!.title}"
        r.trial!=null->r.trial.title
        r.vault->VAULT
        else->"${r.type.label} · ${r.region.shortName}"
    }
    return copy(people=people.freshNews(date,title))
}

internal sealed interface TownReply {
    data class Story(val who:Resident,val chapter:Int,val answer:Int):TownReply
    data class Meeting(val guest:Guest,val answer:Int):TownReply
}

internal fun BattleWorld.saveReply(expected:KingdomPeople,reply:TownReply,date:Long):BattleWorld{
    if(expected.day!=date || people.forDay(date)!=expected)return this
    val updated=when(reply){
        is TownReply.Story->expected.answer(reply.who,reply.chapter,reply.answer)
        is TownReply.Meeting->expected.meet(reply.guest,reply.answer)
    }
    if(updated==expected)return this
    return copy(people=updated)
}

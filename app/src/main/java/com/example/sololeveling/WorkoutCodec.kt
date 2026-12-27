package com.example.sololeveling

import org.json.JSONArray
import org.json.JSONObject

internal object WorkoutCodec {
    private fun <T> JSONArray.rows(limit:Int,read:(JSONArray)->T):List<T> {
        require(length()<=limit)
        return List(length()){read(getJSONArray(it))}
    }
    private fun JSONArray.keys(limit:Int):List<String> {
        require(length()<=limit)
        return List(length()){getString(it)}.also { keys ->
            require(keys.distinct()==keys && keys.all { allEx[it]?.physical==true })
        }
    }
    private fun program(p:Program)=JSONArray().put(p.id).put(p.name).put(JSONArray(p.days.toList()))
        .put(JSONArray().apply { p.moves.forEach { put(JSONArray().put(it.key).put(it.sets).put(it.amount)) } })
    private fun parse(a:JSONArray):Program {
        val days=a.getJSONArray(2)
        require(days.length()<=7)
        return Program(a.getLong(0),a.getString(1),List(days.length()){days.getInt(it)}.toSet(),
            a.getJSONArray(3).rows(allEx.size){MoveGoal(it.getString(0),it.getInt(1),it.getInt(2))}
        ).also { require(it.valid()) }
    }
    fun write(b:WorkoutBook)=JSONObject().apply {
        put("plans",JSONArray().apply { b.plans.forEach { put(program(it)) } })
        put("next",b.next)
        put("date",b.date)
        put("reserved",JSONArray(b.reserved.toList()))
        put("paid",JSONArray(b.paid.toList()))
        b.run?.let { run ->
            val a=JSONArray().put(run.id).put(run.day).put(run.start)
            run.plan?.let { a.put(program(it)) }
            put("run",a)
        }
        put("reports",JSONArray().apply {
            for(r in b.reports)put(JSONArray().put(r.id).put(r.day).put(r.name).put(r.seconds)
                .put(r.sets).put(r.reps).put(r.volume).put(r.timed).put(r.reached).put(r.planned)
                .put(JSONArray(r.awarded)).put(r.expired).put(JSONArray(r.metMoves)))
        })
    }
    fun read(o:JSONObject,sets:List<WorkSet>):WorkoutBook {
        val plans=o.getJSONArray("plans").rows(MAX_PROGRAMS,::parse)
        val next=o.getLong("next")
        val date=o.getLong("date")
        require(next in 1..Long.MAX_VALUE/2 && date in 0..4000000)
        val run=if(!o.has("run"))null else o.getJSONArray("run").let {
            TrainingRun(it.getLong(0),it.getLong(1),it.getLong(2),if(it.length()>3)parse(it.getJSONArray(3)) else null)
        }
        if(run!=null)require(run.day==date && date>0 && run.start>0 && (run.plan?.id ?: 0L)<run.id)
        val reports=o.getJSONArray("reports").rows(100){a->
            WorkoutResult(a.getLong(0),a.getLong(1),a.getString(2),a.getInt(3),a.getInt(4),
                a.getInt(5),a.getLong(6),a.getInt(7),a.getInt(8),a.getInt(9),
                a.getJSONArray(10).keys(BONUS_LIMIT),a.getBoolean(11),
                if(a.length()>=13)a.getJSONArray(12).keys(allEx.size) else emptyList()).also {
                require(it.day in 1..4000000 && it.name.isNotBlank() && it.name.length<=40 &&
                    it.seconds in 0..90000 && it.sets in 1..200 && it.reps in 0..3999600 &&
                    it.volume in 0L..19998000000L && it.timed in 0..239976000 &&
                    it.planned in 0..200 && it.reached in 0..minOf(it.planned,it.sets) &&
                    (!it.expired || it.awarded.isEmpty()))
            }
        }
        val ids=plans.map { it.id }+reports.map { it.id }+listOfNotNull(run?.id)
        require(ids.distinct()==ids && ids.all { it in 1 until next })
        require(sets.all { it.session in 0 until next && (it.session!=run?.id || it.date==date) })
        val paid=o.getJSONArray("paid").keys(BONUS_LIMIT).toSet()
        val reserved=o.getJSONArray("reserved").keys(allEx.size).toSet()
        require(paid.intersect(reserved).isEmpty())
        return WorkoutBook(plans,next,run,reports,date,reserved,paid)
    }
}

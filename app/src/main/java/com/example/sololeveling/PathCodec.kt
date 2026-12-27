package com.example.sololeveling

import org.json.JSONArray
import org.json.JSONObject

internal object PathCodec {
    private fun encode(g:PersonalGoal)=JSONArray(listOf(g.aim.name,g.key,g.start,g.target,g.since))
    private fun goal(a:JSONArray)=PersonalGoal(Aim.valueOf(a.getString(0)),a.getString(1),
        a.getInt(2),a.getInt(3),a.getLong(4)).also{require(it.valid())}
    fun write(p:PersonalPath)=JSONObject().apply{
        val l=p.log
        put("through",l.through)
        put("moves",JSONArray().apply{
            for((k,m) in l.moves)put(JSONArray(listOf(k,m.days,m.points,m.best,m.load,m.plans)))
        })
        put("sport",JSONArray(l.sport.toList()))
        put("english",JSONArray(l.english.toList()))
        put("reviews",JSONArray(l.repeats.toList()))
        put("sessions",l.sessions)
        put("gym",p.gymPlan)
        put("study",p.studyPlan)
        put("active",JSONArray(p.active.map{encode(it)}))
        put("medals",JSONArray(p.medals.map{encode(it.goal).put(it.day)}))
        put("prizes",JSONArray(p.prizes.toList()))
        put("badge",p.badge)
        put("extra",p.extraStudy)
    }
    fun read(o:JSONObject):PersonalPath{
        fun <T> rows(name:String,max:Int,f:(JSONArray,Int)->T):List<T>{
            val a=o.getJSONArray(name)
            require(a.length()<=max)
            return List(a.length()){f(a,it)}
        }
        val through=o.getLong("through").also{require(it in 0..4000000)}
        fun days(name:String)=rows(name,100000){a,i->a.getLong(i).also{require(it in 1..through)}}.toSet()
        val moves=rows("moves",allEx.size){arr,i->
            val a=arr.getJSONArray(i)
            val key=a.getString(0)
            val e=allEx.getValue(key)
            val m=PracticeRecord(a.getInt(1),a.getInt(2),a.getInt(3),a.getInt(4),a.getInt(5))
            require(e.physical && m.days in 1..100000 && m.points in m.days*3..m.days*5 &&
                m.best in 0..9999 && m.load in 0..5000 && (e.weighted || m.load==0) && m.plans in 0..m.days)
            key to m
        }
        val l=PracticeLog(through,moves.toMap(),days("sport"),days("english"),days("reviews"),o.getInt("sessions"))
        require(l.sessions in 0..20000000 && l.english.containsAll(l.repeats) && l.moves.size==moves.size)
        val medals=rows("medals",Aim.values().size*(allEx.size+1)){arr,i->
            val a=arr.getJSONArray(i)
            Medal(goal(a),a.getLong(5)).also{require(it.day in it.goal.since..4000000L)}
        }
        val prizes=rows("prizes",personalPrizes.size){a,i->a.getInt(i).also{require(it in personalPrizes.indices)}}
        var p=PersonalPath(l,o.getInt("gym"),o.getInt("study"),medals=medals,prizes=prizes.toSet(),
            badge=o.getInt("badge"),extraStudy=o.getLong("extra"))
        require(p.gymPlan in 1..7 && p.studyPlan in 1..7 && (p.badge==-1 || p.badge in p.prizes) &&
            p.extraStudy in 0..4000000 && medals.distinctBy{it.goal.track}.size==medals.size && prizes.size==p.prizes.size)
        for(g in rows("active",8){a,i->goal(a.getJSONArray(i))}){
            require(p.canStart(g))
            p=p.copy(active=p.active+g)
        }
        return p
    }
}

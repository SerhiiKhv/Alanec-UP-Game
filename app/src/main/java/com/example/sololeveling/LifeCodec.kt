package com.example.sololeveling

import org.json.JSONArray
import org.json.JSONObject

internal object LifeCodec {
    fun write(l:Life)=JSONObject().apply {
        put("v",4)
        put("path",PathCodec.write(l.path))
        put("training",WorkoutCodec.write(l.book))
        put("topics",JSONArray(l.topics))
        put("selection",l.selectedTopic)
        put("sets",JSONArray().apply { for(s in l.sets)put(JSONArray().put(s.date).put(s.key).put(s.count).put(s.load).put(s.session)) })
        put("feedback",JSONArray().apply {for(f in l.feedback)put(JSONArray().put(f.date).put(f.key).put(f.effort))})
        put("adaptive",l.adaptive)
        put("rest",JSONArray(l.restDays.toList()))
        put("pause",l.pause)
        put("until",l.until)
        put("words",JSONArray().apply {for(c in l.cards)put(JSONArray().put(c.en).put(c.ua).put(c.stage).put(c.due).put(c.first).put(c.seen).put(c.passed).put(c.topic))})
        put("day",l.translationDay)
        put("translated",JSONArray(l.translations.toList()))
    }.toString()
    fun read(text:String?):Life {
        if(text==null)return Life()
        val o=JSONObject(text)
        val version=o.getInt("v")
        require(version in 1..4)
        fun <T> rows(name:String,max:Int,read:(JSONArray)->T):List<T>{
            val a=o.getJSONArray(name)
            require(a.length()<=max)
            return List(a.length()){read(a.getJSONArray(it))}
        }
        fun dates(name:String,max:Int,range:LongRange):Set<Long>{
            val a=o.getJSONArray(name)
            require(a.length()<=max)
            return List(a.length()) { a.getLong(it).also { n->require(n in range) } }.toSet()
        }
        val sets=rows("sets",12000){a->
            WorkSet(a.getLong(0),a.getString(1),a.getInt(2),a.getInt(3),if(version>=3)a.getLong(4) else 0L).also {
                val ex=allEx.getValue(it.key)
                require(it.date in 1..4000000 && ex.physical && it.count in 1..9999 && it.load in 0..5000 && (ex.weighted || it.load==0))
            }
        }
        val feedback=rows("feedback",2000){a->
            Feedback(a.getLong(0),a.getString(1),a.getInt(2)).also {
                require(it.date in 1..4000000 && allEx.getValue(it.key).physical && it.effort in 0..2)
            }
        }
        val cards=rows("words",MAX_CARDS){a->
            NoteCard(a.getString(0),a.getString(1),a.getInt(2),a.getLong(3),a.getLong(4),a.getLong(5),a.getLong(6),
                if(version==1)PREVIOUS_WORDS else a.getString(7)).also {
                require(it.en.isNotBlank() && it.ua.isNotBlank() && it.en.length<=60 && it.ua.length<=100 && it.stage in 0..5)
                require(listOf(it.due,it.first,it.seen,it.passed).all { n->n in 0..4000000 })
            }
        }
        val topics=if(version==1)cards.map { it.topic }.distinct() else {
            val a=o.getJSONArray("topics")
            require(a.length()<=MAX_TOPICS)
            List(a.length()){a.getString(it)}
        }
        val selection=if(version==1)topics.firstOrNull().orEmpty() else o.getString("selection")
        require(topics.all { it.isNotEmpty() && it==it.topicName() && it.length<=TOPIC_LIMIT && it.none(Char::isISOControl) })
        require(topics.distinctBy { it.lowercase() }.size==topics.size)
        require(selection.isEmpty() || selection in topics)
        require(cards.all{it.topic in topics})
        require(cards.distinctBy{it.topic to it.en.lowercase()}.size==cards.size)
        return Life(sets,feedback,o.getBoolean("adaptive"),dates("rest",120,1L..4000000),
            o.getInt("pause").also { require(it in 0..3600) },o.getLong("until").also { require(it>=0) },
            cards,o.getLong("day"),dates("translated",phrases.size,0L..phrases.lastIndex.toLong()).map{it.toInt()}.toSet(),topics,selection,
            if(version>=3)WorkoutCodec.read(o.getJSONObject("training"),sets) else WorkoutBook(),
            if(version>=4)PathCodec.read(o.getJSONObject("path")) else PersonalPath())
    }
}

package com.example.sololeveling

import org.json.JSONObject
import org.json.JSONArray

internal object DistrictCodec {
    fun write(s:DistrictState):JSONObject=JSONObject().apply {
        put("bank",s.bank);put("goal",s.goal)
        put("beds",JSONArray().also { arr->s.beds.forEach { b->
            arr.put(if(b==null) JSONObject.NULL else JSONObject().put("crop",b.crop.name).put("ready",b.ready))
        } })
        put("jobDay",s.jobDay);put("job",s.job?.name.orEmpty());put("done",s.done)
        put("prayer",s.prayer);put("charges",s.charges);put("curse",s.curse)
        put("known",s.known);put("prepared",s.prepared);put("owned",s.owned);put("mount",s.mount)
        put("arenaDay",s.arenaDay);put("wins",s.wins)
    }
    fun read(root:JSONObject):DistrictState {
        if(!root.has("district"))return DistrictState()
        val o=root.getJSONObject("district")
        fun number(key:String,max:Int=Int.MAX_VALUE)=o.get(key).toString().toInt().also { require(it in 0..max) }
        val beds=o.getJSONArray("beds")
        require(beds.length()==3)
        return DistrictState(number("bank"),number("goal"), List(3){ i->
            if(beds.isNull(i))null else beds.getJSONObject(i).let {
                Bed(Crop.valueOf(it.getString("crop")),it.getLong("ready").also { t->require(t>0) })
            }
        },o.getLong("jobDay"),o.getString("job").takeIf{it.isNotEmpty()}?.let{Errand.valueOf(it)},o.getBoolean("done"),
            number("prayer",2),number("charges",3),number("curse",3),number("known",7),number("prepared",3),
            number("owned",7),number("mount",2),o.getLong("arenaDay"),number("wins",3)).also {
            require(it.jobDay>=0 && it.arenaDay>=0 && (!it.done || it.job!=null))
            require((it.prayer==0)==(it.charges==0) && it.owned and 1==1 && it.owned and (1 shl it.mount)!=0)
            require(it.prepared==0 || it.known and (1 shl (it.prepared-1))!=0)
        }
    }
}

package com.example.sololeveling

/** A transient presentation event. No reward or saved progress is ever applied by the UI. */
internal data class HeroMoment(val title:String,val detail:String,val icon:Int,val color:Int=0xffffd887.toInt())

internal data class HeroGrowth(val level:Int,val combat:Int,val build:CombatBuild,val records:CombatRecords,
                               val form:PathForm?,val catalog:Set<Int>){
    fun changes(next:HeroGrowth):List<HeroMoment> = buildList {
        if(next.level>level)add(HeroMoment("Новий рівень","Розвиток героя  ·  $level → ${next.level}",R.drawable.fx_levelup))
        if(next.combat>combat)add(HeroMoment("Бойовий рівень","$combat → ${next.combat}",R.drawable.gem_swords,0xffffa779.toInt()))
        if(next.build.learned!=build.learned)for((id,n) in next.build.learned){
            val before=build.learned[id] ?: 0
            val skill=SkillBook.byId[id] ?: continue
            if(n>before)add(HeroMoment(when(n){
                1->"Вивчено навичку"
                5->"Навичку опановано"
                else->"Навичку посилено"
            },"${skill.name}  ·  $n / 5",skillIconResource(id),0xffc39bff.toInt()))
        }
        if(build.learned!=next.build.learned || records!=next.records || form!=next.form){
            for(path in PathForm.values()){
                val stage=path.stage(next.build,next.records)
                val chosen=next.form==path && form!=path
                if(stage>0 && (chosen || stage>path.stage(build,records))){
                    val title=if(stage==2)path.finalTitle else path.title
                    add(HeroMoment(if(next.form==path)"Пробудження" else "Відкрито пробудження",
                        "${path.branch.label}  ·  $title",R.drawable.skill_awakening,path.color))
                }
            }
        }
        if(catalog!=next.catalog){
            val before=Armory(catalog=catalog)
            val after=Armory(catalog=next.catalog)
            for(look in wardrobe)if(!before.complete(look) && after.complete(look))
                add(HeroMoment("Комплект зібрано","«${look.title}»  ·  8 / 8. Закріпи образ у примірочній.",look.face))
        }
    }
}

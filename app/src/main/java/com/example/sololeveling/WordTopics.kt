package com.example.sololeveling

internal const val PREVIOUS_WORDS="Мій словник"
internal const val MAX_CARDS=2000
internal const val MAX_TOPICS=200
internal const val TOPIC_LIMIT=40

// Empty selection means all topics. A card must always belong to one named topic.
internal fun String.topicName()=trim().replace(Regex("\\s+")," ")
internal fun Life.topicError(raw:String,old:String?=null):String? {
    val name=raw.topicName()
    return when {
        name.isBlank()->"Введи назву теми."
        name.length>TOPIC_LIMIT || name.any { it.isISOControl() }->"Назва має містити до $TOPIC_LIMIT символів."
        name.equals("Усі теми",true)->"Вибери іншу назву для теми."
        topics.any { it!=old && it.lowercase()==name.lowercase() }->"Така тема вже є."
        old==null && topics.size>=MAX_TOPICS->"Досягнуто ліміту тем ($MAX_TOPICS)."
        else->null
    }
}
internal fun Life.createTopic(raw:String):Life {
    if(topicError(raw)!=null)return this
    val name=raw.topicName()
    return copy(topics=topics+name,selectedTopic=name)
}
internal fun Life.renameTopic(old:String,raw:String):Life {
    if(old !in topics || topicError(raw,old)!=null)return this
    val name=raw.topicName()
    return copy(topics=topics.map { if(it==old)name else it },
        cards=cards.map { if(it.topic==old) it.copy(topic=name) else it },
        selectedTopic=if(selectedTopic==old)name else selectedTopic)
}
internal fun Life.dropTopic(name:String):Life {
    if(name !in topics)return this
    return copy(topics=topics-name,cards=cards.filterNot { it.topic==name },
        selectedTopic=if(selectedTopic==name)"" else selectedTopic)
}
internal fun Life.chooseTopic(name:String)=if(name.isEmpty() || name in topics) copy(selectedTopic=name) else this
internal val Life.deck get()=if(selectedTopic.isEmpty())cards else cards.filter { it.topic==selectedTopic }
internal val NoteCard.cardKey get()="${topic.length}:$topic$en"
internal fun Life.wordError(old:NoteCard?,topic:String,en:String,ua:String):String? {
    val a=en.trim()
    val b=ua.trim()
    return when {
        topic !in topics -> "Обери тему."
        old==null && cards.size>=MAX_CARDS -> "У словнику вже $MAX_CARDS слів."
        a.isBlank() || b.isBlank() -> "Введи слово та переклад."
        a.length>60 || b.length>100 || (a+b).any{it.isISOControl()} -> "До 60 символів для слова й 100 для перекладу."
        cards.any { it.topic==topic && it!=old && it.en.lowercase()==a.lowercase() } -> "Це слово вже є в темі «$topic»."
        else -> null
    }
}
internal fun Life.edit(old:NoteCard?,en:String,ua:String,topic:String=old?.topic ?: selectedTopic):Life {
    if(wordError(old,topic,en,ua)!=null)return this
    val a=en.trim()
    val b=ua.trim()
    val fresh=NoteCard(a,b,topic=topic)
    return if(old==null)copy(cards=listOf(fresh)+cards) else copy(cards=cards.map {
        if(it!=old)it else if(a.equals(old.en,true))old.copy(en=a,ua=b,topic=topic) else fresh
    })
}

internal data class WordBatch(val cards:List<NoteCard> = emptyList(),val repeats:Int=0,val error:String?=null)
private val separator=Regex("\\t+|\\s+[-–—]\\s+|[=;–—]")
internal fun Life.parseWords(topic:String,input:String):WordBatch {
    if(topic !in topics)return WordBatch(error="Обери тему.")
    val seen=cards.filter { it.topic==topic }.associate { it.en.lowercase() to it.ua }.toMutableMap()
    val additions=mutableListOf<NoteCard>()
    var repeats=0
    for((index,row) in input.lineSequence().withIndex()){
        if(row.isBlank())continue
        val parts=separator.split(row,2)
        val en=parts[0].trim()
        val ua=parts.getOrNull(1)?.trim().orEmpty()
        fun invalid(msg:String)=WordBatch(error="Рядок ${index+1} · $msg")
        if(en.isBlank() || ua.isBlank())return invalid("введи слово й переклад через тире.")
        if(en.length>60 || ua.length>100 || (en+ua).any {it.isISOControl()})
            return invalid("до 60 символів для слова й 100 для перекладу.")
        val key=en.lowercase()
        val known=seen[key]
        if(known!=null){
            if(!known.equals(ua,true))return invalid("«$en» має інший переклад у цій темі.")
            repeats++
        }else{
            if(cards.size+additions.size>=MAX_CARDS)return invalid("ліміт словника — $MAX_CARDS слів.")
            seen[key]=ua
            additions+=NoteCard(en,ua,topic=topic)
        }
    }
    return WordBatch(additions,repeats)
}
internal fun Life.addWords(topic:String,input:String):Life {
    val batch=parseWords(topic,input)
    if(batch.error!=null || batch.cards.isEmpty())return this
    return copy(cards=batch.cards+cards)
}
// Exclude every known meaning of the prompt, even when a synonym shares it.
internal class QuizPool(cards:List<NoteCard>) {
    private val translations=cards.map { it.ua }.distinctBy { it.lowercase() }
    private val meanings=cards.groupBy { it.en.lowercase() }.mapValues { (_,rows)->
        rows.map { it.ua.lowercase() }.toSet()
    }
    fun canAsk(word:NoteCard)=translations.size>meanings.getValue(word.en.lowercase()).size
    fun answersFor(word:NoteCard):List<String> {
        val valid=meanings.getValue(word.en.lowercase())
        return (translations.filterNot { it.lowercase() in valid }.shuffled().take(3)+word.ua).shuffled()
    }
}

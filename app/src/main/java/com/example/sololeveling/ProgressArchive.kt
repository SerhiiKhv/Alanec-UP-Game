package com.example.sololeveling

import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.time.LocalDate
import java.util.Base64

internal typealias Fields = Map<String,Any>

internal class ProgressValues {
    val fields=linkedMapOf<String,Any>()
    fun putString(k:String,v:String)=apply { fields[k]=v }
    fun putInt(k:String,v:Int)=apply { fields[k]=v }
    fun putBoolean(k:String,v:Boolean)=apply { fields[k]=v }
}

internal object ProgressCodec {
    const val header="ALANEC_LIFE_UP_BACKUP_V2"
    const val seal="progressSeal"
    const val MAX_BYTES=16*1024*1024
    private val types = mapOf(
        'i' to "xp combatXp cStr cEnd cInt cDisc prevBest streak bestStreak questsDone physDone engDone perfectDays bossWins dayLevel weekLevel gearFocus examIdx diff dayDiff weekDiff customSeq wkXp wkGold wkQuests remMMin remEMin",
        'b' to "penalty reportPending remMOn remEOn remBossOn remWOn",
        's' to "battleWorldV1 lastFull day week todayKeys hist done bossDone playerName gear marketDaily marketWeekly grants bossGrants examDay examDone disabled customs lastReport journal armoryV1 lifeV1"
    ).flatMap { (kind,keys)->keys.split(' ').map { it to kind } }.toMap()
    private val baseKeys="xp cStr cEnd cInt cDisc day week gear playerName done questsDone".split(' ')
    private fun type(v:Any)=when(v){ is Int->'i';is Boolean->'b';is String->'s';else->error("type") }
    fun body(fields:Fields)=buildString {
        for((key,value) in fields.toSortedMap()) {
            append(type(value)).append('\t').append(key).append('\t')
            append(if(value is String) escBackup(value).replace("\r","\\r") else value.toString()).append('\n')
        }
    }
    fun checksum(body:String):String=Base64.getEncoder().encodeToString(
        MessageDigest.getInstance("SHA-256").digest(body.toByteArray()))
    fun encode(fields:Fields):String {
        val data=body(fields)
        return "$header\n${checksum(data)}\n$data"
    }
    fun parse(text:String):Fields?=runCatching {
        require(text.length<=MAX_BYTES)
        val normalized=text.removePrefix("\uFEFF").replace("\r\n","\n")
        val version=normalized.substringBefore('\n')
        val old=version==BACKUP_HEADER
        require(old || version==header)
        val rest=normalized.substringAfter('\n')
        val data=if(old)rest else rest.substringAfter('\n')
        if(!old) require(checksum(data)==rest.substringBefore('\n'))
        val fields=linkedMapOf<String,Any>()
        for(line in data.removeSuffix("\n").split('\n')){
            val p=line.split('\t',limit=3)
            require(p.size==3 && p[1] !in fields && p[0].single()==types[p[1]])
            fields[p[1]]=when(p[0]){
                "i" -> p[2].toInt()
                "b" -> p[2].toBooleanStrict()
                else -> unescBackup(p[2])
            }
        }
        validate(fields,old)
        fields
    }.getOrNull()

    fun checked(raw:Map<String,*>):Fields?=runCatching {
        val fields=raw.filterKeys { it in types }.mapValues { requireNotNull(it.value) }
        val legacy=seal !in raw
        if(!legacy)require(raw[seal]==checksum(body(fields)))
        validate(fields,legacy)
        fields
    }.getOrNull()

    private fun validate(fields:Fields,legacy:Boolean) {
        require(fields.keys.containsAll(baseKeys))
        require(fields.all { (k,v)->types[k]==type(v) })
        if("lifeV1" in fields) {
            LifeCodec.read(fields.getValue("lifeV1") as String)
            require(!legacy && types.keys==fields.keys)
        } else if("armoryV1" in fields) require(!legacy && fields.keys==types.keys-"lifeV1")
        else if("marketWeekly" in fields) require(fields.keys.containsAll(types.keys-"armoryV1"-"lifeV1"))
        for(k in listOf("xp","combatXp","cStr","cEnd","cInt","cDisc","questsDone"))
            require((fields[k] as? Int ?: 0)>=0)
        for(k in listOf("diff","dayDiff","weekDiff")) require((fields[k] as? Int ?: 1) in 0..2)
        for(k in listOf("remMMin","remEMin"))require((fields[k] as? Int ?: 0) in 0..1439)
        LocalDate.parse(fields.getValue("day") as String)
        val raw=fields.getValue("gear") as String
        val gear=GearData.decode(raw)
        require(raw==gear.encode() && gear.nextId>0 && gear.gold>=0 && gear.shards>=0)
        require(gear.items.map { it.id }.distinct().size==gear.items.size)
        require(gear.items.count { it.eq }==gear.items.worn().size)
        require(gear.items.all { it.id in 1 until gear.nextId && it.slot in 0..7 && it.tier in 0..4 &&
            it.upg in 0..5 && it.dur in 0..100 && it.quality in 1..200 })
        Armory.read(fields["armoryV1"] as? String,gear)
        (fields["battleWorldV1"] as? String)?.let { BattleStorage.strict(it) }
    }
}

internal data class RestorePoint(val file:File,val fields:Fields) {
    val time get()=file.lastModified()
    val level get()=RealLifeProgress(xp=fields["xp"] as Int,examIndex=fields["examIdx"] as? Int ?: -1).level
    val reason get()=when(file.name.substringBefore('-')){
        "install" -> "До оновлення"
        "restore" -> "До відновлення"
        "manual" -> "Ручна копія"
        "bulk" -> "До розбирання"
        "current.sav" -> "Останній стан"
        else -> "Автоматична"
    }
}

/** One rolling mirror plus six historical checkpoints. Publish before pruning. */
internal class ProgressArchive(private val dir:File) {
    private val mirror=File(dir,"current.sav")
    private fun files()=dir.listFiles().orEmpty().filter { it.extension=="sav" }.sortedByDescending { it.lastModified() }
    fun hasFiles()=files().isNotEmpty()
    private fun read(file:File)=runCatching {
        require(file.length() in 1..ProgressCodec.MAX_BYTES.toLong())
        ProgressCodec.parse(file.readText())?.let { RestorePoint(file,it) }
    }.getOrNull()
    fun list()=files().mapNotNull(::read)
    fun newest()=files().firstNotNullOfOrNull(::read)
    private fun publish(dest:File,text:String) {
        val bytes=text.toByteArray()
        require(bytes.size<=ProgressCodec.MAX_BYTES)
        dir.mkdirs()
        val tmp=File.createTempFile("saving-",".tmp",dir)
        try {
            FileOutputStream(tmp).use { it.write(bytes);it.fd.sync() }
            Files.move(tmp.toPath(),dest.toPath(),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE)
        } finally { tmp.delete() }
    }
    fun checkpoint(fields:Fields,reason:String) {
        val text=ProgressCodec.encode(fields)
        require(ProgressCodec.parse(text)!=null)
        val dest=File(dir,"$reason-${System.currentTimeMillis()}-${System.nanoTime()}.sav")
        publish(dest,text)
        check(read(dest)!=null)
        files().filter { it!=mirror && it!=dest }.drop(5).forEach { it.delete() }
    }
    fun auto(fields:Fields) {
        val last=files().firstOrNull { it!=mirror }
        val now=System.currentTimeMillis()
        if(last==null || now-last.lastModified()>=6*60*60*1000L || last.lastModified()>now)
            checkpoint(fields,"auto")
        publish(mirror,ProgressCodec.encode(fields))
    }
}

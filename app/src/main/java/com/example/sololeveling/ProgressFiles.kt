package com.example.sololeveling

import android.content.Context
import java.io.File
import java.util.concurrent.Executors

internal class ProgressFiles(private val ctx:Context) {
    private val sp=ctx.getSharedPreferences("sl",Context.MODE_PRIVATE)
    private val vault=ProgressArchive(File(ctx.noBackupFilesDir,"history"))
    private val meta=ctx.getSharedPreferences("meta",Context.MODE_PRIVATE)
    companion object {
        private val io=SaveQueue(Executors.newSingleThreadExecutor { Thread(it,"Alanec-save") })
    }
    private fun <T> serial(action:()->T)=io.serial(action)
    private fun write(fields:Fields,clear:Boolean=false):Boolean {
        val edit=sp.edit()
        if(clear)edit.clear()
        for((k,v) in fields)when(v){
            is Int->edit.putInt(k,v)
            is String->edit.putString(k,v)
            is Boolean->edit.putBoolean(k,v)
        }
        edit.putString(ProgressCodec.seal,ProgressCodec.checksum(ProgressCodec.body(fields)))
        return edit.commit()
    }
    @Volatile var warning:String?=null
        private set
    private var last:Fields?=null
    fun drain() = io.drain()

    // Only the worker reads or changes last. A failed write must not suppress the next retry.
    fun persist(sync:Boolean,snapshot:()->Fields) {
        val action = {
            runCatching {
                val fields=snapshot()
                if(last!=fields) {
                    check(write(fields))
                    last=fields
                    runCatching { vault.auto(fields) }.onFailure {
                        warning="Не вдалося створити локальну копію. Перевір вільне місце."
                    }
                }
                Unit
            }.onFailure {
                last=null
                warning="Не вдалося записати прогрес. Перевір вільне місце."
            }
            Unit
        }
        if(sync)serial(action) else io.enqueue(action)
    }
    // Called before any typed preference access or daily rollover. The old APK cannot run
    // at install time, so checkpoint its untouched data on the first launch after updating.
    fun prepare():Boolean=serial {
        val raw=sp.all
        val prior=ProgressCodec.checked(raw)
        val update=runCatching { ctx.packageManager.getPackageInfo(ctx.packageName,0).lastUpdateTime }.getOrDefault(0L)
        if(prior==null) {
            val point=vault.newest()
            if(point!=null) {
                if(!write(point.fields,clear=true))return@serial false
                warning="Пошкоджене збереження відновлено з копії від ${dateLabel(point.time)}."
            } else if(raw.isNotEmpty() || vault.hasFiles() || meta.contains("progressInstall"))return@serial false
        } else if(meta.getLong("progressInstall",-1L)!=update) {
            if(runCatching { vault.checkpoint(prior,"install") }.isFailure) {
                warning="Не вдалося створити копію перед оновленням."
                return@serial true
            }
        }
        if(prior!=null || raw.isNotEmpty())meta.edit().putLong("progressInstall",update).apply()
        true
    }
    fun history()=serial { vault.list() }
    fun checkpoint(reason:String)=runCatching {
        serial { vault.checkpoint(requireNotNull(ProgressCodec.checked(sp.all)),reason) }
    }.isSuccess
    fun restore(text:String,emergency:Boolean=false):Boolean {
        val next=ProgressCodec.parse(text) ?: return false
        return runCatching {
            serial {
                val before=ProgressCodec.checked(sp.all)
                if(!emergency) vault.checkpoint(requireNotNull(before),"restore")
                if(!write(next,clear=true)){
                    if(before!=null) write(before,clear=true)
                    return@serial false
                }
                last=next
                runCatching { vault.auto(next) }
                true
            }
        }.getOrDefault(false)
    }
}

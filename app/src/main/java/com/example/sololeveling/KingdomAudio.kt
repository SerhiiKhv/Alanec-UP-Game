package com.example.sololeveling

import android.content.Context
import android.media.*
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.*

/** Device preferences are independent of character saves and imported backups. */
internal class GameAudio(ctx:Context){
    private val app=ctx.applicationContext
    private val prefs=app.getSharedPreferences("alanec_audio",Context.MODE_PRIVATE)
    private val levels=mutableStateMapOf<Channel,Int>().apply {
        for(c in Channel.values())put(c,prefs.getInt(c.name,c.initial).coerceIn(0,100))
    }
    fun level(c:Channel)=levels.getValue(c)
    fun adjust(c:Channel,value:Int){levels[c]=value.coerceIn(0,100)}
    fun commit(c:Channel){
        prefs.edit().putInt(c.name,level(c)).apply()
        c.test?.let { play(it) }
    }
    var preview by mutableStateOf<Climate?>(null)
    var cellar by mutableStateOf(false)
    var forge by mutableStateOf(false)
    private var output:KingdomPlayer?=null
    fun play(sound:EffectSound){
        val bus=if(sound.combat)Channel.BATTLE else Channel.UI
        output?.effect(sound,level(bus)/100f)
    }
    fun open(){
        if(output==null)output=runCatching { KingdomPlayer(app) }.getOrNull()
    }
    fun close(){output?.release();output=null}
    fun mix(plan:SoundPlan,air:Climate){
        val music=level(Channel.MUSIC)/100f
        val ambience=level(Channel.AMBIENCE)/100f
        output?.mix(plan,air,music,ambience,Channel.values().any { level(it)>0 })
    }
}

private class KingdomPlayer(private val app:Context){
    private val handler=Handler(Looper.getMainLooper())
    private val manager=app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val attrs=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val fx=SoundPool.Builder().setAudioAttributes(attrs).setMaxStreams(5).build()
    private val samples=EffectSound.values().associateWith { fx.load(app,it.clip,1) }
    private var pageStream=0
    private val streams=mutableMapOf<Int,Voice>()
    private var ownsFocus=false
    private var audible=false
    private var duck=1f
    private var closed=false
    private val focus=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attrs).setOnAudioFocusChangeListener({ change->
            if(ownsFocus && !closed){
                duck=if(change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK).2f else 1f
                audible=change==AudioManager.AUDIOFOCUS_GAIN || duck<1f
                if(!audible){
                    fx.autoPause()
                    streams.values.forEach { it.pause() }
                } else schedule()
            }
        },handler).build()
    private var wanted=emptyMap<Int,Float>()
    private var score=Score.HOME
    private var nextMusic=0L
    private val failed=mutableSetOf<Int>()
    private inner class Voice(val id:Int,val looping:Boolean) {
        val player=MediaPlayer()
        var ready=false
        var gain=0f
        var finished=false
        fun load(){
            player.setAudioAttributes(attrs)
            player.setVolume(0f,0f)
            app.resources.openRawResourceFd(id).use { player.setDataSource(it.fileDescriptor,it.startOffset,it.length) }
            player.isLooping=looping
            player.setOnErrorListener { _,_,_-> failed+=id;finished=true;schedule();true }
            player.setOnPreparedListener { ready=true;schedule() }
            player.setOnCompletionListener {
                finished=true
                if(!looping && id==score.clip)nextMusic=SystemClock.uptimeMillis()+score.restMs
                schedule()
            }
            player.prepareAsync()
        }
        fun pause(){if(ready && !finished)runCatching { player.pause() }}
        fun dispose(){
            player.setOnPreparedListener(null)
            player.setOnCompletionListener(null)
            player.setOnErrorListener(null)
            player.release()
        }
    }
    fun effect(sound:EffectSound,gain:Float){
        if(audible && gain>0f && !closed){
            val v=gain*duck
            if(sound==EffectSound.PAPER && pageStream!=0)fx.stop(pageStream)
            val stream=fx.play(samples.getValue(sound),v,v,1,0,1f)
            if(sound==EffectSound.PAPER)pageStream=stream
        }
    }
    fun mix(plan:SoundPlan,air:Climate,music:Float,ambience:Float,enabled:Boolean){
        if(!enabled){
            stopAll()
            return
        }
        if(!ownsFocus){
            ownsFocus=manager.requestAudioFocus(focus)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            audible=ownsFocus
        }
        if(score!=plan.score){score=plan.score;nextMusic=0L}
        wanted=buildMap {
            if(music>0f)put(score.clip,music*.81f)
            if(ambience>0f)for((place,gain) in plan.layers(air))if(gain>0f)put(place.clip,ambience*gain)
        }
        schedule()
    }
    // Only run while fading, starting a stream or waking from a musical rest.
    private val tick=Runnable { update() }
    private fun schedule(wait:Long=0){
        handler.removeCallbacks(tick)
        if(!closed && audible)handler.postDelayed(tick,wait)
    }
    private fun update(){
        val now=SystemClock.uptimeMillis()
        var fading=false
        val iter=streams.iterator()
        while(iter.hasNext()){
            val (id,voice)=iter.next()
            val target=(wanted[id] ?: 0f)*duck
            voice.gain+=(target-voice.gain).coerceIn(-.028f,.022f)
            if(voice.finished || (target==0f && (voice.gain==0f || !voice.ready))){
                voice.dispose()
                iter.remove()
            }else if(voice.ready){
                runCatching {
                    voice.player.setVolume(voice.gain,voice.gain)
                    if(!voice.player.isPlaying)voice.player.start()
                }.onFailure { failed+=id;voice.finished=true }
                if(voice.gain!=target || voice.finished)fading=true
            }
        }
        for(id in wanted.keys){
            if(id in streams || id in failed || (id==score.clip && now<nextMusic))continue
            val v=runCatching { Voice(id,id!=score.clip) }.getOrNull() ?: continue
            runCatching { v.load();streams[id]=v }.onFailure { v.dispose();failed+=id }
        }
        if(fading)schedule(50)
        else if(nextMusic>now && score.clip in wanted)schedule(nextMusic-now)
    }
    private fun stopAll(){
        handler.removeCallbacks(tick)
        streams.values.forEach { it.dispose() }
        streams.clear()
        fx.autoPause()
        if(ownsFocus)manager.abandonAudioFocusRequest(focus)
        ownsFocus=false
        audible=false
    }
    fun release(){closed=true;stopAll();fx.release()}
}

@Composable
internal fun KingdomAudio(g:Game,tab:Int,page:String,arena:Boolean){
    val audio=g.audio
    val owner=LocalLifecycleOwner.current
    var running by remember { mutableStateOf(false) }
    var session by remember { mutableIntStateOf(0) }
    DisposableEffect(owner,audio){
        val listener=LifecycleEventObserver { _,event->
            when(event){
                Lifecycle.Event.ON_RESUME->{audio.open();session++;running=true}
                Lifecycle.Event.ON_PAUSE->{running=false;audio.close()}
                else->Unit
            }
        }
        owner.lifecycle.addObserver(listener)
        onDispose { owner.lifecycle.removeObserver(listener);audio.close() }
    }
    val air=(if(tab==0)audio.preview else null) ?: climate(LocalWorldTime.current)
    val fight=g.arenaWorld.battle
    val deep=tab==2 && (audio.cellar || fight?.depths!=null || fight?.rift?.type==RiftType.DUNGEON)
    val plan=soundPlan(tab,if(audio.forge)"forge" else page,arena,deep,air)
    val levels=Channel.values().map { audio.level(it) }
    LaunchedEffect(session,running,plan,air,levels){if(running)audio.mix(plan,air)}

    val gear=g.gear
    val worn=remember(gear.items){gear.items.filter { it.eq }.map { it.id }.sorted()}
    val result=g.arenaWorld.result
    val cue=AudioSnapshot(tab,page,gear.gold,worn,g.receipt,g.award,result)
    var last by remember { mutableStateOf(cue) }
    LaunchedEffect(cue){
        if(running)cue.changes(last).forEach { audio.play(it) }
        last=cue
    }
}

internal data class AudioSnapshot(val tab:Int,val page:String,val gold:Int,val worn:List<Int>,
                                  val receipt:RewardReceipt?,val award:Award?,val result:BattleResult?){
    fun changes(old:AudioSnapshot)=buildList {
        if(page!=old.page && (page.isNotEmpty() || tab==3))add(EffectSound.DOOR)
        else if(tab!=old.tab && (tab==1 || tab==4))add(EffectSound.PAPER)
        if(worn!=old.worn)add(EffectSound.ARMOR)
        if(receipt!=null && receipt!==old.receipt)add(EffectSound.QUEST)
        else if(gold!=old.gold && result==null)add(EffectSound.COIN)
        if((award!=null && award!=old.award) ||
            (result!=null && result!=old.result && result.won && !result.training))add(EffectSound.REWARD)
    }
}

package com.example.sololeveling

import org.json.JSONArray
import org.json.JSONObject

/** Separate versioned field. Existing save/backup keys and GearData are unchanged. */
internal object BattleStorage {
    private fun obj(vararg pairs: Pair<String,Any?>): JSONObject = JSONObject().apply { pairs.forEach { (k,v)->put(k,v ?: JSONObject.NULL) } }
    private fun <T> arr(values: Iterable<T>, convert: (T)->Any): JSONArray = JSONArray().apply { values.forEach { put(convert(it)) } }
    private fun objects(o: JSONObject,k: String): List<JSONObject> = o.optJSONArray(k)?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } } ?: emptyList()
    private fun strings(o: JSONObject,k: String): List<String> = o.optJSONArray(k)?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()
    private fun ints(o: JSONObject,k: String): List<Int> = o.optJSONArray(k)?.let { a -> (0 until a.length()).map { a.getInt(it) } } ?: emptyList()
    private fun intMap(o: JSONObject,k: String): Map<String,Int> {
        val v=o.optJSONObject(k) ?: return emptyMap()
        return v.keys().asSequence().associateWith { v.getInt(it) }
    }
    private fun encodeRift(r: Rift): JSONObject = obj("id" to r.id,"type" to r.type.name,"lv" to r.level,"born" to r.born,"ends" to r.ends,"seed" to r.seed,"tries" to r.attempts,
        "danger" to r.danger,"trail" to r.trial?.trail?.name,"step" to r.trial?.step)
    private fun rift(o: JSONObject): Rift = Rift(o.getString("id"),RiftType.valueOf(o.getString("type")),o.getInt("lv").coerceIn(1,100),
        o.getLong("born"),o.getLong("ends"),o.getLong("seed"),o.getInt("tries").coerceIn(0,3),
        Trail.values().find{it.name==o.optString("trail")}?.let { Trial(it,o.optInt("step").coerceIn(1,10000000)) },o.optInt("danger",-1).also { require(it in -1..100) })
    private fun encodeFighter(u: Fighter): JSONObject = obj("id" to u.id,"role" to u.role.name,"maxHp" to u.maxHp,"hp" to u.hp,"maxMp" to u.maxMp,"mp" to u.mp,
        "atk" to u.atk,"magic" to u.magic,"def" to u.defense,"res" to u.resist,"speed" to u.speed,"crit" to u.crit,
        "cdmg" to u.critDamage,"dodge" to u.dodge,"acc" to u.accuracy,"resist" to u.resistance,"gauge" to u.gauge,
        "charge" to u.charge,"nextCast" to u.nextCast,"fury" to u.furyStart,"mark" to u.mark?.name,"markTurns" to u.markTurns,"shield" to u.shield,"turns" to u.turns,"effects" to arr(u.statuses) { obj("type" to it.effect.name,"power" to it.power,"turns" to it.turns) })
    private fun fighter(o: JSONObject): Fighter = Fighter(o.getString("id"),EnemyRole.valueOf(o.getString("role")),o.getInt("maxHp"),o.getInt("hp"),
        o.getInt("maxMp"),o.getInt("mp"),o.getDouble("atk"),o.getDouble("magic"),o.getDouble("def"),o.getDouble("res"),
        o.getDouble("speed"),o.getDouble("crit"),o.getDouble("cdmg"),o.getDouble("dodge"),o.getDouble("acc"),
        o.getDouble("resist"),o.getDouble("gauge"),o.getInt("shield"),objects(o,"effects").map { Status(Effect.valueOf(it.getString("type")),it.getDouble("power"),it.getInt("turns")) },o.getInt("turns"),
        DamageType.values().firstOrNull { it.name==o.optString("mark") },o.optInt("markTurns").coerceIn(0,3),o.optInt("fury"),
        o.optInt("charge",-1).also { require(it in -1..2) },o.optInt("nextCast",1).coerceAtLeast(0))
    private fun encodeFight(f: Fight): JSONObject = obj("rift" to encodeRift(f.rift),"units" to arr(f.units, ::encodeFighter),"skills" to JSONObject(f.skills),
        "depthsV1" to f.depths?.encode(),"wave" to f.wave,"status" to f.status.name,"current" to f.current,"seq" to f.sequence,"ht" to f.heroTurns,
        "energy" to f.energy,"pots" to f.potions,"manaPots" to f.manaPotions,"cd" to JSONObject(f.cooldowns),
        "log" to arr(f.log){it},"defends" to f.defends,"dodges" to f.dodges,"dealt" to f.dealt,"taken" to f.taken,
        "survived" to f.survived,"xpBonus" to f.xpBonus,"loot" to f.lootLuck,"goldBonus" to f.goldBonus,"ult" to f.ultimateUsedAt,
        "wardrobe" to f.kit.cosmetic?.name,"showHelm" to f.kit.showHelm,
        "outfit" to f.kit.outfit?.let { items -> arr(items) { it.enc() } },
        "pet" to f.kit.pet?.name,"petRank" to f.kit.petRank,
        "form" to f.kit.form?.name, "stage" to f.kit.tier,"potion" to f.kit.potion?.name,"runes" to arr(f.kit.runes){it.name},
        "omen" to f.omen?.name,"masters" to arr(f.mastered){it},"species" to arr(f.previousSpecies){it})
    private fun fight(o: JSONObject): Fight {
        val units=objects(o,"units").map(::fighter)
        require(units.size>=2 && units.first().id=="hero" && units.first().role==EnemyRole.HERO)
        require(units.all { u -> u.charge==-1 || (u.weakPoint!=null && u.charge in 0..u.responseTurns) })
        require(units.none { it.id==o.getString("current") && it.charge>0 })
        return Fight(rift(o.getJSONObject("rift")),units,intMap(o,"skills").filterKeys { it in SkillBook.byId },
            o.getInt("wave"),FightStatus.valueOf(o.getString("status")),o.getString("current"),o.getInt("seq"),o.getInt("ht"),
            o.getInt("energy"),o.getInt("pots"),o.getInt("manaPots"),intMap(o,"cd"),strings(o,"log"),o.getInt("defends"),o.getInt("dodges"),
            o.getInt("dealt"),o.getInt("taken"),o.getBoolean("survived"),o.getDouble("xpBonus"),o.getDouble("loot"),o.getDouble("goldBonus"),o.optInt("ult",-1),
            Omen.values().firstOrNull { it.name==o.optString("omen") },strings(o,"masters").toSet(),strings(o,"species").toSet(),
            Loadout(strings(o,"runes").mapNotNull { key -> DamageType.values().find{it.name==key} }.take(2),
                Formula.values().find{ !it.rune && it.name==o.optString("potion") },
                PathForm.values().find{it.name==o.optString("form")},o.optInt("stage").coerceIn(0,2),
                Familiar.values().find{it.name==o.optString("pet")},o.optInt("petRank").coerceIn(0,3),
                o.optJSONArray("outfit")?.let { a ->
                    (0 until minOf(GearInfo.slotNames.size,a.length())).mapNotNull { Item.dec(a.optString(it)) }.worn()
                },SetLook.values().firstOrNull { it.name==o.optString("wardrobe") && it!=SetLook.PLAIN },o.optBoolean("showHelm",false)), Depths.read(o)).also { it.checkDepths() }
    }
    private fun encodeRecords(r: CombatRecords): JSONObject = obj("wins" to r.wins,"bosses" to r.bosses,"lowHp" to r.lowHpElite,"defended" to r.defendedBosses,
        "dodges" to r.dodges,"anomaly" to r.anomalyWins,"world" to r.worldWins,"misses" to r.misses,"hints" to arr(r.hints){it})
    private fun records(o: JSONObject): CombatRecords = CombatRecords(o.optInt("wins"),o.optInt("bosses"),o.optInt("lowHp"),o.optInt("defended"),
        o.optInt("dodges"),o.optInt("anomaly"),o.optInt("world"),o.optInt("misses"),ints(o,"hints").filter { it in SkillBook.hints.indices }.toSet())
    private fun encodeBuild(b: CombatBuild): JSONObject = obj("learned" to JSONObject(b.learned),"equipped" to arr(b.equipped){it},
        "revealed" to arr(b.revealed){it},"branches" to arr(b.branches){it.name})
    private fun build(o: JSONObject): CombatBuild {
        val learned=intMap(o,"learned").filter { it.key in SkillBook.byId && it.value in 1..5 }
        return CombatBuild(learned,strings(o,"equipped").distinct().filter { it in learned },
            strings(o,"revealed").filter { it in SkillBook.byId }.toSet(),strings(o,"branches").mapNotNull { n->Branch.values().firstOrNull { it.name==n } }.toSet())
    }
    private fun pouch(o: JSONObject): Pouch {
        val bag = o.optJSONObject("materials") ?: return emptyMap()
        return MaterialDrop.values().map { it.name }.associateWith { bag.optInt(it,0) }.filterValues { it>0 }
    }
    private fun encodeResult(r: BattleResult): JSONObject = obj("won" to r.won,"training" to r.training,"xp" to r.xp,"gold" to r.gold,"artifact" to r.artifact?.enc(),"shards" to r.shards,"eventName" to r.eventName,
        "turns" to r.turns,"dealt" to r.dealt,"taken" to r.taken,"tries" to r.attempts,"hint" to r.droppedHint,
        "patrol" to r.patrol,"invasion" to r.invasion,"materials" to JSONObject(r.materials))
    private fun result(o: JSONObject): BattleResult = BattleResult(o.getBoolean("won"),o.getBoolean("training"),o.optInt("xp"),o.optInt("gold"),
        o.optInt("turns"),o.optInt("dealt"),o.optInt("taken"),o.optInt("tries"),o.optInt("hint",-1),o.optBoolean("invasion",false),pouch(o),o.optInt("shards"),Item.dec(o.optString("artifact","")),o.optString("eventName",""),o.optBoolean("patrol",false))
    private fun readArtisan(o:JSONObject):Artisan {
        val stock=intMap(o,"alchemy").filterValues { it in 0..20 }
        fun owned(name:String)=Formula.values().find { it.name==name && stock.getOrDefault(name,0)>0 }
        return Artisan(stock,owned(o.optString("prepared"))?.takeUnless { it.rune },
            strings(o,"sockets").mapNotNull { owned(it) }.filter { it.rune }.distinct().take(2),
            PathForm.values().find { it.name==o.optString("path") })
    }
    private fun home(e:Estate)=obj("chosen" to e.chosen.name,"traveller" to e.trip?.pet?.name,
        "route" to e.trip?.route?.name,"start" to e.trip?.start,"journeys" to JSONObject(e.journeys),
        "relics" to arr(e.relics){it},"display" to e.display,"cleared" to JSONObject(e.cleared),
        "stamp" to e.stamp,"attempts" to e.attempts,"homeTier" to e.home.name)

    private fun readEstate(root:JSONObject):Estate {
        val o=root.optJSONObject("estate") ?: return Estate()
        fun pet(k:String)=Familiar.values().find { it.name==o.optString(k) }
        fun counters(key:String,keys:List<String>)=intMap(o,key).filter { it.key in keys && it.value in 0..9999999 }
        val e=Estate(home=HomeTier.fromSave(o.optString("homeTier")),journeys=counters("journeys",Familiar.values().map{it.name}),
            relics=ints(o,"relics").filter{it in 7..GUILD_CREST}.toSet(),display=o.optInt("display",-1).takeIf{it in 0..GUILD_CREST},
            cleared=counters("cleared",Trail.values().map{it.name}),stamp=o.optLong("stamp"),
            attempts=o.optInt("attempts").coerceIn(0,TRIAL_LIMIT))
        val p=pet("traveller")
        val r=Route.values().find { it.name==o.optString("route") }
        val start=o.optLong("start",-1L)
        val trip=if(p!=null && e.owns(p) && r!=null && start in 0..(Long.MAX_VALUE-24*HOUR))Trip(p,r,start) else null
        return e.choose(pet("chosen") ?: Familiar.LUNA).copy(trip=trip)
    }
    private fun board(g:Guild)=obj("week" to g.week,"rep" to g.rep,"dust" to g.dust,
        "progress" to JSONObject(g.progress),"mail" to JSONObject(g.pending),"tick" to g.tick,
        "threat" to JSONObject(g.threat),"day" to g.day,"patrol" to g.patrol?.let(::encodeRift))
    private fun guild(root:JSONObject):Guild {
        if(!root.has("guild"))return Guild()
        val o=root.getJSONObject("guild")
        val g=Guild(o.getLong("week"),o.getInt("rep"),o.getInt("dust"),intMap(o,"progress"),intMap(o,"mail"),
            o.getLong("tick"),intMap(o,"threat"),o.getLong("day"),o.optJSONObject("patrol")?.let(::rift))
        require(g.rep>=0 && g.dust>=0 && g.day>=-1 && g.tick>=-1)
        require(g.threat.all { (k,n)-> Region.values().any { it.name==k } && n in 0..100 })
        require(g.pending.all { (k,n)-> Contract.values().any { it.name==k } && n>0 })
        require(g.progress.all { (k,n)-> val c=Contract.valueOf(k)
            n in 0..when(c){Contract.CREST->31;Contract.RESCUE->3;else->c.goal} })
        g.patrol?.let { require(it.id=="p${g.day}" && it.type==RiftType.NORMAL && it.trial==null &&
            it.incident!=null && it.attempts>0 && it.born==g.day*GUILD_DAY && it.ends==it.born+GUILD_DAY) }
        return g
    }
    fun encode(w: BattleWorld): String=obj("v" to 1,"twoShoresV1" to w.chronicle.encode(),
        "peopleV1" to w.people.encode(),
        "twoShoresTestV1" to w.storyTest?.encode().orEmpty(),"will" to WillCodec.write(w.will),"district" to DistrictCodec.write(w.district),"guild" to board(w.guild),"estate" to home(w.estate),"next" to w.next,"interval" to w.interval,"weekly" to w.weekly,
        "nextInvasion" to w.nextInvasion,"invasion" to w.invasion?.let(::encodeRift),"materials" to JSONObject(w.materials),"bestiary" to JSONObject(w.bestiary),
        "alchemy" to JSONObject(w.artisan.stock),"prepared" to w.artisan.prepared?.name,"sockets" to arr(w.artisan.sockets){it.name},"path" to w.artisan.form?.name,"rifts" to arr(w.rifts, ::encodeRift),
        "build" to encodeBuild(w.build),"records" to encodeRecords(w.records),"fight" to w.battle?.let(::encodeFight),"result" to w.result?.let(::encodeResult)).toString()
    fun strict(s:String):BattleWorld = read(s,validatePeople=true)

    private fun read(s:String,validatePeople:Boolean):BattleWorld {
            val o=JSONObject(s)
            require(o.getInt("v")==1)
            // Reject a malformed import, but isolate damage to the optional dialogue
            // field in a local save instead of discarding the entire battle world.
            val raw=o.optString("peopleV1","")
            val people=if(validatePeople)KingdomPeople.decode(raw)
                else runCatching { KingdomPeople.decode(raw) }.getOrDefault(KingdomPeople())
            return BattleWorld(o.getLong("next"),o.getLong("weekly"),objects(o,"rifts").map(::rift),
                build(o.getJSONObject("build")),records(o.getJSONObject("records")),o.optJSONObject("fight")?.let(::fight),o.optJSONObject("result")?.let(::result),o.optLong("interval",8*HOUR),
                o.optLong("nextInvasion",0L),o.optJSONObject("invasion")?.let(::rift)?.takeIf { it.type==RiftType.INVASION },pouch(o),intMap(o,"bestiary"),readArtisan(o),readEstate(o),guild(o),DistrictCodec.read(o),WillCodec.read(o),
                Chronicle.decode(o.optString("twoShoresV1","")),
                o.optString("twoShoresTestV1","").takeIf { it.isNotEmpty() }?.let { Chronicle.decode(it) },
                people).also { w ->
                    if(w.battle?.rift?.onBridge == true) require(w.story.atGhost && w.battle.status == FightStatus.ACTIVE)
                    if(w.battle?.rift?.incident!=null)require(w.battle.rift==w.guild.patrol)
                }
    }
    fun decode(s:String):BattleWorld {
        if(s.isBlank())return BattleWorld()
        return try { read(s,validatePeople=false) } catch (_: Exception) {
            // Fail closed for corrupted combat state: no immediate replacement rifts/reward.
            val now=System.currentTimeMillis()
            BattleWorld(next=now+RIFT_INTERVAL,nextInvasion=now+HuntRules.PERIOD,weekly=Math.floorDiv(now+72*HOUR,WEEK_MS))
        }
    }
}

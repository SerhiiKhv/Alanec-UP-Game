class_name World
extends Node
## Ігровий світ: бої, навички, крамниці, майстерня, гільдія, маєток, столиця. Основного XP не дає.

signal fight_changed

var w := Realm.blank()


## Герой очима правил бою.
func hero(boss := false) -> Dictionary:
	var f := Game.fields
	var b := Game.bonuses
	return {"level": Game.life.level, "str": 10 + f.cStr / 5, "end": 10 + f.cEnd / 5, "int": 10 + f.cInt / 5, "disc": 10 + f.cDisc / 5,
		"stats": b.stats, "combat": Game.fight.level, "rank": Game.life.rank, "luck": b.luck, "gold": b.gold, "xpBonus": b.battle_xp_bonus(boss),
		"english": f.engDone, "physical": f.physDone, "perfect": f.perfectDays, "talents": Realm.talents(Game.gear.items, w.build)}


func focus() -> int:
	var k: int = Game.fields.gearFocus
	return k if (k >= -1 and k <= 1) or GearCatalog.universal_focus(k) or Realm.families(w).has(k) else -1


func set_focus(k: int) -> void:
	Game.fields.gearFocus = k
	Game.keep()


func _did(ok: bool, sound := "coin") -> bool:
	if ok:
		Sound.play(sound)
		Game.keep()
	return ok


func refresh() -> void:
	Realm.refresh(w, Game.now_ms(), Game.life.level)


# ---------------------------------------------------------------- навички й алхімія

func learn(id: String) -> bool:
	return _did(not w.fight and Realm.learn(w.build, id, hero()), "magic")


func equip_skill(id: String) -> bool:
	return _did(not w.fight and Realm.equip(w.build, id), "armor")


func choose_form(key: Variant) -> bool:
	if w.fight or (key and Realm.form_stage(w, key) == 0):
		return false
	w.path = key
	return _did(true, "magic")


func brew(key: String) -> bool:
	return _did(Realm.brew(w, Game.gear, key), "magic")


func toggle_formula(key: String) -> bool:
	return _did(not w.fight and Realm.toggle_formula(w, key), "armor")


# ---------------------------------------------------------------- майстерня

## {item, material, count, gold, shards, upgrade}
func recipe(slot: int, tier: int, family: int, model: int) -> Dictionary:
	var fine := family >= 2
	var i := Item.make(Game.gear.next_id, slot, tier, 105 if fine else 100, GearCatalog.variant_for(family, model))
	return {"item": i, "material": Loot.for_slot(slot), "count": 2 + 2 * tier + (2 + tier if fine else 0), "gold": Item.PRICE[tier] * (4 if fine else 3) / 5,
		"shards": 2 + tier * 2 if fine else 0, "upgrade": false}


func temper(i: Item) -> Dictionary:
	if i.upgrade >= 5:
		return {}
	return {"item": i, "material": Loot.for_slot(i.slot), "count": 2 + i.tier + i.upgrade, "gold": i.upgrade_price().x, "shards": 0, "upgrade": true}


func affordable(r: Dictionary) -> bool:
	var g := Game.gear
	return Game.life.level >= Item.MIN_LEVEL[r.item.tier] and g.gold >= r.gold and g.shards >= r.shards and w.materials.get(r.material, 0) >= r.count


func forge(r: Dictionary, infuse := false) -> bool:
	var g := Game.gear
	if not affordable(r) or (infuse and (r.upgrade or r.item.tier != 3 or not Realm.will_pay(w, Realm.FORGE))):
		return false
	g.gold -= r.gold
	g.shards -= r.shards
	Realm.spend(w, r.material, r.count)
	if r.upgrade:
		r.item.upgrade += 1
		Game.note("Покращено до +%d · %s" % [r.item.upgrade, r.item.title()], "Спорядження")
	else:
		if infuse:
			r.item.quality = 120
		g.next_id += 1
		g.items.append(r.item)
		Game.note("Створено · %s\nПредмет у сумці." % r.item.title(), "Спорядження", r.item)
	return _did(true, "blade")


# ---------------------------------------------------------------- крамниці

func caravan() -> Array[Dictionary]:
	var out: Array[Dictionary] = []
	if Game.air.omen == Climate.Omen.CARAVAN:
		out = Market.caravan(floori(float(Game.now_ms() - Climate.FIRST_WINDOW) / Climate.CYCLE), Game.life.level)
	return out


func offers() -> Array[Dictionary]:
	var f := Game.fields
	var pool := func(s: String) -> Array: return Array(s.get_slice(":", 1).split(",", false)).map(func(x: String) -> int: return x.to_int())
	var day := Dates.day(f.day)
	return Market.stock(day, Days._week_id(day), pool.call(f.marketDaily), pool.call(f.marketWeekly)) + caravan()


func discount() -> float:
	return minf(.5, Game.bonuses.discount + (.15 if Game.air.omen == Climate.Omen.FAIR else 0.0))


func buy(o: Dictionary) -> bool:
	if not Game.days.current():
		return false
	var g := Game.gear
	var price := Market.price(o, discount())
	if not offers().any(func(x: Dictionary) -> bool: return x.key == o.key):
		Game.say("Асортимент оновився. Обери товар ще раз.")
	elif Game.life.level < o.level:
		Game.say("Доступно з %d рівня" % o.level)
	elif g.bought.has(o.key):
		Game.say("Уже куплено")
	elif g.gold < price:
		Game.say("Недостатньо золота")
	else:
		var i := Item.make(g.next_id, o.slot, o.tier, 100, o.variant)
		g.gold -= price
		g.next_id += 1
		g.items.append(i)
		g.bought.append(o.key)
		Game.note("У сумці · " + i.title(), "Спорядження", i)
		return _did(true)
	return false


# ---------------------------------------------------------------- маєток, гільдія, воля, місто

func renovate() -> bool:
	return _did(Realm.renovate(w, Game.gear), "reward")


func choose_pet(p: String) -> bool:
	if not Realm.owns_pet(w, p) or w.estate.traveller == p:
		return false
	w.estate.chosen = p
	return _did(true, "armor")


func exhibit(i: int) -> void:
	w.estate.display = i if i >= 0 and Realm.has_trophy(w, i) else null
	_did(true, "armor")


func dispatch(pet: String, route: String) -> bool:
	return _did(Realm.dispatch(w, pet, route, Game.now_ms()), "door")


func collect_trip() -> bool:
	var first := Realm.trips(w) == 0
	var q := Realm.collect(w, Game.now_ms())
	if q.is_empty():
		return false
	q.loot.apply(Game.gear)
	var lines := ["Експедицію завершено", q.loot.summary()]
	if q.relic >= 0:
		lines.append("До колекції · " + War.table().keepsakes[q.relic])
	if q.completed:
		lines.append("Набір зібрано! +5 уламків уже враховано.")
	if first:
		lines.append("До тебе приєднався Орін!")
	Game.note("\n".join(lines), "Експедицію завершено")
	return _did(true, "reward")


func claim(key: String) -> bool:
	var text := Realm.claim(w, Game.gear, key, Game.life.level, focus())
	if text:
		Game.note(text, "Контракт виконано")
	return _did(text != "", "reward")


func exchange_dust(key: String) -> bool:
	return _did(Realm.exchange_dust(w, key), "magic")


func will(action: String, key := "") -> bool:
	if not Game.days.current():
		return false
	var now := Game.now_ms()
	var ok: bool
	match action:
		"vault":
			ok = Realm.open_vault(w, Game.days.epoch, now, Game.life.level)
		"altar":
			ok = Realm.light_altar(w, key)
		"scout":
			ok = Realm.scout(w, key)
		"harvest":
			ok = Realm.harvest_land(w, key, Game.days.epoch)
		"send":
			ok = Realm.send_echo(w, key, now)
		"collect":
			ok = Realm.collect_echo(w, now)
	return _did(ok, "magic")


func city(service: String, n := 0, extra: Variant = null) -> bool:
	var out := Realm.order(w, Game.gear, Game.life.level, Game.today(), Game.now_ms(), service, n, extra)
	if out[1]:
		Game.say(out[1])
	return _did(out[0])


# ---------------------------------------------------------------- хроніка й розмови

func story() -> Dictionary:
	return Story.chronicle(w.twoShoresTestV1 if w.twoShoresTestV1 else w.twoShoresV1)


func _write(c: Dictionary) -> void:
	w["twoShoresTestV1" if w.twoShoresTestV1 else "twoShoresV1"] = Story.encode(c)


## step: "next", ключ свідка або ключ вузла.
func turn_page(step: String) -> void:
	var c := story()
	if w.fight and War.on_bridge(w.fight.rift):
		return
	var had: String = c.knot
	if not (Story.ask(c, step) or Story.tie(c, step) or (step == "next" and Story.advance(c))):
		return
	_write(c)
	if not w.twoShoresTestV1 and had == "" and c.knot:
		Story.fresh_news(w, Game.today())
	_did(true, "paper")


func story_test(on: bool) -> void:
	if not (w.fight and War.on_bridge(w.fight.rift)):
		w.twoShoresTestV1 = "0|0|-|-|0" if on else ""
		Game.keep()


func people() -> Dictionary:
	return Story.people(w.peopleV1, Game.today())


func answer(who: String, choice: int) -> void:
	var q := people()
	if Story.can_talk(q, who):
		q[who] = [q[who][0] + str(choice), q[who][1] + 1]
		w.peopleV1 = Story.encode_people(q)
		Game.keep()


func meet(guest: String, choice: int) -> void:
	var q := people()
	var slot: int = Story.row("guests", guest).slot
	if q.guests[slot] == "-":
		q.guests[slot] = str(choice)
		w.peopleV1 = Story.encode_people(q)
		Game.keep()


# ---------------------------------------------------------------- бої

func _kit(type: String) -> Dictionary:
	return Realm.loadout(w, type, Game.gear.items, Game.armory)


func ghost() -> bool:
	var c := story()
	if w.fight or w.result or Story.beat(c).get("ask") != "GHOST":
		return false
	c.retry = false
	_write(c)
	var now := Game.now_ms()
	w.fight = Duel.begin(War.rift("chronicle:bridge", "TRAINING", clampi(Game.life.level, 1, 4), now, Realm.FOREVER, now), hero(), w.build, "", {}, _kit("TRAINING"))
	Game.keep()
	return true


## what: номер розлому, "training", "coliseum" або "trial:TOWER". path: шлях підземелля.
func start(what: String, path := "") -> bool:
	if w.fight or w.result:
		Game.say("Спершу заверши розпочатий бій.")
		return false
	refresh()
	Game.keep()
	var now := Game.now_ms()
	var day := Game.today()
	var r := {}
	if what.begins_with("trial:"):
		var trail := what.get_slice(":", 1)
		if day < w.estate.stamp or Realm.trials_left(w, day) == 0 or not Realm.trail_open(w, trail):
			return false
		var tries := Realm.trials_left(w, day)
		r = War.trial_rift(trail, w.estate.cleared.get(trail, 0) + 1, now, tries)
		w.estate.attempts = Realm.TRIALS - tries + 1
		w.estate.stamp = day
	elif what == "coliseum":
		r = Realm.challenge(w, day, Game.life.level, now)
	elif what == "training":
		r = War.rift("training", "TRAINING", clampi(Game.life.level, 1, 100), now, Realm.FOREVER, now)
	else:
		for e: Dictionary in Realm.events(w):
			if e.id == what and e.born <= now and e.ends > now and e.tries > 0:
				r = e
	if r.is_empty() or War.is_depths(r) != (path != ""):
		return false
	var kit := _kit(r.type)
	var omen: String = "" if Game.air.omen == Climate.Omen.NONE else Climate.Omen.keys()[Game.air.omen]
	var f := Duel.begin(r, hero(War.boss(r)), w.build, omen, w.bestiary, kit, path)
	Realm.city_rules(w, f)
	if r.type != "TRAINING":
		if w.will.shrine:
			Realm.with_shrine(f, w.will.shrine)
			w.will.shrine = ""
		var s: Dictionary = w.district
		s.charges = maxi(0, s.charges - 1)
		s.prayer = s.prayer if s.charges > 0 else 0
		s.curse = maxi(0, s.curse - 1)
	if kit.potion:
		w.alchemy[kit.potion] -= 1
		w.prepared = null
	w.fight = f
	Realm.observe(w, f)
	Game.keep()
	return true


## Хід героя. Повертає {before, after, action, hits} для показу або порожньо, коли дія неможлива.
func act(action: String, target := "") -> Dictionary:
	if not w.fight:
		return {}
	var t := _play(action, func(f: Dictionary, hits: Dictionary) -> Dictionary: return Duel.act(f, action, target, hits))
	if t:
		t.target = target
	return t


func enemy_turn() -> Dictionary:
	if not w.fight:
		return {}
	var t := _play(Duel.intent(w.fight, Duel.unit(w.fight, w.fight.current)) if Duel.unit(w.fight, w.fight.current) else "", Duel.enemy)
	if t:
		t.enemy = true
	return t


func _play(action: String, step: Callable) -> Dictionary:
	var before: Dictionary = w.fight
	var hits := {}
	var after: Dictionary = step.call(before, hits)
	if is_same(after, before):
		return {}
	_accept(after)
	fight_changed.emit()
	return {"before": before, "after": after, "action": action, "hits": hits}


func explore(step: Dictionary) -> bool:
	var next := Duel.explore(w.fight, step)
	if is_same(next, w.fight):
		return false
	_accept(next)
	fight_changed.emit()
	return true


func dismiss() -> void:
	w.result = null
	Game.keep()


func _accept(f: Dictionary) -> void:
	var r: Dictionary = f.rift
	var g := Game.gear
	var now := Game.now_ms()
	var today := Game.today()
	if War.on_bridge(r):
		if f.status == "ACTIVE":
			w.fight = f
		else:
			var c := story()
			c.retry = f.status != "WON"
			c.line += int(f.status == "WON")
			_write(c)
			w.fight = null
		Game.keep()
		return
	if f.status == "ACTIVE":
		w.fight = f
		Realm.observe(w, f)
		Game.keep()
		return
	w.fight = null
	var won: bool = f.status == "WON"
	if won and r.type != "TRAINING":
		Realm.errand_done(w, today, "FIELD")
	if War.cup(r) > 0:
		_settle_cup(f, won, today)
	elif r.danger >= 0:
		_settle_patrol(f, won, now)
	elif r.type == "INVASION":
		_settle_invasion(f, won, now)
	else:
		_settle_rift(f, won, now)
	var q: Dictionary = w.result
	if War.cup(r) == 0:
		Realm.report(w, f, Game.life.rank, now)
	if r.danger >= 0 or War.cup(r) > 0:
		g.gold += q.gold
	if r.danger >= 0 or War.cup(r) > 0 or r.type == "INVASION":
		g.shards += q.shards
	if won and r.id != "training":
		Story.hear_victory(w, r, today)
	Game.keep()


func _settle_cup(f: Dictionary, won: bool, day: int) -> void:
	var n := War.cup(f.rift)
	var s: Dictionary = w.district
	var valid: bool = Realm.challenge(w, day, f.rift.lv, f.rift.born).get("id") == f.rift.id
	var words := "Доба змінилась. Розпочни нову серію."
	w.result = Realm.result(won, true, f)
	if valid:
		words = "Раунд %d з 3 пройдено" % n
		s.arenaDay = day
		s.wins = n if won else 0
		if won:
			Realm.errand_done(w, day, "DUEL")
		if won and n == 3:
			words = "Серію завершено"
			w.result.gold = 140
			w.result.shards = 2
		elif not won:
			words = "Серію скинуто" + (" · Тінь арени на 3 бої" if n == 3 else "")
			s.curse = 3 if n == 3 else s.curse
	w.result.eventName = "Колізей · " + words


func _tries(r: Dictionary, won: bool, now: int) -> int:
	return 0 if won or now >= r.ends else maxi(0, r.tries - 1)


func _settle_patrol(f: Dictionary, won: bool, now: int) -> void:
	var r: Dictionary = w.guild.patrol if w.guild.patrol and w.guild.patrol.id == f.rift.id else f.rift
	var here := War.incident(f.rift)
	var q := Realm.result(won, false, f)
	q.tries = _tries(f.rift, won, now)
	q.eventName = here.title
	q.patrol = true
	if won:
		q.gold = Realm.patrol_gold(f.rift)
		q.shards = Realm.patrol_shards(f.rift)
		q.materials = {here.material: 2 + f.rift.danger / 25}
	Loot.merge(w.materials, q.materials)
	Realm.observe(w, f)
	r.tries = q.tries
	w.guild.patrol = r if q.tries > 0 else null
	w.result = q


func _settle_invasion(f: Dictionary, won: bool, now: int) -> void:
	var q := Realm.result(won, false, f)
	q.tries = _tries(f.rift, won, now)
	q.invasion = true
	q.eventName = War.row("omens", f.omen).get("title", "")
	if won:
		var bonus := Realm.omen_loot(f)
		for u: Dictionary in Duel.foes(f):
			Loot.merge(q.materials, {Loot.from_role(u.role): 2})
		Loot.merge(q.materials, bonus.materials)
		q.shards = bonus.shards
		w.records.wins += 1
		w.records.dodges += f.dodges
	Loot.merge(w.materials, q.materials)
	Realm.observe(w, f)
	if q.tries > 0:
		w.invasion.tries = q.tries
	else:
		w.invasion = null
	w.result = q


func _settle_rift(f: Dictionary, won: bool, now: int) -> void:
	var r: Dictionary = f.rift
	var training: bool = r.type == "TRAINING"
	var q := Realm.result(won, training, f)
	w.result = q
	var known: bool = r.trail != null or w.rifts.any(func(x: Dictionary) -> bool: return x.id == r.id)
	if training or not known:
		return
	Realm.observe(w, f)
	var omen: String = War.row("omens", f.omen).get("title", "")
	q.eventName = omen
	if f.depthsV1:
		q.eventName = " · ".join([War.row("descents", f.depthsV1.path).title, War.table().chambers.get(f.depthsV1.room, ""), omen].filter(func(s: String) -> bool: return s != ""))
	elif War.is_vault(r):
		q.eventName = "Сховище відлунь"
	elif r.trail:
		q.eventName = War.trial_title(r.trail, r.step)
	if won:
		var g := Game.gear
		var pay := Realm.reward(w, f)
		q.xp = Say.round_up(pay.xp * (1.0 + clampf(f.xpBonus, 0, .3)))
		Game.fields.combatXp = mini(0x7fffffff, Game.fields.combatXp + q.xp)
		Game.relevel()
		g.gold += pay.gold
		var loot := Realm.victory_loot(w, f, g, Game.life.level, focus(), pay.drop)
		loot.apply(g)
		Loot.merge(w.materials, loot.materials)
		if r.trail:
			w.estate.cleared[r.trail] = r.step
			var opened := War.trial_unlock(r.trail, r.step)
			if opened:
				q.eventName += "\n" + opened
		w.rifts = w.rifts.filter(func(x: Dictionary) -> bool: return x.id != r.id)
		q.gold = pay.gold
		q.hint = pay.hint
		q.materials = loot.materials
		q.shards = loot.shards
		q.artifact = loot.item.encode() if loot.item else null
	elif r.trail:
		q.tries = Realm.trials_left(w, Game.today())
	else:
		q.tries = maxi(0, r.tries - 1) if r.ends > now else 0
		for x: Dictionary in w.rifts:
			if x.id == r.id:
				x.tries = maxi(0, r.tries - 1)
		w.rifts = w.rifts.filter(func(x: Dictionary) -> bool: return x.tries > 0 and x.ends > now)

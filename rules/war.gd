class_name War
## Таблиці бою: навички, ролі, розломи, регіони. Дані в data/world.json, вивантажені з коду старої версії.

static var _table := {}
static var _index := {}


static func table() -> Dictionary:
	if _table.is_empty():
		_table = Wire.table("world")
		for s: Dictionary in _table.skills:
			_index["skills/" + s.id] = s
		for group: String in _table:
			if _table[group] is Array and _table[group][0] is Dictionary and _table[group][0].has("key"):
				for q: Dictionary in _table[group]:
					_index[group + "/" + q.key] = q
	return _table


## Рядок таблиці за ключем: War.row("regions", "WOOD"). Порожній словник, коли такого немає.
static func row(group: String, key: Variant) -> Dictionary:
	table()
	return _index.get("%s/%s" % [group, key], {})


static func order(group: String, key: String) -> int:
	return table()[group].find(row(group, key))


static func skill(id: String) -> Dictionary:
	return row("skills", id)


# ---------------------------------------------------------------- навичка за рівнем

static func damage(s: Dictionary, lv: int) -> float:
	return s.mult * (1 + .12 * (lv - 1))


static func power(s: Dictionary, lv: int) -> float:
	return s.power * (1 + .12 * (lv - 1))


static func mana(s: Dictionary, lv: int) -> int:
	return Say.round_up(s.mana * .8) if lv >= 4 else s.mana


static func cooldown(s: Dictionary, lv: int) -> int:
	return maxi(0, s.cd - 1) if lv == 5 else s.cd


static func cost(s: Dictionary) -> int:
	return [1, 2, 3, 5, 8][s.tier]


static func upgrade_cost(s: Dictionary, lv: int) -> int:
	return maxi(1, cost(s) / 2 + lv)


static func tick_type(effect: String) -> String:
	return {"BURN": "FIRE", "BLEED": "PHYSICAL", "POISON": "POISON"}.get(effect, "")


static func disrupts(effect: String) -> bool:
	return effect in ["STUN", "FREEZE", "SILENCE"]


static func _pc(v: float) -> String:
	return "%d%%" % Say.round_up(v * 100)


static func describe(s: Dictionary, lv_: int, fighting := false) -> String:
	var lv := clampi(lv_, 1, 5)
	var out := PackedStringArray()
	if not fighting and s.mult > 0:
		out.append("%s · %s %s%s" % [table().types[s.type], _pc(damage(s, lv)), "MAG" if s.magical else "ATK", " усім" if s.all else " одній цілі"])
	if s.effect and not (fighting and tick_type(s.effect)):
		var label: String = table().effects[s.effect]
		out.append("%s · %d ход. · перериває підготовку" % [label, s.turns] if disrupts(s.effect) else "%s · %s, %d ход." % [label, _pc(power(s, lv)), s.turns])
	if s.effect == "FREEZE":
		out.append("Вогонь розколює лід і завдає на 25% більше шкоди")
	if s.heal > 0:
		out.append("Лікування %s HP" % _pc(s.heal * (1 + .10 * (lv - 1))))
	if s.shield > 0:
		out.append("Щит %s HP" % _pc(s.shield * (1 + .10 * (lv - 1))))
	if s.drain > 0:
		out.append("Вампіризм " + _pc(s.drain))
	if s.advance > 0:
		out.append("Просування ходу " + _pc(s.advance))
	if s.cleanse:
		out.append("Очищення негативних ефектів")
	if s.passive:
		out.append("Один раз за бій смертельний удар залишає 1 HP" if s.passive == "SURVIVE" else "%s +%s" % [table().passives[s.passive], _pc(power(s, lv))])
	if s.kind == "ACTIVE":
		out.append("КД %d" % cooldown(s, lv) if fighting else "%d MP · КД %d" % [mana(s, lv), cooldown(s, lv)])
	if not fighting and s.kind == "ULTIMATE":
		out.append("100% енергії")
	return " · ".join(out)


# ---------------------------------------------------------------- розлом
# {id, type, lv, born, ends, seed, tries, danger, trail, step}

static func rift(id: String, type: String, lv: int, born: int, ends: int, seed_: int, tries := 3) -> Dictionary:
	return {"id": id, "type": type, "lv": lv, "born": born, "ends": ends, "seed": seed_, "tries": tries, "danger": -1, "trail": null, "step": null}


static func region(r: Dictionary) -> Dictionary:
	var all: Array = table().regions
	match r.type:
		"INVASION":
			return all[posmod(floori(float(r.born) / Realm.PERIOD), 5)]
		"WORLD":
			return all[4]
		"DUNGEON":
			return all[3]
	return all[posmod(r.seed, 5)]


static func incident(r: Dictionary) -> Dictionary:
	return row("incidents", region(r).key) if r.danger >= 0 else {}


static func is_vault(r: Dictionary) -> bool:
	return r.type == "DUNGEON" and r.id.begins_with("will:")


static func is_depths(r: Dictionary) -> bool:
	return r.type == "DUNGEON" and not is_vault(r) and not r.trail


static func on_bridge(r: Dictionary) -> bool:
	return r.type == "TRAINING" and r.id == "chronicle:bridge"


## Бої столиці: Колізей і сюжетні сутички.
static func in_city(r: Dictionary) -> bool:
	return r.type == "TRAINING"


## Коло Колізею 1..3 або 0.
static func cup(r: Dictionary) -> int:
	return r.id.get_slice(":", 2).to_int() if r.type == "TRAINING" and r.id.begins_with("col:") else 0


static func boss(r: Dictionary) -> bool:
	return r.type in ["BOSS", "ANOMALY", "WORLD"]


# ---------------------------------------------------------------- стежки випробувань

static func trial_title(trail: String, step: int) -> String:
	return "Вежа · поверх %d" % step if trail == "TOWER" else "%s · %d" % [row("trails", trail).title, step]


static func trial_level(trail: String, step: int) -> int:
	return mini(100, 1 + (step - 1) / 2 + row("trails", trail).gate)


static func trial_unlock(trail: String, step: int) -> String:
	return {"TOWER1": "Відкрито Крижаний перевал", "TOWER3": "Відкрито Попелясту кузню", "TOWER5": "Новий трофей · Шпиль вежі",
		"ICE1": "У маєтку на тебе чекає Іній", "FIRE1": "У маєтку на тебе чекає Іскра"}.get("%s%d" % [trail, step], "")


static func trial_lineup(trail: String, step: int) -> Array:
	if step % 5 == 0:
		return ["BOSS"]
	var pack: Array = {"ICE": ["FROST", "TANK", "ASSASSIN"], "FIRE": ["EMBER", "BERSERK", "MAGE"],
		"TOWER": ["GRUNT", "ASSASSIN", "TANK", "MAGE", "FROST", "HEALER", "EMBER", "BERSERK"]}[trail]
	var out := []
	for i in (3 if step % 5 == 4 else 2 if step % 5 == 3 else 1):
		out.append(pack[(step - 1 + i) % pack.size()])
	return out


static func trial_rift(trail: String, step: int, now: int, tries: int) -> Dictionary:
	var type := "BOSS" if step % 5 == 0 else "RARE" if step % 5 == 4 else "NORMAL"
	var r := rift("trial_%s_%d" % [trail, step], type, trial_level(trail, step), now, 0x7fffffffffffffff, order("trails", trail) * 2314141 + step * 9973, tries)
	r.trail = trail
	r.step = step
	return r


# ---------------------------------------------------------------- складність

static func _tier(level: int) -> int:
	return Loot.eligible_tier(level)


static func reference_level(r: Dictionary) -> int:
	if r.lv >= 100:
		return 100
	return maxi(1, r.lv - 1 if r.type in ["ELITE", "BOSS", "ANOMALY"] else r.lv)


static func expected_hp(r: Dictionary) -> int:
	var lv := reference_level(r)
	var t := _tier(lv)
	var endurance := 10 + Growth.life_xp(lv) / 360
	return Say.round_up(100 + 12 * endurance + 8 * lv + 10 * (2 * Item.MAIN[t] + Item.SECOND[t]))


## Наскільки спорядження відповідає розлому: {target, offense, protection, ratio, factor}.
static func preparation(r: Dictionary, stats: Array) -> Dictionary:
	var d := row("rifts", r.type)
	var target: float = Item.MAIN[_tier(reference_level(r))] * 2 * d.gear
	var offense := maxf(0, maxf(stats[0], stats[2] * .75))
	var protection := maxf(0, stats[1])
	var ratio := 1.0 if target == 0 else clampf(minf(offense / target, protection / target), 0, 1)
	return {"target": target, "offense": offense, "protection": protection, "ratio": ratio, "factor": d.naked + (1 - d.naked) * ratio}

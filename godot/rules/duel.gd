class_name Duel
## Правила бою. Бій — словник у форматі збереження; кожна дія повертає новий, старий не змінюється.
## Боєць: {id, role, maxHp, hp, maxMp, mp, atk, magic, def, res, speed, crit, cdmg, dodge, acc, resist,
## gauge, charge, nextCast, fury, mark, markTurns, shield, turns, effects: [{type, power, turns}]}.

const READY := 10000.0
const MAX_TURNS := 35
const AWAKENING := 2.6
const BREAK := "sunder"
const BREAK_COST := 15
const BREAK_COOLDOWN := 3
const BAD := ["FREEZE", "BREACH", "BURN", "BLEED", "POISON", "STUN", "SLOW", "VULNERABLE", "SILENCE", "WEAK"]
## Частка атаки, броні та швидкості за роллю.
const BODY := {"FROST": [.95, .75, 1.12], "EMBER": [1.02, 1.15, .88], "TANK": [.7, 1.8, .8], "ASSASSIN": [1.15, .65, 1.4],
	"MAGE": [1.18, .7, 1.0], "HEALER": [.6, 1.0, 1.05], "BERSERK": [1.15, .8, 1.05], "BOSS": [1.35, 1.4, .90]}
const SOLO := {"FROST": 70, "EMBER": 85, "ASSASSIN": 60, "MAGE": 65, "HEALER": 70, "GRUNT": 75, "BERSERK": 80, "TANK": 90}
const WAVE := {"EMBER": 130, "FROST": 85, "ASSASSIN": 70, "MAGE": 80, "HEALER": 90, "GRUNT": 100, "BERSERK": 115, "TANK": 160}


# ---------------------------------------------------------------- боєць

static func effect(u: Dictionary, e: String) -> float:
	for s: Dictionary in u.effects:
		if s.type == e:
			return s.power
	return 0.0


static func has(u: Dictionary, e: String) -> bool:
	return u.effects.any(func(s: Dictionary) -> bool: return s.type == e)


static func alive(u: Dictionary) -> bool:
	return u.hp > 0


static func pace(u: Dictionary) -> float:
	return clampf(u.speed * (1 + effect(u, "HASTE") - effect(u, "SLOW")), 45, 330)


static func charging(u: Dictionary) -> bool:
	return u.hp > 0 and u.charge >= 0


static func immobile(u: Dictionary) -> bool:
	return has(u, "STUN") or has(u, "FREEZE")


static func finishable(u: Dictionary) -> bool:
	return u.hp > 0 and u.shield == 0 and u.hp * 100 <= u.maxHp * 15


## Фаза боса 1..3, для інших 0.
static func phase(u: Dictionary) -> int:
	if u.role != "BOSS":
		return 0
	return 3 if u.hp * 100 <= u.maxHp * 30 else 2 if u.hp * 100 <= u.maxHp * 65 else 1


static func phase_name(u: Dictionary) -> String:
	return ["", "I · Вартовий", "II · Бастіон", "III · Лють"][phase(u)]


static func weak_point(u: Dictionary) -> String:
	if u.role == "MAGE":
		return "FIRE"
	return ["", "LIGHTNING", "WATER", "LIGHT"][phase(u)]


static func cast_title(u: Dictionary) -> String:
	return "Вогняний вибух" if u.role == "MAGE" else "Потужний удар!"


static func _cast_factor(u: Dictionary) -> float:
	return 1.8 if u.role == "MAGE" else 2.5 if phase(u) == 3 else 2.15


static func response_turns(u: Dictionary) -> int:
	return 1 if u.role == "MAGE" else 2


static func _can_prepare(u: Dictionary) -> bool:
	return u.role in ["BOSS", "MAGE"] and not charging(u) and u.turns >= maxi(u.nextCast, 2 if u.role == "MAGE" else 0) and not immobile(u) and not has(u, "SILENCE")


static func _stop_cast(u: Dictionary) -> void:
	u.charge = -1
	u.gauge = 0.0
	u.nextCast = u.turns + (2 if u.role == "MAGE" else 1)


static func _release_cast(u: Dictionary) -> void:
	u.charge = -1
	u.nextCast = u.turns + (3 if u.role == "MAGE" else 1 if phase(u) == 3 else 2)


static func resist(u: Dictionary, type: String) -> int:
	return War.row("roles", u.role).resist[type]


static func title(u: Dictionary) -> String:
	var label: String = War.row("roles", u.role).label
	return label if u.id == "hero" else "%s %d" % [label, u.id.get_slice("_", u.id.get_slice_count("_") - 1).to_int() + 1]


## Реакція нового удару зі слідом попереднього.
static func reaction(u: Dictionary, type: String) -> Dictionary:
	if u.markTurns > 0:
		for r: Dictionary in War.table().reactions:
			if (u.mark == r.a and type == r.b) or (u.mark == r.b and type == r.a):
				return r
	return {}


static func _imprint(u: Dictionary, type: String) -> void:
	if u.hp <= 0 or type == "PHYSICAL" or type == "ARCANE":
		return
	var met := not reaction(u, type).is_empty()
	u.mark = null if met else type
	u.markTurns = 0 if met else 3


static func _strip(u: Dictionary, e: String) -> void:
	u.effects = u.effects.filter(func(s: Dictionary) -> bool: return s.type != e)


static func _give(u: Dictionary, e: String, power: float, turns: int) -> void:
	_strip(u, e)
	u.effects.append({"type": e, "power": power, "turns": turns})


# ---------------------------------------------------------------- бій: питання

static func hero(f: Dictionary) -> Dictionary:
	return f.units[0]


static func foes(f: Dictionary) -> Array:
	return f.units.slice(1)


static func unit(f: Dictionary, id: String) -> Dictionary:
	for u: Dictionary in f.units:
		if u.id == id:
			return u
	return {}


static func in_chamber(f: Dictionary) -> bool:
	return f.depthsV1 != null and f.wave == 2 and not f.depthsV1.room


static func hero_turn(f: Dictionary) -> bool:
	return f.status == "ACTIVE" and f.current == "hero"


static func passive(f: Dictionary, p: String) -> float:
	var sum := 0.0
	for id: String in f.skills:
		var s := War.skill(id)
		if s and s.passive == p:
			sum += War.power(s, f.skills[id])
	return sum


static func of_kind(f: Dictionary, kind: String) -> Array:
	return f.skills.keys().map(func(id: String) -> Dictionary: return War.skill(id)).filter(func(s: Dictionary) -> bool: return not s.is_empty() and s.kind == kind)


static func ultimate(f: Dictionary) -> Dictionary:
	var all := of_kind(f, "ULTIMATE")
	return all[0] if all else {}


static func remaining(f: Dictionary, id: String) -> int:
	return maxi(0, f.cd.get(id, 0) - f.ht)


static func can_skill(f: Dictionary, s: Dictionary) -> bool:
	var h := hero(f)
	return hero_turn(f) and f.skills.has(s.id) and s.kind == "ACTIVE" and not has(h, "SILENCE") and h.mp >= War.mana(s, f.skills[s.id]) and remaining(f, s.id) == 0


static func can_ultimate(f: Dictionary) -> bool:
	var h := hero(f)
	return not in_chamber(f) and f.status == "ACTIVE" and h.hp > 0 and f.energy >= 100 and not has(h, "SILENCE") and not immobile(h) and f.ult != f.ht


static func basic_type(f: Dictionary) -> String:
	return f.runes[0] if f.runes else "PHYSICAL"


static func species(f: Dictionary) -> Dictionary:
	var out := {}
	for r: String in f.species:
		out[r] = true
	for u: Dictionary in foes(f):
		out[u.role] = true
	return out


static func break_reason(f: Dictionary, u: Dictionary) -> String:
	if not hero_turn(f):
		return "Очікуй свого ходу"
	if u.hp <= 0 or u.shield <= 0:
		return "Ціль без щита"
	if remaining(f, BREAK) > 0:
		return "Перезарядка · %d ход." % remaining(f, BREAK)
	return "Недостатньо MP" if hero(f).mp < BREAK_COST else ""


# ---------------------------------------------------------------- шкода

static func _world_factor(f: Dictionary, a: Dictionary, b: Dictionary, magic: bool) -> float:
	if a.role != "HERO":
		return 1.08 if f.omen == "BLOOD" else 1.0
	return (1.10 if magic and f.omen == "STORM" else 1.0) * (1.03 if f.masters.has(b.role) else 1.0)


static func hit_power(f: Dictionary, a: Dictionary, b: Dictionary, mult: float, magic: bool, type: String) -> float:
	var low := passive(f, "LOW_HP") if a.id == "hero" and a.hp * 4 <= a.maxHp else 0.0
	var weak := 1.30 if charging(b) and weak_point(b) == type else 1.0
	var ice := 1.25 if has(b, "FREEZE") and type == "FIRE" else 1.0
	var armor: float = (b.res if magic else b.def) * (1 - effect(b, "BREACH"))
	var total: float = mult * weak * ice * _world_factor(f, a, b, magic) * (1 + reaction(b, type).get("bonus", 0) / 100.0)
	var stop := maxf(.2, 100.0 / (100.0 + maxf(0, armor)))
	return (a.magic if magic else a.atk) * total * stop * (1 + effect(a, "POWER") + low) * (1 - minf(.65, effect(a, "WEAK"))) \
		* (1 + effect(b, "VULNERABLE")) * (1 - minf(.65, effect(b, "GUARD"))) * (1 - resist(b, type) / 100.0)


static func _hit(power: float, critical: float, roll: float) -> int:
	return clampi(Say.round_up(power * critical * (.95 + roll * .10)), 1, 0x7fffffff)


static func basic_multiplier(u: Dictionary) -> float:
	return 1.45 if finishable(u) else 1.0


## Від і до для навички (порожня — звичайний удар або пробудження).
static func damage_range(f: Dictionary, foe: Dictionary, s := {}, critical := false, base := 1.0) -> Vector2i:
	var mult: float = War.damage(s, f.skills[s.id]) if s else basic_multiplier(foe) if base == 1.0 else base
	var p := hit_power(f, hero(f), foe, mult, s.get("magical", false), s.type if s else basic_type(f))
	var c: float = hero(f).cdmg if critical else 1.0
	return Vector2i(_hit(p, c, 0), _hit(p, c, .9999999999))


static func cast_range(f: Dictionary, foe: Dictionary, guard := false) -> Vector2i:
	var h := hero(f)
	if guard:
		h = h.duplicate(true)
		_give(h, "GUARD", .5, 1)
	var p := hit_power(f, foe, h, _cast_factor(foe), foe.role == "MAGE", "FIRE" if foe.role == "MAGE" else "PHYSICAL")
	return Vector2i(_hit(p, 1, 0), _hit(p, 1, .9999999999))


static func sunder_range(f: Dictionary, foe: Dictionary) -> Vector2i:
	var p := hit_power(f, hero(f), foe, 1.15, false, "PHYSICAL")
	var a := _hit(p, 1, 0)
	var b := _hit(p, 1, .9999999999)
	return Vector2i(a + mini(a, foe.shield), b + mini(b, foe.shield))


static func tick_damage(f: Dictionary, u: Dictionary, effects: Array) -> int:
	var part := 0.0
	for s: Dictionary in effects:
		var t := War.tick_type(s.type)
		if t:
			part += s.power * (1 - resist(u, t) / 100.0)
	if part <= 0:
		return 0
	var scale_ := .33 if u.role == "BOSS" else .65 if u.role != "HERO" and f.rift.type == "ELITE" else 1.0
	return maxi(1, Say.round_up(u.maxHp * minf(.20, part) * scale_))


# ---------------------------------------------------------------- початок

## source: {level, str, end, int, disc (уже 10 + пункти), stats[4], xpBonus, luck, gold, talents{}}.
static func _new_hero(q: Dictionary, skills: Dictionary, rift: Dictionary) -> Dictionary:
	var p := func(name: String) -> float:
		var sum: float = q.talents.get(name, 0.0)
		for id: String in skills:
			var s := War.skill(id)
			if s.passive == name:
				sum += War.power(s, skills[id])
		return sum
	var b: Array = q.stats
	var ready: float = War.preparation(rift, b).factor
	var agi: int = (q.str + q.end + q.disc) / 3
	var per: int = (q.int + q.disc) / 2
	var all: float = 1 + minf(.20, p.call("ALL"))
	var level := clampi(q.level, 1, 100)
	var hp := clampi(Say.round_up((100 + q.end * 12.0 + level * 8 + b[1] * 10.0) * all * (1 + p.call("HP"))), 1, 1000000)
	var mp := clampi(Say.round_up((40 + q.int * 6.0 + level * 2 + b[2] * 4) * all * (1 + p.call("MP"))), 1, 100000)
	return {"id": "hero", "role": "HERO", "maxHp": hp, "hp": hp, "maxMp": mp, "mp": mp,
		"atk": (10 + q.str * 2.5 + b[0] * 4.5) * all * (1 + p.call("PHYSICAL")) * ready,
		"magic": (10 + q.int * 2.5 + b[0] * 3.0 + b[2] * 2.0) * all * (1 + p.call("MAGIC")) * ready,
		"def": (q.end * 1.5 + b[1] * 5.0) * all * (1 + p.call("DEFENSE")),
		"res": (q.int * .8 + q.end * .5 + b[1] * 3.8) * all * (1 + p.call("DEFENSE")),
		"speed": minf(280, (100 + agi * 2) * all * (1 + p.call("SPEED"))),
		"crit": clampf(.05 + .003 * per + .002 * (10 + maxf(0, b[3])) + p.call("CRIT"), 0, .65),
		"cdmg": clampf(1.5 + .005 * per + p.call("CRIT_DAMAGE"), 1, 3),
		"dodge": clampf(.02 + .002 * agi + p.call("DODGE"), 0, .35),
		"acc": minf(1, .95 + .002 * per),
		"resist": clampf(.002 * q.disc + p.call("RESIST"), 0, .75),
		"gauge": 0.0, "charge": -1, "nextCast": 1, "fury": 0, "mark": null, "markTurns": 0, "shield": 0, "turns": 0, "effects": []}


static func _solo(type: String, role: String) -> int:
	if role == "BOSS":
		return {"BOSS": 280, "WORLD": 460, "ANOMALY": 610}[type]
	if type == "ELITE":
		return {"ASSASSIN": 130, "BERSERK": 155, "TANK": 180}[role]
	return SOLO[role] + (30 if type == "RARE" else 0)


static func _health(type: String, wave: int, reference: int, roles: Array) -> Array:
	var out := []
	if type == "DUNGEON":
		var budget := Say.round_up(reference * (1.30 if wave == 1 else 1.50))
		var total := 0
		for r: String in roles:
			total += WAVE[r]
		var weight := 0
		var used := 0
		for r: String in roles:
			weight += WAVE[r]
			var through := Say.round_up(float(budget) * weight / total)
			out.append(through - used)
			used = through
		return out
	for r: String in roles:
		var group: int = 100 if r == "BOSS" else [100, 80, 65, 55, 45][roles.size() - 1]
		out.append(Say.round_up(reference * _solo(type, r) * group / 10000.0))
	return out


static func _lineup(r: Dictionary, wave: int, path: String, rng: JavaRandom) -> Array:
	var here := War.incident(r)
	if here:
		return here.enemies
	if r.trail:
		return War.trial_lineup(r.trail, r.step)
	if path and War.is_depths(r):
		return War.row("descents", path)["guard" if wave == 1 else "keepers"]
	if War.on_bridge(r):
		return ["ASSASSIN"]
	if War.cup(r) > 0:
		return [["BERSERK"], ["TANK", "MAGE"], ["EMBER", "FROST"]][War.cup(r) - 1]
	if War.is_vault(r):
		return ["FROST"] if wave == 1 else ["TANK", "EMBER"]
	if r.type == "INVASION":
		return War.region(r).pack
	if War.boss(r):
		return ["BOSS", "GRUNT"] if r.lv >= 15 and r.type != "WORLD" else ["BOSS"]
	if r.type == "DUNGEON" and wave == 2:
		return ["TANK", "MAGE"]
	if r.type == "ELITE":
		return [["TANK", "ASSASSIN", "BERSERK"][rng.next_int(3)]]
	if r.type == "RARE":
		return ["EMBER", "FROST"]
	if r.lv >= 3 and rng.next_int(4) == 0:
		return ["FROST" if rng.next_bool() else "EMBER"]
	var out := []
	for i in 1 + rng.next_int(2 if r.lv <= 3 else 3 if r.lv < 15 else 5):
		out.append("GRUNT" if r.lv <= 3 else ["GRUNT", "TANK", "ASSASSIN", "MAGE", "HEALER", "BERSERK"][rng.next_int(6)])
	return out


static func enemies(r: Dictionary, wave: int, omen := "", path := "") -> Array:
	var roles := _lineup(r, wave, path, JavaRandom.new(r.seed + wave * 73)).duplicate()
	if r.danger < 0 and omen == "MIST" and r.type == "NORMAL":
		roles[0] = "ASSASSIN"
	var health := _health(r.type, wave, War.expected_hp(r), roles)
	var d := War.row("rifts", r.type)
	var l: int = r.lv
	var early := clampf((25 - l) / 24.0, 0, 1)
	var base: float = (14 + 2.1 * l + .010 * l * l) * (1 + early * {"BOSS": .35, "WORLD": .60, "ANOMALY": .80}.get(r.type, 0.0))
	var pressure: float = 1.0 + clampi(r.step - 199, 0, 2000) * .01 if r.trail else 1.0 + maxi(0, r.danger) * .004
	var cup: float = [1.0, 1.18, 1.48, 1.80][War.cup(r)]
	var out := []
	for i in roles.size():
		var role: String = roles[i]
		var body: Array = BODY.get(role, [1.0, 1.0, 1.0])
		var hp := Say.round_up(health[i] * pressure * cup)
		var atk: float = base * cup * sqrt(pressure) * (1.60 if role == "BOSS" and r.type == "WORLD" else body[0]) * d.atk * [1.0, .65, .50, .40, .35][roles.size() - 1]
		var def: float = (8 + l * 1.1) * body[1] * d.armor / (1 + .008 * (l - 1))
		out.append({"id": "e%d_%d" % [wave, i], "role": role, "maxHp": hp, "hp": hp, "maxMp": 0, "mp": 0, "atk": atk, "magic": atk, "def": def, "res": def * .9,
			"speed": minf(220, (85 + l * .65) * body[2]), "crit": minf(.25, .05 + .001 * l), "cdmg": 1.5, "dodge": .07 if role == "ASSASSIN" else .02, "acc": .97,
			"resist": .65 if role == "BOSS" else .20 if r.type == "ELITE" else .08, "gauge": 0.0, "charge": -1, "nextCast": 1, "fury": 0, "mark": null, "markTurns": 0,
			"shield": hp / 5 if War.incident(r).get("key") == "RUINS" else 0, "turns": 0, "effects": []})
	return out


## kit: {runes, potion, form, stage, pet, petRank, outfit, wardrobe, showHelm}
static func begin(rift: Dictionary, q: Dictionary, build: Dictionary, event: String, book: Dictionary, kit: Dictionary, path := "") -> Dictionary:
	var training: bool = rift.type == "TRAINING"
	var omen := "" if training or rift.trail or rift.danger >= 0 else event
	var skills := {}
	for id: String in build.equipped:
		if build.learned.has(id):
			skills[id] = build.learned[id]
	var potion: Variant = null if training else kit.potion
	var ready := War.preparation(rift, q.stats)
	var log_ := ["Битва розпочалась."]
	if ready.ratio < .999:
		log_.append("Спорядження недостатнє, атака та магія %d%%." % int(ready.factor * 100))
	var form := War.row("forms", kit.form)
	for line: String in [War.row("omens", omen).get("title", ""), (form.final if kit.stage == 2 else form.title) if form else "", War.row("formulas", potion).get("title", ""),
			"Супутник · " + War.row("pets", kit.pet).title if kit.pet else ""]:
		if line:
			log_.append(line)
	var h := _new_hero(q, skills, rift)
	_outfit(h, kit, potion)
	var energy: int = (30 if potion == "SPARK" else 0) + (4 + 2 * kit.petRank if kit.pet == "LUNA" else 0)
	var masters := [] if training else book.keys().filter(func(k: String) -> bool: return book[k] >= 25)
	return _prepare({"rift": rift.duplicate(), "units": [h] + enemies(rift, 1, omen, path), "skills": skills,
		"depthsV1": {"path": path, "seal": "LOCKED", "input": [], "room": ""} if path else null,
		"wave": 1, "status": "ACTIVE", "current": "", "seq": 0, "ht": 0, "energy": energy, "pots": 2, "manaPots": 1, "cd": {}, "log": log_,
		"defends": 0, "dodges": 0, "dealt": 0, "taken": 0, "survived": false, "xpBonus": q.xpBonus, "loot": q.luck, "goldBonus": q.gold, "ult": -1,
		"wardrobe": kit.wardrobe, "showHelm": kit.showHelm, "outfit": kit.outfit, "pet": kit.pet, "petRank": kit.petRank, "form": kit.form, "stage": kit.stage,
		"potion": potion, "runes": kit.runes.duplicate(), "omen": omen if omen else null, "masters": masters, "species": []})


static func _outfit(u: Dictionary, kit: Dictionary, potion: Variant) -> void:
	var high: bool = kit.stage == 2
	match kit.form:
		"BLADE":
			u.atk *= 1.10 if high else 1.06
		"STAR":
			u.magic *= 1.10 if high else 1.06
		"VEIL":
			u.crit = minf(.70, u.crit + (.07 if high else .04))
		"AEGIS":
			u.shield = Say.round_up(u.maxHp * (.15 if high else .09))
		"LIGHT":
			u.effects.append({"type": "REGEN", "power": .03 if high else .02, "turns": 4})
		"WIND":
			u.speed *= 1.08 if high else 1.05
	if potion == "RAGE":
		u.atk *= 1.08
		u.magic *= 1.08
	elif potion == "BARK":
		u.shield += Say.round_up(u.maxHp * .15)
	var n := clampi(kit.petRank, 1, 3)
	match kit.pet:
		"OWL":
			var more := Say.round_up(u.maxMp * (.04 + .02 * n))
			u.mp += more
			u.maxMp += more
		"FOX":
			u.shield += Say.round_up(u.maxHp * (.03 + .01 * n))
		"DRAKE":
			u.atk *= 1.01 + .01 * n
			u.magic *= 1.01 + .01 * n


# ---------------------------------------------------------------- хід подій (усе нижче змінює f на місці)

static func _log(f: Dictionary, words: String) -> void:
	f.log.append(words)
	if f.log.size() > 18:
		f.log = f.log.slice(-18)


static func _energize(f: Dictionary, n: int) -> void:
	f.energy = clampi(f.energy + n, 0, 100)


static func _rng(f: Dictionary) -> JavaRandom:
	return JavaRandom.new(f.rift.seed ^ (f.rift.tries * 987654321) ^ (f.seq * 1099511628211))


static func _settle(f: Dictionary) -> void:
	if hero(f).hp <= 0:
		f.status = "LOST"
		f.current = ""
		_log(f, "Поразка.")
	elif not foes(f).any(alive):
		if f.wave < (2 if f.rift.type == "DUNGEON" else 1):
			f.species = species(f).keys()
			f.wave += 1
			var h := hero(f)
			h.gauge = 0.0
			f.units = [h] + enemies(f.rift, f.wave, f.omen if f.omen else "", f.depthsV1.path if f.depthsV1 else "")
			f.current = ""
			_log(f, "Хвиля %d. Ресурси збережено." % f.wave)
		else:
			f.status = "WON"
			f.current = ""
			_log(f, "Перемога!")


static func _before(a: Dictionary, b: Dictionary) -> bool:
	if pace(a) != pace(b):
		return pace(a) > pace(b)
	if (a.id == "hero") != (b.id == "hero"):
		return a.id == "hero"
	return a.id < b.id


static func _select(units: Array) -> String:
	for u: Dictionary in units:
		if u.hp > 0 and u.charge == 0:
			return u.id
	var living := units.filter(func(u: Dictionary) -> bool: return u.hp > 0 and not charging(u))
	var time := INF
	for u: Dictionary in living:
		time = minf(time, maxf(0, READY - u.gauge) / pace(u))
	var pick := {}
	for u: Dictionary in living:
		u.gauge = minf(READY, u.gauge + time * pace(u))
		if u.gauge >= READY - 1e-6 and (pick.is_empty() or _before(u, pick)):
			pick = u
	return pick.id


## Черга на кілька ходів уперед: номери бійців.
static func queue(f: Dictionary, n := 7) -> Array:
	if f.status != "ACTIVE" or in_chamber(f):
		return []
	var units: Array = f.units.duplicate(true)
	var out := []
	var id: String = f.current
	while out.size() < n:
		if id == "":
			id = _select(units)
		out.append(id)
		for u: Dictionary in units:
			if u.id != id:
				if id == "hero" and u.charge > 0:
					u.charge -= 1
				continue
			if u.charge == 0:
				_release_cast(u)
			elif _can_prepare(u):
				u.charge = response_turns(u)
			u.gauge = 0.0
			u.turns += 1
			_age(u)
		id = ""
	return out


static func _age(u: Dictionary) -> void:
	for s: Dictionary in u.effects:
		s.turns -= 1
	u.effects = u.effects.filter(func(s: Dictionary) -> bool: return s.turns > 0)


static func _interrupt(f: Dictionary, u: Dictionary) -> void:
	_stop_cast(u)
	_log(f, "%s · підготовку зірвано!" % title(u))


static func _harm(f: Dictionary, u: Dictionary, amount: int) -> void:
	var absorbed := mini(u.shield, amount)
	var had: int = u.shield
	var actual := mini(u.hp, maxi(0, amount - absorbed))
	var was := phase(u)
	u.hp -= actual
	u.shield -= absorbed
	if u.id == "hero":
		if u.hp <= 0 and not f.survived and passive(f, "SURVIVE") > 0:
			u.hp = 1
			f.survived = true
		f.taken += actual
	else:
		f.dealt += actual
	if u.hp > 0 and phase(u) > was:
		if phase(u) == 3:
			u.fury = u.turns
			u.nextCast = u.turns
		else:
			u.shield += u.maxHp * 6 / 100
		_log(f, phase_name(u) + (" · щит 6% HP" if phase(u) == 2 else " · атаки прискорюються"))
	if u.role != "HERO" and had > 0 and absorbed == had and u.hp > 0:
		_give(u, "BREACH", .40, 2)
		_log(f, "%s · щит зламано, захист і магічний опір −40%% на 2 ходи." % title(u))
		if charging(u):
			_interrupt(f, u)


static func _heal(f: Dictionary, u: Dictionary, part: float) -> void:
	if u.is_empty() or u.hp <= 0:
		return
	var n := mini(u.maxHp - u.hp, maxi(0, Say.round_up(u.maxHp * part * (1 + passive(f, "HEAL") if u.id == "hero" else 1.0))))
	if n > 0:
		u.hp += n
		_log(f, "%s: +%d HP." % [title(u), n])


static func _affect(f: Dictionary, u: Dictionary, e: String, power: float, turns: int, r: JavaRandom, own := false) -> void:
	if u.is_empty() or u.hp <= 0:
		return
	var label: String = War.table().effects[e]
	if BAD.has(e) and r.next_float() < u.resist:
		_log(f, "%s чинить опір: %s." % [title(u), label])
		return
	var old := {"power": 0.0, "turns": 0}
	for s: Dictionary in u.effects:
		if s.type == e:
			old = s
	_give(u, e, maxf(power, old.power), maxi(turns + (1 if own and f.current == u.id else 0), old.turns))
	_log(f, "%s · %s." % [title(u), label])
	if charging(u) and War.disrupts(e):
		_interrupt(f, u)


## a — знімок нападника на початок дії. hits збирає {id: {critical, weak, shattered, amount}}.
static func _attack(f: Dictionary, a: Dictionary, to: String, mult: float, magic: bool, r: JavaRandom, type: String, hits: Dictionary, sunder := false) -> void:
	var b := unit(f, to)
	if b.is_empty() or a.hp <= 0 or b.hp <= 0:
		return
	if not sunder and r.next_float() >= clampf(a.acc - b.dodge, .60, 1):
		if to == "hero":
			f.dodges += 1
		_log(f, title(b) + " ухиляється.")
		return
	var critical: bool = r.next_float() < a.crit
	var power := hit_power(f, a, b, mult, magic, type)
	var amount := _hit(power, a.cdmg if critical else 1.0, r.next_float())
	if sunder:
		amount += mini(amount, b.shield)
	var weak := charging(b) and type == weak_point(b)
	var shattered := type == "FIRE" and has(b, "FREEZE")
	var linked := reaction(b, type)
	hits[b.id] = {"critical": critical, "weak": weak, "shattered": shattered, "amount": amount, "reaction": linked.get("title", "")}
	var start: int = b.hp
	var marked := [b.mark, b.markTurns]
	_harm(f, b, amount)
	if weak:
		_log(f, "Влучання у слабке місце · +30% шкоди.")
		if charging(b):
			_interrupt(f, b)
	if shattered:
		_strip(b, "FREEZE")
		_log(f, "Розкол льоду · +25% шкоди.")
	_log(f, "%s → %s: %d%s." % [title(a), title(b), amount, " КРИТ" if critical else ""])
	if to == "hero":
		_energize(f, 5)
	if a.id == "hero":
		b.mark = marked[0]
		b.markTurns = marked[1]
		_imprint(b, type)
		if linked:
			_log(f, "%s · %s +%d%% шкоди." % [linked.title, title(b), linked.bonus])
			if linked.key == "STEAM":
				_energize(f, 5)
			if linked.key == "CURRENT" and b.hp > 0:
				_affect(f, b, "SLOW", .15, 2, r, true)
		if b.hp <= 0:
			_energize(f, 10)
		var steal := passive(f, "LIFESTEAL")
		if steal > 0:
			_heal(f, hero(f), minf(.15, (start - b.hp) * steal / hero(f).maxHp))


static func _end_turn(f: Dictionary, id: String) -> void:
	var u := unit(f, id)
	if u.is_empty():
		return
	u.gauge = 0.0
	if u.markTurns <= 1:
		u.mark = null
	u.markTurns = maxi(0, u.markTurns - 1)
	_age(u)
	u.turns += 1
	f.current = ""


static func _prepare(f: Dictionary) -> Dictionary:
	_settle(f)
	for step in 80:
		if f.status != "ACTIVE" or in_chamber(f) or f.current != "":
			return f
		var id := _select(f.units)
		f.current = id
		f.seq += 1
		var u := unit(f, id)
		if id == "hero":
			if f.ht >= MAX_TURNS:
				f.status = "LOST"
				f.current = ""
				_log(f, "Вичерпано ліміт ходів." if f.rift.trail or f.rift.danger >= 0 or f.rift.type == "INVASION" else "Ліміт ходів. Розлом нестабільний.")
				return f
			u.mp = mini(u.maxMp, u.mp + maxi(1, Say.round_up(u.maxMp * (.03 + passive(f, "MANA_REGEN")))))
			_strip(u, "GUARD")
			f.ht += 1
		var fog := Say.round_up(u.maxHp * .03) if id == "hero" and War.incident(f.rift).get("key") == "MIRE" and f.ht % 3 == 0 else 0
		if fog > 0:
			_log(f, "Отруйний туман · %d шкоди" % fog)
		var amount := tick_damage(f, u, u.effects) + fog
		if amount > 0:
			_harm(f, u, amount)
			_log(f, "%s: %d періодичної шкоди." % [title(u), amount])
		if u.hp <= 0:
			if id != "hero":
				_energize(f, 10)
			f.current = ""
			_settle(f)
		else:
			if has(u, "REGEN"):
				_heal(f, u, effect(u, "REGEN"))
			if not immobile(u):
				return f
			_end_turn(f, id)
			_log(f, title(u) + " пропускає хід.")
			_settle(f)
	f.status = "LOST"
	f.current = ""
	_log(f, "Битва завершилась через ліміт.")
	return f


static func _after(f: Dictionary, id: String) -> Dictionary:
	if f.status != "ACTIVE":
		return f
	_end_turn(f, id)
	return _prepare(f)


static func _reply(f: Dictionary) -> void:
	for u: Dictionary in f.units:
		if u.role != "HERO" and u.charge > 0:
			u.charge -= 1


# ---------------------------------------------------------------- дії

## action: attack, defend, potion, mana, sunder, ultimate, retreat або номер навички. Коли дія неможлива, повертає той самий f.
static func act(f: Dictionary, action: String, target_id := "", hits := {}) -> Dictionary:
	if f.status != "ACTIVE":
		return f
	hits.clear()
	var out := f.duplicate(true)
	if action == "retreat":
		out.status = "RETREATED"
		out.current = ""
		_log(out, "Відступ.")
		return out
	var ult := action == "ultimate"
	if in_chamber(f) or (ult and not can_ultimate(f)) or (not ult and not hero_turn(f)):
		return f
	var target := {}
	for u: Dictionary in foes(out):
		if u.hp > 0 and (target.is_empty() or u.id == target_id):
			target = u
	if target.is_empty():
		return f
	var r := _rng(f)
	var a := hero(f).duplicate(true)
	var h := hero(out)
	out.seq += 1
	match action:
		"attack":
			if finishable(target):
				_log(out, "Завершальний удар · +45% шкоди.")
			_energize(out, 15)
			var shield: int = target.shield
			_attack(out, a, target.id, basic_multiplier(target), false, r, basic_type(f), hits)
			if (out.dealt > f.dealt or target.shield < shield) and out.runes.size() > 1:
				out.runes.reverse()
		BREAK:
			if break_reason(f, target):
				return f
			h.mp -= BREAK_COST
			out.cd[BREAK] = f.ht + BREAK_COOLDOWN + 1
			_energize(out, 10)
			_attack(out, a, target.id, 1.15, false, r, "PHYSICAL", hits, true)
		"defend":
			out.defends += 1
			h.mp = mini(h.maxMp, h.mp + maxi(1, Say.round_up(h.maxMp * .05)))
			_energize(out, 10)
			_affect(out, h, "GUARD", .50, 1, r, true)
		"potion":
			if f.pots <= 0 or h.hp == h.maxHp:
				return f
			out.pots -= 1
			_heal(out, h, .35)
		"mana":
			if f.manaPots <= 0 or h.mp == h.maxMp:
				return f
			out.manaPots -= 1
			h.mp = mini(h.maxMp, h.mp + Say.round_up(h.maxMp * .40))
			_log(out, "Відновлено ману.")
		_:
			var s := ultimate(f) if ult else War.skill(action)
			if ult and s.is_empty():
				out.energy = 0
				out.ult = out.ht
				_attack(out, a, target.id, AWAKENING, false, r, basic_type(f), hits)
			elif s.is_empty() or (not ult and not can_skill(f, s)):
				return f
			elif _cast(out, s, a, target.id, ult, r, hits):
				return _prepare(out)
	if ult:
		_settle(out)
		if out.status == "ACTIVE":
			var now := unit(out, out.current)
			var before := unit(f, f.current)
			var late := unit(out, f.current)
			if now.is_empty() or now.hp <= 0 or (not hero_turn(f) and late and (immobile(late) or (charging(before) and not charging(late)))):
				out.current = ""
				return _prepare(out)
		return out
	_reply(out)
	return _after(out, "hero")


## Повертає true, коли навичка просуває хід і чергу треба порахувати одразу.
static func _cast(out: Dictionary, s: Dictionary, a: Dictionary, target: String, ult: bool, r: JavaRandom, hits: Dictionary) -> bool:
	var lv: int = out.skills[s.id]
	var h := hero(out)
	if ult:
		out.energy = 0
		out.ult = out.ht
	else:
		_energize(out, 20)
		h.mp -= War.mana(s, lv)
		out.cd[s.id] = out.ht + War.cooldown(s, lv) + 1
	_log(out, s.name)
	var before: int = out.dealt
	var targets := [target]
	if s.all:
		targets = foes(out).filter(alive).map(func(u: Dictionary) -> String: return u.id)
	if s.mult > 0:
		for id: String in targets:
			_attack(out, a, id, War.damage(s, lv), s.magical, r, s.type, hits)
	if s.effect:
		var good := not BAD.has(s.effect)
		for id: String in (["hero"] if good else targets):
			if good or s.mult <= 0 or hits.has(id):
				_affect(out, unit(out, id), s.effect, War.power(s, lv), s.turns, r, good)
	if s.heal > 0:
		_heal(out, h, s.heal * (1 + .1 * (lv - 1)))
	if s.drain > 0:
		_heal(out, h, minf(.35, (out.dealt - before) * s.drain / h.maxHp))
	if s.shield > 0:
		h.shield = mini(h.maxHp, Say.round_up(h.shield + h.maxHp * s.shield * (1 + .1 * (lv - 1))))
	if s.cleanse:
		h.effects = h.effects.filter(func(e: Dictionary) -> bool: return not BAD.has(e.type))
	if s.advance > 0:
		if not ult:
			_reply(out)
			_end_turn(out, "hero")
			h.gauge = READY * s.advance
			return true
		if out.current != "hero":
			h.gauge = minf(READY, h.gauge + READY * s.advance)
		else:
			_give(h, "HASTE", s.advance, 2)
	return false


static func intent(f: Dictionary, u: Dictionary) -> String:
	if has(u, "SILENCE"):
		return "Атака"
	if u.charge == 0:
		return cast_title(u)
	if charging(u) or _can_prepare(u):
		return "Підготовка"
	match u.role:
		"FROST":
			return "Крижана голка" if u.turns % 3 == 0 else "Атака"
		"EMBER":
			return "Палаюча сокира" if u.turns % 3 == 1 else "Атака"
		"HEALER":
			return "Лікування" if u.turns % 2 == 0 and foes(f).any(func(x: Dictionary) -> bool: return x.hp > 0 and x.hp * 2 < x.maxHp) else "Атака"
		"TANK":
			return "Щит" if u.turns % 3 == 1 else "Атака"
		"MAGE":
			return "Магічна атака"
	return "Атака"


## Хід ворога, чия черга зараз.
static func enemy(f: Dictionary, hits := {}) -> Dictionary:
	hits.clear()
	if f.status != "ACTIVE" or in_chamber(f) or hero_turn(f):
		return f
	var out := f.duplicate(true)
	var u := unit(out, out.current)
	if u.is_empty():
		out.current = ""
		return _prepare(out)
	var r := _rng(f)
	var action := intent(f, unit(f, f.current))
	var a := unit(f, f.current).duplicate(true)
	out.seq += 1
	match action:
		"Підготовка":
			if charging(u):
				return f
			u.charge = response_turns(u)
			u.shield = maxi(maxi(u.shield, 1), Say.round_up(u.maxHp * (.09 if u.role == "MAGE" else .045)))
			_log(out, "%s · %s · ходів на відповідь %d." % [title(u), cast_title(u), response_turns(u)])
		"Потужний удар!", "Вогняний вибух":
			_release_cast(u)
			_attack(out, a, "hero", _cast_factor(a), a.role == "MAGE", r, "FIRE" if a.role == "MAGE" else "PHYSICAL", hits)
		"Лікування":
			var worst := {}
			for x: Dictionary in foes(out):
				if x.hp > 0 and (worst.is_empty() or float(x.hp) / x.maxHp < float(worst.hp) / worst.maxHp):
					worst = x
			_heal(out, worst, .17)
		"Щит":
			u.shield = mini(u.maxHp / 2, u.shield + u.maxHp / 5)
			_log(out, title(u) + " піднімає щит.")
		_:
			var frost := action == "Крижана голка"
			var fire := action == "Палаюча сокира"
			var magic := action == "Магічна атака"
			_attack(out, a, "hero", 1.35 if a.role == "BERSERK" and a.hp * 2 < a.maxHp else 1.0, magic or frost, r,
				"WATER" if frost else "FIRE" if fire else "ARCANE" if magic else "PHYSICAL", hits)
			if out.dodges == f.dodges:
				if frost:
					_affect(out, hero(out), "SLOW", .15, 2, r)
				elif fire:
					_affect(out, hero(out), "BURN", .025, 2, r)
				elif magic and a.turns % 3 == 1:
					_affect(out, hero(out), "BURN", .04, 2, r)
	return _after(out, a.id)


# ---------------------------------------------------------------- підземелля

static func puzzle(f: Dictionary) -> Dictionary:
	return Depths.puzzle(f.depthsV1.path, f.rift)


## Крок у залі: {"pick": i}, {"reset": true}, {"pass": true}, {"enter": "SPRING"}.
static func explore(f: Dictionary, step: Dictionary) -> Dictionary:
	if f.depthsV1 == null or not in_chamber(f) or f.status != "ACTIVE":
		return f
	var out := f.duplicate(true)
	var run: Dictionary = out.depthsV1
	if step.has("enter"):
		if run.seal == "LOCKED":
			return f
		var h := hero(out)
		var guard: int = h.maxHp / 5 if run.seal == "SOLVED" else 0
		h.shield += guard
		if step.enter == "SPRING":
			h.hp = mini(h.maxHp, h.hp + h.maxHp / 4)
			h.mp = mini(h.maxMp, h.mp + h.maxMp / 4)
		elif step.enter == "FIRE":
			_energize(out, 40)
		run.room = step.enter
		_log(out, War.table().chambers[step.enter] + (" · Щит +%d" % guard if guard else ""))
		return _prepare(out)
	if run.seal != "LOCKED":
		return f
	if step.has("pass"):
		run.input = []
		run.seal = "BYPASSED"
	elif step.has("reset"):
		run.input = []
	else:
		var p := puzzle(f)
		if step.pick < 0 or step.pick >= p.options.size() or run.input.has(step.pick) or run.input.size() >= p.answer.size():
			return f
		run.input.append(step.pick)
		if Depths.accepts(p, run.input):
			run.seal = "SOLVED"
	return out

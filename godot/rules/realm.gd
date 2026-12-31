class_name Realm
## Світ гри: розломи, гільдія, маєток, столиця, есенція волі. Стан — словник battleWorldV1 зі старої версії.
## Функції змінюють w на місці й повертають false чи порожнє, коли дія неможлива.

const HOUR := 3600000
const DAY := 24 * HOUR
const INTERVAL := 18 * HOUR
const LIFETIME := 48 * HOUR
const WEEK := 168 * HOUR
const PERIOD := 72 * HOUR
const CREST := 16
const TRIALS := 3
const FOREVER := 0x7fffffffffffffff
const GATE := 35
const TRIP := 15
const FORGE := 100
const ALTAR := 10


static func blank() -> Dictionary:
	return {"v": 1, "twoShoresV1": "0|0|-|-|0", "peopleV1": "", "twoShoresTestV1": "",
		"will": {"net": 0, "day": 0, "tasks": 0, "perfect": false, "week": false, "paid": 0, "gate": 0, "shrine": "", "lands": {}},
		"district": {"bank": 0, "goal": 0, "beds": [null, null, null], "jobDay": 0, "job": "", "done": false, "prayer": 0, "charges": 0, "curse": 0,
			"known": 0, "prepared": 0, "owned": 1, "mount": 0, "arenaDay": 0, "wins": 0},
		"guild": {"week": -1, "rep": 0, "dust": 0, "progress": {}, "mail": {}, "tick": -1, "threat": {}, "day": -1, "patrol": null},
		"estate": {"chosen": "LUNA", "traveller": null, "route": null, "start": null, "journeys": {}, "relics": [], "display": null, "cleared": {},
			"stamp": 0, "attempts": 0, "homeTier": "HUT"},
		"next": 0, "interval": INTERVAL, "weekly": -1, "nextInvasion": 0, "invasion": null, "materials": {}, "bestiary": {}, "alchemy": {}, "prepared": null,
		"sockets": [], "path": null, "rifts": [], "build": {"learned": {}, "equipped": [], "revealed": [], "branches": []},
		"records": {"wins": 0, "bosses": 0, "lowHp": 0, "defended": 0, "dodges": 0, "anomaly": 0, "world": 0, "misses": 0, "hints": []},
		"fight": null, "result": null}


static func read(text: String) -> Dictionary:
	if text.is_empty():
		return blank()
	var w: Dictionary = Wire.read(text)
	if not w.has("interval"):
		w.interval = 8 * HOUR
	var base := blank()
	for k: String in base:
		if not w.has(k) or (w[k] == null and base[k] != null):
			w[k] = base[k]
		elif base[k] is Dictionary:
			w[k].merge(base[k])
	for r: Dictionary in w.rifts + [w.invasion, w.guild.patrol, w.fight.rift if w.fight else null].filter(func(x: Variant) -> bool: return x != null):
		r.merge({"danger": -1, "trail": null, "step": null})
	if w.fight:
		w.fight.merge({"depthsV1": null, "omen": null, "outfit": null, "wardrobe": null, "showHelm": false, "ult": -1, "potion": null, "form": null,
			"stage": 0, "pet": null, "petRank": 0, "runes": [], "masters": [], "species": []})
		for u: Dictionary in w.fight.units:
			u.merge({"charge": -1, "nextCast": 1, "fury": 0, "mark": null, "markTurns": 0})
	return w


static func events(w: Dictionary) -> Array:
	return w.rifts + [w.invasion, w.guild.patrol].filter(func(r: Variant) -> bool: return r != null)


# ---------------------------------------------------------------- розломи

static func week_of(now: int) -> int:
	return floori(float(now + 72 * HOUR) / WEEK)


static func refresh(w: Dictionary, now: int, level: int) -> void:
	var held: String = w.fight.rift.id if w.fight else ""
	w.rifts = w.rifts.filter(func(r: Dictionary) -> bool: return r.ends > now or r.id == held)
	var n: int = now if w.next <= 0 else w.next - clampi(w.interval, HOUR, 168 * HOUR) + INTERVAL if w.interval != INTERVAL else w.next
	if n < now - LIFETIME:
		n += (now - LIFETIME - n) / INTERVAL * INTERVAL
	while n <= now:
		if n + LIFETIME > now and w.rifts.filter(func(r: Dictionary) -> bool: return r.type != "WORLD" and r.type != "DUNGEON").size() < 3:
			var rng := JavaRandom.new(n ^ 0x414C414E4543)
			var roll := rng.next_float() * 100
			var type := "NORMAL" if roll < 65 else "ELITE" if roll < 88 else "RARE" if roll < 97 else "BOSS" if roll < 99.5 else "ANOMALY"
			var lv := clampi(level + (1 if type in ["ELITE", "BOSS", "ANOMALY"] else 0), 1, 100)
			w.rifts.append(War.rift("r%d" % n, type, lv, n, n + LIFETIME, rng.next_long()))
		n += INTERVAL
	w.next = n
	w.interval = INTERVAL
	var week := week_of(now)
	if week > w.weekly:
		var start := week * WEEK - 72 * HOUR
		for q: Array in [["WORLD", 5], ["DUNGEON", 6]]:
			w.rifts.append(War.rift("w%d_%s" % [week, q[0]], q[0], clampi(level, 1, 100), start, start + WEEK, JavaRandom.new(start + q[1]).next_long()))
		w.weekly = week
	_invasion(w, now, level, held)
	guild_advance(w, now, level, held)


static func _invasion(w: Dictionary, now: int, level: int, held: String) -> void:
	if w.invasion and w.invasion.id == held:
		return
	if w.nextInvasion > now:
		if w.invasion and w.invasion.ends <= now:
			w.invasion = null
		return
	var next: int = now + PERIOD if w.nextInvasion <= 0 else w.nextInvasion + ((now - w.nextInvasion) / PERIOD + 1) * PERIOD
	var start := next - PERIOD
	w.nextInvasion = next
	w.invasion = War.rift("i%d" % start, "INVASION", clampi(level, 1, 100), start, start + 48 * HOUR, start) if now < start + 48 * HOUR else null


# ---------------------------------------------------------------- навички

static func spent(b: Dictionary) -> int:
	var sum := 0
	for id: String in b.learned:
		var s := War.skill(id)
		if s:
			sum += War.cost(s)
			for lv in range(1, clampi(b.learned[id], 1, 5)):
				sum += War.upgrade_cost(s, lv)
	return sum


static func points(b: Dictionary, level: int) -> int:
	return maxi(0, 3 + level - 1 + 2 * (level / 5) - spent(b))


static func visible(b: Dictionary, s: Dictionary) -> bool:
	if s.secret:
		return b.revealed.has(s.id)
	return not War.row("branches", s.branch).hidden or b.branches.has(s.branch)


static func trained(b: Dictionary, family: int) -> bool:
	return b.learned.keys().any(func(id: String) -> bool: return War.skill(id).get("branch") == GearCatalog.BRANCH_KEYS[family - 2])


static func families(w: Dictionary) -> Array:
	var out := []
	for i in GearCatalog.BRANCH_KEYS.size():
		var b := War.row("branches", GearCatalog.BRANCH_KEYS[i])
		if not b.hidden or w.build.branches.has(b.key):
			out.append(i + 2)
	return out


## Показник героя, від якого залежить гілка.
static func branch_stat(q: Dictionary, branch: String) -> int:
	match branch:
		"WARRIOR", "BERSERKER":
			return q.str
		"MAGE", "SHADOW", "TIME", "ABYSS":
			return q.int
		"ASSASSIN":
			return (q.str + q.end + q.disc) / 3
		"GUARD", "PALADIN":
			return q.end
		"HEALER":
			return mini(q.int, q.end)
		"SPELLBLADE":
			return mini(q.int, q.str)
		"TACTIC", "ALCHEMIST":
			return (q.int + q.disc) / 2
	return 100


## Чому навичку не можна вивчити; порожньо, коли можна.
static func lacking(b: Dictionary, s: Dictionary, q: Dictionary) -> String:
	if not visible(b, s):
		return "Недоступно"
	var lv: int = b.learned.get(s.id, 0)
	if lv >= 5:
		return "Максимальний рівень"
	if lv == 0 and s.previous and not b.learned.has(s.previous):
		return "Спершу: " + War.skill(s.previous).name
	if q.combat < s.level + lv * 2:
		return "Бойовий рівень %d" % (s.level + lv * 2)
	if branch_stat(q, s.branch) < s.stat + lv:
		return "Показник гілки %d" % (s.stat + lv)
	return "Недостатньо SP" if points(b, q.combat) < (War.cost(s) if lv == 0 else War.upgrade_cost(s, lv)) else ""


static func learn(b: Dictionary, id: String, q: Dictionary) -> bool:
	var s := War.skill(id)
	if s.is_empty() or lacking(b, s, q):
		return false
	var fresh: bool = not b.learned.has(id)
	b.learned[id] = b.learned.get(id, 0) + 1
	if fresh and not b.equipped.has(id):
		equip(b, id)
	return true


static func skill_icon(id: String) -> String:
	return "skill_" + id


static func equip(b: Dictionary, id: String) -> bool:
	var s := War.skill(id)
	if s.is_empty() or not b.learned.has(id) or not visible(b, s):
		return false
	if b.equipped.has(id):
		b.equipped.erase(id)
		return true
	if b.equipped.filter(func(x: String) -> bool: return War.skill(x).kind == s.kind).size() >= {"ACTIVE": 4, "PASSIVE": 2, "ULTIMATE": 1}[s.kind]:
		return false
	b.equipped.append(id)
	return true


## Нові таємні шляхи; повертає їхні назви.
static func discover(w: Dictionary, q: Dictionary) -> PackedStringArray:
	var b: Dictionary = w.build
	var r: Dictionary = w.records
	var agi: int = (q.str + q.end + q.disc) / 3
	var per: int = (q.int + q.disc) / 2
	var out := PackedStringArray()
	for k: Array in [["warden_mark", r.bosses >= 1], ["world_echo", r.world >= 1], ["blood_will", r.lowHp >= 3], ["mind", q.english >= 100 and q.int >= 30],
			["unyielding", q.end >= 25 and q.physical >= 60 and r.defended >= 1], ["abyss", r.anomaly >= 1 and q.int >= 40 and q.end >= 30],
			["shadow_step", r.dodges >= 50 and agi >= 25], ["will", q.perfect >= 100]]:
		if k[1] and not b.revealed.has(k[0]):
			b.revealed.append(k[0])
			out.append(War.skill(k[0]).name)
	var strong := func(branch: String) -> bool:
		return b.learned.keys().filter(func(id: String) -> bool: return War.skill(id).get("branch") == branch).size() >= 3
	for k: Array in [["SPELLBLADE", q.str >= 20 and q.int >= 20 and strong.call("WARRIOR") and strong.call("MAGE")],
			["SHADOW", agi >= 20 and q.int >= 20 and strong.call("ASSASSIN") and strong.call("MAGE")],
			["PALADIN", q.end >= 25 and q.int >= 20 and strong.call("GUARD") and strong.call("HEALER")],
			["ALCHEMIST", q.int >= 20 and per >= 25 and strong.call("HEALER") and strong.call("TACTIC")],
			["BERSERKER", q.str >= 30 and q.end >= 25 and b.revealed.has("blood_will")],
			["TIME", agi >= 35 and q.int >= 35 and r.anomaly >= 1],
			["ABYSS", q.rank in ["A", "S"] and b.revealed.has("abyss") and r.world >= 1]]:
		if k[1] and not b.branches.has(k[0]):
			b.branches.append(k[0])
			out.append(War.row("branches", k[0]).label)
	return out


static func talents(items: Array[Item], b: Dictionary) -> Dictionary:
	var out := {}
	var counts := set_counts(items)
	for f: int in counts:
		if counts[f] >= 3 and trained(b, f):
			var t: Dictionary = War.table().talents[f - 2]
			out[t.effect] = out.get(t.effect, 0.0) + t.step * talent_stage(counts[f])
	return out


static func talent_stage(count: int) -> int:
	return 3 if count >= 7 else 2 if count >= 5 else 1 if count >= 3 else 0


static func talent_text(t: Dictionary, count: int) -> String:
	var v := Say.percent(t.step * talent_stage(count))
	return "%s +%s" % [War.table().passives[t.effect], v.trim_suffix("%") + " в. п." if t.effect in ["DODGE", "CRIT", "RESIST", "CRIT_DAMAGE"] else v]


static func set_counts(items: Array[Item]) -> Dictionary:
	var out := {}
	for i in Gear.dressed(items):
		if not i.broken and i.family >= 2:
			out[i.family] = out.get(i.family, 0) + 1
	return out


# ---------------------------------------------------------------- пробудження, алхімія, супутники

static func form_stage(w: Dictionary, form: Variant) -> int:
	if not form:
		return 0
	var ranks := 0
	for id: String in w.build.learned:
		if War.skill(id).get("branch") == War.row("forms", form).branch:
			ranks += clampi(w.build.learned[id], 0, 5)
	return 2 if ranks >= 5 and w.records.wins >= 10 and w.records.bosses >= 1 else 1 if ranks >= 2 and w.records.wins >= 3 else 0


static func toggle_formula(w: Dictionary, key: String) -> bool:
	if w.alchemy.get(key, 0) <= 0:
		return false
	if not War.row("formulas", key).type:
		w.prepared = null if w.prepared == key else key
	elif w.sockets.has(key):
		w.sockets.erase(key)
	elif w.sockets.size() < 2:
		w.sockets.append(key)
	else:
		return false
	return true


static func brew(w: Dictionary, g: Gear, key: String) -> bool:
	var f := War.row("formulas", key)
	var n: int = w.alchemy.get(key, 0)
	if w.fight or g.gold < f.cost or n >= (1 if f.type else 20):
		return false
	for m: String in f.needs:
		if w.materials.get(m, 0) < f.needs[m]:
			return false
	for m: String in f.needs:
		spend(w, m, f.needs[m])
	g.gold -= f.cost
	w.alchemy[key] = n + 1
	return true


static func spend(w: Dictionary, material: String, n: int) -> void:
	w.materials[material] -= n
	if w.materials[material] <= 0:
		w.materials.erase(material)


static func trips(w: Dictionary) -> int:
	return w.estate.journeys.values().reduce(func(a: int, b: int) -> int: return a + b, 0)


static func owns_pet(w: Dictionary, pet: String) -> bool:
	match pet:
		"OWL":
			return trips(w) > 0
		"FOX":
			return w.estate.cleared.get("ICE", 0) > 0
		"DRAKE":
			return w.estate.cleared.get("FIRE", 0) > 0
	return true


static func pet_rank(w: Dictionary, pet: String) -> int:
	var n: int = w.estate.journeys.get(pet, 0)
	return 1 if n <= 1 else 2 if n <= 4 else 3


static func companion(w: Dictionary) -> Variant:
	var p: String = w.estate.chosen
	return p if owns_pet(w, p) and w.estate.traveller != p else null


static func loadout(w: Dictionary, type: String, items: Array[Item], a: Armory) -> Dictionary:
	var armed := Gear.dressed(items).any(func(i: Item) -> bool: return i.slot == 0 and not i.broken)
	var stage := form_stage(w, w.path)
	var pet: Variant = companion(w)
	var skin := a.skin if a.skin and a.collected(a.skin) == 8 else null
	return {"runes": w.sockets.map(func(k: String) -> String: return War.row("formulas", k).type) if armed else [],
		"potion": w.prepared if w.prepared and w.alchemy.get(w.prepared, 0) > 0 and type != "TRAINING" else null,
		"form": w.path if stage > 0 else null, "stage": stage, "pet": pet, "petRank": pet_rank(w, pet) if pet else 0,
		"outfit": Gear.dressed(items).map(func(i: Item) -> String: return i.encode()), "wardrobe": skin.key if skin else null, "showHelm": a.helmet}


# ---------------------------------------------------------------- маєток, експедиції, стежки

static func trip_end(w: Dictionary) -> int:
	return w.estate.start + War.row("routes", w.estate.route).hours * HOUR if w.estate.traveller else 0


static func pieces(route: Dictionary) -> Array:
	return [route.first, route.first + 1, route.first + 2]


static func dispatch(w: Dictionary, pet: String, route: String, now: int) -> bool:
	if w.estate.traveller or not owns_pet(w, pet):
		return false
	w.estate.traveller = pet
	w.estate.route = route
	w.estate.start = now
	return true


## Повернення супутника: {loot, relic, completed}.
static func collect(w: Dictionary, now: int) -> Dictionary:
	var e: Dictionary = w.estate
	if not e.traveller or now < trip_end(w):
		return {}
	var route := War.row("routes", e.route)
	var relic := -1
	for p: int in pieces(route):
		if relic < 0 and not e.relics.has(p):
			relic = p
	var loot := Loot.new()
	loot.materials = {route.material: route.prize + pet_rank(w, e.traveller) - 1}
	e.journeys[e.traveller] = e.journeys.get(e.traveller, 0) + 1
	if relic >= 0:
		e.relics.append(relic)
	var complete := relic >= 0 and pieces(route).all(func(p: int) -> bool: return e.relics.has(p))
	loot.shards = (5 if complete else 0) + route.hours / 12
	e.traveller = null
	e.route = null
	e.start = null
	Loot.merge(w.materials, loot.materials)
	return {"loot": loot, "relic": relic, "completed": complete}


static func trials_left(w: Dictionary, day: int) -> int:
	return TRIALS if day > w.estate.stamp else clampi(TRIALS - w.estate.attempts, 0, TRIALS)


static func trail_open(w: Dictionary, trail: String) -> bool:
	return w.estate.cleared.get("TOWER", 0) >= War.row("trails", trail).gate


static func has_trophy(w: Dictionary, i: int) -> bool:
	var e: Dictionary = w.estate
	if e.relics.has(i):
		return true
	match i:
		0:
			return w.records.wins > 0
		1:
			return trips(w) >= 1
		2:
			return w.records.bosses > 0
		3:
			return e.cleared.get("TOWER", 0) >= 5
		4:
			return e.cleared.get("ICE", 0) >= 1
		5:
			return e.cleared.get("FIRE", 0) >= 1
		6:
			return range(7, 16).all(func(k: int) -> bool: return e.relics.has(k))
	return false


static func renovate(w: Dictionary, g: Gear) -> bool:
	var i := War.order("homes", w.estate.homeTier) + 1
	if i >= War.table().homes.size() or g.gold < War.table().homes[i].price:
		return false
	g.gold -= War.table().homes[i].price
	w.estate.homeTier = War.table().homes[i].key
	return true


# ---------------------------------------------------------------- гільдія

static func danger(w: Dictionary, zone: String) -> int:
	return w.guild.threat.get(zone, 20)


static func contract_count(w: Dictionary, key: String) -> int:
	var raw: int = w.guild.progress.get(key, 0)
	if key != "CREST" and key != "RESCUE":
		return raw
	return _bits(raw)


static func _bits(n: int) -> int:
	var out := 0
	while n > 0:
		out += n & 1
		n >>= 1
	return out


static func contract_active(key: String, week: int) -> bool:
	return week % 2 == 0 if key == "WATCH" else week % 2 != 0 if key == "RESCUE" else true


static func contract_unlocked(w: Dictionary, c: Dictionary, rank: String) -> bool:
	return "EDCBAS".find(rank) >= "EDCBAS".find(c.rank) and w.guild.rep >= c.need


static func guild_advance(w: Dictionary, now: int, level: int, held := "") -> void:
	var g: Dictionary = w.guild
	var week := week_of(now)
	var slot := now / (12 * HOUR)
	var today := now / DAY
	if week > g.week:
		g.week = week
		g.progress = {}
	if slot > g.tick:
		var change: int = 0 if g.tick < 0 else mini(slot - g.tick, 20) * 5
		for r: Dictionary in War.table().regions:
			g.threat[r.key] = mini(100, danger(w, r.key) + change)
		g.tick = slot
	if g.patrol and g.patrol.id == held:
		return
	if today > g.day:
		var zone: String = War.table().incidents[today % 5].key
		var place := War.order("regions", zone)
		g.day = today
		g.patrol = War.rift("p%d" % today, "NORMAL", clampi(level, 1, 100), today * DAY, (today + 1) * DAY, today * 5 + place)
		g.patrol.danger = danger(w, zone)
	elif g.patrol:
		g.patrol.danger = danger(w, War.region(g.patrol).key)


static func patrol_gold(r: Dictionary) -> int:
	return 20 + r.danger / 2 + (40 if War.incident(r).key == "KEEP" else 0)


static func patrol_shards(r: Dictionary) -> int:
	return 1 + r.danger / 50 + (3 if War.incident(r).key == "CAVE" else 0)


## Перемога просуває контракти; повертає назви щойно виконаних.
static func _record(w: Dictionary, f: Dictionary, rank: String, now: int) -> Array:
	var r: Dictionary = f.rift
	var zone: String = War.region(r).key
	guild_advance(w, now, r.lv, r.id)
	var g: Dictionary = w.guild
	var local: bool = r.danger >= 0
	var portal: bool = r.type != "INVASION" and not local
	var ghosts := func(units: Array) -> int: return units.filter(func(u: Dictionary) -> bool: return u.role == "ASSASSIN").size()
	var out := []
	for c: Dictionary in War.table().contracts:
		if not contract_active(c.key, g.week) or not contract_unlocked(w, c, rank) or contract_count(w, c.key) >= c.goal:
			continue
		var old: int = g.progress.get(c.key, 0)
		var score := old
		match c.key:
			"CREST":
				score |= 1 << War.order("regions", zone)
			"RESCUE":
				score |= 1 if local else 2 if r.type == "INVASION" else 0
			"GHOST":
				score += ghosts.call(Duel.foes(f)) + (ghosts.call(Duel.enemies(r, 1, f.omen if f.omen else "")) if f.wave > 1 else 0)
			"PATROL", "WATCH":
				score += int(local)
			"RIFTS":
				score += int(portal)
			"ELITE", "WORLD":
				score += int(r.type == c.key)
			"PURE":
				score += int(r.type == "DUNGEON" and not f.potion and f.pots == 2 and f.manaPots == 1)
		if score == old:
			continue
		g.progress[c.key] = score if c.key in ["CREST", "RESCUE"] else mini(score, c.goal)
		if contract_count(w, c.key) >= c.goal:
			g.mail[c.key] = g.mail.get(c.key, 0) + 1
			out.append(c.title)
	g.threat[zone] = maxi(0, danger(w, zone) - (50 if local else 20))
	if g.patrol and g.patrol.id == r.id:
		g.patrol = null
	elif g.patrol and War.region(g.patrol).key == zone:
		g.patrol.danger = g.threat[zone]
	return out


## Після розрахунку бою: оновлює гільдію й дописує підсумок.
static func report(w: Dictionary, f: Dictionary, rank: String, now: int) -> void:
	var q: Variant = w.result
	if not q or not q.won or f.status != "WON" or f.rift.trail or q.training:
		return
	var done := _record(w, f, rank, now)
	var zone := War.region(f.rift)
	var lines := [q.eventName, "%s · небезпека %d%%" % [zone.short, danger(w, zone.key)]] + done.map(func(t: String) -> String: return "Виконано · " + t)
	q.eventName = "\n".join(lines.filter(func(s: String) -> bool: return s != ""))


## Нагорода за контракт: текст або порожньо.
static func claim(w: Dictionary, g: Gear, key: String, level: int, focus: int) -> String:
	var due: int = w.guild.mail.get(key, 0)
	if due <= 0 or w.fight:
		return ""
	if due == 1:
		w.guild.mail.erase(key)
	else:
		w.guild.mail[key] = due - 1
	var c := War.row("contracts", key)
	w.guild.rep += c.rep
	var loot := Loot.new()
	var extra := ""
	match key:
		"PATROL":
			loot.shards = 3
		"GHOST":
			g.gold += 80
			extra = "80 золота"
		"RIFTS":
			loot.materials = Loot.every(3)
		"ELITE":
			w.guild.dust += 1
			extra = "Зоряний пил +1"
		"PURE":
			for f: Dictionary in War.table().formulas:
				if extra == "" and f.type and w.alchemy.get(f.key, 0) == 0:
					w.alchemy[f.key] = 1
					extra = f.title
			if extra == "":
				loot.shards = 10
		"WORLD":
			loot.item = Loot.artifact(g, level, 3, JavaRandom.new(w.guild.week ^ g.next_id), focus, families(w))
		"CREST":
			if w.estate.relics.has(CREST):
				loot.shards = 20
			else:
				w.estate.relics.append(CREST)
				extra = War.table().keepsakes[CREST]
		"WATCH":
			loot.materials = {"ESSENCE": 2}
			loot.shards = 6
		"RESCUE":
			loot.materials = {"FANG": 2}
			loot.shards = 6
	Loot.merge(w.materials, loot.materials)
	loot.apply(g)
	return "%s  ·  +%d репутації" % [extra if extra else loot.summary(), c.rep]


static func exchange_dust(w: Dictionary, key: String) -> bool:
	if w.fight or w.guild.dust <= 0 or War.row("formulas", key).type or w.alchemy.get(key, 0) >= 20:
		return false
	w.guild.dust -= 1
	w.alchemy[key] = w.alchemy.get(key, 0) + 1
	return true


# ---------------------------------------------------------------- есенція волі

static func will_balance(w: Dictionary) -> int:
	return maxi(0, w.will.net)


static func will_sync(w: Dictionary, today: int, count: int, full: bool, week_done: bool) -> bool:
	var v: Dictionary = w.will
	if today < v.day:
		return false
	var was := v.duplicate()
	var same: bool = v.day > 0 and Dates.monday(today) == Dates.monday(v.day)
	var daily: int = v.tasks * 5 + (10 if v.perfect else 0) if today == v.day else 0
	var weekly := 15 if same and v.week else 0
	v.day = today
	v.tasks = clampi(count, 0, 5)
	v.perfect = full
	v.week = week_done
	v.paid = v.paid if same else 0
	v.net += v.tasks * 5 + (10 if full else 0) - daily + (15 if week_done else 0) - weekly
	return v != was


static func will_pay(w: Dictionary, n: int) -> bool:
	if will_balance(w) < n:
		return false
	w.will.net -= n
	return true


static func goal_bonus(w: Dictionary, goal: Array) -> int:
	var step := 10 if goal[0] in ["WORDS", "WEIGHT"] or (goal[0] == "SET" and Tasks.ex(goal[1]).get("unit") == "с") else 3
	var units: int = (goal[3] - goal[2]) / step
	var n: int = mini(50 if units >= 5 else 30 if units >= 2 else 20 if units >= 1 else 0, 50 - w.will.paid)
	return n if n >= 20 else 0


static func open_vault(w: Dictionary, today: int, now: int, level: int) -> bool:
	if today <= w.will.gate or w.fight or w.result or w.rifts.any(func(r: Dictionary) -> bool: return War.is_vault(r) and r.ends > now) or not will_pay(w, GATE):
		return false
	w.rifts = w.rifts.filter(func(r: Dictionary) -> bool: return not War.is_vault(r))
	w.rifts.append(War.rift("will:%d" % today, "DUNGEON", clampi(level, 1, 100), now, now + DAY, now ^ 731))
	w.will.gate = today
	return true


static func light_altar(w: Dictionary, key: String) -> bool:
	if w.will.shrine or not will_pay(w, ALTAR):
		return false
	w.will.shrine = key
	return true


static func scout(w: Dictionary, land: String) -> bool:
	if w.will.lands.has(land) or not will_pay(w, War.row("lands", land).cost):
		return false
	w.will.lands[land] = 0
	return true


static func harvest_land(w: Dictionary, land: String, today: int) -> bool:
	if not w.will.lands.has(land) or today <= w.will.lands[land]:
		return false
	w.will.lands[land] = today
	Loot.merge(w.materials, {War.row("lands", land).material: 1})
	return true


static func send_echo(w: Dictionary, route: String, now: int) -> bool:
	if w.will.has("trip") or not will_pay(w, TRIP):
		return false
	w.will.trip = {"route": route, "start": now}
	return true


static func collect_echo(w: Dictionary, now: int) -> bool:
	if not w.will.has("trip") or now < w.will.trip.start + 4 * HOUR:
		return false
	Loot.merge(w.materials, {War.row("routes", w.will.trip.route).material: 3})
	w.will.erase("trip")
	return true


# ---------------------------------------------------------------- столиця

static func arena_wins(w: Dictionary, day: int) -> int:
	return 0 if day > w.district.arenaDay else w.district.wins


static func challenge(w: Dictionary, day: int, level: int, now: int) -> Dictionary:
	var n := arena_wins(w, day) + 1
	if day < w.district.arenaDay or n > 3:
		return {}
	return War.rift("col:%d:%d" % [day, n], "TRAINING", clampi(level, 1, 100), now, FOREVER, day * 31 + n)


static func errand_done(w: Dictionary, day: int, kind: String) -> void:
	if day == w.district.jobDay and w.district.job == kind:
		w.district.done = true


static func polish_price(i: Item) -> int:
	return 60 + 40 * i.tier + maxi(0, i.quality - 100) * 4


static func ripe(w: Dictionary, now: int) -> int:
	return w.district.beds.filter(func(b: Variant) -> bool: return b != null and b.ready <= now).size()


## Послуги міста. Повертає [чи вдалося, повідомлення].
static func order(w: Dictionary, g: Gear, level: int, day: int, now: int, service: String, n := 0, extra: Variant = null) -> Array:
	if w.fight or w.result:
		return [false, "Спершу заверши бій"]
	var s: Dictionary = w.district
	var no := [false, "Перевір умови й доступні ресурси."]
	var pay := func(price: int) -> bool:
		if g.gold < price:
			return false
		g.gold -= price
		return true
	match service:
		"DEPOSIT":
			if n <= 0 or not pay.call(n):
				return no
			s.bank += n
			return [true, "На рахунку +%d" % n]
		"WITHDRAW":
			if n <= 0 or n > s.bank:
				return no
			s.bank -= n
			g.gold += n
			return [true, "У гаманці +%d" % n]
		"GOAL":
			s.goal = maxi(0, n)
		"PLANT":
			var c: Dictionary = Story.table().crops[extra]
			if s.beds[n] != null or not pay.call(c.cost):
				return no
			s.beds[n] = {"crop": c.key, "ready": now + c.hours * HOUR}
		"HARVEST":
			var drops := {}
			for i in 3:
				if s.beds[i] != null and s.beds[i].ready <= now:
					var m: String = Story.row("crops", s.beds[i].crop).material
					drops[m] = drops.get(m, 0) + 3
					s.beds[i] = null
			if drops.is_empty():
				return no
			Loot.merge(w.materials, drops)
			errand_done(w, day, "GARDEN")
			return [true, "\n".join(drops.keys().map(func(m: String) -> String: return "%s  +%d" % [War.row("materials", m).title, drops[m]]))]
		"TAKE":
			if day <= s.jobDay or (n == 2 and arena_wins(w, day) == 3):
				return no
			s.jobDay = day
			s.job = Story.table().errands[n].key
			s.done = false
		"CLAIM":
			if s.job == "" or day != s.jobDay or not s.done:
				return no
			var j := Story.row("errands", s.job)
			Loot.merge(w.materials, {j.material: 2})
			g.gold += j.gold
			s.job = ""
			s.done = false
			return [true, "+%d золота · %s +2" % [j.gold, War.row("materials", j.material).title]]
		"PRAY":
			if s.charges > 0 or not pay.call(45):
				return no
			s.prayer = n + 1
			s.charges = 3
		"CLEANSE":
			if s.curse <= 0 or not pay.call(25):
				return no
			s.curse = 0
		"SPELL":
			if s.prepared == n + 1 or (s.known & (1 << n) == 0 and not pay.call(150)):
				return no
			s.known |= 1 << n
			s.prepared = n + 1
		"MOUNT":
			if n == s.mount or (s.owned & (1 << n) == 0 and not pay.call(Story.table().stablePrices[n])):
				return no
			s.owned |= 1 << n
			s.mount = n
		"POLISH":
			var i := g.find(n)
			if i == null or i.broken or level < Item.MIN_LEVEL[i.tier] or i.quality >= 120:
				return no
			var m := Loot.for_slot(i.slot)
			if w.materials.get(m, 0) < 2 + i.tier or not pay.call(polish_price(i)):
				return no
			spend(w, m, 2 + i.tier)
			i.quality = mini(120, i.quality + 5)
			return [true, "Якість · %d%%" % i.quality]
	return [true, ""]


## Правила Колізею та благословення міста на початку бою.
static func city_rules(w: Dictionary, f: Dictionary) -> void:
	var s: Dictionary = w.district
	var h := Duel.hero(f)
	var n := War.cup(f.rift)
	if f.rift.type == "TRAINING":
		if n > 0:
			f.log.append(Story.table().rounds[n - 1])
		if n == 1:
			f.pots = 0
			f.manaPots = 0
		elif n == 2:
			for u: Dictionary in Duel.foes(f):
				u.shield += u.maxHp * 12 / 100
			f.energy = mini(100, f.energy + 30)
		elif n == 3:
			for u: Dictionary in f.units:
				u.atk *= 1.15
				u.magic *= 1.15
		return
	var factor: float = 1.0 + (.05 if s.prayer == 1 else 0.0) + (.04 if s.prepared == 3 else 0.0) - (.05 if s.curse > 0 else 0.0)
	h.atk *= factor
	h.magic *= factor
	h.shield += h.maxHp * ((10 if s.prayer == 2 else 0) + (6 if s.prepared == 2 else 0)) / 100
	if s.prepared == 1:
		f.energy = mini(100, f.energy + 15)
	if s.prayer > 0:
		f.log.append(Story.table().prayers[s.prayer - 1])
	if s.prepared > 0:
		f.log.append(Story.table().chants[s.prepared - 1])
	if s.curse > 0:
		f.log.append("Тінь арени")


static func with_shrine(f: Dictionary, key: String) -> void:
	var s := War.row("shrines", key)
	f.log.append("%s · %s" % [s.title, s.effect])
	if key == "SHIELD":
		Duel.hero(f).shield += Duel.hero(f).maxHp / 5
	else:
		f.energy = mini(100, f.energy + 30)


# ---------------------------------------------------------------- розрахунок бою

static func result(won: bool, training: bool, f: Dictionary) -> Dictionary:
	return {"won": won, "training": training, "xp": 0, "gold": 0, "artifact": null, "shards": 0, "eventName": "", "turns": f.ht, "dealt": f.dealt, "taken": f.taken,
		"tries": 0, "hint": -1, "patrol": false, "invasion": false, "materials": {}}


static func observe(w: Dictionary, f: Dictionary) -> void:
	if f.rift.type == "TRAINING":
		return
	for role: String in Duel.species(f):
		w.bestiary[role] = clampi(w.bestiary.get(role, 0), 0, 9999999) + (1 if f.status == "WON" else 0)


static func omen_loot(f: Dictionary) -> Loot:
	var out := Loot.new()
	match f.omen:
		"BLOOD":
			out.materials = Loot.every(1)
		"STARS":
			out.shards = 2
		"MIST":
			if f.rift.type == "NORMAL":
				out.materials = {"FANG": 2}
	return out


## Досвід, золото, шанс речі, підказка; одразу оновлює рекорди.
static func reward(w: Dictionary, f: Dictionary) -> Dictionary:
	var r: Dictionary = f.rift
	var t := War.row("rifts", r.type)
	var c: Dictionary = w.records
	var rng := JavaRandom.new(r.seed ^ 0x21ACF19)
	var drop: bool = rng.next_float() < minf(1, t.chance * (1 + clampf(f.loot, 0, .5)))
	drop = drop or c.misses >= 10
	var unused := range(War.table().hints.size()).filter(func(i: int) -> bool: return not c.hints.has(i))
	var hint: int = unused[rng.next_int(unused.size())] if unused and (t.boss or rng.next_float() < .12) else -1
	var h := Duel.hero(f)
	c.wins += 1
	c.bosses += int(t.boss)
	c.lowHp += int(r.type == "ELITE" and h.hp * 4 <= h.maxHp)
	c.defended += int(t.boss and f.defends >= 3)
	c.dodges += f.dodges
	c.anomaly += int(r.type == "ANOMALY")
	c.world += int(r.type == "WORLD")
	var xp := Say.round_up((20 + 5 * pow(r.lv, 1.2)) * t.xp)
	var gold := Say.round_up((20 + 10 * r.lv) * t.gold * (1 + clampf(f.goldBonus, 0, .5)))
	if r.trail:
		return {"xp": xp / 3, "gold": gold / 3, "drop": r.step % 5 == 0, "hint": -1}
	c.misses = 0 if drop else c.misses + 1
	if hint >= 0:
		c.hints.append(hint)
	return {"xp": xp, "gold": gold, "drop": drop, "hint": hint}


static func victory_loot(w: Dictionary, f: Dictionary, g: Gear, level: int, focus: int, drop: bool) -> Loot:
	var r: Dictionary = f.rift
	var out := Loot.new()
	if r.trail:
		var last: bool = r.step % 5 == 0
		if last:
			out.materials = Loot.every(1)
			out.shards = 3
			out.item = Loot.artifact(g, level, 2, JavaRandom.new(r.seed), focus, families(w))
		else:
			out.shards = 1
			for u: Dictionary in Duel.foes(f):
				Loot.merge(out.materials, {Loot.from_role(u.role): 1})
		return out
	var rng := JavaRandom.new(r.seed ^ 0xA3D16)
	var grade: int = {"NORMAL": 0, "ELITE": 1, "RARE": 1, "BOSS": 2, "DUNGEON": 2, "WORLD": 3}.get(r.type, 4)
	if grade >= 2:
		out.materials = Loot.every(grade - 1)
	else:
		out.materials = {Loot.from_role(rng.pick(Duel.foes(f)).role): grade + 1}
	var bonus := omen_loot(f)
	if drop:
		out.item = Loot.artifact(g, level, grade, rng, focus, families(w))
	Loot.merge(out.materials, bonus.materials)
	out.shards = grade + bonus.shards
	if War.is_vault(r):
		out.shards += 3
		Loot.merge(out.materials, Loot.every(2))
	if f.depthsV1 and f.depthsV1.room:
		Loot.merge(out.materials, {War.row("descents", f.depthsV1.path).material: 2})
		out.shards += 3 if f.depthsV1.room == "MINE" else 0
	return out

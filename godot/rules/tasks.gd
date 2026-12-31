class_name Tasks
## Вправи, англійська, щоденний набір, випробування тижня, іспити.

const VOLUME := [.75, 1.0, 1.3]
const XP := [.8, 1.0, 1.2]
const EXAM := ["S0", "S3", "E1", "E6", "L0", "L15"]
const MAX_CUSTOM := 8

static var _table := {}
static var _by_key := {}


static func table() -> Dictionary:
	if _table.is_empty():
		_table = Wire.table("tasks")
		for e: Dictionary in _table.exercises:
			_by_key[e.key] = e
	return _table


static func all() -> Dictionary:
	table()
	return _by_key


static func ex(key: String) -> Dictionary:
	return all().get(key, {})


static func physical(key: String) -> bool:
	return ex(key).get("physical", false)


static func _pool(letter: String) -> Array:
	return table().exercises.filter(func(e: Dictionary) -> bool: return e.key[0] == letter)


static func scaled(base: int, tier: int) -> int:
	return _step(base * (1.0 + .15 * mini(tier - 1, 20)))


static func _step(v: float) -> int:
	return Say.round_up(v / 5) * 5 if v >= 20 else maxi(1, Say.round_up(v))


## Обсяг за складністю рангу: п'ять стовпців таблиці, далі +6% за кожен.
static func value(vals: Array, tier: int) -> int:
	if tier <= 5:
		return vals[clampi(tier - 1, 0, 4)]
	var v: float = vals[4] * (1.0 + .06 * mini(tier - 5, 15))
	return maxi(vals[4], Say.round_up(v / 5) * 5 if v >= 20 else Say.round_up(v))


static func volume(v: int, factor: float) -> int:
	return v if factor == 1.0 else _step(v * factor)


static func tier(level: int) -> int:
	return 1 if level <= 15 else 2 if level <= 24 else 3 if level <= 44 else 4 if level <= 69 else 5 if level <= 99 else 6 + (level - 100) / 10


static func quest(id: String, title: String, stat: String, xp: int) -> Dictionary:
	return {"id": id, "title": title, "stat": stat, "xp": xp}


static func _attempt(rng: JavaRandom, recent: Dictionary) -> Array:
	var strength := 2 if rng.next_bool() else 1
	var groups := {}
	var out := []
	for q: Array in [["S", strength], ["E", 3 - strength], ["L", 2]]:
		if q[0] == "L":
			groups = {}
		var n := 0
		for e: Dictionary in rng.shuffle(_pool(q[0]).filter(func(x: Dictionary) -> bool: return not recent.has(x.key))):
			if n == q[1]:
				break
			if groups.has(e.group):
				continue
			groups[e.group] = true
			out.append(e.key)
			n += 1
		if n < q[1]:
			return []
	return out


## history: набори попередніх днів, найновіший перший. Повтори за три дні уникаються, вимкнене не трапляється.
static func generate(seed_: int, history: Array, disabled: Array) -> Array:
	var rng := JavaRandom.new(seed_)
	for avoid in [3, 2, 1, 0]:
		var recent := {}
		for k: String in disabled:
			recent[k] = true
		for d: Array in history.slice(0, avoid):
			for k: String in d:
				recent[k] = true
		for i in 40:
			var r := _attempt(rng, recent)
			if r:
				return r
	var out := []
	for q: Array in [["S", 2], ["E", 1], ["L", 2]]:
		out += _pool(q[0]).map(func(e: Dictionary) -> String: return e.key).filter(func(k: String) -> bool: return not disabled.has(k)).slice(0, q[1])
	return out if out.size() == 5 else ["S0", "S3", "E1", "L0", "L1"]


## Заміни одного невиконаного завдання з тієї самої характеристики.
static func alternatives(current: String, keys: Array, done: Array, granted: Array, disabled: Array) -> Array:
	var from := ex(current)
	if from.is_empty() or not keys.has(current) or done.has(current) or granted.has(current):
		return []
	var groups := keys.filter(func(k: String) -> bool: return k != current and all().has(k)).map(func(k: String) -> String: return ex(k).group)
	var out: Array = table().exercises.filter(func(e: Dictionary) -> bool:
		return e.stat == from.stat and not keys.has(e.key) and not done.has(e.key) and not granted.has(e.key) and not disabled.has(e.key))
	var rank := func(e: Dictionary) -> Array:
		return [int(e.equip != "NONE"), int(groups.has(e.group)), int(e.group != from.group), e.key]
	out.sort_custom(func(a: Dictionary, b: Dictionary) -> bool: return rank.call(a) < rank.call(b))
	return out.map(func(e: Dictionary) -> String: return e.key)


static func selection_error(disabled: Array) -> String:
	for c: Dictionary in table().categories:
		var on := 0
		for s: Dictionary in c.sections:
			for k: String in s.keys:
				on += 0 if disabled.has(k) else 1
		if on < c.min:
			return "Залиште щонайменше %d завдань у розділі «%s»." % [c.min, c.label]
	return ""


## «40 секунд», «5 хвилин», «15 хв»; 0, коли часу в назві немає.
static func seconds(title: String) -> int:
	var m := RegEx.create_from_string("(\\d+)\\s*(секунд|хв)").search(title)
	if m == null:
		return 0
	return m.get_string(1).to_int() * (1 if m.get_string(2) == "секунд" else 60)


const POSES := ["S0", "S2", "S3", "S4", "S7", "S10", "S11", "S12", "S13", "S14", "S15", "S16", "S17", "S18", "S19", "S20", "S21", "S22", "S23", "S24", "S25", "S26",
	"S27", "S28", "S29", "E1", "E5", "E6", "E8", "E9", "E19", "E20", "E21", "E22", "E23", "E24", "E25", "E26", "E27", "E28", "L4", "L7", "L8", "L9", "L10", "L13", "L16", "L17", "L18"]
const ENGLISH := {"L0": "vocab", "L1": "listening", "L2": "writing", "L3": "reading", "L5": "speaking", "L6": "writing", "L11": "grammar", "L12": "listening",
	"L14": "speaking", "L15": "writing", "L19": "speaking"}
const BOSS_POSES := [["E1", "S0", "L4"], ["E6", "E5", "L10"], ["S3", "L5", "L1"], ["S7", "S4", "L4"]]
const STAT_NAMES := {"STR": "Сила", "END": "Витривалість", "INT": "Інтелект", "DISC": "Дисципліна"}
const EQUIPMENT := ["KETTLEBELL", "DUMBBELL", "GRIPPER", "NONE"]
const EQUIPMENT_NAMES := ["Гиря", "Гантель", "Еспандер", "Без ваги"]


## Малюнок вправи за рухом; для решти знак характеристики.
static func icon(q: Dictionary) -> String:
	return pose(q.id.trim_prefix("ex_"), q.stat)


static func pose(key: String, stat := "DISC") -> String:
	if key == "x":
		key = "S12"
	if key in POSES:
		return "quest_pose_" + key.to_lower()
	return "eng_" + ENGLISH[key] if ENGLISH.has(key) else "stat_" + stat.to_lower()

class_name ProgressFile
## Файл прогресу спільний зі старою версією гри: заголовок, SHA-256 у Base64, відсортовані рядки «тип ключ значення».
## Поля, які ще не перенесено, читаються й записуються без змін.

const HEADER := "ALANEC_LIFE_UP_BACKUP_V2"
const OLD_HEADER := "ALANEC_LIFE_UP_BACKUP_V1"
const MAX_BYTES := 16 * 1024 * 1024
const KEYS := {
	"i": "xp combatXp cStr cEnd cInt cDisc prevBest streak bestStreak questsDone physDone engDone perfectDays bossWins dayLevel weekLevel gearFocus examIdx diff dayDiff weekDiff customSeq wkXp wkGold wkQuests remMMin remEMin",
	"b": "penalty reportPending remMOn remEOn remBossOn remWOn",
	"s": "battleWorldV1 lastFull day week todayKeys hist done bossDone playerName gear marketDaily marketWeekly grants bossGrants examDay examDone disabled customs lastReport journal armoryV1 lifeV1",
}
const BASE := ["xp", "cStr", "cEnd", "cInt", "cDisc", "day", "week", "gear", "playerName", "done", "questsDone"]


static func _types() -> Dictionary:
	var out := {}
	for t: String in KEYS:
		for k in KEYS[t].split(" "):
			out[k] = t
	return out


static func _pack(v: String) -> String:
	return v.replace("\\", "\\\\").replace("\n", "\\n").replace("\t", "\\t").replace("\r", "\\r")


static func _unpack(v: String) -> String:
	if not v.contains("\\"):
		return v
	var out := ""
	var i := 0
	while i < v.length():
		if v[i] == "\\" and i + 1 < v.length():
			i += 1
			match v[i]:
				"n":
					out += "\n"
				"t":
					out += "\t"
				"r":
					out += "\r"
				_:
					out += v[i]
		else:
			out += v[i]
		i += 1
	return out


static func _seal(body: String) -> String:
	var h := HashingContext.new()
	h.start(HashingContext.HASH_SHA256)
	h.update(body.to_utf8_buffer())
	return Marshalls.raw_to_base64(h.finish())


static func encode(fields: Dictionary) -> String:
	var keys := fields.keys()
	keys.sort()
	var body := ""
	for k: String in keys:
		var v: Variant = fields[k]
		var t := "i" if v is int else "b" if v is bool else "s"
		body += "%s\t%s\t%s\n" % [t, k, _pack(v) if v is String else str(v)]
	return "%s\n%s\n%s" % [HEADER, _seal(body), body]


## Порожній словник означає, що файл неповний, змінений або не від цієї гри.
static func decode(text: String) -> Dictionary:
	if text.length() > MAX_BYTES:
		return {}
	text = text.trim_prefix("\uFEFF").replace("\r\n", "\n")
	var head := text.get_slice("\n", 0)
	if head != HEADER and head != OLD_HEADER:
		return {}
	var body := text.substr(head.length() + 1)
	if head == HEADER:
		var seal := body.get_slice("\n", 0)
		body = body.substr(seal.length() + 1)
		if _seal(body) != seal:
			return {}
	var types := _types()
	var out := {}
	for line in body.trim_suffix("\n").split("\n"):
		var p := line.split("\t", true, 2)
		if p.size() != 3 or out.has(p[1]) or types.get(p[1]) != p[0]:
			return {}
		match p[0]:
			"i":
				if not p[2].is_valid_int() or absi(p[2].to_int()) > 0x7fffffff:
					return {}
				out[p[1]] = p[2].to_int()
			"b":
				if p[2] != "true" and p[2] != "false":
					return {}
				out[p[1]] = p[2] == "true"
			_:
				out[p[1]] = _unpack(p[2])
	return out if _sound(out) else {}


static func _sound(f: Dictionary) -> bool:
	for k: String in BASE:
		if not f.has(k):
			return false
	for k in ["xp", "combatXp", "cStr", "cEnd", "cInt", "cDisc", "questsDone"]:
		if f.get(k, 0) < 0:
			return false
	var g := Gear.decode(f.gear)
	if g.encode() != f.gear or g.next_id < 1 or g.gold < 0 or g.shards < 0:
		return false
	var seen := {}
	for i in g.items:
		if seen.has(i.id) or i.id < 1 or i.id >= g.next_id or i.slot < 0 or i.slot > 7 or i.tier < 0 or i.tier > 4 \
				or i.upgrade < 0 or i.upgrade > 5 or i.wear < 0 or i.wear > 100 or i.quality < 1 or i.quality > 200:
			return false
		seen[i.id] = true
	return g.items.filter(func(i: Item) -> bool: return i.worn).size() == g.worn().size()

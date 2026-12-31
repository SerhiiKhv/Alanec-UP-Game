class_name Goals
## Майстерність у вправах, особисті цілі, трофеї. Закриті дні зберігаються, сьогоднішній рахується наново.
## Вправа [ключ, дні, очки, найкраще, вага, плани], ціль [вид, вправа, початок, мета, від дня].

const GRADES := [0, 4, 12, 30, 60, 110, 200]


static func blank() -> Dictionary:
	return {"through": 0, "moves": [], "sport": [], "english": [], "reviews": [], "sessions": 0, "gym": 3, "study": 5,
		"active": [], "medals": [], "prizes": [], "badge": -1, "extra": 0}


static func grade(points: int) -> int:
	var g := 0
	for i in GRADES.size():
		if points >= GRADES[i]:
			g = i
	return g


static func rank(points: int) -> String:
	return "FEDCBAS"[grade(points)]


static func record(log_: Dictionary, key: String) -> Array:
	for m: Array in log_.moves:
		if m[0] == key:
			return m
	return [key, 0, 0, 0, 0, 0]


static func mastered(l: Dictionary) -> int:
	var found := {}
	for w: Array in l.words:
		if w[2] >= 4:
			found[w[0].strip_edges().to_lower()] = true
	return found.size()


## Журнал до дня until включно: {through, moves, sport, english, reviews, sessions}.
static func practice(l: Dictionary, until: int, quest_day: int, done: Array) -> Dictionary:
	var old: Dictionary = l.path
	var out := {"through": old.through, "moves": old.moves.duplicate(true), "sport": old.sport.duplicate(), "english": old.english.duplicate(),
		"reviews": old.reviews.duplicate(), "sessions": old.sessions}
	if until <= old.through:
		return out
	var inside := func(d: int) -> bool: return d > old.through and d <= until
	var add := func(where: String, d: int) -> void:
		if not out[where].has(d):
			out[where].append(d)
	var reports: Array = l.training.reports.filter(func(r: Array) -> bool: return inside.call(r[1]) and r[4] > 0 and not r[11])
	var quests: Array = done.filter(func(k: String) -> bool: return not Tasks.ex(k).is_empty()) if inside.call(quest_day) else []
	var physical: Array = quests.filter(func(k: String) -> bool: return Tasks.physical(k))
	var days := {}
	for s: Array in l.sets:
		if inside.call(s[0]):
			days.get_or_add(s[0], []).append(s)
	if physical:
		days.get_or_add(quest_day, [])
	var dates := days.keys()
	dates.sort()
	for d: int in dates:
		var by := {}
		for s: Array in days[d]:
			by.get_or_add(s[1], []).append(s)
		var planned := []
		for r: Array in reports:
			if r[1] == d:
				planned += r[12]
		if d == quest_day:
			for k: String in physical:
				by.get_or_add(k, [])
		for k: String in by:
			var was := record(out, k)
			var best := 0
			var load_ := 0
			var sum := 0
			for s: Array in by[k]:
				best = maxi(best, s[2])
				load_ = maxi(load_, s[3])
				sum += s[2]
			var met: bool = (d == quest_day and physical.has(k)) or planned.has(k) or sum >= Tasks.ex(k).vals[0]
			var better: bool = (was[3] > 0 and best > was[3]) or (was[4] > 0 and load_ > was[4])
			var now := [k, was[1] + 1, was[2] + 3 + int(met) + int(better), maxi(was[3], best), maxi(was[4], load_), was[5] + int(met)]
			if was[1] > 0:
				was.assign(now)
			else:
				out.moves.append(now)
		add.call("sport", d)
	for r: Array in reports:
		add.call("sport", r[1])
	if quests.any(func(k: String) -> bool: return Tasks.ex(k).stat == "INT"):
		add.call("english", quest_day)
	if quests.has("L4"):
		add.call("reviews", quest_day)
	if inside.call(old.extra):
		add.call("english", old.extra)
	if inside.call(l.day) and l.translated:
		add.call("english", l.day)
	for w: Array in l.words:
		for d: int in [w[4], w[5], w[6]]:
			if inside.call(d):
				add.call("english", d)
		if w[4] >= 1 and w[4] < w[6] and inside.call(w[6]):
			add.call("reviews", w[6])
	out.sessions += reports.size()
	out.through = until
	return out


static func archive(l: Dictionary, today: int, previous: int, done: Array) -> void:
	l.path.merge(practice(l, today - 1, previous, done), true)


static func value(aim: String, key: String, log_: Dictionary, words: int) -> int:
	match aim:
		"SET":
			return record(log_, key)[3]
		"WEIGHT":
			return record(log_, key)[4]
		"DAYS":
			return record(log_, key)[1]
		"SESSIONS":
			return log_.sessions
		"SPORT":
			return log_.sport.size()
		"ENGLISH":
			return log_.english.size()
		"REVIEWS":
			return log_.reviews.size()
	return words


static func can_start(path: Dictionary, g: Array) -> bool:
	var a: Dictionary = {}
	for x: Dictionary in Tasks.table().aims:
		if x.key == g[0]:
			a = x
	var e := Tasks.ex(g[1])
	var fits: bool = (not e.is_empty() and e.physical and (g[0] != "WEIGHT" or e.weighted)) if a.move else g[1] == ""
	return fits and g[2] >= 0 and g[2] < g[3] and g[3] <= a.limit and path.active.size() < 8 \
		and not path.active.any(func(x: Array) -> bool: return x[0] == g[0] and x[1] == g[1]) \
		and not path.medals.any(func(x: Array) -> bool: return x[0] == g[0] and x[1] == g[1] and x[3] >= g[3])


static func finish(path: Dictionary, g: Array, now: int, day: int) -> bool:
	if not path.active.has(g) or now < g[3] or day < g[4]:
		return false
	path.active.erase(g)
	path.medals = path.medals.filter(func(x: Array) -> bool: return x[0] != g[0] or x[1] != g[1])
	path.medals.append(g + [day])
	return true


static func prize_score(i: int, log_: Dictionary, words: int) -> int:
	var most := 0
	var good := 0
	for m: Array in log_.moves:
		most = maxi(most, m[1])
		good += int(grade(m[2]) >= 2)
	match i:
		0, 2:
			return most
		1:
			return good
		3:
			return log_.english.size()
		4:
			return mini(words, 20) + mini(log_.reviews.size(), 5)
	return mini(words, 100) + mini(log_.english.size(), 30)

class_name Training
## Тренування, англійська картками, відпочинок. Стан — словник lifeV1 зі старої версії, рядки там масиви:
## підхід [день, вправа, скільки, вага×10, сесія], слово [en, ua, щабель, коли, вперше, бачив, склав, тема].

const BONUS := 5
const BONUS_LIMIT := 2
const MAX_PLANS := 24
const MAX_CARDS := 2000
const MAX_TOPICS := 200
const OLD_TOPIC := "Мій словник"
const STEPS := [0, 1, 3, 7, 14, 30]


static func blank() -> Dictionary:
	return {"v": 4, "path": Goals.blank(), "training": {"plans": [], "next": 1, "date": 0, "reserved": [], "paid": [], "reports": []},
		"topics": [], "selection": "", "sets": [], "feedback": [], "adaptive": false, "rest": [], "pause": 60, "until": 0, "words": [], "day": 0, "translated": []}


static func read(text: String) -> Dictionary:
	if text.is_empty():
		return blank()
	var l: Dictionary = Wire.read(text)
	if l.v == 1:
		for w: Array in l.words:
			w.append(OLD_TOPIC)
		l.topics = [OLD_TOPIC] if l.words else []
		l.selection = OLD_TOPIC if l.words else ""
	if l.v < 3:
		for s: Array in l.sets:
			s.append(0)
	l.merge(blank())
	l.v = 4
	return l


static func side(e: Dictionary) -> int:
	return 2 if e.side else 1


static func kilos(load_: int) -> String:
	return str(load_ / 10) if load_ % 10 == 0 else "%d,%d" % [load_ / 10, load_ % 10]


## Вага в десятих кілограма або -1.
static func weight(text: String) -> int:
	var t := text.strip_edges().replace(",", ".")
	if t.is_empty():
		return 0
	if RegEx.create_from_string("^[0-9]{1,3}([.][0-9])?$").search(t) == null:
		return -1
	var v := Say.round_up(t.to_float() * 10)
	return v if v <= 5000 else -1


static func free_days(l: Dictionary, day: int) -> int:
	var m := Dates.monday(day)
	return maxi(0, 2 - l.rest.filter(func(d: int) -> bool: return d >= m and d <= m + 6).size())


static func toggle_rest(l: Dictionary, day: int, started: bool) -> bool:
	if l.rest.has(day):
		l.rest.erase(day)
		return true
	if started or l.training.has("run") or l.sets.any(func(s: Array) -> bool: return s[0] == day) or free_days(l, day) == 0:
		return false
	l.rest.append(day)
	l.rest.sort()
	l.rest = l.rest.slice(-120)
	l.until = 0
	return true


## Обсяг завдання з поправкою на відчуття за шість тижнів.
static func target(l: Dictionary, e: Dictionary, tier: int, diff: int, day: int) -> int:
	var normal := Tasks.volume(Tasks.value(e.vals, tier), Tasks.VOLUME[diff])
	if not l.adaptive or not e.physical:
		return normal
	var rows: Array = l.feedback.filter(func(f: Array) -> bool: return f[1] == e.key and f[0] >= day - 42 and f[0] < day)
	rows.sort_custom(func(a: Array, b: Array) -> bool: return a[0] > b[0])
	var change := 0.0
	if rows and rows[0][2] == 2:
		change = -.1
	elif rows.size() >= 2 and rows[0][2] == 0 and rows[1][2] == 0:
		change = .1
	return normal if change == 0 else maxi(1, Say.round_up(normal * (1 + change)))


static func entries(l: Dictionary, key: String, day: int) -> Array:
	return l.sets.filter(func(s: Array) -> bool: return s[0] == day and s[1] == key)


static func add_set(l: Dictionary, day: int, key: String, count_: int, load_: int, now: int) -> bool:
	var e := Tasks.ex(key)
	if e.is_empty() or not e.physical or count_ < 1 or count_ > 9999 or load_ < 0 or load_ > 5000 or (load_ > 0 and not e.weighted) \
			or l.rest.has(day) or l.sets.filter(func(s: Array) -> bool: return s[0] == day).size() >= 200:
		return false
	var run: Array = l.training.get("run", [])
	if run and run[1] != day:
		return false
	l.sets.append([day, key, count_, load_, run[0] if run else 0])
	l.sets = l.sets.slice(-12000)
	l.until = 0 if l.pause == 0 else now + l.pause * 1000
	return true


static func undo_set(l: Dictionary, key: String, day: int) -> bool:
	for i in range(l.sets.size() - 1, -1, -1):
		var s: Array = l.sets[i]
		if s[0] == day and s[1] == key:
			if s[4] != (l.training.run[0] if l.training.has("run") else 0):
				return false
			if i == l.sets.size() - 1:
				l.until = 0
			l.sets.remove_at(i)
			if entries(l, key, day).is_empty():
				l.feedback = l.feedback.filter(func(f: Array) -> bool: return f[0] != day or f[1] != key)
			return true
	return false


## 0 легко, 1 нормально, 2 важко.
static func rate(l: Dictionary, key: String, day: int, effort: int) -> void:
	if entries(l, key, day).is_empty():
		return
	l.feedback = l.feedback.filter(func(f: Array) -> bool: return f[0] != day or f[1] != key)
	l.feedback.append([day, key, effort])
	l.feedback = l.feedback.slice(-2000)


# ---------------------------------------------------------------- програми й сесії

static func plan_ok(p: Array) -> bool:
	var keys := {}
	var sets := 0
	for m: Array in p[3]:
		if not Tasks.physical(m[0]) or m[1] < 1 or m[1] > 20 or m[2] < 1 or m[2] > 9999:
			return false
		keys[m[0]] = true
		sets += m[1]
	return p[0] > 0 and p[1].strip_edges() != "" and p[1].length() <= 40 and p[3].size() > 0 and keys.size() == p[3].size() and sets <= 200


static func save_plan(l: Dictionary, p: Array) -> bool:
	var t: Dictionary = l.training
	if not plan_ok(p):
		return false
	for i in t.plans.size():
		if t.plans[i][0] == p[0]:
			t.plans[i] = p
			return true
	if t.plans.size() >= MAX_PLANS or p[0] != t.next:
		return false
	t.plans.append(p)
	t.next += 1
	return true


static func reserve(l: Dictionary, day: int, keys: Array) -> void:
	var t: Dictionary = l.training
	if t.date != day:
		t.date = day
		t.reserved = []
		t.paid = []
	for k: String in keys:
		if Tasks.physical(k) and not t.reserved.has(k):
			t.reserved.append(k)


static func begin(l: Dictionary, day: int, now: int, plan: Array, quests: Array) -> bool:
	var t: Dictionary = l.training
	if t.has("run") or l.rest.has(day) or (plan and not t.plans.has(plan)) or l.sets.filter(func(s: Array) -> bool: return s[0] == day).size() >= 200:
		return false
	reserve(l, day, quests)
	t.run = [t.next, day, now]
	if plan:
		t.run.append(plan.duplicate(true))
	t.next += 1
	l.until = 0
	return true


static func session(l: Dictionary) -> Array:
	var run: Array = l.training.get("run", [])
	return l.sets.filter(func(s: Array) -> bool: return s[0] == run[1] and s[4] == run[0]) if run else []


static func reached(goal: Array, rows: Array) -> int:
	return mini(goal[1], rows.filter(func(s: Array) -> bool: return s[1] == goal[0] and s[2] >= goal[2]).size())


## Звіт: [номер, день, назва, секунди, підходи, повторення, обсяг, час, цілей, з, нагороджені, прострочено, виконані].
static func finish(l: Dictionary, now: int, expired: bool, threshold: Callable) -> Array:
	var t: Dictionary = l.training
	var run: Array = t.run
	var rows := session(l)
	t.erase("run")
	l.until = 0
	if rows.is_empty():
		return []
	var reps := 0
	var volume := 0
	var timed := 0
	var sums := {}
	for s: Array in rows:
		var e := Tasks.ex(s[1])
		var n: int = s[2] * side(e)
		match e.unit:
			"с":
				timed += n
			"хв":
				timed += n * 60
			_:
				reps += n
				volume += n * s[3]
		sums[s[1]] = sums.get(s[1], 0) + s[2]
	var paid := []
	if not expired and t.date == run[1]:
		for k: String in sums:
			if paid.size() < BONUS_LIMIT - t.paid.size() and not t.reserved.has(k) and not t.paid.has(k) and sums[k] >= threshold.call(Tasks.ex(k)):
				paid.append(k)
	var goals: Array = run[3][3] if run.size() > 3 else []
	var hit := 0
	var planned := 0
	var met := []
	for g: Array in goals:
		hit += reached(g, rows)
		planned += g[1]
		if reached(g, rows) == g[1] and not expired:
			met.append(g[0])
	var out := [run[0], run[1], run[3][1] if run.size() > 3 else "Вільне тренування", clampi((now - run[2]) / 1000, 0, 90000),
		rows.size(), reps, volume, timed, hit, planned, paid, expired, met]
	t.reports = (t.reports + [out]).slice(-100)
	t.paid += paid
	return out


# ---------------------------------------------------------------- англійська

static func deck(l: Dictionary) -> Array:
	return l.words if l.selection == "" else l.words.filter(func(w: Array) -> bool: return w[7] == l.selection)


## Спершу повторення, потім нові, наприкінці вже бачені сьогодні.
static func due(l: Dictionary, day: int) -> Array:
	var out := [[], [], []]
	for w: Array in deck(l):
		if w[3] <= day:
			out[2 if w[5] == day else 1 if w[4] == 0 else 0].append(w)
	return out[0] + out[1] + out[2]


static func review(w: Array, day: int, right: bool) -> void:
	if w[3] > day or w[6] == day:
		return
	w[2] = mini(5, w[2] + 1) if right else 0
	w[3] = day + STEPS[w[2]]
	w[5] = day
	if w[4] == 0:
		w[4] = day
	if right:
		w[6] = day


static func _plain(s: String) -> String:
	s = s.to_lower().strip_edges().replace("’", "'").replace("‘", "'").replace("ʼ", "'").rstrip(".!? ").replace(",", "")
	s = RegEx.create_from_string("\\s+").sub(s, " ", true)
	for q: Array in [["i'm ", "i am "], ["we're ", "we are "], ["he's ", "he is "], ["she's ", "she is "], ["don't ", "do not "], ["doesn't ", "does not "],
			["isn't ", "is not "], ["aren't ", "are not "], ["where's ", "where is "]]:
		s = s.replace(q[0], q[1])
	return s


static func accepts(phrase: Dictionary, words: String) -> bool:
	var v := _plain(words)
	return v == _plain(phrase.en) or phrase.alt.any(func(a: String) -> bool: return _plain(a) == v)


static func translated(l: Dictionary, day: int) -> Array:
	return l.translated if l.day == day else []


static func translate(l: Dictionary, id: int, words: String, day: int) -> bool:
	if not accepts(Tasks.table().phrases[id], words):
		return false
	var now := translated(l, day)
	if not now.has(id):
		now.append(id)
	l.translated = now
	l.day = day
	return true


## Скільки зроблено за день: слова, повторення, переклади або сума підходів.
static func count(l: Dictionary, key: String, day: int) -> int:
	if key == "L7":
		return translated(l, day).size()
	if key == "L0" or key == "L4":
		var found := {}
		for w: Array in l.words:
			if w[6] == day and (w[4] == day if key == "L0" else w[4] > 0 and w[4] < day):
				found[w[0].to_lower()] = true
		return found.size()
	return entries(l, key, day).reduce(func(sum: int, s: Array) -> int: return sum + s[2], 0)


static func topic_name(raw: String) -> String:
	return RegEx.create_from_string("\\s+").sub(raw.strip_edges(), " ", true)


static func topic_error(l: Dictionary, raw: String, old := "") -> String:
	var name := topic_name(raw)
	if name == "":
		return "Введи назву теми."
	if name.length() > 40:
		return "Назва має містити до 40 символів."
	if name.to_lower() == "усі теми":
		return "Вибери іншу назву для теми."
	if l.topics.any(func(t: String) -> bool: return t != old and t.to_lower() == name.to_lower()):
		return "Така тема вже є."
	return "Досягнуто ліміту тем (%d)." % MAX_TOPICS if old == "" and l.topics.size() >= MAX_TOPICS else ""


static func save_topic(l: Dictionary, raw: String, old := "") -> String:
	var error := topic_error(l, raw, old)
	if error:
		return error
	var name := topic_name(raw)
	if old == "":
		l.topics.append(name)
		l.selection = name
		return ""
	l.topics[l.topics.find(old)] = name
	for w: Array in l.words:
		if w[7] == old:
			w[7] = name
	if l.selection == old:
		l.selection = name
	return ""


static func drop_topic(l: Dictionary, name: String) -> void:
	l.topics.erase(name)
	l.words = l.words.filter(func(w: Array) -> bool: return w[7] != name)
	if l.selection == name:
		l.selection = ""


static func word_error(l: Dictionary, old: Array, topic: String, en: String, ua: String) -> String:
	if not l.topics.has(topic):
		return "Обери тему."
	if old.is_empty() and l.words.size() >= MAX_CARDS:
		return "У словнику вже %d слів." % MAX_CARDS
	if en == "" or ua == "":
		return "Введи слово та переклад."
	if en.length() > 60 or ua.length() > 100:
		return "До 60 символів для слова й 100 для перекладу."
	if l.words.any(func(w: Array) -> bool: return w[7] == topic and not is_same(w, old) and w[0].to_lower() == en.to_lower()):
		return "Це слово вже є в темі «%s»." % topic
	return ""


static func card(en: String, ua: String, topic: String) -> Array:
	return [en, ua, 0, 0, 0, 0, 0, topic]


static func save_word(l: Dictionary, old: Array, topic: String, en: String, ua: String) -> String:
	en = en.strip_edges()
	ua = ua.strip_edges()
	var error := word_error(l, old, topic, en, ua)
	if error:
		return error
	if old.is_empty():
		l.words.push_front(card(en, ua, topic))
	elif old[0].to_lower() == en.to_lower():
		old[0] = en
		old[1] = ua
		old[7] = topic
	else:
		old.assign(card(en, ua, topic))
	return ""


## Рядки «слово - переклад». Повертає {cards, repeats, error}.
static func parse_words(l: Dictionary, topic: String, input: String) -> Dictionary:
	if not l.topics.has(topic):
		return {"cards": [], "repeats": 0, "error": "Обери тему."}
	var seen := {}
	for w: Array in l.words:
		if w[7] == topic:
			seen[w[0].to_lower()] = w[1]
	var cards := []
	var repeats := 0
	var cut := RegEx.create_from_string("\\t+|\\s+[-–—]\\s+|[=;–—]")
	var row := 0
	for line in input.replace("\r", "").split("\n"):
		row += 1
		if line.strip_edges() == "":
			continue
		var m := cut.search(line)
		var en := (line.left(m.get_start()) if m else line).strip_edges()
		var ua := line.substr(m.get_end()).strip_edges() if m else ""
		var error := ""
		if en == "" or ua == "":
			error = "введи слово й переклад через тире."
		elif en.length() > 60 or ua.length() > 100:
			error = "до 60 символів для слова й 100 для перекладу."
		elif seen.has(en.to_lower()):
			if seen[en.to_lower()].to_lower() == ua.to_lower():
				repeats += 1
				continue
			error = "«%s» має інший переклад у цій темі." % en
		elif l.words.size() + cards.size() >= MAX_CARDS:
			error = "ліміт словника — %d слів." % MAX_CARDS
		if error:
			return {"cards": [], "repeats": 0, "error": "Рядок %d · %s" % [row, error]}
		seen[en.to_lower()] = ua
		cards.append(card(en, ua, topic))
	return {"cards": cards, "repeats": repeats, "error": ""}


## Чотири відповіді, серед яких немає жодного іншого правильного значення. Порожньо, коли слів замало.
static func answers(l: Dictionary, w: Array) -> Array:
	var right := {}
	for x: Array in l.words:
		if x[0].to_lower() == w[0].to_lower():
			right[x[1].to_lower()] = true
	var wrong := {}
	for x: Array in l.words:
		if not right.has(x[1].to_lower()):
			wrong[x[1].to_lower()] = x[1]
	if wrong.is_empty():
		return []
	var out := wrong.values()
	out.shuffle()
	out = out.slice(0, 3) + [w[1]]
	out.shuffle()
	return out

class_name Days
extends Node
## Щоденні квести, серія, випробування тижня, іспити, власні квести, тренування, особисті цілі.
## Основний XP дають лише реальні справи; скасування повертає рівно те, що було видано.

const STAT := {"STR": "cStr", "END": "cEnd", "INT": "cInt", "DISC": "cDisc"}
const RANK_MARKS := [16, 25, 45, 70, 100]

var life := Training.blank()
var history := []
var done: Array[String] = []
var boss_done: Array[String] = []
var exam_done: Array[String] = []
var disabled: Array[String] = []
## Номер квесту -> [XP, золото], видане сьогодні чи цього тижня.
var grants := {}
var boss_grants := {}
## Власні: [номер, характеристика, складність, увімкнено, назва].
var customs := []
## Замір тіла: [день, вага, талія, груди, стегна, біцепс, фото], порожній рядок означає без заміру.
var journal := []


static func _words(text: String, cut := ",") -> Array[String]:
	var out: Array[String] = []
	out.assign(text.split(cut, false))
	return out


func load_from(f: Dictionary) -> void:
	life = Training.read(f.get("lifeV1", ""))
	history = Array(f.hist.split("|", false)).map(func(d: String) -> Array: return Array(d.split(",", false)))
	done = _words(f.done)
	boss_done = _words(f.bossDone)
	exam_done = _words(f.examDone)
	disabled = _words(f.disabled)
	grants = _read_grants(f.grants)
	boss_grants = _read_grants(f.bossGrants)
	customs = []
	for s: String in f.customs.split(";", false):
		var p := s.split("~", true, 4)
		if p.size() == 5:
			customs.append([p[0].to_int(), p[1], clampi(p[2].to_int(), 0, 2), p[3] == "1", p[4]])
	journal = Array(f.journal.split(";", false)).map(func(s: String) -> Array: return Array(s.split("~"))).filter(func(a: Array) -> bool: return a.size() >= 7)


func store(f: Dictionary) -> void:
	f.lifeV1 = Wire.write(life)
	f.hist = "|".join(history.map(func(d: Array) -> String: return ",".join(d)))
	f.done = ",".join(done)
	f.bossDone = ",".join(boss_done)
	f.examDone = ",".join(exam_done)
	f.disabled = ",".join(disabled)
	f.grants = _write_grants(grants)
	f.bossGrants = _write_grants(boss_grants)
	f.customs = ";".join(customs.map(func(c: Array) -> String: return "%d~%s~%d~%d~%s" % [c[0], c[1], c[2], int(c[3]), c[4]]))
	f.journal = ";".join(journal.map(func(j: Array) -> String: return "~".join(j)))


static func _read_grants(text: String) -> Dictionary:
	var out := {}
	for s in text.split(";", false):
		var p := s.get_slice("=", 1).split(":")
		out[s.get_slice("=", 0)] = [maxi(0, p[0].to_int()), maxi(0, p[1].to_int()) if p.size() > 1 else 0]
	return out


static func _write_grants(g: Dictionary) -> String:
	return ";".join(g.keys().map(func(k: String) -> String: return "%s=%d:%d" % [k, g[k][0], g[k][1]]))


var f: Dictionary:
	get: return Game.fields
## Номер ігрового дня.
var epoch: int:
	get: return Dates.day(f.day)
var keys: Array[String]:
	get: return _words(f.todayKeys)
var resting: bool:
	get: return life.rest.has(epoch)
var exam_active: bool:
	get: return f.examDay != "" and f.examDay == f.day


# ---------------------------------------------------------------- новий день і тиждень

static func week_key(day: int) -> String:
	var w := Dates.week(day)
	return "%d-%d" % [w.x, w.y]


static func _week_id(day: int) -> int:
	var w := Dates.week(day)
	return w.x * 100 + w.y


## Дотик після півночі спершу відкриває новий день і не зараховується.
func current() -> bool:
	if f.day == Dates.text(Game.today()):
		return true
	roll()
	return false


func roll() -> void:
	var today := Game.today()
	var text := Dates.text(today)
	var g := Game.gear
	if not g.ready:
		_first_gear()
	_old_chests()
	if f.examIdx < 0:
		f.examIdx = Growth.RANK_LEVELS.filter(func(l: int) -> bool: return Growth.life(f.xp, -1).raw_level >= l).size()
	Game.relevel()
	Goals.archive(life, today, epoch if f.day else 0, done)
	if f.day != text:
		_new_day(today, text)
	elif f.todayKeys == "":
		f.todayKeys = ",".join(Tasks.generate(today * 31 + 7, history, disabled))
		done.clear()
	if f.week != week_key(today):
		_new_week(today)
	sync_will()
	var open := ",".join(Realm.families(Game.world.w).map(str))
	if f.marketDaily.get_slice(":", 0) != str(today):
		f.marketDaily = "%d:%s" % [today, open]
	if f.marketWeekly.get_slice(":", 0) != str(_week_id(today)):
		f.marketWeekly = "%d:%s" % [_week_id(today), open]
	var visit := Game.world.caravan().map(func(o: Dictionary) -> String: return o.key)
	g.bought = g.bought.filter(func(k: String) -> bool: return visit.has(k) if k.begins_with("caravan_") else Market.current(k, today, _week_id(today)))
	Realm.refresh(Game.world.w, Game.now_ms(), Game.life.level)
	Game.keep()


func _first_gear() -> void:
	var g := Game.gear
	g.ready = true
	g.level_mark = Growth.life(f.xp, f.examIdx).level
	for t: int in RANK_MARKS:
		if g.level_mark >= t:
			g.rank_mark = t
	g.quest_mark = f.questsDone - f.questsDone % 25
	if g.items.is_empty():
		var i := Item.make(1, 0, 0)
		i.worn = true
		g.items.append(i)
		g.next_id = 2


## Скрині з давніх версій обмінюються на матеріали й уламки.
func _old_chests() -> void:
	var g := Game.gear
	if g.chests.max() <= 0 and g.pity.max() <= 0:
		return
	var loot := Loot.new()
	var units := 0
	for i in 5:
		units += maxi(0, g.chests[i]) * [1, 2, 3, 5, 9][i]
		loot.shards += maxi(0, g.chests[i]) * [2, 6, 12, 25, 75][i]
	loot.shards += clampi(g.pity[0], 0, 12) + clampi(g.pity[1], 0, 30) + clampi(g.pity[2], 0, 150)
	if units > 0:
		loot.materials = Loot.every(units)
	g.chests = [0, 0, 0, 0, 0]
	g.pity = [0, 0, 0]
	loot.apply(g)
	Loot.merge(Game.world.w.materials, loot.materials)
	Game.note("Старі скрині й прогрес гарантій обміняно.\n" + loot.summary())


func _new_day(today: int, text: String) -> void:
	var first: bool = f.day == ""
	var last: int = epoch if not first else 0
	if life.training.has("run"):
		var midnight := Game.midnight(life.training.run[1] + 1)
		Training.finish(life, midnight, true, bonus_threshold)
	var yesterday := Dates.text(today - 1)
	var rested := resting
	if not first:
		var gap := maxi(0, today - last - 1)
		var status := 2 if f.lastFull == f.day else 1 if done else 0
		if not rested:
			Game.gear.apply_day(status, gap, Game.bonuses.care)
		elif gap > 0:
			Game.gear.apply_day(0, gap - 1, Game.bonuses.care)
	var fine: bool = f.day == yesterday and rested
	if f.lastFull != yesterday and f.lastFull != text and not fine:
		f.streak = 0
	f.penalty = not first and f.lastFull != yesterday and not fine
	if f.todayKeys:
		history = ([Array(keys)] + history).slice(0, 3)
	if f.examDay != "" and f.examDay != text:
		f.examDay = ""
		exam_done.clear()
		Game.note("Спробу іспиту не завершено вчасно. Можна спробувати знову.")
	f.day = text
	if life.training.date != 0:
		Training.reserve(life, today, [])
	done.clear()
	grants.clear()
	f.dayDiff = f.diff
	f.dayLevel = Tasks.tier(Game.life.level)
	f.todayKeys = ",".join(Tasks.generate(today * 31 + 7, history, disabled))


func _new_week(today: int) -> void:
	var g := Game.gear
	if f.week != "":
		f.lastReport = "~".join(PackedStringArray([f.week, str(f.wkXp), str(f.wkGold), str(f.wkQuests), str(g.week_perfect), str(boss_done.size()),
			str(int(boss_done.size() >= 3)), str(f.streak), str(Game.life.level)]))
		f.reportPending = true
		var b := Game.bonuses
		if b.seventh[0]:
			_grant(0)
		if b.seventh[2] and g.week_perfect >= 5:
			_grant(1)
		if b.seventh[4]:
			_grant(3)
	g.week_perfect = 0
	f.wkXp = 0
	f.wkGold = 0
	f.wkQuests = 0
	f.week = week_key(today)
	boss_done.clear()
	boss_grants.clear()
	f.weekDiff = f.diff
	f.weekLevel = Tasks.tier(Game.life.level)


# ---------------------------------------------------------------- списки завдань

func goal(e: Dictionary) -> int:
	return Training.target(life, e, f.dayLevel, f.dayDiff, epoch)


func bonus_threshold(e: Dictionary) -> int:
	return Tasks.volume(Tasks.value(e.vals, f.dayLevel), Tasks.VOLUME[f.dayDiff])


func _daily(key: String) -> Dictionary:
	var e := Tasks.ex(key)
	return Tasks.quest(key, e.title.replace("{n}", str(goal(e))), e.stat, 15 if e.stat == "INT" else 20)


func quests() -> Array:
	var out := []
	for k in keys:
		if Tasks.all().has(k) and not (resting and Tasks.physical(k)):
			out.append(_daily(k))
	if f.penalty and not resting:
		out.append(Tasks.quest("x", "ШТРАФНА ЗОНА: %d присідань без гирі" % Tasks.volume(Tasks.scaled(20, f.dayLevel), Tasks.VOLUME[f.dayDiff]), "DISC", 30))
	return out


func boss() -> Dictionary:
	var all: Array = Tasks.table().bosses
	return all[Dates.week(epoch).y % all.size()]


func boss_tasks() -> Array:
	var out := []
	for t: Dictionary in boss().tasks:
		var n := Tasks.volume(Tasks.scaled(t.base, f.weekLevel), Tasks.VOLUME[f.weekDiff])
		out.append(Tasks.quest("b%d" % out.size(), t.title.replace("{n}", str(n)), t.stat, 30))
	return out


func exam_tasks() -> Array:
	if f.examIdx < 0 or f.examIdx > 4:
		return []
	return Tasks.EXAM.map(func(k: String) -> Dictionary:
		var e := Tasks.ex(k)
		return Tasks.quest("ex_" + k, e.title.replace("{n}", str(Tasks._step(Tasks.value(e.vals, f.examIdx + 2) * 1.5))), e.stat, 0))


func custom_quests() -> Array:
	return customs.filter(func(c: Array) -> bool: return c[3]).map(func(c: Array) -> Dictionary: return Tasks.quest("c%d" % c[0], c[4], c[1], [5, 10, 15][c[2]]))


static func _find(list: Array, id: String) -> Dictionary:
	for q: Dictionary in list:
		if q.id == id:
			return q
	return {}


func left() -> int:
	return quests().filter(func(q: Dictionary) -> bool: return not done.has(q.id)).size()


func alternatives(id: String) -> Array:
	return Tasks.alternatives(id, keys, done, grants.keys(), disabled + life.training.paid).map(_daily)


func swap(id: String, next: String) -> bool:
	if not current() or not Tasks.alternatives(id, keys, done, grants.keys(), disabled + life.training.paid).has(next):
		return false
	var now := keys
	Training.reserve(life, epoch, now + [next])
	now[now.find(id)] = next
	f.todayKeys = ",".join(now)
	Game.keep()
	return true


# ---------------------------------------------------------------- нагороди

static func xp_for(base: int, diff: int) -> int:
	return Say.round_up(maxi(0, base) * Tasks.XP[clampi(diff, 0, 2)])


func preview(q: Dictionary, weekly := false) -> Array:
	var held := boss_grants if weekly else grants
	if held.has(q.id):
		return held[q.id]
	var diff: int = f.weekDiff if weekly else f.dayDiff
	var base := 15 if weekly else 6 if q.stat == "INT" else 10 if q.stat == "DISC" else 8
	var b := Game.bonuses
	return [xp_for(q.xp, diff), Say.round_up(base * (1.0 + b.gold + (b.boss_xp if weekly else 0.0)) * Tasks.XP[diff])]


func _earn(xp: int, stat := "", points := 1) -> void:
	f.xp = clampi(f.xp + xp, 0, 0x7fffffff)
	if stat:
		f[STAT[stat]] = clampi(f[STAT[stat]] + points, 0, 0x7fffffff)
	Game.relevel()


func _week(xp: int, gold: int, n: int) -> void:
	f.wkXp = maxi(0, f.wkXp + xp)
	f.wkGold = maxi(0, f.wkGold + gold)
	f.wkQuests = maxi(0, f.wkQuests + n)


func _grant(grade: int, diff := 1) -> void:
	var loot := Loot.work(Game.gear, Game.life.level, grade, Game.random(), Game.world.focus(), Realm.families(Game.world.w), diff)
	loot.apply(Game.gear)
	Loot.merge(Game.world.w.materials, loot.materials)
	Game.note(loot.summary(), "Здобич", loot.item)


func _levels(before: int) -> void:
	var g := Game.gear
	var p := Game.life
	if p.level > before:
		Game.note("Пройди іспит, щоб відкрити наступний ранг." if p.level < p.raw_level else "До рівня %d залишилося %d XP." % [p.level + 1, maxi(0, p.need - p.inside)])
	for l in range(g.level_mark + 1, p.level + 1):
		g.gold += 10 if l <= 15 else 15 if l <= 24 else 20 if l <= 44 else 25 if l <= 69 else 30 if l <= 99 else 40
	g.level_mark = maxi(g.level_mark, p.level)
	for t: int in RANK_MARKS:
		if p.level >= t and t > g.rank_mark:
			_grant(3 if t == 70 else 4 if t == 100 else 2)
			g.rank_mark = t


func sync_will() -> void:
	var n := quests().filter(func(q: Dictionary) -> bool: return q.id != "x" and done.has(q.id)).size()
	Realm.will_sync(Game.world.w, epoch, n, f.lastFull == f.day, boss_tasks().all(func(q: Dictionary) -> bool: return boss_done.has(q.id)))


func complete(id: String) -> bool:
	if not current():
		return false
	var q := _find(quests(), id)
	if q.is_empty() or done.has(id):
		return false
	var start := Game.balance()
	var before := Game.life.level
	var b := Game.bonuses
	var g := Game.gear
	var pay := preview(q)
	done.append(id)
	_earn(pay[0], q.stat)
	g.gold += pay[1]
	grants[id] = pay
	_week(pay[0], pay[1], 1)
	f.questsDone += 1
	if q.stat == "INT":
		f.engDone += 1
	elif q.stat != "DISC":
		f.physDone += 1
	while f.questsDone >= g.quest_mark + 25:
		g.quest_mark += 25
		_grant(0)
		if g.quest_mark % 100 == 0:
			_grant(1)
	if not resting and f.lastFull != f.day and left() == 0:
		_perfect(b)
	_levels(before)
	sync_will()
	Game.keep()
	Game.receipt(start)
	return true


func _perfect(b: Bonuses) -> void:
	var g := Game.gear
	f.prevBest = f.bestStreak
	f.perfectDays += 1
	f.streak += 1
	f.bestStreak = maxi(f.bestStreak, f.streak)
	f.lastFull = f.day
	Game.forget_bonuses()
	var gold := Say.round_up(20 * Tasks.XP[f.dayDiff])
	if g.marks[2] != f.day:
		var earned := 0
		for k: String in grants:
			earned += grants[k][1] if k != "perf" else 0
		if JavaRandom.new(epoch * 104729 + 7).next_float() < b.double_day:
			gold += earned
			Game.note("Критичний день! Золото за день подвоєно")
		if b.seventh[3]:
			gold += earned / 2
		_grant(0, f.dayDiff)
		g.marks[2] = f.day
	var xp := xp_for(25, f.dayDiff)
	_earn(xp, "DISC")
	_week(xp, gold, 0)
	g.gold += gold
	g.week_perfect += 1
	grants["perf"] = [xp, gold]
	var key := "%s:%d" % [f.day, f.streak]
	if f.streak in [7, 30, 100] and g.marks[3] != key:
		var prize: int = {7: 100, 30: 400, 100: 1500}[f.streak]
		_grant({7: 0, 30: 1, 100: 3}[f.streak])
		g.gold += prize
		g.marks[3] = key
		Game.note("Серія %d днів! +%d золота" % [f.streak, prize])
	if g.week_perfect >= 7 and g.marks[0] != f.week:
		_grant(1)
		g.marks[0] = f.week
	Game.note("Усі квести дня виконано. Серія · %d дн." % f.streak, "Ідеальний день")


func undo(id: String) -> bool:
	if not current():
		return false
	var q := _find(quests(), id)
	if q.is_empty() or not done.has(id):
		return false
	var g := Game.gear
	if f.lastFull == f.day:
		var p: Array = grants.get("perf", [25, 20])
		f.perfectDays = maxi(0, f.perfectDays - 1)
		f.streak = maxi(0, f.streak - 1)
		f.bestStreak = f.prevBest
		f.lastFull = Dates.text(epoch - 1) if f.streak > 0 else ""
		_earn(-p[0], "DISC", -1)
		_week(-p[0], -p[1], 0)
		g.gold = maxi(0, g.gold - p[1])
		g.week_perfect = maxi(0, g.week_perfect - 1)
		grants.erase("perf")
	var pay: Array = grants.get(id, [q.xp, 0])
	done.erase(id)
	_earn(-pay[0], q.stat, -1)
	g.gold = maxi(0, g.gold - pay[1])
	_week(-pay[0], -pay[1], -1)
	grants.erase(id)
	f.questsDone = maxi(0, f.questsDone - 1)
	if q.stat == "INT":
		f.engDone = maxi(0, f.engDone - 1)
	elif q.stat != "DISC":
		f.physDone = maxi(0, f.physDone - 1)
	sync_will()
	Game.keep()
	return true


# ---------------------------------------------------------------- випробування тижня

func _boss_won() -> bool:
	return boss_tasks().all(func(q: Dictionary) -> bool: return boss_done.has(q.id))


func complete_boss(id: String) -> bool:
	if not current():
		return false
	var q := _find(boss_tasks(), id)
	if q.is_empty() or boss_done.has(id):
		return false
	var start := Game.balance()
	var before := Game.life.level
	var b := Game.bonuses
	var g := Game.gear
	var pay := preview(q, true)
	boss_done.append(id)
	_earn(pay[0], q.stat)
	g.gold += pay[1]
	boss_grants[id] = pay
	_week(pay[0], pay[1], 0)
	if _boss_won():
		f.bossWins += 1
		_earn(150)
		g.gold += 150
		_week(150, 150, 0)
		boss_grants["bwin_real_v2"] = [150, 150]
		if g.marks[1] != f.week:
			_grant(2, f.weekDiff)
			g.marks[1] = f.week
			if b.seventh[1]:
				_grant(1, f.weekDiff)
		Game.note("Перемога над босом «%s»" % boss().name, "Боса подолано")
	_levels(before)
	sync_will()
	Game.keep()
	Game.receipt(start)
	return true


func undo_boss(id: String) -> bool:
	if not current():
		return false
	var q := _find(boss_tasks(), id)
	if q.is_empty() or not boss_done.has(id):
		return false
	var g := Game.gear
	if _boss_won():
		var old := not boss_grants.has("bwin_real_v2")
		var win: Array = boss_grants.get("bwin_real_v2", boss_grants.get("bwin", [150, 150]))
		f.bossWins = maxi(0, f.bossWins - 1)
		_earn(-win[0])
		if old:
			for s: String in STAT:
				_earn(0, s, -2)
		_week(-win[0], -win[1], 0)
		g.gold = maxi(0, g.gold - win[1])
		boss_grants.erase("bwin")
		boss_grants.erase("bwin_real_v2")
	var pay: Array = boss_grants.get(id, [q.xp, 0])
	boss_done.erase(id)
	_earn(-pay[0], q.stat, -1)
	g.gold = maxi(0, g.gold - pay[1])
	_week(-pay[0], -pay[1], 0)
	boss_grants.erase(id)
	sync_will()
	Game.keep()
	return true


# ---------------------------------------------------------------- іспит на ранг

func start_exam() -> void:
	if current() and Game.life.exam_ready and not exam_active:
		f.examDay = f.day
		exam_done.clear()
		Game.keep()


func toggle_exam(id: String) -> void:
	if not current() or not exam_active or _find(exam_tasks(), id).is_empty():
		return
	if exam_done.has(id):
		exam_done.erase(id)
	else:
		exam_done.append(id)
		if exam_tasks().all(func(q: Dictionary) -> bool: return exam_done.has(q.id)):
			var start := Game.balance()
			var before := Game.life.level
			Game.gear.gold += 150 * (f.examIdx + 1)
			f.examIdx += 1
			f.examDay = ""
			exam_done.clear()
			Game.relevel()
			Game.note("Іспит складено. Доступні нові випробування.", "Іспит складено")
			_levels(before)
			Game.keep()
			Game.receipt(start)
			return
	Game.keep()


# ---------------------------------------------------------------- складність і вибір вправ

func set_difficulty(d: int) -> void:
	f.diff = clampi(d, 0, 2)
	if done.is_empty() and grants.is_empty() and not life.sets.any(func(s: Array) -> bool: return s[0] == epoch):
		f.dayDiff = f.diff
	if boss_done.is_empty():
		f.weekDiff = f.diff
	Game.keep()


func toggle_exercises(list: Array, on: bool) -> String:
	var next := disabled.duplicate()
	for k: String in list:
		if on:
			next.erase(k)
		elif not next.has(k):
			next.append(k)
	if not on:
		var error := Tasks.selection_error(next)
		if error:
			return error
	disabled = next
	if not on:
		_reroll()
	Game.keep()
	return ""


func _reroll() -> void:
	var now := keys
	var old := now.duplicate()
	var rng := JavaRandom.new(Game.today() * 7 + disabled.size())
	var recent := []
	for d: Array in history:
		recent += d
	for i in now.size():
		var k := now[i]
		if not disabled.has(k) or done.has(k):
			continue
		var groups := now.filter(func(x: String) -> bool: return x != k).map(func(x: String) -> String: return Tasks.ex(x).group)
		for level in 3:
			var pool := Tasks._pool(k[0]).filter(func(e: Dictionary) -> bool:
				return not disabled.has(e.key) and not life.training.paid.has(e.key) and not now.has(e.key) \
					and (level > 0 or not recent.has(e.key)) and (level > 1 or not groups.has(e.group)))
			if pool:
				now[i] = rng.pick(pool).key
				break
	if now != old:
		Training.reserve(life, epoch, old + now)
		f.todayKeys = ",".join(now)


# ---------------------------------------------------------------- власні квести

func add_custom(title: String, stat: String, diff: int) -> String:
	var t := title
	for c: String in ["~", ";", "|", "\n", "\t"]:
		t = t.replace(c, " ")
	t = t.strip_edges().left(40)
	if t == "":
		return "Введіть назву квесту"
	if customs.size() >= Tasks.MAX_CUSTOM:
		return "Максимум %d власних квестів" % Tasks.MAX_CUSTOM
	customs.append([f.customSeq, stat, clampi(diff, 0, 2), true, t])
	f.customSeq += 1
	Game.keep()
	return ""


func switch_custom(id: int, on: bool) -> void:
	for c: Array in customs:
		if c[0] == id:
			c[3] = on
	Game.keep()


func remove_custom(id: int) -> void:
	customs = customs.filter(func(c: Array) -> bool: return c[0] != id)
	Game.keep()


## [XP, золото] за власний квест; нулі, коли три оплачені вже виконано.
func custom_pay(q: Dictionary) -> Array:
	if grants.has(q.id):
		return grants[q.id]
	if _paid_customs() >= 3:
		return [0, 0]
	return [xp_for(q.xp, f.dayDiff), Say.round_up([3, 5, 8][[5, 10, 15].find(q.xp)] * (1.0 + Game.bonuses.gold) * Tasks.XP[f.dayDiff])]


## «3 підходи по 12 повторень» із назви завдання на сьогоднішній рівень.
func amount(e: Dictionary) -> String:
	var n := bonus_threshold(e)
	var words: String = e.title.replace("{n}", str(n))
	return words.get_slice(":", 1).strip_edges() if words.contains(":") else words


func _paid_customs() -> int:
	return grants.keys().filter(func(k: String) -> bool: return k.begins_with("c") and grants[k][0] > 0).size()


func toggle_custom(id: String) -> void:
	if not current():
		return
	var q := _find(custom_quests(), id)
	if q.is_empty():
		return
	var g := Game.gear
	if done.has(id):
		var pay: Array = grants.get(id, [0, 0])
		if pay[0] > 0:
			_earn(-pay[0], q.stat, -1)
			g.gold = maxi(0, g.gold - pay[1])
			_week(-pay[0], -pay[1], 0)
		grants.erase(id)
		done.erase(id)
		Game.keep()
		return
	var start := Game.balance()
	var before := Game.life.level
	var pay := custom_pay(q)
	done.append(id)
	if pay[0] > 0:
		_earn(pay[0], q.stat)
		g.gold += pay[1]
		grants[id] = pay
		_week(pay[0], pay[1], 0)
		_levels(before)
	else:
		grants[id] = [0, 0]
		Game.note("Нагорода за власні квести: лише за перші 3 на день")
	Game.keep()
	Game.receipt(start)


# ---------------------------------------------------------------- тренування й цілі

func toggle_rest() -> bool:
	var started: bool = f.lastFull == f.day or done.any(func(k: String) -> bool: return k == "x" or Tasks.physical(k))
	if not current() or not Training.toggle_rest(life, epoch, started):
		return false
	Game.keep()
	return true


func start_training(plan: Array) -> bool:
	if not current() or not Training.begin(life, epoch, Game.now_ms(), plan, keys):
		return false
	Game.keep()
	return true


func end_training() -> Array:
	if not current() or not life.training.has("run"):
		return []
	var start := Game.balance()
	var before := Game.life.level
	var out := Training.finish(life, Game.now_ms(), false, bonus_threshold)
	if out and out[10]:
		var xp: int = out[10].size() * Training.BONUS
		_earn(xp)
		_week(xp, 0, 0)
		_levels(before)
	Game.keep()
	Game.receipt(start)
	return out


func set_life(key: String, value: Variant) -> void:
	life[key] = value
	Game.keep()


func practice() -> Dictionary:
	return Goals.practice(life, epoch, epoch, done)


func plan_week(gym: int, study: int) -> void:
	life.path.gym = gym
	life.path.study = study
	Game.keep()


## Вільна практика без зміни графіка повторень теж рахується днем англійської.
func extra_study() -> void:
	if current() and life.path.extra != epoch:
		life.path.extra = epoch
		Game.keep()


func set_goal(aim: String, key: String, target: int) -> bool:
	var goal_ := [aim, key, Goals.value(aim, key, practice(), Goals.mastered(life)), target, epoch]
	if not current() or not Goals.can_start(life.path, goal_):
		return false
	life.path.active.append(goal_)
	Game.keep()
	return true


func drop_goal(g: Array) -> void:
	life.path.active.erase(g)
	Game.keep()


func claim_goal(g: Array) -> bool:
	var first: int = life.path.medals.size()
	var bonus := Realm.goal_bonus(Game.world.w, g)
	if not current() or not Goals.finish(life.path, g, Goals.value(g[0], g[1], practice(), Goals.mastered(life)), epoch):
		return false
	Game.world.w.will.net += bonus
	Game.world.w.will.paid += bonus
	var fresh: bool = first < life.path.medals.size()
	Game.gear.shards += int(fresh)
	Game.note(("Першу ціль досягнуто! +1 уламок" if fresh else "Новий особистий рубіж!") + ("\nЕсенція волі +%d" % bonus if bonus else ""), "Особисте досягнення")
	Game.keep()
	return true


func take_prize(i: int) -> bool:
	var p: Dictionary = Tasks.table().prizes[i]
	if not current() or life.path.prizes.has(i) or Goals.prize_score(i, practice(), Goals.mastered(life)) < p.target:
		return false
	life.path.prizes.append(i)
	Game.gear.shards += p.shards
	Game.note("Трофей «%s» · +%d уламків" % [p.title, p.shards], "Особисте досягнення")
	Game.keep()
	return true


func wear_badge(i: int) -> void:
	if i == -1 or life.path.prizes.has(i):
		life.path.badge = i
		Game.keep()


# ---------------------------------------------------------------- журнал тіла

func save_measure(day: String, values: Array) -> void:
	var photo := "0"
	for j: Array in journal:
		if j[0] == day:
			photo = j[6]
	journal = journal.filter(func(j: Array) -> bool: return j[0] != day)
	journal.append([day] + values + [photo])
	journal.sort_custom(func(a: Array, b: Array) -> bool: return a[0] < b[0])
	Game.keep()


func mark_photo(day: String) -> void:
	if not journal.any(func(j: Array) -> bool: return j[0] == day):
		save_measure(day, ["", "", "", "", ""])
	for j: Array in journal:
		if j[0] == day:
			j[6] = "1"
	Game.keep()


func drop_measure(day: String) -> void:
	journal = journal.filter(func(j: Array) -> bool: return j[0] != day)
	Game.keep()

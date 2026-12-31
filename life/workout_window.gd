class_name WorkoutWindow
extends LiveWindow
## Одна вправа: запис підходів, відчуття, рекорди й історія.

var _key := ""
var _count := ""
var _load := ""
var _shown := 5
var _by_weight := false


func _init(key: String) -> void:
	super(Tasks.ex(key).name)
	dress(Kind.PAGE)
	_key = key
	var d := Game.days
	var history: Array = d.life.sets.filter(func(s: Array) -> bool: return s[1] == key)
	var move := _move()
	_count = str(move[2]) if move else str(history[-1][2]) if history else str(d.goal(Tasks.ex(key))) if Tasks.ex(key).unit != "повт." else ""
	_load = Training.kilos(history[-1][3]) if history and history[-1][3] > 0 else ""


func _move() -> Array:
	var run: Array = Game.days.life.training.get("run", [])
	if run.size() > 3:
		for m: Array in run[3][3]:
			if m[0] == _key:
				return m
	return []


static func set_text(s: Array, unit: String) -> String:
	return "%d %s" % [s[2], unit] + (" × %s кг" % Training.kilos(s[3]) if s[3] else "")


func build() -> Control:
	var d := Game.days
	var e := Tasks.ex(_key)
	var life := d.life
	var history: Array = life.sets.filter(func(s: Array) -> bool: return s[1] == _key)
	var today := Training.entries(life, _key, d.epoch)
	var total := Training.count(life, _key, d.epoch)
	var assigned := Days._find(d.quests(), _key)
	return panes(_about(e, total, assigned), _write(e, today) + _log(e, history), .8)


func _about(e: Dictionary, total: int, assigned: Dictionary) -> Array:
	var d := Game.days
	var life := d.life
	var t: Dictionary = life.training
	var goal := d.goal(e)
	var rec := Goals.record(d.practice(), _key)
	var kids: Array = [Ui.row([Ui.icon(Tasks.pose(_key), 120), Ui.column([Ui.text("%d%s %s" % [total, " / %d" % goal if assigned else "", e.unit], 30, Tone.MINT), Ui.text(e.side, 19, Tone.DIM)], 0)], 14),
		Ui.label(GoalsWindow.rank_note(rec[2]), 20, Tone.GOLD)]
	if assigned:
		kids.append(Meter.new(float(total) / goal, Tone.XP, 18))
		var usual := d.bonus_threshold(e)
		if usual != goal:
			kids.append(Ui.label("Адаптована ціль: %d → %d" % [usual, goal], 19, Tone.LILAC))
	elif not t.has("run"):
		kids.append(Ui.text("Вільний запис. Для бонусу спочатку почни тренування.", 19, Tone.DIM))
	elif t.reserved.has(_key):
		kids.append(Ui.text("Ця вправа була в квестах дня, бонусу немає.", 19, Tone.DIM))
	elif t.paid.has(_key) or t.paid.size() >= Training.BONUS_LIMIT:
		kids.append(Ui.text("Бонуси на сьогодні отримано.", 19, Tone.GOLD))
	else:
		var n: int = Training.session(life).filter(func(s: Array) -> bool: return s[1] == _key).reduce(func(a: int, s: Array) -> int: return a + s[2], 0)
		kids.append(Ui.text("До бонусу +5 XP: %d / %d %s" % [n, d.bonus_threshold(e), e.unit], 19, Tone.GOLD))
	if t.has("run"):
		var m := _move()
		kids.append(Ui.row([Ui.label("Тренування", 20, Tone.LILAC), TrainingWindow.RunClock.new(t.run[2])]))
		if m:
			kids.append(Ui.label("За планом %d / %d підходів по %d" % [Training.reached(m, Training.session(life)), m[1], m[2]], 19, Tone.MINT))
	if d.done.has(_key):
		kids.append(Ui.label("Нагороду за квест отримано", 20, Tone.GOLD))
	elif assigned and total >= goal:
		kids.append(Ui.button("Виконано · +%d XP" % d.preview(assigned)[0], d.complete.bind(_key), "gem_check"))
	return [TrainingWindow.RestLine.new(), Ui.panel(Ui.column(kids, 9), &"Raised")]


func _write(e: Dictionary, today: Array) -> Array:
	var d := Game.days
	var life := d.life
	if d.resting:
		return []
	var run: Array = life.training.get("run", [])
	var turn: int = today.filter(func(s: Array) -> bool: return not run or s[4] == run[0]).size() + 1
	var save := Ui.wide(Ui.button("Записати", _save, "gem_check"))
	var check := func() -> void: save.disabled = _count.to_int() < 1 or Training.weight(_load) < 0
	var inputs := [Ui.field(_count, {"с": "Секунди", "хв": "Хвилини"}.get(e.unit, "Повторення"), 4, 1, func(t: String) -> void:
		_count = t
		check.call()), Ui.label(e.unit, 20, Tone.DIM)]
	if e.weighted:
		inputs.append_array([Ui.field(_load, "Вага", 6, 2, func(t: String) -> void:
			_load = t
			check.call()), Ui.label("кг", 20, Tone.DIM)])
	for i in range(1, inputs.size(), 2):
		inputs[i].size_flags_horizontal = SIZE_SHRINK_END
	var go := Ui.row([save])
	if e.unit != "повт.":
		var clock := Ui.button("Таймер", func() -> void:
			var n := _count.to_int() * (60 if e.unit == "хв" else 1)
			open(TimerWindow.new(e.name, clampi(n, 1, TimerWindow.MOST))), "gem_clock", &"Tab")
		go.add_child(clock)
		go.move_child(clock, 0)
	check.call()
	var pauses := [0, 30, 60, 90, 120]
	var out := [Ui.panel(Ui.column([Ui.heading("gem_body", "Підхід %d" % turn, e.side), Ui.row(inputs), go,
		Ui.row([Ui.text("Пауза після запису", 18, Tone.DIM), Ui.tabs(["Без", "0:30", "1:00", "1:30", "2:00"], pauses.find(life.pause), func(i: int) -> void:
			if i == 0:
				life.until = 0
			d.set_life("pause", pauses[i]))])], 9))]
	if today:
		var felt := -1
		for f: Array in life.feedback:
			if f[0] == d.epoch and f[1] == _key:
				felt = f[2]
		var kids: Array = [Ui.heading("gem_report", "Сьогодні", "%d підх." % today.size()), Ui.text("  ·  ".join(today.map(set_text.bind(e.unit))), 20)]
		var before: Array = life.sets.filter(func(s: Array) -> bool: return s[1] == _key and s[0] < d.epoch).map(func(s: Array) -> int: return s[2])
		var best: int = today.map(func(s: Array) -> int: return s[2]).max()
		if before and best > before.max():
			kids.append(Ui.label("Особистий рекорд за підхід: %d %s" % [best, e.unit], 20, Tone.GOLD))
		kids.append(Ui.row([Ui.text("Як далося?", 18, Tone.DIM), Ui.tabs(["Легко", "Добре", "Важко"], felt, func(i: int) -> void:
			Training.rate(life, _key, d.epoch, i)
			Game.keep())]))
		if today[-1][4] == (run[0] if run else 0):
			kids.append(Ui.button("Прибрати останній підхід", func() -> void:
				Training.undo_set(life, _key, d.epoch)
				Game.keep(), "gem_undo", &"Quiet"))
		out.append(Ui.panel(Ui.column(kids, 9)))
	return out


func _save() -> void:
	var d := Game.days
	if d.current() and Training.add_set(d.life, d.epoch, _key, _count.to_int(), Training.weight(_load), Game.now_ms()):
		Sound.play("coin")
		Game.keep()


func _log(e: Dictionary, history: Array) -> Array:
	if history.is_empty():
		return []
	var days := {}
	for s: Array in history:
		days.get_or_add(s[0], []).append(s)
	var sum := func(rows: Array) -> int: return rows.reduce(func(a: int, s: Array) -> int: return a + s[2], 0)
	var heaviest: int = history.map(func(s: Array) -> int: return s[3]).max()
	var kids: Array = [Ui.heading("gem_trophy", "Особисті рекорди"), Ui.fact("", "За підхід", "%d %s" % [history.map(func(s: Array) -> int: return s[2]).max(), e.unit]),
		Ui.fact("", "За день", "%d %s" % [days.values().map(sum).max(), e.unit])]
	if heaviest:
		kids.append(Ui.fact("", "Найбільша вага", Training.kilos(heaviest) + " кг"))
		kids.append(Ui.tabs(["За день", "Вага, кг"], int(_by_weight), func(i: int) -> void:
			_by_weight = i == 1
			redraw()))
	var points := []
	for day: int in days.keys().slice(-14):
		var v: float = days[day].map(func(s: Array) -> int: return s[3]).max() / 10.0 if _by_weight else sum.call(days[day])
		if v > 0:
			points.append([Dates.shown(day).left(5), v])
	kids.append(Chart.of(points))
	var out := [Ui.panel(Ui.column(kids, 8))]
	var lines: Array = [Ui.heading("gem_scroll", "Історія вправи")]
	var order := days.keys()
	order.reverse()
	for day: int in order.slice(0, _shown):
		lines.append(Ui.column([Ui.label("%s  ·  %d %s" % [Dates.shown(day), sum.call(days[day]), e.unit], 20), Ui.text("  ·  ".join(days[day].map(set_text.bind(e.unit))), 18, Tone.DIM)], 0))
	if order.size() > _shown:
		lines.append(Ui.button("Ще записи", func() -> void:
			_shown += 10
			redraw(), "", &"Tab"))
	out.append(Ui.panel(Ui.column(lines, 9)))
	return out

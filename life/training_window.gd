class_name TrainingWindow
extends LiveWindow
## Тренування: сьогоднішні вправи, програма, тиждень і відпочинок.

const DAYS := ["Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд"]

## -2 мій план, -1 сьогодні, далі за спорядженням.
var _filter := -1


func _init() -> void:
	super("Тренування")
	dress(Kind.PAGE)
	if Game.days.life.training.get("run", []).size() > 3:
		_filter = -2


func build() -> Control:
	var d := Game.days
	var life := d.life
	var run: Array = life.training.get("run", [])
	var today := d.quests().map(func(q: Dictionary) -> String: return q.id).filter(Tasks.physical)
	var left := [RestLine.new()]
	if run:
		left.append(_session(run))
	else:
		left.append(_hub())
		left.append(_week())
		left.append(_adaptive())
	left.append(bonus())
	var plan: Array = run[3][3] if run.size() > 3 else []
	var rows := Training.session(life)
	var names := ["Сьогодні"] + Tasks.EQUIPMENT_NAMES
	if plan:
		names.push_front("Мій план")
	var shift := 2 if plan else 1
	var right := [Ui.chips(names, _filter + shift, func(i: int) -> void:
		_filter = i - shift
		fresh())]
	var keys := []
	if _filter == -2 and plan:
		keys = plan.map(func(m: Array) -> String: return m[0])
	elif _filter < 0:
		keys = today.duplicate()
		for s: Array in rows:
			if not keys.has(s[1]):
				keys.append(s[1])
	else:
		for e: Dictionary in Tasks.table().exercises:
			if e.physical and e.equip == Tasks.EQUIPMENT[_filter] and (not d.disabled.has(e.key) or life.sets.any(func(s: Array) -> bool: return s[1] == e.key)):
				keys.append(e.key)
	for k: String in keys:
		var e := Tasks.ex(k)
		var words := []
		for m: Array in plan:
			if m[0] == k:
				words.append("За планом %d / %d підх. × %d %s" % [Training.reached(m, rows), m[1], m[2], e.unit])
		if words.is_empty() or today.has(k):
			var n := Training.count(life, k, d.epoch)
			words.append(("%d / %d %s" % [n, d.goal(e), e.unit] if today.has(k) else "%d %s, вільна вправа" % [n, e.unit]) + (" · Виконано" if d.done.has(k) else ""))
		right.append(Ui.entry(Ui.icon(Tasks.pose(k), 62), e.name, "\n".join(words), func() -> void: open(WorkoutWindow.new(k)), Tone.MINT if today.has(k) else Tone.DIM))
	if keys.is_empty():
		right.append(Ui.text("Фізичні квести призупинено. Історія вправ доступна за типом спорядження." if d.resting else "У цій групі немає доступних вправ.", 20, Tone.DIM))
	return panes(left, right, .78)


static func can_start() -> bool:
	var d := Game.days
	return not d.resting and d.life.sets.filter(func(s: Array) -> bool: return s[0] == d.epoch).size() < 200


static func volume(moves: Array) -> int:
	return moves.reduce(func(n: int, m: Array) -> int: return n + m[1], 0)


func _hub() -> Control:
	var d := Game.days
	var t: Dictionary = d.life.training
	var weekday := Dates.weekday(d.epoch)
	var kids: Array = [Ui.heading("gem_body", "План на сьогодні")]
	var plans: Array = t.plans.filter(func(p: Array) -> bool: return p[2].has(weekday))
	if d.resting:
		kids.append(Ui.text("День відпочинку", 20, Tone.MINT))
	for p: Array in plans:
		kids.append(Ui.text(p[1], 22, Tone.GOLD))
		kids.append(Ui.label("Вправ %d, підходів %d" % [p[3].size(), volume(p[3])], 19, Tone.LILAC))
		kids.append(Ui.off(Ui.button("Почати за планом", _begin.bind(p), "gem_body"), not can_start()))
	if plans.is_empty():
		kids.append(Ui.text("Створи програму на тиждень або почни вільне тренування.", 19, Tone.LILAC))
	kids.append(Ui.off(Ui.button("Вільне тренування", _begin.bind([]), "", &"Tab" if plans else &""), not can_start()))
	var more := [Ui.wide(Ui.button("Мої програми" if t.plans else "Створити програму", func() -> void: open(PlansWindow.new() if t.plans else PlanWindow.new([])), "", &"Tab"))]
	if t.reports:
		more.append(Ui.wide(Ui.button("Звіти", func() -> void: open(ReportsWindow.new()), "", &"Tab")))
	kids.append(Ui.row(more))
	return Ui.panel(Ui.column(kids, 8))


func _begin(plan: Array) -> void:
	if Game.days.start_training(plan):
		_filter = -2 if plan else -1
		fresh()


func _session(run: Array) -> Control:
	var d := Game.days
	var rows := Training.session(d.life)
	var plan: Array = run[3][3] if run.size() > 3 else []
	var hit := 0
	for m: Array in plan:
		hit += Training.reached(m, rows)
	var kids: Array = [Ui.row([Ui.text(run[3][1] if plan else "Вільне тренування", 24, Tone.GOLD), RunClock.new(run[2])])]
	if plan:
		kids.append(Meter.new(float(hit) / volume(plan)))
		kids.append(Ui.label("За планом %d / %d, записано %d" % [hit, volume(plan), rows.size()], 19, Tone.MINT))
	else:
		kids.append(Ui.label("Записано підходів · %d" % rows.size(), 20, Tone.MINT))
	kids.append(Ui.button("Завершити тренування" if rows else "Скасувати тренування", _finish.bind(hit, volume(plan)), "gem_check"))
	return Ui.panel(Ui.column(kids, 8), &"Raised")


func _finish(hit: int, planned: int) -> void:
	var rows := Training.session(Game.days.life)
	if rows.is_empty():
		Game.days.end_training()
		return
	var words := "Підтвердь, що виконав вправи. Записи тренування після цього змінити не можна. Нагороди за квести забери окремо."
	if hit < planned:
		words = "За планом виконано %d із %d підходів, можна завершити раніше.\n" % [hit, planned] + words
	GameWindow.ask(get_parent(), "Завершити тренування?", words, "Підтверджую", func() -> void:
		var r := Game.days.end_training()
		if r:
			open(ReportsWindow.new(r)))


func _week() -> Control:
	var d := Game.days
	var life := d.life
	var monday := Dates.monday(d.epoch)
	var free := Training.free_days(life, d.epoch)
	var cells := []
	for i in 7:
		var day := monday + i
		var n: int = life.sets.filter(func(s: Array) -> bool: return s[0] == day).size()
		var a := Ui.label(DAYS[i], 17, Tone.GOLD if day == d.epoch else Tone.DIM)
		var b := Ui.label("☾" if life.rest.has(day) else str(n) if n else "·", 22, Tone.MINT if life.rest.has(day) else Tone.LILAC, false)
		for l: Label in [a, b]:
			l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		cells.append(Ui.column([a, b], 0))
	var kids: Array = [Ui.heading("gem_report", "Мій тиждень", "відпочинок %d / 2" % free), Ui.row(cells, 2)]
	var started: bool = life.sets.any(func(s: Array) -> bool: return s[0] == d.epoch) or d.done.any(func(k: String) -> bool: return k == "x" or Tasks.physical(k))
	if d.resting:
		kids.append(Ui.button("Повернути вправи", d.toggle_rest, "", &"Tab"))
	elif started:
		kids.append(Ui.text("Відпочинок можна обрати до першої вправи.", 18, Tone.DIM))
	elif free > 0:
		kids.append(Ui.button("Сьогодні відпочиваю", func() -> void:
			GameWindow.ask(get_parent(), "День відпочинку", "Фізичні квести й штрафну вправу приховано до завтра. Серія збережеться, але не зросте, спорядження не зношується. До опівночі можна передумати.",
				"Відпочити", d.toggle_rest), "", &"Tab"))
	return Ui.panel(Ui.column(kids, 8))


func _adaptive() -> Control:
	var d := Game.days
	var used: bool = d.life.sets.any(func(s: Array) -> bool: return s[0] == d.epoch) or d.done.any(Tasks.physical)
	var s := Switch.new(d.life.adaptive, func(on: bool) -> void: d.set_life("adaptive", on))
	s.disabled = used
	s.modulate.a = .5 if used else 1.0
	return Ui.panel(Ui.column([Ui.row([Ui.label("Адаптивна ціль", 22, Tone.GOLD, false), s]),
		Ui.text("Дві оцінки «Легко» поспіль дають +10% до цілі наступного разу, «Важко» зменшує її на 10%." + (" Змінити можна завтра до першої вправи." if used else ""), 18, Tone.DIM)], 4))


static func bonus() -> Control:
	var n: int = Game.days.life.training.paid.size() * Training.BONUS
	return Ui.text("Бонус сьогодні %d / 10 XP. +5 XP за кожну з двох різних вправ поза щоденними квестами: набери обсяг за тренування й заверши його." % n, 18, Tone.DIM)


## Години й хвилини від початку тренування.
class RunClock:
	extends Label
	var _from := 0


	func _init(from: int) -> void:
		_from = from
		add_theme_font_size_override("font_size", 24)
		add_theme_color_override("font_color", Tone.MINT)


	func _process(_dt: float) -> void:
		text = Dates.clock(maxi(0, (Game.now_ms() - _from) / 1000))


## Пауза після записаного підходу.
class RestLine:
	extends PanelContainer
	var _words := Ui.label("", 22, Tone.MINT, false)
	var _rang := false


	func _init() -> void:
		visible = false
		theme_type_variation = &"Raised"
		_rang = Game.days.life.until <= Game.now_ms()
		add_child(Ui.row([Ui.icon("gem_clock", 32), _words, Ui.button("Готово", func() -> void: Game.days.set_life("until", 0), "", &"Quiet")]))


	func _process(_dt: float) -> void:
		var until: int = Game.days.life.until
		var left := until - Game.now_ms()
		visible = until > 0 and left > -3600000
		_words.text = "Відпочинок  %s" % Dates.clock(ceili(left / 1000.0)) if left > 0 else "Час вийшов"
		if left <= 0 and not _rang and visible:
			_rang = true
			Sound.play("quest")
			Input.vibrate_handheld(400)

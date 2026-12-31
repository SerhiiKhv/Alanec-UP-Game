class_name GoalsWindow
extends LiveWindow
## Особистий шлях: цілі, майстерність у вправах, трофеї.

const CUP_TONES := [Tone.PEACH, Tone.FROST, Tone.GOLD, Color("f097d4"), Tone.LILAC, Tone.MINT]

var _tab := 0
var _filter := -1


func _init(tab := 0) -> void:
	super("Особистий шлях")
	dress(Kind.PAGE)
	_tab = tab


func build() -> Control:
	var d := Game.days
	return Ui.column([Ui.tabs(["Цілі", "Майстерність", "Трофеї"], _tab, func(i: int) -> void:
		_tab = i
		fresh()), [_targets, _mastery, _prizes][_tab].call(d.practice())])


static func rank_note(points: int) -> String:
	var g := Goals.grade(points)
	return "Ранг %s, %s" % [Goals.rank(points), "найвищий" if g == 6 else "%d / %d до %s" % [points, Goals.GRADES[g + 1], "FEDCBAS"[g + 1]]]


static func shown(aim: String, key: String, n: int) -> String:
	return Training.kilos(n) + " кг" if aim == "WEIGHT" else "%d %s" % [n, Tasks.ex(key).unit] if aim == "SET" else str(n)


static func _aim(key: String) -> Dictionary:
	for a: Dictionary in Tasks.table().aims:
		if a.key == key:
			return a
	return {}


static func caption(g: Array) -> String:
	return "%s: %s" % [Tasks.ex(g[1]).name, _aim(g[0]).label.to_lower()] if g[1] else _aim(g[0]).label


# ---------------------------------------------------------------- цілі

func _week(title: String, days: Array, plan: int, tone: Color) -> Control:
	var today := Game.days.epoch
	var monday := Dates.monday(today)
	var n := days.filter(func(x: int) -> bool: return x >= monday and x <= monday + 6).size()
	var cells := Ui.row([], 4)
	for i in 7:
		var c := DayCell.new(TrainingWindow.DAYS[i], tone if days.has(monday + i) else Tone.PLUM, monday + i == today)
		cells.add_child(c)
	return Ui.column([Ui.fact("gem_check" if n >= plan else "gem_clock", title, "%d / %d дн." % [n, plan], Tone.GOLD if n >= plan else tone), cells], 4)


func _targets(log_: Dictionary) -> Control:
	var d := Game.days
	var p: Dictionary = d.life.path
	var left := [Ui.panel(Ui.column([Ui.heading("gem_scroll", "Мій тиждень"), _week("Вправи", log_.sport, p.gym, Tone.VIOLET), _week("Англійська", log_.english, p.study, Tone.MINT),
		Ui.button("Змінити план", _plan, "", &"Tab")])), Ui.off(Ui.button("Нова ціль", func() -> void: open(GoalForm.new()), "gem_trophy"), p.active.size() >= 8)]
	if p.medals:
		left.append(Ui.heading("gem_trophy", "Досягнуті рубежі"))
		for m: Array in p.medals.duplicate():
			left.append(Ui.text("%s, %s, %s" % [caption(m), shown(m[0], m[1], m[3]), Dates.shown(m[5])], 18, Tone.LILAC))
	var right := [Ui.heading("gem_trophy", "Цілі", "%d / 8" % p.active.size())]
	if p.active.is_empty():
		right.append(Ui.text("Обери свій рубіж. Наприклад, 30 віджимань за підхід або 500 засвоєних слів.", 20, Tone.DIM))
	for g: Array in p.active:
		var n := Goals.value(g[0], g[1], log_, Goals.mastered(d.life))
		var first: bool = not p.medals.any(func(m: Array) -> bool: return m[0] == g[0] and m[1] == g[1])
		var will := Realm.goal_bonus(Game.world.w, g)
		var reward := ("+1 уламок" if first else "новий рекорд") + (", есенція волі +%d" % will if will else "")
		var kids: Array = [Ui.text(caption(g), 22, Tone.GOLD), Ui.label("%s із %s, старт %s" % [shown(g[0], g[1], n), shown(g[0], g[1], g[3]), shown(g[0], g[1], g[2])], 19, Tone.MINT),
			Meter.new(float(n - g[2]) / maxi(1, g[3] - g[2])), Ui.label("Нагорода: " + reward, 18, Tone.DIM)]
		if n >= g[3]:
			kids.append(Ui.button("Забрати нагороду" if first else "Зберегти рекорд", d.claim_goal.bind(g), "gem_check"))
		else:
			kids.append(Ui.row([Ui.wide(Ui.button("До заняття", _go.bind(g), "", &"Tab")), Ui.button("Прибрати", func() -> void:
				GameWindow.ask(get_parent(), "Прибрати ціль?", caption(g) + ". Записи занять збережуться.", "Прибрати", d.drop_goal.bind(g)), "", &"Quiet")]))
		right.append(Ui.panel(Ui.column(kids, 6)))
	return panes(left, right, .8)


func _go(g: Array) -> void:
	open(WorkoutWindow.new(g[1]) if g[1] else TrainingWindow.new() if g[0] in ["SPORT", "SESSIONS"] else EnglishWindow.new())


func _plan() -> void:
	var p: Dictionary = Game.days.life.path
	var now := [p.gym, p.study]
	var w := GameWindow.new("Днів на тиждень", 800, 330)
	var kids := []
	for i in 2:
		var line := Ui.row([], 5)
		var group := ButtonGroup.new()
		for n in range(1, 8):
			var b := Ui.wide(Ui.button(str(n), func() -> void: now[i] = n, "", &"Tab")) as Button
			b.toggle_mode = true
			b.button_group = group
			b.set_pressed_no_signal(n == now[i])
			line.add_child(b)
		kids.append(Ui.label(["Вправи", "Англійська"][i], 21, Tone.GOLD, false))
		kids.append(line)
	kids.append(Ui.text("План не впливає на щоденні квести, за пропуск немає штрафу.", 18, Tone.DIM))
	kids.append(Ui.button("Зберегти", func() -> void:
		w.close()
		Game.days.plan_week(now[0], now[1])))
	w.body.add_child(Ui.column(kids))
	open(w)


# ---------------------------------------------------------------- майстерність

func _mastery(log_: Dictionary) -> Control:
	var life := Game.days.life
	var moves: Array = Tasks.table().exercises.filter(func(e: Dictionary) -> bool: return e.physical and (_filter < 0 or e.equip == Tasks.EQUIPMENT[_filter]))
	moves.sort_custom(func(a: Dictionary, b: Dictionary) -> bool: return Goals.record(log_, a.key)[2] > Goals.record(log_, b.key)[2])
	var cards := []
	for e: Dictionary in moves:
		var m := Goals.record(log_, e.key)
		var g := Goals.grade(m[2])
		var part: float = 1.0 if g == 6 else float(m[2] - Goals.GRADES[g]) / (Goals.GRADES[g + 1] - Goals.GRADES[g])
		var words := Ui.column([Ui.text(e.name, 20), Ui.label(rank_note(m[2]), 18, Tone.GOLD), Meter.new(part, Tone.XP, 12)], 3)
		if m[1]:
			words.add_child(Ui.text("Днів %d%s%s" % [m[1], ", рекорд %d %s" % [m[3], e.unit] if m[3] else "", ", %s кг" % Training.kilos(m[4]) if m[4] else ""], 17, Tone.DIM))
		var b := Button.new()
		b.theme_type_variation = &"Tab"
		b.mouse_filter = MOUSE_FILTER_PASS
		b.pressed.connect(func() -> void: open(WorkoutWindow.new(e.key)))
		cards.append(Ui.fit(b, Ui.row([Ui.icon(Tasks.pose(e.key), 76), words], 12)))
	return Ui.scroll(Ui.column([Ui.row([Ui.text("Англійська: засвоєно слів %d, днів практики %d. Вправи: %d дн." % [Goals.mastered(life), log_.english.size(), log_.sport.size()], 20, Tone.MINT),
		Ui.button("Вчитися", func() -> void: open(EnglishWindow.new()), "eng_vocab", &"Tab")]),
		Ui.text("За день із вправою +3 очки, ще +1 за квест, план або базову норму та +1 за новий рекорд.", 18, Tone.DIM),
		Ui.chips(["Усі"] + Tasks.EQUIPMENT_NAMES, _filter + 1, func(i: int) -> void:
			_filter = i - 1
			redraw()), Ui.grid(2, cards)]))


# ---------------------------------------------------------------- трофеї

func _prizes(log_: Dictionary) -> Control:
	var d := Game.days
	var p: Dictionary = d.life.path
	var words := Goals.mastered(d.life)
	var cards := []
	for i in 6:
		var z: Dictionary = Tasks.table().prizes[i]
		var n := Goals.prize_score(i, log_, words)
		var kids: Array = [Ui.text(z.title, 22, CUP_TONES[i]), Ui.text(z.task, 18, Tone.LILAC)]
		if p.prizes.has(i):
			kids.append(Ui.button("Зняти титул" if p.badge == i else "Обрати титул", d.wear_badge.bind(-1 if p.badge == i else i), "", &"Raised" if p.badge == i else &"Tab"))
		elif n >= z.target:
			kids.append(Ui.button("Забрати трофей", d.take_prize.bind(i), "gem_trophy"))
		else:
			var progress := "%d / %d" % [n, z.target]
			if i == 4:
				progress = "%d / 20 слів, %d / 5 дн." % [mini(words, 20), mini(log_.reviews.size(), 5)]
			elif i == 5:
				progress = "%d / 100 слів, %d / 30 дн." % [mini(words, 100), mini(log_.english.size(), 30)]
			kids.append(Ui.label("%s, +%d уламків" % [progress, z.shards], 18, Tone.GOLD))
			kids.append(Meter.new(float(n) / z.target))
		var cup := Ui.icon("real_cup_%d" % i, 110)
		cup.modulate = Color.WHITE if p.prizes.has(i) else Color(.6, .55, .7)
		cards.append(Ui.panel(Ui.row([cup, Ui.column(kids, 5)], 12), &"Raised" if p.prizes.has(i) else &""))
	return Ui.scroll(Ui.column([Ui.heading("gem_trophy", "Особисті трофеї", "%d / 6" % p.prizes.size()), Ui.grid(2, cards)]))


class DayCell:
	extends Label
	var _tone := Tone.PLUM
	var _today := false


	func _init(words: String, tone: Color, today: bool) -> void:
		text = words
		_tone = tone
		_today = today
		horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		size_flags_horizontal = SIZE_EXPAND_FILL
		custom_minimum_size.y = 40
		add_theme_font_size_override("font_size", 18)
		add_theme_color_override("font_color", Tone.DIM if tone == Tone.PLUM else Tone.NIGHT)
		var box := StyleBoxFlat.new()
		box.bg_color = tone
		box.set_corner_radius_all(10)
		if today:
			box.set_border_width_all(2)
			box.border_color = Tone.GOLD
		add_theme_stylebox_override("normal", box)

class_name QuestsWindow
extends LiveWindow
## Справжні завдання дня й тижня.

var _weekly := false
var _filter := 0


func _init(weekly := false) -> void:
	super("Квести")
	dress(Kind.PAGE)
	bare = true
	tab = 1
	again = [weekly]
	_weekly = weekly


func build() -> Control:
	var timer := Ui.fight("Таймер", func() -> void: open(TimerWindow.new("Відпочинок або власна вправа", 60)), Tone.MULBERRY)
	timer.custom_minimum_size.x = Ui.dp(76)
	var top := Ui.row([Ui.tabs(["Щоденні", "Тижневі"], int(_weekly), func(i: int) -> void:
		_weekly = i == 1
		fresh()), timer], 12)
	var m := MarginContainer.new()
	m.add_theme_constant_override("margin_top", 12)
	m.add_child(Ui.column([top, _boss() if _weekly else _daily()], 12))
	return m


# ---------------------------------------------------------------- рядок завдання

## toggle виконує або скасовує, extra — додаткові кнопки.
static func line(q: Dictionary, picture: String, is_done: bool, accent: Color, detail: Callable, toggle: Callable, extra: Array = []) -> Control:
	var edge := ColorRect.new()
	edge.color = Tone.MINT if is_done else accent
	edge.custom_minimum_size = Vector2(Ui.dp(4), Ui.dp(29))
	edge.size_flags_vertical = SIZE_SHRINK_CENTER
	var pic := Ui.icon(picture, Ui.dp(34))
	pic.modulate.a = .55 if is_done else 1.0
	var words := Ui.say(q.title, 13, Tone.MINT if is_done else Tone.IVORY)
	words.max_lines_visible = 2
	words.size_flags_vertical = SIZE_SHRINK_CENTER
	var arrow := Ui.say("›", 19, accent, false, false)
	arrow.size_flags_horizontal = SIZE_SHRINK_END
	var name_ := Button.new()
	name_.flat = true
	name_.theme_type_variation = &"Quiet"
	name_.mouse_filter = MOUSE_FILTER_PASS
	name_.size_flags_horizontal = SIZE_EXPAND_FILL
	name_.pressed.connect(detail)
	Ui.fit(name_, Ui.row([pic, words, arrow], 9), Vector2(9, 4))
	var mark := Ui.fight("", toggle, Tone.SLATE if is_done else Tone.MULBERRY)
	mark.icon = Ui.tex("gem_undo" if is_done else "gem_check")
	mark.expand_icon = true
	mark.icon_alignment = HORIZONTAL_ALIGNMENT_CENTER
	mark.custom_minimum_size = Vector2(Ui.dp(38), Ui.dp(38))
	mark.size_flags_vertical = SIZE_SHRINK_CENTER
	mark.name = "Mark"
	mark.tooltip_text = "Скасувати виконання" if is_done else "Позначити виконаним"
	var kids: Array = [edge, name_]
	kids.append_array(extra)
	kids.append(mark)
	return Ui.panel(Ui.row(kids, 4), &"Line")


static func pay(gain: Array, more := "") -> String:
	return "+%d XP  ·  +%d золота%s" % [gain[0], gain[1], more]


# ---------------------------------------------------------------- щоденні

func _daily() -> Control:
	var d := Game.days
	var all := d.quests()
	var ready := all.filter(func(q: Dictionary) -> bool: return d.done.has(q.id)).size()
	var f := Game.fields
	var left: Array = [Ui.panel(Ui.row([CountRing.new(ready, all.size()), Ui.column([Ui.glow("Сьогодні"),
		Ui.say("Основні квести · %d із %d" % [ready, all.size()], 12), Ui.say("Серія · %d дн." % f.streak, 13, Tone.GOLD)], 0)], 15), &"Gilt")]
	var life := d.life
	var sets: int = life.sets.filter(func(s: Array) -> bool: return s[0] == d.epoch).size()
	var again_: int = life.words.filter(func(w: Array) -> bool: return w[3] <= d.epoch and w[4] > 0).size()
	left.append(_door("stat_str", "Тренування", "Триває ›" if life.training.has("run") else "Відпочинок" if d.resting else "Підходів · %d" % sets,
		func() -> void: open(TrainingWindow.new()), Tone.LILAC, Tone.MULBERRY))
	left.append(_door("eng_vocab", "Англійська", "Повторити · %d" % again_ if again_ else "Слів · %d" % life.words.size(),
		func() -> void: open(EnglishWindow.new()), Tone.MINT, Tone.SLATE))
	left.append(Ui.row([Ui.wide(Ui.button("Цілі й майстерність ›", func() -> void: open(GoalsWindow.new()), "", &"Tab")), Ui.will()], 12))
	if d.resting:
		left.append(Ui.say("День відпочинку · серія збережена. Англійська за бажанням.", 13, Tone.MINT))
	if f.penalty and not d.resting:
		left.append(Ui.panel(Ui.row([Ui.icon("gem_warning", Ui.dp(32)), Ui.column([Ui.glow("ШТРАФНА ЗОНА", 16, Tone.DANGER),
			Ui.say("Попередній день не виконано повністю. Додано штрафний квест.", 14)], 6)], 15)))
	if Game.life.exam_ready or d.exam_active:
		left.append(_exam())
	var right := []
	if d.exam_active:
		right.append(_bar("Іспит на ранг " + Game.life.exam_target, "%d / 6" % d.exam_done.size(), Tone.GOLD))
		for q: Dictionary in d.exam_tasks():
			right.append(line(q, Tasks.icon(q), d.exam_done.has(q.id), Tone.GOLD, _timer.bind(q.title), func() -> void: d.toggle_exam(q.id), _clock(q, d.exam_done.has(q.id))))
	right.append(Ui.tabs(["Усі", "Залишилось", "Виконані"], _filter, func(i: int) -> void:
		_filter = i
		fresh()))
	var before := right.size()
	_group(right, "Тренування", all.filter(func(q: Dictionary) -> bool: return Tasks.physical(q.id)), Tone.LILAC)
	_group(right, "Англійська", all.filter(func(q: Dictionary) -> bool: return q.stat == "INT"), Tone.FROST)
	_group(right, "Штрафна зона", all.filter(func(q: Dictionary) -> bool: return q.id == "x"), Tone.GOLD)
	_group(right, "Мої квести", d.custom_quests(), Tone.MINT, true)
	if right.size() == before:
		right.append(Ui.say(["На сьогодні завдань немає.", "На сьогодні все виконано.", "Тут з'являться виконані квести."][_filter], 14, Tone.LILAC))
	return panes(left, right, .64)


static func _door(picture: String, words: String, note: String, action: Callable, tint: Color, from: Color) -> Button:
	var b := Button.new()
	b.mouse_filter = MOUSE_FILTER_PASS
	b.size_flags_horizontal = SIZE_EXPAND_FILL
	b.pressed.connect(action)
	for k: StringName in [&"normal", &"hover", &"pressed", &"hover_pressed"]:
		var box := JewelBox.new()
		box.fill = PackedColorArray([from.lerp(Tone.TWILIGHT, .35)])
		box.edge = PackedColorArray([Color(tint, .48)])
		box.edge_width = 1.5
		box.radius = Ui.dp(14)
		b.add_theme_stylebox_override(k, box)
	return Ui.fit(b, Ui.row([Ui.icon(picture, Ui.dp(30)), Ui.column([Ui.say(words, 13, Color.WHITE, true), Ui.say(note, 11, tint)], 0)], 8), Vector2(9, 8))


## Назва групи з лінією та лічильником.
static func _bar(title: String, count: String, accent: Color) -> Control:
	var words := Ui.say(title, 13, accent, true, false)
	words.size_flags_horizontal = SIZE_SHRINK_BEGIN
	var rule := ColorRect.new()
	rule.color = Color(accent, .32)
	rule.custom_minimum_size.y = 1.5
	rule.size_flags_horizontal = SIZE_EXPAND_FILL
	rule.size_flags_vertical = SIZE_SHRINK_CENTER
	var n := Ui.say(count, 12, accent, false, false)
	n.size_flags_horizontal = SIZE_SHRINK_END
	return Ui.row([words, rule, n], 11)


func _group(out: Array, title: String, list: Array, accent: Color, custom := false) -> void:
	var d := Game.days
	var shown := list.filter(func(q: Dictionary) -> bool: return _filter == 0 or d.done.has(q.id) == (_filter == 2))
	if shown.is_empty():
		return
	var rows: Array = [_bar(title, "%d / %d" % [list.filter(func(q: Dictionary) -> bool: return d.done.has(q.id)).size(), list.size()], accent)]
	for q: Dictionary in shown:
		var is_done := d.done.has(q.id)
		var extra := []
		if not is_done and not custom:
			var practice := practice_note(q.id)
			if practice:
				extra.append(_small(practice, _practice.bind(q.id), accent))
		rows.append(line(q, Tasks.icon(q), is_done, accent, _detail.bind(q.id, custom), func() -> void:
			if custom:
				d.toggle_custom(q.id)
			elif is_done:
				d.undo(q.id)
			else:
				d.complete(q.id), extra))
	out.append(Ui.column(rows, 5))


static func _small(words: String, action: Callable, accent := Tone.GOLD) -> Button:
	var b := Ui.button(words, action, "", &"Quiet")
	b.add_theme_font_size_override("font_size", Ui.sp(11))
	b.add_theme_color_override("font_color", accent)
	return b


## Скільки вже записано до цього квесту.
static func practice_note(key: String) -> String:
	var e := Tasks.ex(key)
	if e.is_empty():
		return ""
	var d := Game.days
	var names := {"L7": "Переклад", "L0": "Слова", "L4": "Повторення"}
	if not e.physical and not names.has(key):
		return ""
	return "%s\n%d / %d" % ["Підходи" if e.physical else names[key], Training.count(d.life, key, d.epoch), d.goal(e)]


func _practice(key: String) -> void:
	if Tasks.physical(key):
		open(WorkoutWindow.new(key))
	else:
		open(EnglishWindow.new())
		open(CardsWindow.new(key) if key != "L7" else PhrasesWindow.new())


func _clock(q: Dictionary, is_done: bool) -> Array:
	return [_small("Таймер", _timer.bind(q.title))] if not is_done and Tasks.seconds(q.title) > 0 else []


func _timer(title: String) -> void:
	open(TimerWindow.new(title, maxi(30, Tasks.seconds(title))))


func _detail(id: String, custom: bool) -> void:
	var d := Game.days
	var q := Days._find(d.custom_quests() if custom else d.quests(), id)
	if q.is_empty():
		return
	var is_done := d.done.has(id)
	var gain := d.custom_pay(q) if custom else d.preview(q)
	var info := pay(gain, " · +5 волі" if d.keys.has(id) else "") if gain[0] > 0 else "Без нагороди"
	var note := practice_note(id)
	var kids := []
	if is_done:
		kids.append(Ui.button("СКАСУВАТИ", func() -> void: d.toggle_custom(id) if custom else d.undo(id), "gem_undo", &"Quiet"))
	else:
		if Tasks.seconds(q.title) > 0:
			kids.append(Ui.fight("Таймер", _timer.bind(q.title), Tone.MULBERRY))
		if d.keys.has(id):
			kids.append(Ui.fight("Замінити", _swap.bind(id), Tone.SLATE, "ic_replace_quest"))
		kids.append(Ui.fight("ВИКОНАНО", func() -> void: d.toggle_custom(id) if custom else d.complete(id)))
	card("Мої квести" if custom else "Тренування" if Tasks.physical(id) else "Англійська" if q.stat == "INT" else "Штрафна зона",
		q, Tasks.icon(q), info, is_done, kids, note.replace("\n", " · "), _practice.bind(id))


## Картка одного завдання: малюнок, нагорода, кнопки.
func card(title: String, q: Dictionary, picture: String, info: String, is_done: bool, kids: Array, note := "", go := Callable()) -> void:
	var w := GameWindow.new(title)
	w.dress(Kind.READING, Ui.dp(510))
	var words := Ui.column([Ui.say(q.title, 16, Tone.DIM if is_done else Color.WHITE), Ui.say("%s  %s" % [Tasks.STAT_NAMES[q.stat], info], 13, Tone.DIM)], 6)
	if note:
		var b := Ui.button(note + "  ›", func() -> void:
			w.close()
			go.call(), "", &"Quiet")
		b.alignment = HORIZONTAL_ALIGNMENT_LEFT
		b.add_theme_color_override("font_color", Tone.MINT)
		words.add_child(b)
	words.size_flags_vertical = SIZE_SHRINK_CENTER
	for b: Button in kids:
		b.pressed.connect(w.close)
	if is_done:
		kids.push_front(Ui.row([Ui.icon("gem_check", Ui.dp(22)), Ui.say("ВИКОНАНО", 14, Tone.GOLD, true, false)]))
	w.body.add_child(Ui.column([Ui.row([Ui.icon(picture, Ui.dp(56)), words], 18), Ui.answers(kids)], 16))
	open(w)


func _swap(id: String) -> void:
	var d := Game.days
	var w := GameWindow.new("ЗАМІНИТИ КВЕСТ")
	w.dress(Kind.READING)
	var list := Ui.column([Ui.text("Нагорода й характеристика залишаться такими самими.", 19, Tone.LILAC)])
	for q: Dictionary in d.alternatives(id):
		var e := Tasks.ex(q.id)
		var gear: String = "" if e.stat == "INT" else Tasks.EQUIPMENT_NAMES[Tasks.EQUIPMENT.find(e.equip)]
		list.add_child(Ui.entry(Ui.icon(Tasks.icon(q), 60), q.title, gear, func() -> void:
			w.close()
			if not d.swap(id, q.id):
				Screens.say("Квест уже змінився. Перевір список завдань."), Tone.MINT))
	if list.get_child_count() == 1:
		list.add_child(Ui.text("Немає доступних замін цієї категорії.", 21))
	var long := Ui.scroll(list)
	long.custom_minimum_size.y = 400
	w.body.add_child(long)
	open(w)


func _exam() -> Control:
	var d := Game.days
	var target: String = Game.life.exam_target
	var words := Ui.column([Ui.label("Іспит на ранг " + target, 24, Tone.GOLD, false),
		Ui.text("Рівень зупинено на %d-му, доки іспит не складено. XP продовжує накопичуватись." % Game.life.level, 18, Tone.DIM)], 2)
	var kids: Array = [Ui.row([Ui.icon("exam_gate_" + target.to_lower(), 100), words], 12)]
	if d.exam_active:
		kids.append(Ui.text("Іспит триває до кінця дня: %d із 6." % d.exam_done.size(), 20, Tone.GOLD))
	else:
		kids.append(Ui.text("Шість завдань за один день, до опівночі. Спроб скільки завгодно.", 19))
		kids.append(Ui.button("Почати іспит", d.start_exam, "ic_exam"))
	return Ui.panel(Ui.column(kids), &"Raised")


# ---------------------------------------------------------------- бос тижня

func _boss() -> Control:
	var d := Game.days
	var b := d.boss()
	var index: int = Dates.week(d.epoch).y % 4
	var tasks := d.boss_tasks()
	var ready := tasks.filter(func(q: Dictionary) -> bool: return d.boss_done.has(q.id)).size()
	var won := ready == tasks.size()
	var tone := Tone.MINT if won else Tone.GOLD
	var left := [Ui.heading("gem_swords", "Боса переможено" if won else "Тижневий бос"),
		Ui.panel(Ui.column([Ui.row([Ui.icon("boss_%d" % (index + 1), Ui.dp(81)), Ui.column([Ui.glow(b.name, 16), Ui.say(b.desc, 13, Tone.LILAC)], 4)], 12),
			Pips.new(ready, tasks.size(), tone),
			Ui.row([Ui.icon("gem_check" if won else "gem_trophy", Ui.dp(30)), Ui.column([Ui.say("Нагороду отримано" if won else "За всі завдання", 13, tone, true),
				Ui.say("+150 XP розвитку · +150 золота · +15 волі", 13)], 0)], 12)], 11)),
		Ui.say("Кожне завдання дає 1 із 5 балів до наступного пункту характеристики.", 12, Tone.DIM)]
	var right := [_bar("Випробування тижня", "%d / %d" % [ready, tasks.size()], Tone.LILAC)]
	for i in tasks.size():
		var q: Dictionary = tasks[i]
		var is_done := d.boss_done.has(q.id)
		var toggle := func() -> void:
			if is_done:
				d.undo_boss(q.id)
			else:
				d.complete_boss(q.id)
		var pic := Tasks.pose(Tasks.BOSS_POSES[index][i], q.stat)
		right.append(line(q, pic, is_done, Tone.GOLD, func() -> void:
			card(b.name, q, pic, pay(d.preview(q, true)), is_done, [Ui.button("СКАСУВАТИ", toggle, "gem_undo", &"Quiet") if is_done else Ui.fight("ВИКОНАНО", toggle)]),
			toggle, _clock(q, is_done)))
	return panes(left, right, .64)

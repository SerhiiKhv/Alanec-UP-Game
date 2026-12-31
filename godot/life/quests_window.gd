class_name QuestsWindow
extends LiveWindow
## Справжні завдання дня й тижня.

var _weekly := false
var _filter := 0


func _init(weekly := false) -> void:
	super("Квести")
	_weekly = weekly


func build() -> Control:
	var top := Ui.row([Ui.tabs(["Щоденні", "Тижневі"], int(_weekly), func(i: int) -> void:
		_weekly = i == 1
		fresh()), Ui.button("Мої квести", func() -> void: open(CustomsWindow.new()), "gem_scroll"),
		Ui.button("Вправи", func() -> void: open(ExercisesWindow.new()), "gem_gear"),
		Ui.button("Таймер", func() -> void: open(TimerWindow.new("Відпочинок або власна вправа", 60)), "gem_clock")], 8)
	return Ui.column([top, _boss() if _weekly else _daily()], 10)


# ---------------------------------------------------------------- рядок завдання

## toggle виконує або скасовує, extra — додаткові кнопки.
static func line(q: Dictionary, picture: String, is_done: bool, note: String, detail: Callable, toggle: Callable, extra: Array = []) -> Control:
	var pic := Ui.icon(picture, 62)
	pic.modulate.a = .5 if is_done else 1.0
	var mark := Ui.button("", toggle, "gem_undo" if is_done else "gem_check", &"Quiet" if is_done else &"")
	mark.custom_minimum_size = Vector2(76, 62)
	mark.expand_icon = true
	mark.tooltip_text = "Скасувати виконання" if is_done else "Позначити виконаним"
	var name_ := Ui.entry(pic, q.title, note, detail, Tone.MINT if is_done else Tone.LILAC, &"Quiet")
	var kids: Array = [name_]
	kids.append_array(extra)
	kids.append(mark)
	var p := Ui.panel(Ui.row(kids, 8), &"Raised" if is_done else &"")
	return p


static func pay(gain: Array, more := "") -> String:
	return "+%d XP  ·  +%d золота%s" % [gain[0], gain[1], more]


# ---------------------------------------------------------------- щоденні

func _daily() -> Control:
	var d := Game.days
	var all := d.quests()
	var ready := all.filter(func(q: Dictionary) -> bool: return d.done.has(q.id)).size()
	var f := Game.fields
	var left := [Ui.panel(Ui.row([CountRing.new(ready, all.size()), Ui.column([Ui.label("Сьогодні", 26, Tone.GOLD, false),
		Ui.label("Основні квести", 19), Ui.label("Серія · %d дн." % f.streak, 21, Tone.GOLD)], 0)], 14), &"Raised")]
	var life := d.life
	var sets: int = life.sets.filter(func(s: Array) -> bool: return s[0] == d.epoch).size()
	var again: int = life.words.filter(func(w: Array) -> bool: return w[3] <= d.epoch and w[4] > 0).size()
	left.append(Ui.entry(Ui.icon("stat_str", 48), "Тренування", "Триває" if life.training.has("run") else "Відпочинок" if d.resting else "Підходів сьогодні · %d" % sets,
		func() -> void: open(TrainingWindow.new()), Tone.LILAC))
	left.append(Ui.entry(Ui.icon("eng_vocab", 48), "Англійська", "Повторити · %d" % again if again else "Слів · %d" % life.words.size(),
		func() -> void: open(EnglishWindow.new()), Tone.MINT))
	left.append(Ui.entry(Ui.icon("gem_trophy", 48), "Цілі й майстерність", "Особисті рубежі", func() -> void: open(GoalsWindow.new()), Tone.GOLD))
	left.append(Ui.entry(Ui.icon("gem_spark", 48), "Есенція волі · %d" % Realm.will_balance(Game.world.w), "Нагорода за справжні справи", func() -> void: open(WillWindow.new()), Tone.MINT))
	if d.resting:
		left.append(Ui.text("День відпочинку. Серія збережена, англійська за бажанням.", 19, Tone.MINT))
	if f.penalty and not d.resting:
		left.append(Ui.panel(Ui.row([Ui.icon("gem_warning", 44), Ui.text("Штрафна зона: попередній день не виконано повністю, додано штрафний квест.", 19)])))
	if Game.life.exam_ready or d.exam_active:
		left.append(_exam())
	var right := []
	if d.exam_active:
		right.append(Ui.heading("ic_exam", "Іспит на ранг " + Game.life.exam_target, "%d / 6" % d.exam_done.size()))
		for q: Dictionary in d.exam_tasks():
			right.append(line(q, Tasks.icon(q), d.exam_done.has(q.id), "Завдання іспиту", _timer.bind(q.title), func() -> void: d.toggle_exam(q.id), _clock(q, d.exam_done.has(q.id))))
	right.append(Ui.tabs(["Усі", "Залишилось", "Виконані"], _filter, func(i: int) -> void:
		_filter = i
		fresh()))
	var before := right.size()
	_group(right, "Тренування", all.filter(func(q: Dictionary) -> bool: return Tasks.physical(q.id)))
	_group(right, "Англійська", all.filter(func(q: Dictionary) -> bool: return q.stat == "INT"))
	_group(right, "Штрафна зона", all.filter(func(q: Dictionary) -> bool: return q.id == "x"))
	_group(right, "Мої квести", d.custom_quests(), true)
	if right.size() == before:
		right.append(Ui.text(["На сьогодні завдань немає.", "На сьогодні все виконано.", "Тут з'являться виконані квести."][_filter], 21, Tone.LILAC))
	return panes(left, right)


func _group(out: Array, title: String, list: Array, custom := false) -> void:
	var d := Game.days
	var shown := list.filter(func(q: Dictionary) -> bool: return _filter == 0 or d.done.has(q.id) == (_filter == 2))
	if shown.is_empty():
		return
	out.append(Ui.heading("gem_scroll", title, "%d / %d" % [list.filter(func(q: Dictionary) -> bool: return d.done.has(q.id)).size(), list.size()]))
	for q: Dictionary in shown:
		var is_done := d.done.has(q.id)
		var gain := d.preview(q)
		var note := pay(gain, "  ·  +5 волі" if q.id in d.keys else "")
		if custom:
			gain = d.custom_pay(q)
			note = pay(gain) if gain[0] > 0 else "Без нагороди"
		var extra := []
		if not is_done:
			var practice := practice_note(q.id)
			if practice:
				extra.append(_small(practice, _practice.bind(q.id)))
		out.append(line(q, Tasks.icon(q), is_done, note, _detail.bind(q.id, custom), func() -> void:
			if custom:
				d.toggle_custom(q.id)
			elif is_done:
				d.undo(q.id)
			else:
				d.complete(q.id), extra))


static func _small(words: String, action: Callable) -> Button:
	var b := Ui.button(words, action, "", &"Quiet")
	b.add_theme_font_size_override("font_size", 18)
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
	var w := GameWindow.new("Завдання", 760, 340)
	var words := Ui.column([Ui.text(q.title, 25), Ui.label("%s  ·  %s" % [Tasks.STAT_NAMES[q.stat], pay(d.custom_pay(q) if custom else d.preview(q))], 20, Tone.LILAC)])
	var note := practice_note(id)
	if note:
		words.add_child(Ui.label(note.replace("\n", " · "), 20, Tone.MINT))
	var buttons := Ui.row([])
	var add := func(name_: String, action: Callable, style := &"Tab") -> void:
		buttons.add_child(Ui.wide(Ui.button(name_, func() -> void:
			w.close()
			action.call(), "", style)))
	if is_done:
		add.call("Скасувати", func() -> void: d.toggle_custom(id) if custom else d.undo(id))
	else:
		if Tasks.seconds(q.title) > 0:
			add.call("Таймер", _timer.bind(q.title))
		if note:
			add.call("До заняття", _practice.bind(id))
		if d.keys.has(id):
			add.call("Замінити", _swap.bind(id))
		add.call("Виконано", func() -> void: d.toggle_custom(id) if custom else d.complete(id), &"")
	words.size_flags_vertical = SIZE_EXPAND_FILL
	w.body.add_child(Ui.column([Ui.row([Ui.icon(Tasks.icon(q), 120), words], 16), buttons], 14))
	open(w)


func _swap(id: String) -> void:
	var d := Game.days
	var w := GameWindow.new("Замінити квест", 860)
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
	w.body.add_child(Ui.scroll(list))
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
	var left := [Ui.heading("gem_swords", "Боса переможено" if won else "Бос тижня"),
		Ui.panel(Ui.column([Ui.row([Ui.icon("boss_%d" % (index + 1), 150), Ui.column([Ui.text(b.name, 27, Tone.GOLD), Ui.text(b.desc, 20, Tone.LILAC)])], 14),
			Pips.new(ready, tasks.size(), Tone.MINT if won else Tone.GOLD),
			Ui.row([Ui.icon("gem_check" if won else "gem_trophy", 44), Ui.column([Ui.label("Нагороду отримано" if won else "За всі завдання", 20, Tone.MINT if won else Tone.GOLD, false),
				Ui.text("+150 XP розвитку, +150 золота, +15 волі", 19)], 0)])]), &"Raised"),
		Ui.text("Кожне завдання дає 1 із 5 балів до наступного пункту характеристики.", 19, Tone.DIM)]
	var right := [Ui.heading("gem_scroll", "Випробування тижня", "%d / %d" % [ready, tasks.size()])]
	for i in tasks.size():
		var q: Dictionary = tasks[i]
		var is_done := d.boss_done.has(q.id)
		right.append(line(q, Tasks.pose(Tasks.BOSS_POSES[index][i], q.stat), is_done, pay(d.preview(q, true)), _timer.bind(q.title), func() -> void:
			if is_done:
				d.undo_boss(q.id)
			else:
				d.complete_boss(q.id), _clock(q, is_done)))
	return panes(left, right)

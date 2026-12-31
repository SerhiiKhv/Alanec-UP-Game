class_name PlanWindow
extends LiveWindow
## Створення й зміна програми.

var _id := 0
var _name := ""
var _days := []
var _moves := []


func _init(plan: Array) -> void:
	super("Змінити програму" if plan else "Нова програма", 1140)
	dress(Kind.PAGE)
	if plan:
		_id = plan[0]
		_name = plan[1]
		_days = plan[2].duplicate()
		_moves = plan[3].duplicate(true)


static func move_text(m: Array) -> String:
	var e := Tasks.ex(m[0])
	return ("%d × %d %s %s" % [m[1], m[2], e.unit, e.side]).strip_edges()


func _plan() -> Array:
	var days := _days.duplicate()
	days.sort()
	return [_id if _id else Game.days.life.training.next, _name.strip_edges(), days, _moves]


func _problem() -> String:
	if Game.days.life.training.plans.any(func(p: Array) -> bool: return p[0] != _id and p[1].to_lower() == _name.strip_edges().to_lower()):
		return "Така назва вже є."
	if _moves.is_empty() or _name.strip_edges() == "":
		return "Вкажи назву й додай хоча б одну вправу."
	return "" if Training.plan_ok(_plan()) else "Максимум 200 підходів на день."


func build() -> Control:
	var note := Ui.text(_problem(), 19, Tone.GOLD)
	var save := Ui.off(Ui.button("Зберегти програму", func() -> void:
		if Training.save_plan(Game.days.life, _plan().duplicate(true)):
			Game.keep()
			close(), "gem_check"), _problem() != "")
	var week := Ui.row([], 4)
	for i in range(1, 8):
		var b := Ui.wide(Ui.button(TrainingWindow.DAYS[i - 1], func() -> void:
			if _days.has(i):
				_days.erase(i)
			else:
				_days.append(i)
			redraw(), "", &"Tab"))
		b.toggle_mode = true
		b.set_pressed_no_signal(_days.has(i))
		week.add_child(b)
	var left := [Ui.field(_name, "Назва, наприклад Руки й плечі", 40, 0, func(t: String) -> void:
		_name = t
		note.text = _problem()
		save.disabled = note.text != ""), Ui.label("Дні тренувань", 19, Tone.DIM), week, Ui.label(PlansWindow.schedule(_days), 19, Tone.MINT), note, save]
	var right := [Ui.button("Додати вправу", _pick, "gem_body")]
	for i in _moves.size():
		var m: Array = _moves[i]
		var buttons := [Ui.button("Змінити", _edit.bind(m[0]), "", &"Quiet")]
		if i > 0:
			buttons.append(Ui.button("Вище", func() -> void:
				_moves.insert(i - 1, _moves.pop_at(i))
				redraw(), "", &"Quiet"))
		buttons.append(Ui.button("Прибрати", func() -> void:
			_moves.remove_at(i)
			redraw(), "", &"Quiet"))
		right.append(Ui.panel(Ui.row([Ui.icon(Tasks.pose(m[0]), 60), Ui.column([Ui.text(Tasks.ex(m[0]).name, 21), Ui.label(move_text(m), 19, Tone.MINT), Ui.row(buttons)], 2)])))
	return panes(left, right, .8)


func _pick() -> void:
	var w := GameWindow.new("Обери вправу", 1000)
	var list := []
	for i in 4:
		var cards := []
		for e: Dictionary in Tasks.table().exercises:
			if e.physical and e.equip == Tasks.EQUIPMENT[i] and not Game.days.disabled.has(e.key) and not _moves.any(func(m: Array) -> bool: return m[0] == e.key):
				cards.append(Ui.entry(Ui.icon(Tasks.pose(e.key), 54), e.name, "", func() -> void:
					w.close()
					_edit(e.key)))
		if cards:
			list.append(Ui.heading("gem_body", Tasks.EQUIPMENT_NAMES[i]))
			list.append(Ui.grid(2, cards))
	w.body.add_child(Ui.scroll(Ui.column(list)))
	open(w)


func _edit(key: String) -> void:
	var old := []
	for m: Array in _moves:
		if m[0] == key:
			old = m
	var e := Tasks.ex(key)
	var w := GameWindow.new(e.name, 700, 300)
	var now := [str(old[1]) if old else "3", str(old[2]) if old else ""]
	var ok := Ui.button("Зберегти", func() -> void:
		var m := [key, now[0].to_int(), now[1].to_int()]
		if old:
			_moves[_moves.find(old)] = m
		else:
			_moves.append(m)
		w.close()
		redraw())
	var check := func() -> void: ok.disabled = now[0].to_int() < 1 or now[0].to_int() > 20 or now[1].to_int() < 1
	var row := []
	for i in 2:
		row.append(Ui.column([Ui.label(["Підходи, до 20", "На підхід, " + e.unit][i], 19, Tone.DIM), Ui.field(now[i], "", [2, 4][i], 1, func(t: String) -> void:
			now[i] = t
			check.call())], 4))
	check.call()
	w.body.add_child(Ui.column([Ui.text("Ціль на один підхід " + e.side, 20, Tone.MINT), Ui.row(row), ok], 12))
	open(w)

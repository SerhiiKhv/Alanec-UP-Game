class_name ExercisesWindow
extends LiveWindow
## Які завдання можуть випадати щодня, та складність.

var _group := 0


func _init() -> void:
	super("Обрати вправи")
	dress(Kind.PAGE)


func build() -> Control:
	var d := Game.days
	var t := Tasks.table()
	var on := func(keys: Array) -> int: return keys.filter(func(k: String) -> bool: return not d.disabled.has(k)).size()
	var names := []
	for c: Dictionary in t.categories:
		var n := 0
		var all := 0
		for s: Dictionary in c.sections:
			n += on.call(s.keys)
			all += s.keys.size()
		names.append("%s  %d/%d" % [c.label, n, all])
	var levels := Ui.row([Ui.label("Складність", 20, Tone.GOLD, false), Ui.tabs(["Легка", "Звичайна", "Важка"], Game.fields.diff, d.set_difficulty)])
	var list := []
	for s: Dictionary in t.categories[_group].sections:
		var n: int = on.call(s.keys)
		var head := Ui.row([Ui.heading(Tasks.pose(s.keys[0], Tasks.ex(s.keys[0]).stat), s.label, "%d / %d" % [n, s.keys.size()]),
			Ui.off(Ui.button("Усі", _toggle.bind(s.keys, true), "", &"Quiet"), n == s.keys.size()), Ui.off(Ui.button("Жодної", _toggle.bind(s.keys, false), "", &"Quiet"), n == 0)])
		list.append(head)
		var cards := []
		for k: String in s.keys:
			var e := Tasks.ex(k)
			cards.append(Ui.panel(Ui.row([Ui.icon(Tasks.pose(k, e.stat), 54), Ui.column([Ui.text(e.name, 20), Ui.text(d.amount(e), 18, Tone.LILAC)], 0),
				Switch.new(not d.disabled.has(k), func(v: bool) -> void: _toggle([k], v))])))
		list.append(Ui.grid(2, cards))
	return Ui.column([levels, Ui.text("Зміни зберігаються одразу. Вимкнені щоденні квести заміняться, якщо їх ще не виконано. Нова складність діє, поки сьогодні нічого не виконано, інакше з завтра.", 18, Tone.DIM),
		Ui.tabs(names, _group, func(i: int) -> void:
			_group = i
			fresh()), Ui.scroll(Ui.column(list))])


func _toggle(keys: Array, on: bool) -> void:
	var error := Game.days.toggle_exercises(keys, on)
	if error:
		Screens.say(error)
		redraw()

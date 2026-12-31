class_name GoalForm
extends LiveWindow
## Нова особиста ціль.

var _aim := 0
var _move := "S3"
var _raw := ""


func _init() -> void:
	super("Нова ціль", 1000)
	dress(Kind.DIALOG)


func build() -> Control:
	var d := Game.days
	var aims: Array = Tasks.table().aims
	var a: Dictionary = aims[_aim]
	var key := _move if a.move else ""
	var now := Goals.value(a.key, key, d.practice(), Goals.mastered(d.life))
	var goal := func() -> Array: return [a.key, key, now, maxi(0, Training.weight(_raw) if a.key == "WEIGHT" else _raw.to_int()), d.epoch]
	var note := Ui.text("", 19, Tone.GOLD)
	var ok := Ui.button("Додати ціль", func() -> void:
		if d.set_goal(a.key, key, goal.call()[3]):
			close(), "gem_trophy")
	var least := now
	for m: Array in d.life.path.medals:
		if m[0] == a.key and m[1] == key:
			least = maxi(least, m[3])
	var check := func() -> void:
		var g: Array = goal.call()
		ok.disabled = not Goals.can_start(d.life.path, g)
		if d.life.path.active.any(func(x: Array) -> bool: return x[0] == a.key and x[1] == key):
			note.text = "Така ціль уже активна."
		elif ok.disabled:
			note.text = "Більше за %s, найбільше %s" % [GoalsWindow.shown(a.key, key, least), GoalsWindow.shown(a.key, key, a.limit)]
		else:
			var bonus := Realm.goal_bonus(Game.world.w, g)
			note.text = "Есенція волі +%d" % bonus if bonus else "Без есенції: мала ціль або тижневий ліміт"
	var kids: Array = [Ui.chips(aims.map(func(x: Dictionary) -> String: return x.label), _aim, func(i: int) -> void:
		_aim = i
		_raw = ""
		if aims[i].key == "WEIGHT" and not Tasks.ex(_move).weighted:
			_move = "S0"
		fresh())]
	if a.move:
		kids.append(Ui.entry(Ui.icon(Tasks.pose(key), 54), Tasks.ex(key).name, "Натисни, щоб змінити вправу", _pick.bind(a.key == "WEIGHT")))
	if a.key == "SESSIONS":
		kids.append(Ui.text("Зараховується завершене тренування з підходами.", 18, Tone.DIM))
	elif a.key == "WORDS":
		kids.append(Ui.text("Усі теми разом. Кожне слово рахується один раз після чотирьох успішних перевірок.", 18, Tone.DIM))
	kids.append(Ui.label("Зараз: " + GoalsWindow.shown(a.key, key, now), 21, Tone.MINT))
	kids.append(Ui.field(_raw, "Вага, кг" if a.key == "WEIGHT" else "Ціль", 6, 2 if a.key == "WEIGHT" else 1, func(t: String) -> void:
		_raw = t
		check.call()))
	kids.append(note)
	kids.append(ok)
	check.call()
	return Ui.scroll(Ui.column(kids))


func _pick(weighted: bool) -> void:
	var w := GameWindow.new("Вправа", 1000)
	var cards := []
	for e: Dictionary in Tasks.table().exercises:
		if e.physical and (e.weighted or not weighted):
			cards.append(Ui.entry(Ui.icon(Tasks.pose(e.key), 50), e.name, "", func() -> void:
				_move = e.key
				_raw = ""
				w.close()
				redraw()))
	w.body.add_child(Ui.scroll(Ui.grid(2, cards)))
	open(w)

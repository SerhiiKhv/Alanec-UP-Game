class_name EnglishWindow
extends LiveWindow
## Англійська: теми, картки, тест, переклад.


func _init() -> void:
	super("Англійська")
	dress(Kind.PAGE)


func build() -> Control:
	var d := Game.days
	var life := d.life
	var log_ := d.practice()
	var deck := Training.deck(life)
	var today := d.epoch
	var due := Training.due(life, today)
	var again := due.filter(func(w: Array) -> bool: return w[4] > 0 and w[4] < today).size()
	var known := deck.filter(func(w: Array) -> bool: return w[2] >= 4).size()
	var left := [Ui.panel(Ui.column([Ui.label("Засвоєно слів · %d" % Goals.mastered(life), 23, Tone.MINT, false),
		Ui.text("Днів практики %d, повторення %d дн." % [log_.english.size(), log_.reviews.size()], 19, Tone.DIM)], 2))]
	if deck:
		left.append(Ui.panel(Ui.column([Ui.row([Ui.icon("gem_book", 62), Ui.column([Ui.label("Засвоєно %d із %d" % [known, deck.size()], 22, Tone.GOLD, false),
			Ui.label("На повторення · %d" % again, 19, Tone.MINT)], 0)]), Meter.new(float(known) / deck.size()),
			Ui.text("За сьогодні: нових %d, повторено %d, речень %d" % [Training.count(life, "L0", today), Training.count(life, "L4", today), Training.translated(life, today).size()], 18, Tone.DIM)])))
	for q: Dictionary in d.quests():
		if q.id in ["L0", "L4", "L7"] and not d.done.has(q.id):
			var n := Training.count(life, q.id, today)
			var goal := d.goal(Tasks.ex(q.id))
			var go := Ui.button("Виконано", d.complete.bind(q.id), "gem_check") if n >= goal else Ui.button("Почати", _start.bind(q.id))
			left.append(Ui.panel(Ui.row([Ui.column([Ui.label({"L0": "Нові слова", "L4": "Повторення", "L7": "Переклад"}[q.id], 21, Tone.GOLD, false),
				Ui.label("%d / %d, +%d XP" % [n, goal, d.preview(q)[0]], 18, Tone.MINT), Meter.new(float(n) / goal)], 3), go]), &"Raised"))
	var right := []
	if life.topics.is_empty():
		right.append(Ui.panel(Ui.column([Ui.row([Ui.icon("eng_vocab", 76), Ui.column([Ui.text("Що хочеш вивчити?", 25, Tone.GOLD), Ui.text("Назви тему й додай свої слова з перекладом.", 19)], 2)]),
			Ui.button("Створити першу тему", TopicForm.edit.bind(get_parent(), ""), "gem_book")]), &"Raised"))
	else:
		right.append(topic_bar(self))
		right.append(Ui.entry(Ui.icon("eng_reading", 58), "Мій словник", "Слів · %d" % deck.size() if deck else "Додай перші слова або встав список", func() -> void: open(DictionaryWindow.new()), Tone.LILAC))
	if deck:
		var fresh_ := due.filter(func(w: Array) -> bool: return w[4] == 0 or w[4] == today).size()
		right.append(Ui.entry(Ui.icon("eng_vocab", 58), "Картки", "Нових %d, до повторення %d" % [fresh_, again], _start.bind("cards"), Tone.MINT))
		right.append(Ui.entry(Ui.icon("eng_grammar", 58), "Мінітест", "Обери переклад, до 10 слів", _start.bind("test"), Tone.MINT))
	right.append(Ui.entry(Ui.icon("eng_writing", 58), "Переклад речень", "З української на англійську, рівень A1", _start.bind("L7"), Tone.MINT))
	if deck:
		right.append(Ui.text("Повторення через 1, 3, 7, 14 і далі 30 днів. Слово засвоєне після чотирьох успішних відповідей у різні дні.", 18, Tone.DIM))
	return panes(left, right, .8)


func _start(mode: String) -> void:
	open(PhrasesWindow.new() if mode == "L7" else CardsWindow.new(mode))


## Вибір теми, спільний для всіх вікон англійської.
static func topic_bar(host: LiveWindow) -> Control:
	var life := Game.days.life
	var pick := Ui.wide(Ui.button("Тема: " + (life.selection if life.selection else "усі"), _topics.bind(host), "gem_book", &"Tab"))
	(pick as Button).clip_text = true
	return Ui.row([pick, Ui.off(Ui.button("Нова тема", TopicForm.edit.bind(host.get_parent(), "")), life.topics.size() >= Training.MAX_TOPICS)])


static func _topics(host: LiveWindow) -> void:
	var d := Game.days
	var life := d.life
	var w := GameWindow.new("Мої теми", 900)
	var list := []
	for t: String in [""] + life.topics:
		var words: Array = life.words if t == "" else life.words.filter(func(x: Array) -> bool: return x[7] == t)
		var again := words.filter(func(x: Array) -> bool: return x[4] > 0 and x[3] <= d.epoch).size()
		var line := [Ui.entry(null, t if t else "Усі теми", "Слів %d" % words.size() + (", повторити %d" % again if again else ""), func() -> void:
			w.close()
			d.set_life("selection", t), Tone.MINT, &"Raised" if t == life.selection else &"Tab")]
		if t:
			line.append(Ui.button("Змінити", func() -> void:
				w.close()
				TopicForm.edit(host.get_parent(), t), "", &"Quiet"))
		list.append(Ui.row(line))
	w.body.add_child(Ui.scroll(Ui.column(list)))
	host.open(w)

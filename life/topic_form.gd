class_name TopicForm
## Створення тем і слів.


## Порожня назва створює нову тему.
static func edit(host: Node, old: String) -> void:
	var life := Game.days.life
	var w := GameWindow.new("Змінити тему" if old else "Нова тема", 940, 0.0 if not old else 300.0)
	var note := Ui.text("", 19, Tone.GOLD)
	var list := WordList.new()
	var name_ := [old]
	var ok := Ui.button("Зберегти" if old else "Створити", func() -> void:
		var error := Training.save_topic(life, name_[0], old)
		if error:
			Screens.say(error)
			return
		if old == "" and list.text.strip_edges():
			life.words = Training.parse_words(life, life.selection, list.text).cards + life.words
		w.close()
		Game.keep())
	var check := func() -> void:
		var error := Training.topic_error(life, name_[0], old)
		note.text = error if name_[0] else ""
		if old == "" and error == "":
			var trial := life.duplicate()
			trial.topics = life.topics + [Training.topic_name(name_[0])]
			var got := Training.parse_words(trial, Training.topic_name(name_[0]), list.text)
			error = got.error
			note.text = list_note(got, list.text)
		ok.disabled = error != ""
	var kids := [Ui.field(old, "Назва теми, наприклад Подорожі", 40, 0, func(t: String) -> void:
		name_[0] = t
		check.call())]
	if old == "":
		kids.append(Ui.text("Слова можна додати зараз або пізніше.", 18, Tone.DIM))
		kids.append(list)
		list.text_changed.connect(check)
	kids.append(note)
	if old:
		kids.append(Ui.row([Ui.button("Видалити тему", func() -> void:
			var n: int = life.words.filter(func(x: Array) -> bool: return x[7] == old).size()
			GameWindow.ask(host, "Видалити тему?", "Тему «%s» буде видалено разом із картками та історією повторень. Карток: %d." % [old, n], "Видалити", func() -> void:
				w.close()
				Training.drop_topic(life, old)
				Game.keep()), "", &"Tab"), Ui.wide(ok)]))
	else:
		kids.append(ok)
	check.call()
	w.body.add_child(Ui.column(kids))
	host.add_child(w)


static func list_note(got: Dictionary, text: String) -> String:
	if got.error:
		return got.error
	if text.strip_edges() == "":
		return "Розділи слово й переклад тире, знаком = або табуляцією."
	return "До додавання: %d" % got.cards.size() + (", повторів: %d" % got.repeats if got.repeats else "")


static func _topic_button(topic: Array, changed: Callable, host: Node) -> Button:
	var b := Ui.button("", func() -> void: pass, "gem_book", &"Tab")
	var show := func() -> void: b.text = topic[0] if topic[0] else "Обери тему"
	show.call()
	b.pressed.connect(func() -> void:
		var w := GameWindow.new("Обери тему", 760)
		var list := []
		for t: String in Game.days.life.topics:
			list.append(Ui.button(t, func() -> void:
				topic[0] = t
				show.call()
				w.close()
				changed.call(), "", &"Tab"))
		w.body.add_child(Ui.scroll(Ui.column(list)))
		host.add_child(w))
	return b


static func _first_topic() -> String:
	var life := Game.days.life
	return life.selection if life.selection else life.topics[0] if life.topics.size() == 1 else ""


## old порожній для нового слова.
static func word(host: Node, old: Array) -> void:
	var life := Game.days.life
	var w := GameWindow.new("Змінити слово" if old else "Нове слово", 800, 430)
	var topic := [old[7] if old else _first_topic()]
	var now := [old[0], old[1]] if old else ["", ""]
	var note := Ui.text("", 19, Tone.GOLD)
	var ok := Ui.wide(Ui.button("Зберегти", func() -> void:
		var error := Training.save_word(life, old, topic[0], now[0], now[1])
		if error:
			Screens.say(error)
			return
		if life.selection:
			life.selection = topic[0]
		w.close()
		Game.keep()))
	var check := func() -> void:
		var error := Training.word_error(life, old, topic[0], now[0].strip_edges(), now[1].strip_edges())
		ok.disabled = error != ""
		note.text = error if now[0] and now[1] else ""
		if note.text == "" and old and now[0].strip_edges().to_lower() != old[0].to_lower():
			note.text = "Нове написання почне цикл повторень заново."
	var kids := [_topic_button(topic, check, host), Ui.field(now[0], "English", 60, 0, func(t: String) -> void:
		now[0] = t
		check.call()), Ui.field(now[1], "Українською", 100, 0, func(t: String) -> void:
		now[1] = t
		check.call()), note]
	var last := Ui.row([ok])
	if old:
		var drop := Ui.button("Видалити слово", func() -> void:
			GameWindow.ask(host, "Видалити слово?", "«%s»: дані повторень теж буде видалено." % old[0], "Видалити", func() -> void:
				life.words = life.words.filter(func(x: Array) -> bool: return not is_same(x, old))
				w.close()
				Game.keep()), "", &"Tab")
		last.add_child(drop)
		last.move_child(drop, 0)
	kids.append(last)
	check.call()
	w.body.add_child(Ui.column(kids))
	host.add_child(w)


static func many(host: Node) -> void:
	var life := Game.days.life
	var w := GameWindow.new("Додати список слів", 940)
	var topic := [_first_topic()]
	var note := Ui.text("", 19, Tone.GOLD)
	var list := WordList.new()
	var got := [{"cards": []}]
	var ok := Ui.button("Додати", func() -> void:
		life.words = got[0].cards + life.words
		if life.selection:
			life.selection = topic[0]
		w.close()
		Game.keep())
	var check := func() -> void:
		got[0] = Training.parse_words(life, topic[0], list.text)
		note.text = list_note(got[0], list.text)
		ok.disabled = got[0].cards.is_empty()
	list.text_changed.connect(check)
	check.call()
	w.body.add_child(Ui.column([_topic_button(topic, check, host), list, note, ok]))
	host.add_child(w)


class WordList:
	extends TextEdit


	func _init() -> void:
		placeholder_text = "По одній парі в рядку:\nticket — квиток\ntrain — потяг"
		size_flags_vertical = SIZE_EXPAND_FILL
		custom_minimum_size.y = 150
		wrap_mode = TextEdit.LINE_WRAPPING_BOUNDARY

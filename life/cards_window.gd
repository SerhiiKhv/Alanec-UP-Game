class_name CardsWindow
extends GameWindow
## Картки й тест. mode: L0 нові, L4 повторення, cards усі на сьогодні, test вибір перекладу.

var _mode := ""
var _quiz := false
var _practice := false
var _queue := []
var _at := 0
var _score := 0


func _init(mode: String) -> void:
	super({"L0": "Нові слова", "L4": "Повторення", "test": "Мінітест"}.get(mode, "Картки"), 900, 540)
	dress(Kind.PAGE)
	_mode = mode
	_quiz = mode == "test"
	_deal(false)


static func _today(mode: String) -> Array:
	var today := Game.days.epoch
	return Training.due(Game.days.life, today).filter(func(w: Array) -> bool:
		return mode not in ["L0", "L4"] or (w[4] > 0 and w[4] < today) == (mode == "L4"))


func _deal(practice: bool) -> void:
	_practice = practice
	_at = 0
	_score = 0
	var deck := Training.deck(Game.days.life)
	var from := deck.duplicate() if practice else _today(_mode)
	if practice:
		from.shuffle()
	if _quiz:
		from = from.filter(func(w: Array) -> bool: return not Training.answers(deck, w).is_empty())
	_queue = from.slice(0, 10 if _quiz else 20)
	_show_card()


func _put(kids: Array) -> void:
	Ui.clear(body)
	var c := Ui.column(kids, 12)
	c.alignment = BoxContainer.ALIGNMENT_CENTER
	body.add_child(c)


func _middle(words: String, size_: int, tone: Color) -> Label:
	var l := Ui.text(words, size_, tone)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	return l


func _show_card() -> void:
	if _at >= _queue.size():
		_finish()
		return
	var w: Array = _queue[_at]
	var kids := [Ui.row([Ui.label("Практика" if _practice else "Тест" if _quiz else "Картка", 20, Tone.GOLD), _end(Ui.label("%d / %d, правильно %d" % [_at + 1, _queue.size(), _score], 20, Tone.GOLD))]),
		Meter.new(float(_at + 1) / _queue.size())]
	if Game.days.life.selection == "":
		kids.append(_middle(w[7], 18, Tone.DIM))
	kids.append(_middle(w[0], 46, Color.WHITE))
	if _quiz:
		var options := Training.answers(Training.deck(Game.days.life), w)
		var buttons: Array[Button] = []
		var note := _middle("", 21, Tone.MINT)
		var next := Ui.button("Далі", _next)
		next.disabled = true
		for o: String in options:
			var b := Ui.button(o, func() -> void: pass, "", &"Tab")
			b.pressed.connect(func() -> void:
				var right: bool = o == w[1]
				_rate(w, right)
				for i in options.size():
					buttons[i].disabled = true
					if options[i] == w[1]:
						buttons[i].add_theme_color_override("font_disabled_color", Tone.MINT)
					elif options[i] == o:
						buttons[i].add_theme_color_override("font_disabled_color", Tone.DANGER)
				note.text = "Правильно!" if right else "Правильна відповідь: " + w[1]
				next.disabled = false)
			buttons.append(b)
		kids.append(Ui.grid(2, buttons))
		kids.append(note)
		kids.append(next)
	else:
		var answer := _middle("", 32, Tone.MINT)
		var line := Ui.row([])
		line.add_child(Ui.wide(Ui.button("Показати переклад", func() -> void:
			answer.text = w[1]
			Ui.clear(line)
			line.add_child(Ui.wide(Ui.button("Ще раз", func() -> void:
				_rate(w, false)
				_next(), "gem_undo", &"Tab")))
			line.add_child(Ui.wide(Ui.button("Знаю", func() -> void:
				_rate(w, true)
				_next(), "gem_check"))))))
		kids.append(answer)
		kids.append(line)
	_put(kids)


static func _end(l: Label) -> Label:
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	return l


func _rate(w: Array, right: bool) -> void:
	var d := Game.days
	_score += int(right)
	if right:
		Sound.play("coin")
	if not _practice:
		Training.review(w, d.epoch, right)
		Game.keep()
	elif right:
		d.extra_study()


func _next() -> void:
	_at += 1
	_show_card()


func _finish() -> void:
	var left := _today(_mode).size()
	var title := "На сьогодні все" if _queue.is_empty() else "Результат: %d із %d" % [_score, _queue.size()]
	var words := "Усі заплановані картки пройдено. Вільна практика не змінює графік повторень."
	if left:
		words = "Залишилося карток: %d. Слова з помилками повернуться в чергу." % left
	elif _queue.is_empty() and _mode == "L4":
		words = "Немає слів зі старих занять на сьогодні."
	elif _queue.is_empty() and _mode == "L0":
		words = "Для нових карток додай власні слова у словник."
	var deck := Training.deck(Game.days.life)
	if _quiz and _queue.is_empty() and not deck.any(func(w: Array) -> bool: return not Training.answers(deck, w).is_empty()):
		words = "Для тесту потрібні хоча б два різні слова з різними перекладами."
	var again := left > 0 and not _queue.is_empty()
	_put([_middle(title, 36, Tone.GOLD), _middle(words, 21, Tone.LILAC),
		Ui.off(Ui.button("Продовжити" if again else "Вільна практика", _deal.bind(not again)), deck.is_empty()), Ui.button("Готово", close, "", &"Tab")])

class_name PhrasesWindow
extends GameWindow
## Переклад коротких речень англійською.

var _order := []
var _at := 0


func _init() -> void:
	super("Переклад речень", 940, 440)
	dress(Kind.PAGE)
	for i in Tasks.table().phrases.size():
		if not _solved().has(i):
			_order.append(i)
	_order.shuffle()
	_show_phrase()


static func _solved() -> Array:
	return Training.translated(Game.days.life, Game.days.epoch)


func _show_phrase() -> void:
	Ui.clear(body)
	var all: Array = Tasks.table().phrases
	while _at < _order.size() and _solved().has(_order[_at]):
		_at += 1
	if _at >= _order.size():
		_order = _order.filter(func(i: int) -> bool: return not _solved().has(i))
		_at = 0
	if _order.is_empty():
		body.add_child(Ui.text("Усі речення перекладено!", 30, Tone.GOLD))
		return
	var id: int = _order[_at]
	var note := Ui.text("Регістр і крапка в кінці не впливають на перевірку.", 20, Tone.DIM)
	var done := [false]
	var check := Ui.wide(Ui.button("Перевірити", func() -> void: pass, "gem_check")) as Button
	var skip := Ui.button("Пропустити", _next, "", &"Tab")
	var box := Ui.field("", "Англійською", 200, 0, func(t: String) -> void: check.disabled = t.strip_edges() == "")
	var act := func() -> void:
		if done[0]:
			_next()
		elif Training.translate(Game.days.life, id, box.text, Game.days.epoch):
			done[0] = true
			Sound.play("coin")
			note.text = "Правильно! " + all[id].en
			note.add_theme_color_override("font_color", Tone.MINT)
			check.text = "Далі"
			box.editable = false
			skip.visible = false
			Game.keep()
		else:
			note.text = "Спробуй ще раз. Можливий варіант: " + all[id].en
			note.add_theme_color_override("font_color", Tone.GOLD)
	check.pressed.connect(act)
	check.disabled = true
	body.add_child(Ui.column([Ui.label("Перекладено сьогодні %d із %d" % [_solved().size(), all.size()], 20, Tone.GOLD), Ui.text(all[id].ua, 34, Color.WHITE), box, note, Ui.row([skip, check])], 14))


func _next() -> void:
	_at += 1
	_show_phrase()

class_name TimerWindow
extends GameWindow
## Відлік для вправи. Час рахується від годинника, тому пропущені кадри його не розтягують.

const MOST := 99 * 3600 + 59 * 60 + 59

var _total := 60
var _left := 60000
var _until := 0
var _face := Ui.label("", 96, Color.WHITE, false)
var _note := Ui.label("", 21, Tone.LILAC)
var _bar := Meter.new(0, Tone.XP, 18)
var _go: Button


func _init(title: String, seconds: int) -> void:
	super("Таймер", 720, 480)
	dress(Kind.ALERT, Ui.dp(420))
	_face.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_note.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	var what := Ui.text(title, 21, Tone.LILAC)
	what.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_go = Ui.wide(Ui.button("Старт", _toggle))
	var quick := Ui.row([], 7)
	for s: int in [30, 60, 90, 120, 180]:
		quick.add_child(Ui.wide(Ui.button(Dates.clock(s), _set_time.bind(s), "", &"Tab")))
	quick.add_child(Ui.wide(Ui.button("Свій час", _own, "", &"Tab")))
	body.add_child(Ui.column([what, _face, _bar, _note, Ui.row([_go, Ui.wide(Ui.button("Скинути", func() -> void: _set_time(_total), "", &"Tab"))]), quick], 10))
	_set_time(clampi(seconds, 1, MOST))


func _set_time(s: int) -> void:
	_total = s
	_left = s * 1000
	_until = 0
	_note.text = ""
	_paint()


func _toggle() -> void:
	if _until:
		_left = maxi(0, _until - Time.get_ticks_msec())
		_until = 0
	else:
		if _left == 0:
			_left = _total * 1000
		_until = Time.get_ticks_msec() + _left
		_note.text = ""
	_paint()


func _process(dt: float) -> void:
	super(dt)
	DisplayServer.screen_set_keep_on(true)
	if _until == 0:
		return
	_left = maxi(0, _until - Time.get_ticks_msec())
	if _left == 0:
		_until = 0
		_note.text = "Час вийшов!"
		Sound.play("reward")
		Input.vibrate_handheld(700)
	_paint()


func _paint() -> void:
	_face.text = Dates.clock(ceili(_left / 1000.0))
	_face.add_theme_color_override("font_color", Tone.GOLD if _left == 0 else Color.WHITE)
	_bar.value = 1.0 - _left / (_total * 1000.0)
	_go.text = "Пауза" if _until else "Знову" if _left == 0 else "Продовжити" if _left < _total * 1000 else "Старт"


func _own() -> void:
	var w := GameWindow.new("Свій час", 640, 280)
	var parts: Array[LineEdit] = []
	var words := Ui.label("Мінімум одна секунда", 24, Tone.GOLD, false)
	var ok := Ui.button("Застосувати", func() -> void:
		w.close()
		_set_time(_sum(parts)))
	ok.disabled = true
	for hint: String in ["Год", "Хв", "Сек"]:
		parts.append(Ui.field("", hint, 2, 1, func(_t: String) -> void:
			var n := _sum(parts)
			ok.disabled = n <= 0
			words.text = Dates.clock(n) if n > 0 else "Хвилини й секунди: від 0 до 59" if n < 0 else "Мінімум одна секунда"))
	w.body.add_child(Ui.column([Ui.row(parts), words, ok], 14))
	get_parent().add_child(w)


static func _sum(parts: Array[LineEdit]) -> int:
	var h := parts[0].text.to_int()
	var m := parts[1].text.to_int()
	var s := parts[2].text.to_int()
	return -1 if m > 59 or s > 59 else h * 3600 + m * 60 + s


func _exit_tree() -> void:
	super()
	DisplayServer.screen_set_keep_on(false)

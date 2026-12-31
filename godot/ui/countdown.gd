class_name Countdown
extends VBoxContainer
## Смужка часу від start до end із підписом; наприкінці викликає done.

var _start := 0
var _end := 0
var _done: Callable
var _bar := Meter.new(0, [Tone.VIOLET, Tone.FROST], 15)
var _words := Ui.label("", 19, Tone.FROST)
var _wait := 0.0


func _init(start: int, end: int, done: Callable) -> void:
	_start = start
	_end = end
	_done = done
	size_flags_horizontal = SIZE_EXPAND_FILL
	add_child(_bar)
	add_child(_words)
	_tick()


func _tick() -> void:
	var now := Game.now_ms()
	_bar.value = float(now - _start) / maxi(1, _end - _start)
	_words.text = "Залишилося " + Dates.left(_end - now) if now < _end else "Готово"


func _process(dt: float) -> void:
	_wait += dt
	if _wait < 1:
		return
	_wait = 0
	var before := Game.now_ms() - 1000 < _end
	_tick()
	if before and Game.now_ms() >= _end:
		_done.call()

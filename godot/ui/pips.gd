class_name Pips
extends Control
## Поділки: скільки кроків пройдено.

var _done := 0
var _total := 1
var _tone := Tone.GOLD


func _init(done: int, total: int, tone := Tone.GOLD) -> void:
	_done = done
	_total = maxi(1, total)
	_tone = tone
	custom_minimum_size = Vector2(40, 8)
	size_flags_horizontal = SIZE_EXPAND_FILL
	mouse_filter = MOUSE_FILTER_IGNORE


func _draw() -> void:
	var w := (size.x - 5.0 * (_total - 1)) / _total
	for i in _total:
		var a := Vector2(i * (w + 5) + 4, size.y / 2)
		draw_line(a, a + Vector2(w - 8, 0), _tone if i < _done else Tone.STONE, 6, true)

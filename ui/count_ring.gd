class_name CountRing
extends Control
## Золоте кільце: зроблено з усього.

var _done := 0
var _total := 1


func _init(done: int, total: int, side := 84.0) -> void:
	_done = done
	_total = total
	custom_minimum_size = Vector2(side, side)
	size_flags_vertical = SIZE_SHRINK_CENTER
	mouse_filter = MOUSE_FILTER_IGNORE


func _draw() -> void:
	var c := size / 2
	var r := minf(size.x, size.y) / 2 - 5
	draw_circle(c, r, Tone.NIGHT, true, -1, true)
	draw_arc(c, r, 0, TAU, 64, Tone.STONE, 7, true)
	if _done > 0:
		draw_arc(c, r, -PI / 2, -PI / 2 + TAU * _done / maxi(1, _total), 64, Tone.MINT if _done >= _total else Tone.GOLD, 7, true)
	var font := get_theme_font(&"font", &"Label")
	var words := "%d/%d" % [_done, _total]
	var n := int(size.y * .3)
	var w := font.get_string_size(words, HORIZONTAL_ALIGNMENT_LEFT, -1, n).x
	draw_string(font, c + Vector2(-w / 2, n * .36), words, HORIZONTAL_ALIGNMENT_LEFT, -1, n, Tone.IVORY)

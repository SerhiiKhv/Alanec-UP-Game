class_name CountRing
extends Control
## Золоте кільце: зроблено з усього.

var _done := 0
var _total := 1


func _init(done: int, total: int, side := 54 * Ui.DP) -> void:
	_done = done
	_total = total
	custom_minimum_size = Vector2(side, side)
	size_flags_vertical = SIZE_SHRINK_CENTER
	mouse_filter = MOUSE_FILTER_IGNORE


func _draw() -> void:
	var c := size / 2
	var w := Ui.dp(4)
	var r := minf(size.x, size.y) / 2 - w
	draw_circle(c, r + w, Tone.TWILIGHT, true, -1, true)
	draw_arc(c, r, 0, TAU, 64, Tone.MULBERRY, w, true)
	if _done > 0:
		var tone := Tone.GOLD if _done >= _total else Tone.VIOLET
		var n := 64 * mini(_done, _total) / maxi(1, _total)
		var points := PackedVector2Array()
		var ink := PackedColorArray()
		for i in n + 1:
			var a := -PI / 2 + TAU * i / 64
			points.append(c + Vector2.from_angle(a) * r)
			ink.append(tone.lerp(Tone.IVORY, 1 - absf(fposmod(a / TAU, 1) - .5) * 2))
		draw_polyline_colors(points, ink, w, true)
	var font := get_theme_font(&"font", &"Strong")
	var words := "%d/%d" % [_done, _total]
	var tall := Ui.sp(12)
	draw_string(font, Vector2(0, c.y + tall * .36), words, HORIZONTAL_ALIGNMENT_CENTER, size.x, tall, Tone.IVORY)

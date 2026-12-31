class_name Meter
extends Control
## Смужка прогресу: золотий край, перелив, плавний рух до нового значення.

@export var value := 0.0:
	set(v):
		value = clampf(v, 0, 1)
		set_process(true)
@export var tones: Array[Color] = [Color("632795"), Color("b966ff"), Color("e6d2f5")]

## Перелив згори донизу, а не вздовж смужки.
@export var upright := false

var _now := 0.0


func _init(v := 0.0, colors: Array = Tone.XP, height := 15.0) -> void:
	value = v
	tones.assign(colors)
	custom_minimum_size = Vector2(40, height)
	size_flags_horizontal = SIZE_EXPAND_FILL
	size_flags_vertical = SIZE_SHRINK_CENTER
	mouse_filter = MOUSE_FILTER_IGNORE


func _process(dt: float) -> void:
	_now = lerpf(_now, value, 1 - exp(-dt * 7))
	if absf(_now - value) < .002:
		_now = value
		set_process(false)
	queue_redraw()


func _pill(box: Rect2) -> PackedVector2Array:
	var r := box.size.y / 2
	var out := PackedVector2Array()
	for i in 9:
		out.append(Vector2(box.end.x - r, box.position.y + r) + Vector2.from_angle(-PI / 2 + PI * i / 8) * r)
	for i in 9:
		out.append(Vector2(box.position.x + r, box.position.y + r) + Vector2.from_angle(PI / 2 + PI * i / 8) * r)
	return out


func _draw() -> void:
	var all := Rect2(Vector2.ZERO, size).grow(-1)
	draw_colored_polygon(_pill(all), Tone.NIGHT)
	var inner := all.grow(-2)
	inner.size.x = maxf(inner.size.y, inner.size.x * _now)
	if _now > 0:
		var shape := _pill(inner)
		var ink := PackedColorArray()
		for p in shape:
			var c := JewelBox._mix(PackedColorArray(tones), (p.y - inner.position.y) / inner.size.y if upright else (p.x - inner.position.x) / inner.size.x)
			ink.append(c)
		draw_polygon(shape, ink)
	var line := _pill(all)
	line.append(line[0])
	draw_polyline(line, Tone.OLD_GOLD, 1.4, true)

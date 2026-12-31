class_name Switch
extends BaseButton
## Перемикач так/ні.

var _at := 0.0


func _init(on: bool, action: Callable) -> void:
	toggle_mode = true
	mouse_filter = MOUSE_FILTER_PASS
	button_pressed = on
	_at = 1.0 if on else 0.0
	custom_minimum_size = Vector2(78, 44)
	size_flags_vertical = SIZE_SHRINK_CENTER
	toggled.connect(func(v: bool) -> void:
		create_tween().tween_method(func(x: float) -> void:
			_at = x
			queue_redraw(), _at, 1.0 if v else 0.0, .15)
		action.call(v))


func _draw() -> void:
	var a := Vector2(22, size.y / 2)
	var b := Vector2(size.x - 22, size.y / 2)
	for q: Array in [[34.0, Tone.OLD_GOLD], [31.0, Tone.NIGHT.lerp(Color("632795"), _at)]]:
		draw_line(a, b, q[1], q[0])
		draw_circle(a, q[0] / 2, q[1], true, -1, true)
		draw_circle(b, q[0] / 2, q[1], true, -1, true)
	draw_circle(a.lerp(b, _at), 12, Tone.STONE.lightened(.3).lerp(Tone.GOLD, _at), true, -1, true)

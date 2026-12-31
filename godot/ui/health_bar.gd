class_name HealthBar
extends Control
## Ім'я, число й смужка. Світлий хвіст показує щойно втрачене здоров'я.

@export var title := "":
	set(v):
		title = v
		queue_redraw()
@export var tone := Color("a51f3c")
@export var tone_top := Color("ff7a78")

var _now := 1.0
var _was := 1.0
var _text := ""


func show_value(now: float, was: float, most: float) -> void:
	var text := str(roundi(now))
	if is_equal_approx(now / most, _now) and is_equal_approx(was / most, _was) and text == _text:
		return
	_now = now / most
	_was = was / most
	_text = text
	queue_redraw()


func _draw() -> void:
	var font := get_theme_font(&"font", &"Label")
	var ink := Color("fff2d6")
	var edge := Color(.094, .027, .118, .92)
	for pass_ in 2:
		for q: Array in [[title, HORIZONTAL_ALIGNMENT_LEFT], [_text, HORIZONTAL_ALIGNMENT_RIGHT]]:
			if pass_ == 0:
				draw_string_outline(font, Vector2(0, 22), q[0], q[1], size.x, 23, 6, edge)
			else:
				draw_string(font, Vector2(0, 22), q[0], q[1], size.x, 23, ink)
	var bar := Rect2(0, 30, size.x, 11)
	draw_rect(bar.grow(2), Color(.07, .02, .094, .86))
	draw_rect(Rect2(bar.position, Vector2(bar.size.x * _was, 11)), Color("ffe3a8"))
	draw_rect(Rect2(bar.position, Vector2(bar.size.x * _now, 11)), tone)
	draw_rect(Rect2(bar.position, Vector2(bar.size.x * _now, 5)), tone_top)

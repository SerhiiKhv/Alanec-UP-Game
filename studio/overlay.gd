extends Control
## Точки на тілі персонажа поверх арени.

signal lifted
signal dragged(h: Dictionary, from: Vector2, to: Vector2)
signal zoomed(by: float, at: Vector2)
signal panned(by: Vector2)

var puppet: RefCounted
var battle: Battle
var active := true

var _held := ""
var _over := ""
var _last := Vector2.ZERO
var _pan := false


## Точка сцени -> точка цього вікна.
func seen(p: Vector2) -> Vector2:
	return battle.on_screen(p) * size / Vector2(1300, 600)


func stage(p: Vector2) -> Vector2:
	return battle.stage.transform.affine_inverse() * ((p * Vector2(1300, 600) / size - Vector2(650, 300)) / battle.camera.zoom + battle.camera.position)


func _pick(at: Vector2) -> String:
	var best := ""
	var near := 17.0
	for h: Dictionary in puppet.handles():
		var d := seen(h.at).distance_to(at)
		if d < near:
			near = d
			best = h.id
	return best


func _gui_input(e: InputEvent) -> void:
	if e is InputEventMouseButton:
		match e.button_index:
			MOUSE_BUTTON_LEFT:
				_held = _pick(e.position) if e.pressed and active else ""
				_last = e.position
				if _held:
					lifted.emit()
			MOUSE_BUTTON_RIGHT, MOUSE_BUTTON_MIDDLE:
				_pan = e.pressed
			MOUSE_BUTTON_WHEEL_UP, MOUSE_BUTTON_WHEEL_DOWN:
				if e.pressed:
					zoomed.emit(1.12 if e.button_index == MOUSE_BUTTON_WHEEL_UP else 1 / 1.12, stage(e.position))
	elif e is InputEventMouseMotion:
		if _pan:
			panned.emit(stage(e.position - e.relative) - stage(e.position))
		elif _held:
			for h: Dictionary in puppet.handles():
				if h.id == _held:
					dragged.emit(h, stage(_last), stage(e.position))
			_last = e.position
		else:
			_over = _pick(e.position)
	queue_redraw()


func _draw() -> void:
	if puppet == null or not active:
		return
	var font := get_theme_default_font()
	for h: Dictionary in puppet.handles():
		var p := seen(h.at)
		var on: bool = h.id in [_held, _over]
		var tone := Color("8fe0c0") if h.kind == "move" else Tone.GOLD
		if h.has("pivot"):
			draw_line(seen(h.pivot), p, Color(tone, .75 if on else .4), 2, true)
			draw_circle(seen(h.pivot), 3, Color(tone, .7), true, -1, true)
		draw_circle(p, 11 if on else 8, Color(Tone.NIGHT, .75), true, -1, true)
		draw_circle(p, 8 if on else 5.5, Color.WHITE if on else tone, true, -1, true)
		if on:
			draw_string_outline(font, p + Vector2(16, 6), h.title, HORIZONTAL_ALIGNMENT_LEFT, -1, 18, 7, Tone.NIGHT)
			draw_string(font, p + Vector2(16, 6), h.title, HORIZONTAL_ALIGNMENT_LEFT, -1, 18, Color.WHITE)

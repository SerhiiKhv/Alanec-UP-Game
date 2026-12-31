extends Control
## Рамки табличок і позначки живих деталей поверх картини.

signal picked(kind: String, id: Variant)
signal lifted
signal dragged(by: Vector2)
signal zoomed(by: float, at: Vector2)
signal panned(by: Vector2)

const DOTS := {"smoke": "d8d2ca", "fire": "ff8a3c", "glow": "ffd76a", "sparks": "ff9a3c", "motes": "ffe9a8", "water": "7fd8ff", "fall": "9fe6ff", "fog": "b9b4d8", "rays": "ffe6b0", "petals": "e2a6ff", "portal": "b06bff", "birds": "8f8bb0", "weather": "ffffff"}

var place: Scenery
var view: SubViewport
var kind := ""
var chosen: Variant = null
var active := true

var _hold := false
var _pan := false
var _over := ["", null]


func seen(p: Vector2) -> Vector2:
	return view.canvas_transform * p * size / Vector2(1300, 600)


func design(p: Vector2) -> Vector2:
	return view.canvas_transform.affine_inverse() * (p * Vector2(1300, 600) / size)


func _box(q: Dictionary) -> Rect2:
	var n := q.node as Control
	return Rect2(seen(n.position), seen(n.position + n.size) - seen(n.position))


func dot(q: Dictionary) -> Vector2:
	return seen(place.on_art(q.x, q.y))


func _find(at: Vector2) -> Array:
	var live := Places.live(place.art_name())
	var best := ["", null]
	var near := 15.0
	for i in live.size():
		var d := dot(live[i]).distance_to(at)
		if d < near:
			near = d
			best = ["live", i]
	if best[0]:
		return best
	for q in place.placed:
		if is_instance_valid(q.node) and _box(q).has_point(at):
			best = ["spot", q.id]
	return best


func _gui_input(e: InputEvent) -> void:
	if place == null:
		return
	if e is InputEventMouseButton:
		match e.button_index:
			MOUSE_BUTTON_LEFT:
				_hold = e.pressed and active
				if _hold:
					var hit := _find(e.position)
					picked.emit(hit[0], hit[1])
					if hit[0]:
						lifted.emit()
			MOUSE_BUTTON_RIGHT, MOUSE_BUTTON_MIDDLE:
				_pan = e.pressed
			MOUSE_BUTTON_WHEEL_UP, MOUSE_BUTTON_WHEEL_DOWN:
				if e.pressed:
					zoomed.emit(1.15 if e.button_index == MOUSE_BUTTON_WHEEL_UP else 1 / 1.15, e.position * Vector2(1300, 600) / size)
	elif e is InputEventMouseMotion:
		if _pan:
			panned.emit(e.relative * Vector2(1300, 600) / size)
		elif _hold and kind:
			dragged.emit(design(e.position) - design(e.position - e.relative))
		else:
			_over = _find(e.position)


func _draw() -> void:
	if place == null or not active:
		return
	var font := get_theme_default_font()
	for q in place.placed:
		if is_instance_valid(q.node):
			var on: bool = kind == "spot" and q.id == chosen
			draw_rect(_box(q), Color.WHITE if on else Color(Tone.GOLD, .5), false, 3 if on else 1.5)
	var live := Places.live(place.art_name())
	for i in live.size():
		var p := dot(live[i])
		var on: bool = kind == "live" and i == chosen
		var tone := Color(DOTS[live[i].kind])
		draw_circle(p, 12 if on else 9, Color(Tone.NIGHT, .8), true, -1, true)
		draw_circle(p, 8 if on else 6, tone, true, -1, true)
		draw_arc(p, 12 if on else 9, 0, TAU, 24, Color.WHITE if on else Color(1, 1, 1, .5), 2, true)
		if on or (_over[0] == "live" and _over[1] == i):
			var words: String = LivingArt.KINDS[live[i].kind][0]
			draw_string_outline(font, p + Vector2(17, 6), words, HORIZONTAL_ALIGNMENT_LEFT, -1, 18, 7, Tone.NIGHT)
			draw_string(font, p + Vector2(17, 6), words, HORIZONTAL_ALIGNMENT_LEFT, -1, 18, Color.WHITE)

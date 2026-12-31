extends Control
## Доріжки з ключами. Лінійка вгорі перемотує, ключ тягнеться, подвійний клік додає ключ.

signal sought(t: float)
signal chose(row: String, i: int)
signal lifted
signal moved(row: String, i: int, t: float)
signal added(row: String, t: float)

const HEAD := 190.0
const RULER := 30.0
const TONES := {"skin": Color("ffd98a"), "pose": Color("ffd98a"), "steps": Color("8fe0c0"), "X": Color("8fe0c0"), "adv": Color("8fe0c0")}

var puppet: RefCounted
var time := 0.0
var row := ""
var key := -1

var _hold := ""
## Доріжок у ворога буває десять, тож висота підлаштовується.
var _tall: float:
	get: return minf(31, (size.y - RULER) / maxi(1, puppet.rows().size()))


func _gui_input(e: InputEvent) -> void:
	if e is InputEventMouseButton and e.button_index == MOUSE_BUTTON_LEFT:
		if not e.pressed:
			_hold = ""
		elif e.position.y < RULER:
			_hold = "time"
			sought.emit(_time(e.position.x))
		else:
			var hit := _find(e.position)
			var rows: Array = puppet.rows()
			var r := int((e.position.y - RULER) / _tall)
			if hit[0]:
				chose.emit(hit[0], hit[1])
				_hold = "key"
				lifted.emit()
			elif r < rows.size() and e.position.x > HEAD:
				if e.double_click:
					added.emit(rows[r][0], _time(e.position.x))
				else:
					_hold = "time"
					sought.emit(_time(e.position.x))
	elif e is InputEventMouseMotion and _hold:
		if _hold == "time":
			sought.emit(_time(e.position.x))
		else:
			moved.emit(row, key, _time(e.position.x))


func _time(x: float) -> float:
	return clampf((x - HEAD) / (size.x - HEAD - 24), 0, 1) * puppet.now().len


func x_of(t: float) -> float:
	return HEAD + t / puppet.now().len * (size.x - HEAD - 24)


func spot(name_: String, i: int) -> Vector2:
	var rows: Array = puppet.rows()
	for r in rows.size():
		if rows[r][0] == name_:
			return Vector2(x_of(puppet.time_of(name_, puppet.now()[name_][i])), RULER + _tall * (r + .5))
	return Vector2.ZERO


func _find(at: Vector2) -> Array:
	var best := ["", -1]
	var near := 11.0
	for q: Array in puppet.rows():
		for i in puppet.now()[q[0]].size():
			var p := spot(q[0], i)
			var d := at.distance_to(p)
			if q[0] == "steps":
				var k: Array = puppet.now().steps[i]
				d = absf(at.y - p.y) if at.x > p.x - 4 and at.x < x_of(k[2]) + 4 else 99.0
			if d < near:
				near = d
				best = [q[0], i]
	return best


func _draw() -> void:
	if puppet == null:
		return
	var font := get_theme_default_font()
	var c: Dictionary = puppet.now()
	draw_rect(Rect2(Vector2.ZERO, size), Color("170a24"))
	var step := .1 if c.len < 2.4 else .25
	var t := 0.0
	while t <= c.len + .001:
		var x := x_of(t)
		draw_line(Vector2(x, RULER - 8), Vector2(x, size.y), Color(1, 1, 1, .07))
		draw_string(font, Vector2(x - 20, 17), ("%.2f" % t).trim_suffix("0"), HORIZONTAL_ALIGNMENT_CENTER, 40, 13, Tone.DIM)
		t += step
	if c.hit > 0 and c.hit < c.len:
		var x := x_of(c.hit)
		draw_line(Vector2(x, RULER - 6), Vector2(x, size.y), Color(Tone.DANGER, .8), 2)
		draw_string(font, Vector2(x + 4, RULER - 1), "удар", HORIZONTAL_ALIGNMENT_LEFT, -1, 13, Tone.DANGER)
	var rows: Array = puppet.rows()
	for r in rows.size():
		var y := RULER + _tall * r
		var name_: String = rows[r][0]
		if name_ == row:
			draw_rect(Rect2(0, y, size.x, _tall), Color(1, 1, 1, .05))
		draw_line(Vector2(0, y), Vector2(size.x, y), Color(1, 1, 1, .08))
		draw_string(font, Vector2(12, y + _tall * .5 + 6), rows[r][1], HORIZONTAL_ALIGNMENT_LEFT, HEAD - 16, 16, Tone.GOLD if name_ == row else Tone.IVORY)
		var tone: Color = TONES.get(name_, Color("c79bff"))
		for i in c[name_].size():
			var p := spot(name_, i)
			var on: bool = name_ == row and i == key
			if name_ == "steps":
				var k: Array = c.steps[i]
				var box := Rect2(p.x, y + _tall * (.16 if k[0] == "N" else .52), x_of(k[2]) - p.x, 10)
				draw_rect(box, tone if on else Color(tone, .55))
				if on:
					draw_rect(box, Color.WHITE, false, 2)
				continue
			var s := 9.0 if on else 7.0
			draw_colored_polygon(PackedVector2Array([p - Vector2(s, 0), p - Vector2(0, s), p + Vector2(s, 0), p + Vector2(0, s)]), Color.WHITE if on else tone)
	var now := x_of(time)
	draw_line(Vector2(now, 0), Vector2(now, size.y), Tone.GOLD, 2)
	draw_colored_polygon(PackedVector2Array([Vector2(now - 7, 0), Vector2(now + 7, 0), Vector2(now, 10)]), Tone.GOLD)

class_name Golem
extends Foe
## Голем із одинадцяти жорстких частин.

signal chunk_landed(where: Vector2)

class Chunk:
	var shift := Vector2.ZERO
	var angle := 0.0
	var speed: Vector2
	var spin: float
	var delay: float

const PELVIS := Vector2(320, 280)

const MOVES := {"strike": "golemHit", "cast": "golemHit", "mend": "golemBrace", "brace": "golemBrace", "hurt": "golemHurt", "dodge": "golemDodge"}

var fist: Array[Vector2] = [Vector2.ZERO, Vector2.ZERO]
var bones: Dictionary[String, Transform2D] = {}

var _tab := Spring.new(70, 6)
var _arm_l := Spring.new(120, 9)
var _arm_r := Spring.new(120, 9)
var _last_x := NAN
var _chunks: Dictionary[String, Chunk] = {}


func _init() -> void:
	sheet = Sheet.read("res://battle/art/foes.json")
	size = 0.585
	reach = 330.0
	tone = Color(1, .55, .2)
	tint = Color(1.2, 1.14, 1.16)
	at = home


func clips() -> Dictionary:
	return MOVES


func step(dt: float, hero: Vector2) -> void:
	var h := tick(dt)
	var p := place(reach * size / .585, hero + Vector2(0, 2))
	var b := sin(time * 1.8)
	var q := 0.35 if playing() else 1.0
	var vx := (p.x - _last_x) / h if h > 0 and not is_nan(_last_x) else 0.0
	_last_x = p.x
	var torso := ch("torso")
	if h > 0:
		_tab.step(clampf(vx * 0.035, -26, 26) + 3 * sin(time * 1.5), h)
		_arm_l.step(torso, h)
		_arm_r.step(torso, h)
	var hip := ch("hipY") + q * (4 + 4 * b)
	var rot := {
		"pelvis": 0.0,
		"torso": torso + q * 1.1 * sin(time * 1.8 - 0.5),
		"tab": _tab.x - torso * 0.2,
		"armUL": ch("armUL") + q * 3 * sin(time * 1.8 - 1.1) + (_arm_l.x - torso) * 0.5,
		"armFL": ch("armFL") + q * 4 * sin(time * 1.8 - 1.7),
		"armUR": ch("armUR") - q * 3 * sin(time * 1.8 - 1.1) + (_arm_r.x - torso) * 0.5,
		"armFR": ch("armFR") - q * 4 * sin(time * 1.8 - 1.7),
	}
	var root := Calc.vec(FoeClips.RIG.golem.root)
	var base := Transform2D(0, Vector2.ONE * size, 0, p - root * size)
	for n: String in FoeClips.RIG.golem.bones:
		var e: Array = FoeClips.RIG.golem.bones[n]
		var dy := hip if n == "pelvis" else q * 2.5 * b if n == "torso" else 0.0
		var parent := base if e[0] == null else bones[e[0]]
		bones[n] = parent * Calc.turn(Vector2(e[1], e[2]), rot[n], Vector2(0, dy))
	var fl := ch("footLy")
	var fr := ch("footRy")
	bones["shinL"] = base * Calc.turn(Vector2(190, 370), fl * 0.25, Vector2(-6 if fl else 0, fl + hip * 0.22))
	bones["shinR"] = base * Calc.turn(Vector2(420, 380), -fr * 0.25, Vector2(-6 if fr else 0, fr + hip * 0.22))
	bones["thighL"] = base * Transform2D(0, Vector2(0, hip * 0.66 + fl * 0.5))
	bones["thighR"] = base * Transform2D(0, Vector2(0, hip * 0.66 + fr * 0.5))
	at = p
	ground = p.y
	glow = ch("glow") + 0.13 + 0.1 * sin(time * 2.2) + burn * 1.1
	fist = [bones.armFL * Vector2(75, 440), bones.armFL * Vector2(80, 330)]
	if not alive():
		_crumble(dt)


func center() -> Vector2:
	return bones.torso * Vector2(320, 175)


func _middle(n: String) -> Vector2:
	return bones[n] * (sheet.parts[n].org + sheet.parts[n].size / 2)


func die() -> void:
	dead = 0.0
	_chunks.clear()
	var i := 0
	for n: String in FoeClips.RIG.golem.order:
		var c := Chunk.new()
		c.speed = Vector2((randf() - 0.3) * 330, -120 - randf() * 300)
		c.spin = (randf() - 0.5) * 260
		c.delay = i * 0.012
		_chunks[n] = c
		i += 1


## Кожна частина падає окремо й гасне.
func _crumble(h: float) -> void:
	dead += h
	for n in _chunks:
		var c := _chunks[n]
		var s := sheet.parts[n].size
		var m := _middle(n)
		var floor_y := at.y - minf(s.x, s.y) * 0.22
		if dead > c.delay:
			c.speed.y += 1500 * h
			c.shift += c.speed * h
			c.angle += c.spin * h
			if m.y + c.shift.y > floor_y:
				c.shift.y = floor_y - m.y
				if c.speed.y > 200:
					chunk_landed.emit(Vector2(m.x + c.shift.x, at.y))
				c.speed = Vector2(c.speed.x * 0.5, c.speed.y * -0.18)
				c.spin *= 0.35


func build(out: FigureMesh) -> void:
	if gone():
		return
	var a := 1 - smoothstep(1.0, GONE, dead)
	for n: String in FoeClips.RIG.golem.order:
		var m := bones[n]
		if _chunks.has(n):
			m = Calc.turn(_middle(n), _chunks[n].angle, _chunks[n].shift) * m
		out.part(sheet, n, m, 1.0, a)


func glow_now() -> float:
	return maxf(-0.7, 1 - dead * 1.6) if dead >= 0 else glow - frost * 0.75

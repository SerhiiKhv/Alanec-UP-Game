class_name Shade
extends Foe
## Тінь: гнучка сітка тканини й жорстке лезо.

const CHEST := Vector2(185, 130)
const NECK := Vector2(190, 108)
const SHOULDER := Vector2(166, 138)
const ELBOW := Vector2(126, 194)
const ROOT := Vector2(215, 585)
const MOVES := {"strike": "shadeHit", "cast": "shadeHit", "mend": "shadeHit", "brace": "shadeHurt", "hurt": "shadeHurt", "dodge": "shadeDodge"}

var blade: Array[Vector2] = [Vector2.ZERO, Vector2.ZERO]
var alpha := 1.0

var _fx := Spring.new(38, 6)
var _fy := Spring.new(38, 6)
var _last := Vector2.INF
var _base: Transform2D
var _arm: Transform2D
var _head: Transform2D
var _blade_xf: Transform2D


func _init() -> void:
	sheet = Sheet.read("res://battle/art/foes.json")
	size = 0.565
	tone = Color(.35, .9, 1)
	tint = Color(1.18, 1.14, 1.26)
	at = home


func clips() -> Dictionary:
	return MOVES


func step(dt: float, hero: Vector2) -> void:
	var h := tick(dt)
	var p := place(reach, hero + Vector2(0, -6))
	var body := Vector2(p.x, p.y - 16 - 9 * sin(time * 2.1) - ch("lift"))
	if h > 0 and _last != Vector2.INF:
		var v := (body - _last) / h
		_fx.step(clampf(-v.x * 0.11, -150, 150), h)
		_fy.step(clampf(-v.y * 0.12, -60, 60), h)
	_last = body
	_base = Transform2D(0, Vector2.ONE * size, 0, body - ROOT * size) * Calc.turn(Vector2(200, 260), ch("rot") + 1.6 * sin(time * 1.3))
	var upper := ch("armU") + 3 * sin(time * 2.1 - 0.6)
	_arm = Calc.turn(SHOULDER, upper)
	_head = Calc.turn(NECK, ch("head") + 2.2 * sin(time * 1.6))
	_blade_xf = _base * Transform2D(0, _arm * ELBOW - ELBOW) * Calc.turn(ELBOW, upper + ch("armF") + 4 * sin(time * 2.1 - 1.2))
	at = p
	ground = p.y
	alpha = ch("fade", 1)
	glow = ch("glow") + 0.35 + 0.2 * sin(time * 3)
	blade = [_blade_xf * Vector2(45, 408), _blade_xf * Vector2(72, 285)]
	if not alive():
		dead += dt


## Точка малюнка -> точка сцени: голова й рука повертаються, поли одягу хвилюються.
func warp(p: Vector2) -> Vector2:
	var d := Vector2(p.x - CHEST.x, (p.y - CHEST.y) * 0.9).length()
	var w := smoothstep(75.0, 430.0, d) * smoothstep(118.0, 215.0, p.x + (p.y - 130) * 0.55)
	var out := p
	var ha := (1 - smoothstep(92.0, 128.0, p.y)) * (1 - smoothstep(215.0, 262.0, p.x))
	if ha > 0:
		out += (_head * p - p) * ha
	var sa := (1 - smoothstep(138.0, 172.0, p.x)) * smoothstep(118.0, 150.0, p.y) * (1 - smoothstep(215.0, 285.0, p.y))
	if sa > 0:
		out += (_arm * p - p) * sa
	if w > 0:
		out.x += w * (30 * sin(time * 2.3 - d * 0.017) + 12 * sin(time * 3.7 - d * 0.031 + p.y * 0.01) + _fx.x * 1.35)
		out.y += w * (23 * cos(time * 2 - d * 0.015 + 1) + 8 * sin(time * 4.1 - d * 0.03) + _fy.x)
	return _base * out


func center() -> Vector2:
	return warp(Vector2(190, 175))


func dissolve() -> float:
	if dead < 0:
		return 0.0
	return Calc.clamp01(dead / 0.9) * 1.02


func build(out: FigureMesh) -> void:
	if dissolve() >= 1.02:
		return
	# Під час ривка за тінню лишаються три відбитки.
	if attacking and t > 0.5 and t < 0.88:
		for j in [3, 2, 1]:
			var shift := Vector2(j * 46, -j * 4)
			out.grid(sheet, "shade", 10, 11, Vector2.RIGHT, func(p: Vector2) -> Vector2: return warp(p) + shift, 0.22 / j)
	var a := maxf(alpha, maxf(minf(0.92, frost * 1.1), 0.9 if zap > 0 else 0.0))
	out.grid(sheet, "shade", 18, 20, Vector2.RIGHT, warp, a)
	out.part(sheet, "blade", _blade_xf, 1.0, a)


func apply_look() -> void:
	super()
	look(&"dissolve", dissolve())
	look(&"glow_color", Color(.25, .9, 1))

class_name Posed
extends Foe
## Ворог із шести намальованих поз. Поза змінюється з пружним присіданням, тканина й волосся
## постійно хвилюються, тіло нахиляється за рухом.

const CELL := 356.0
const ROLES := {
	"ASSASSIN": ["assassin", 330.0, Color(.35, .95, .85)], "BERSERK": ["berserk", 342.0, Color(1, .5, .16)], "BOSS": ["boss", 430.0, Color(1, .3, .6)],
	"EMBER": ["ember", 372.0, Color(1, .46, .12)], "FROST": ["frost", 330.0, Color(.45, .88, 1)], "HEALER": ["healer", 328.0, Color(.45, 1, .6)], "MAGE": ["mage", 336.0, Color(.78, .5, 1)]}
## Пози в клітинках намальовані з різним наближенням.
const ZOOM := [1.0, .96, 1.0, 1.12, .98, 1.0]
const SWAP := .075

static var _feet := {}

var _spots := []
var _now := 0
var _was := 0
var _age := 1.0
var _pop := Spring.new(210, 13)
var _lean := Spring.new(60, 7)
var _cloth := Spring.new(34, 5)
var _last := Vector2.INF
var _flip := randf() * 6


func _init(kind: String) -> void:
	if _feet.is_empty():
		_feet = JSON.parse_string(FileAccess.get_file_as_string("res://battle/art/actors.json"))
	role = kind
	var r: Array = ROLES[kind]
	tone = r[2]
	_spots = _feet[r[0]]
	paint = Ui.tex("actor_" + r[0])
	sheet = Sheet.new()
	sheet.size = Vector2(CELL * 3, CELL * 2)
	for i in 6:
		var p := Sheet.Part.new()
		p.region = Rect2(i % 3 * CELL, i / 3 * CELL, CELL, CELL)
		p.size = Vector2(CELL, CELL)
		sheet.parts[str(i)] = p
	size = r[1] / _spots[0][2]
	reach = 215.0 if kind == "BOSS" else 188.0 if kind == "EMBER" else 170.0
	tint = Color(.98, .96, 1) if kind == "FROST" else Color(1.14, 1.1, 1.14)


func surface() -> Texture2D:
	return load("res://battle/art/%s_n.webp" % ROLES[role][0])


func _pose() -> int:
	if not alive():
		return 4
	if not playing():
		return 1 if charging or stunned else 0
	var out := 0
	for k: Array in FoeClips.DATA[clip].get("pose", [[0.0, 0]]):
		if t >= k[0]:
			out = k[1]
	return out


func step(dt: float, hero: Vector2) -> void:
	var h := tick(dt)
	var next := _pose()
	if next != _now:
		_was = _now
		_now = next
		_age = 0
		_pop.v += 5.2 if next == 3 else -3.4
	_age += h
	var p := place(reach, hero + Vector2(0, -2))
	if h > 0 and _last != Vector2.INF:
		var v := (p - _last) / h
		_lean.step(clampf(-v.x * .03, -34, 34), h)
		_cloth.step(clampf(-v.x * .05, -70, 70), h)
		_pop.step(0, h)
	_last = p
	at = p
	ground = p.y
	glow = ch("glow") * .9 + (.55 + .35 * sin(time * 9) if charging else .1 + .07 * sin(time * 2.4)) + burn
	if not alive():
		dead += dt


## Точка клітинки -> точка сцени.
func _warp(p: Vector2, i: int, shove: float) -> Vector2:
	var s: Array = _spots[i]
	var k: float = size * ZOOM[i]
	var d := p - Vector2(s[0], s[1])
	var up := maxf(0, -d.y / s[2])
	var calm := .4 if playing() else 1.0
	var breath := sin(time * 1.75 + _flip)
	var bend := up * up
	# Дихання, перенесення ваги, нахил за рухом.
	d.x += (3.2 * sin(time * .9 + _flip) * calm + _lean.x) * bend + shove * up
	d.y -= 3.4 * breath * calm * up
	# Плащ, волосся й поли відлітають убік, протилежний погляду.
	var side := smoothstep(18.0, 150.0, p.x - s[0]) * smoothstep(-.02, .22, up)
	if side > 0:
		d.x += side * (8 * sin(time * 2.5 - p.x * .034 + up * 3) + 3.5 * sin(time * 4.3 - p.y * .04) + _cloth.x * .8)
		d.y += side * (7 * cos(time * 2.1 - p.x * .03) + absf(_cloth.x) * -.12)
	var hem := (1 - smoothstep(.12, .42, up)) * smoothstep(0.02, .1, up)
	d.x += hem * 3.4 * sin(time * 2.2 + p.x * .05)
	var squash := 1 + clampf(_pop.x, -.16, .16)
	d *= Vector2(k / squash, k * squash)
	if not alive():
		d = _fallen(d)
	return at + d


## Падає навзнак, підошви лишаються на місці.
func _fallen(d: Vector2) -> Vector2:
	var u := Calc.clamp01(dead / .55)
	return d.rotated(deg_to_rad(80 * u * u)) * Vector2(1, 1 - .15 * u) + Vector2(20 * u, 0)


func center() -> Vector2:
	var s: Array = _spots[_now]
	return at + Vector2(-6, -s[2] * size * ZOOM[_now] * .58)


## Кінець і середина зброї під час випаду: дуга над головою вниз і вперед.
func edge(u: float) -> Array:
	var s := size * CELL
	var a := lerpf(-.35, -PI + .12, Calc.ease_out(clampf(u, 0, 1)))
	var c := at + Vector2(-10, -s * .52)
	var way := Vector2(cos(a), sin(a))
	return [c + way * s * .66, c + way * s * .36]


func dissolve() -> float:
	return 0.0 if alive() else smoothstep(.55, GONE - .2, dead) * 1.02


func build(out: FigureMesh) -> void:
	if gone():
		return
	var mix := Calc.clamp01(_age / SWAP)
	if attacking and t > .56 and t < .84:
		for j in [3, 2, 1]:
			var shift := Vector2(j * 40, -j * 2)
			out.grid(sheet, str(_now), 8, 8, Vector2.RIGHT, func(p: Vector2) -> Vector2: return _warp(p, _now, 0) + shift, .2 / j)
	if mix < 1:
		out.grid(sheet, str(_was), 12, 12, Vector2.RIGHT, func(p: Vector2) -> Vector2: return _warp(p, _was, -26 * mix), minf(1, (1 - mix) / .4))
	out.grid(sheet, str(_now), 14, 14, Vector2.RIGHT, func(p: Vector2) -> Vector2: return _warp(p, _now, 26 * (1 - mix)), minf(1, mix * 1.6))


func apply_look() -> void:
	super()
	look(&"dissolve", dissolve())
	look(&"glow_color", tone)


func tall() -> float:
	return _spots[0][2] * size

@tool
class_name StandingHero
extends MeshInstance2D
## Герой на терасі та в профілі. Висота постаті задається масштабом вузла, ступні стоять у точці вузла.

const COLS := 24
const ROWS := 32

@export var key := "PLAIN":
	set(v):
		key = v
		if is_node_ready():
			_dress()
## Відблиски металу, сяйво зброї.
var sparkle := true

var _look: Look
var _t := 0.0
var _aspect := .667
var _neck := Vector2.ZERO
var _cloak := Vector2(.28, .69)
var _angle := PackedFloat32Array()
var _speed := PackedFloat32Array()
var _breath := 0.0
var _lean := 0.0
var _tilt := 0.0
var _marks := Node2D.new()
var _light := 1.0


func _ready() -> void:
	_angle.resize(8)
	_speed.resize(8)
	material = ShaderMaterial.new()
	material.shader = preload("res://shaders/standing.gdshader")
	texture_filter = TEXTURE_FILTER_LINEAR_WITH_MIPMAPS
	_marks.draw.connect(_draw_marks)
	add_child(_marks)
	_dress()


func _dress() -> void:
	_look = Look.named(key)
	texture = Ui.tex(_look.figure)
	_aspect = float(texture.get_width()) / texture.get_height()
	_neck = Vector2((_look.eye.x - .5) * _aspect - .034, _look.eye.y + .063)
	_cloak = Vector2(.39, .635) if key == "PLAIN" else Vector2(.28, .69)
	var points := PackedVector2Array()
	var uv := PackedVector2Array()
	var index := PackedInt32Array()
	for r in ROWS + 1:
		for c in COLS + 1:
			var q := Vector2(float(c) / COLS, float(r) / ROWS)
			uv.append(q)
			points.append(Vector2((q.x - .5) * _aspect, q.y))
			if r < ROWS and c < COLS:
				var k := r * (COLS + 1) + c
				index.append_array([k, k + 1, k + COLS + 1, k + 1, k + COLS + 2, k + COLS + 1])
	var a := []
	a.resize(Mesh.ARRAY_MAX)
	a[Mesh.ARRAY_VERTEX] = points
	a[Mesh.ARRAY_TEX_UV] = uv
	a[Mesh.ARRAY_INDEX] = index
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a)
	mesh = m
	material.set_shader_parameter(&"neck", _neck)
	material.set_shader_parameter(&"cloak", _cloak)


## Погляд униз до столу, потім угору до замку.
static func gaze(t: float) -> float:
	var p := fmod(t, 14.0)
	return smoothstep(2.0, 2.62, p) - smoothstep(4.4, 5.26, p) - .6 * (smoothstep(8.0, 8.55, p) - smoothstep(11.0, 11.95, p))


func light(air: Climate) -> void:
	_light = air.light
	var base := Color(.66, .61, .74).lerp(Color.WHITE, air.light).lerp(Tone.GOLD, air.gold * .6)
	var glow := Color(.030, .018, .050).lerp(Color.BLACK, air.light)
	material.set_shader_parameter(&"tint", Vector3(base.r, base.g, base.b))
	material.set_shader_parameter(&"fill", Vector3(glow.r, glow.g, glow.b))


func rim(color: Color, power: float) -> void:
	material.set_shader_parameter(&"rim", Vector4(color.r * power, color.g * power, color.b * power, 5.0 if texture.get_width() > 900 else 3.0))


func advance(dt: float, wind: float) -> void:
	_t += dt
	var left := minf(dt, .08)
	while left > 0:
		var d := minf(left, 1.0 / 120)
		for i in range(1, 8):
			var goal := .78 * _angle[i - 1] + wind * (.019 + .003 * i)
			_speed[i] += ((goal - _angle[i]) * 85 - 11 * _speed[i]) * d
			_angle[i] = clampf(_angle[i] + _speed[i] * d, -.2, .24)
		left -= d
	_breath = .5 - .5 * cos(_t * 1.53 + .12 * sin(_t * .87))
	_lean = .006 * sin(_t * .72) + .002 * sin(_t * 1.17)
	_tilt = gaze(_t) * .055
	material.set_shader_parameter(&"breath", _breath)
	material.set_shader_parameter(&"lean", _lean)
	material.set_shader_parameter(&"hair", sin(_t * 3.7) * wind * .002)
	material.set_shader_parameter(&"tilt", _tilt)
	material.set_shader_parameter(&"fold", _angle)
	_marks.queue_redraw()


## Те саме, що рахує шейдер, для однієї точки малюнка вище пояса.
func _where(uv: Vector2) -> Vector2:
	var x := (uv.x - .5) * _aspect
	var y := uv.y
	var body := (1 - smoothstep(.22, .47, y)) * (1 - smoothstep(_cloak.y, _cloak.y + .11, uv.x))
	var turn := _tilt * (1 - smoothstep(_neck.y - .03, _neck.y + .025, y)) * (1 - smoothstep(.061, .091, absf(x - _neck.x)))
	return Vector2(x + (y - .39) * _lean * body - (y - _neck.y) * turn, y - (.0045 * _breath + x * _lean) * body + (x - _neck.x) * turn)


func _draw_marks() -> void:
	# Мітки малюються в точках сцени, інакше згладжування країв виросло б разом із масштабом постаті.
	var h := scale.y
	_marks.scale = Vector2.ONE / h
	var eye := _where(_look.eye) * h
	var iris := eye + Vector2(-.0016, .0011) * gaze(_t + .18) * h
	var blink := maxf(0, 1 - absf(fmod(_t, 5.7) - 2.04) / .105)
	var r := .0025 * h
	_marks.draw_circle(iris, r, Color(.086, .063, .133, .74), true, -1, true)
	_marks.draw_circle(iris - Vector2(r, r) * .4, r * .42, Color(1, 1, 1, (1 - blink) * (.43 + .4 * _light)), true, -1, true)
	if blink > 0:
		_marks.draw_line(eye - Vector2(2.6 * r, 0), eye + Vector2(1.7 * r, 0), Color(Tone.BRONZE, blink), 2.7 * r)
		_marks.draw_line(eye + Vector2(-2.6 * r, r), eye + Vector2(1.7 * r, r), Color(.086, .063, .133, blink), r)
	if not sparkle:
		return
	var shine := Tone.FROST.lerp(Tone.GOLD, _light)
	var phase := (fmod(_t, 7.6) - 1.65) / .58
	if absf(phase) < 1:
		var power := pow(1 - phase * phase, 3) * (.67 + .33 * _light)
		_star((_where(_look.metal) + Vector2(.006, -.003) * phase) * h, .032 * h * power, shine, power)
	var swing := 1 - absf(fmod(_t, 5.8) - 2.8) / .52
	if swing > 0:
		var at := _where(Vector2(.652, .465)) if key == "PLAIN" else Vector2(_look.weapon.x, _look.weapon.y)
		_star(at * h, .034 * h * swing, Color("fff5d4"), swing)


func _star(at: Vector2, r: float, color: Color, power: float) -> void:
	if r < 1:
		return
	for k: Array in [[1.0, -.36], [.62, 1.21]]:
		var d: Vector2 = Vector2.from_angle(k[1]) * r * k[0]
		var side := d.orthogonal() * .07
		_marks.draw_colored_polygon(PackedVector2Array([at - d, at + side, at + d, at - side]), Color(color, .9 * power))
	_marks.draw_circle(at, r * .16, Color(1, 1, 1, power), true, -1, true)


## Сітку, матеріал і малюнок герой збирає сам за полем key: у файл сцени вони не записуються.
func _validate_property(property: Dictionary) -> void:
	if property.name in ["mesh", "material", "texture"]:
		property.usage &= ~PROPERTY_USAGE_STORAGE

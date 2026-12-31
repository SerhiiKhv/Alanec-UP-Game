class_name Valley
extends Node2D
## Краєвид тераси в точках картини 1774 × 887: світло за годиною, вогні міста, дим, птахи, ліхтар.

const SIZE := Vector2(1774, 887)
const WINDOWS := [Vector2(1494, 174), Vector2(1552, 186), Vector2(1521, 142), Vector2(1418, 215), Vector2(1595, 226), Vector2(1452, 203),
	Vector2(1391, 351), Vector2(1558, 329), Vector2(1193, 375), Vector2(1220, 377), Vector2(1309, 425), Vector2(1406, 435),
	Vector2(1503, 348), Vector2(1616, 373), Vector2(1068, 358), Vector2(991, 356)]
const CHIMNEYS := [Vector3(1268, 364, 0), Vector3(930, 397, 2.3), Vector3(1516, 323, 1.2)]
const LAMP := Vector2(1511, 633)

@onready var _view: Sprite2D = %View
@onready var _far: FxGroup = %Far
@onready var _near: FxGroup = %Near
@onready var _birds: Node2D = %Birds
@onready var hero: StandingHero = %Hero

var air := Climate.now()
var _t := 40.0


func _ready() -> void:
	_birds.draw.connect(_draw_birds)
	var sky := Wonders.new()
	sky.valley = self
	_birds.add_sibling(sky)
	var flags := Heraldry.new()
	flags.valley = self
	_far.add_sibling(flags)
	relight(air)


func relight(c: Climate) -> void:
	air = c
	hero.light(c)
	for k: String in ["light", "gold", "violet"]:
		_view.material.set_shader_parameter(k, c.get(k))


func _process(dt: float) -> void:
	step(minf(dt, .08))


func step(dt: float) -> void:
	_t += dt
	var wind := air.breeze(_t)
	hero.advance(dt, wind)
	_view.material.set_shader_parameter(&"clock", fmod(_t, 1000.0))
	_view.material.set_shader_parameter(&"gust", wind)
	var dark := 1 - air.light
	_far.begin()
	if dark > .02:
		_town(dark)
	if air.weight(Climate.Weather.THUNDER) < .5:
		for c: Vector3 in CHIMNEYS:
			_smoke(_t + c.z, Vector2(c.x, c.y), wind)
	_river(dark)
	_far.finish()
	_near.begin()
	_shadow()
	_lamp(dark)
	_near.finish()
	_birds.queue_redraw()


func _glow(g: FxGroup, at: Vector2, r: float, c: Color, power: float, tall := 1.0) -> void:
	g.light("dot").quad(at, Vector2(r, r * tall), 0, Color(c.r * power, c.g * power, c.b * power, 0))


func _town(dark: float) -> void:
	_glow(_far, Vector2(1215, 119), 92, Tone.FROST, dark * (.16 + .05 * sin(_t * .87)))
	for i in WINDOWS.size():
		var f := dark * pow(.5 + .5 * sin(i * 11.0 + _t * (.61 + i * .047)), 3)
		_glow(_far, WINDOWS[i], 13, Tone.GOLD, .6 * f, 1.23)
		_glow(_far, WINDOWS[i], 4, Tone.GOLD, .9 * f, 1.5)


func _smoke(t: float, at: Vector2, wind: float) -> void:
	var tone := Color("35405f").lerp(Color("d8d2ca"), air.light)
	for i in 9:
		var p := fmod(t * .16 + i / 9.0, 1.0)
		var x := -p * (17 + wind * 19) + sin(7 * p + t) * p * 6
		var a := .42 * (1 - p) * smoothstep(0, .2, p)
		_far.dark("smoke").quad(at + Vector2(x, -59 * p), Vector2(1, 1.25) * (5 + 15 * p), i * 2.1 + t * .2, Color(tone.r * a, tone.g * a, tone.b * a, a))


func _river(dark: float) -> void:
	var c := Color.WHITE.lerp(Tone.GOLD, dark)
	for i in 38:
		var p := fmod(i * .618 + _t * .29, 1.0)
		var at := Vector2(1038 + i * 29 % 42, 392 + i * 19 % 22) if i < 18 else Vector2(1145 + i * 31 % 88, 461 + i * 17 % 22)
		var power := sin(PI * p)
		_far.light("dot").quad(at + Vector2(p * 4, p * 3), Vector2(1.6 + power * 5, 1.5), 0, Color(c.r, c.g, c.b, 0) * (.75 * power))


func _shadow() -> void:
	var h := hero.scale.y
	var foot := hero.position + Vector2(0, h)
	_near.dark("shadow").quad(foot + Vector2(air.shadow * h, -.012 * h), Vector2(.33, .042) * h, 0, Color(.03, .02, .05, .66))
	_near.dark("shadow").quad(foot - Vector2(0, .012 * h), Vector2(.2, .022) * h, 0, Color(.03, .015, .05, .85))


func _lamp(dark: float) -> void:
	var f := .79 + .1 * sin(5.3 * _t) + .065 * sin(9.7 * _t) + .04 * sin(17 * _t)
	var fire := LAMP + Vector2(2 * sin(6 * _t), -6 * f)
	hero.rim(Color(1, .62, .28).lerp(Color(1, .9, .7), air.light), .30 * f * dark + .10 * air.light)
	_glow(_near, fire, 40 + 48 * dark, Tone.TIERS[3], (.36 + .2 * dark) * f)
	_glow(_near, fire, 15, Tone.IVORY, f, 1.72)
	if dark < .02:
		return
	_glow(_near, Vector2(1502, 703), 160, Tone.TIERS[3], .34 * f * dark, .36)
	_glow(_near, Vector2(169, 510), 150, Tone.TIERS[3], .2 * f * dark, .67)
	for i in 13:
		var p := fmod(i * .618 + _t * .147, 1.0)
		var at := Vector2((1515 if i % 2 == 0 else 204) + 46 * sin(i * 54.0 + _t * .7), (604 if i % 2 == 0 else 491) - 145 * p)
		var power := dark * sin(p * PI)
		_glow(_near, at, 10, Tone.GOLD, .6 * power)
		_glow(_near, at, 3, Color.WHITE, power)


func _draw_birds() -> void:
	var pass_ := fmod(_t, 31.0)
	if air.light < .5 or air.weight(Climate.Weather.CLEAR) + air.weight(Climate.Weather.CLOUDS) < .5 or pass_ > 17:
		return
	for i in 6:
		var way := (pass_ - i * .42) / 14
		if way < 0 or way > 1:
			continue
		var at := Vector2(747 + 614 * way, 114 - 46 * sin(way * PI) + (1 if i % 2 == 0 else -1) * i * 6 + sin(_t * 1.6 + i) * 6)
		var phase := _t * 12 + i * 2.4
		var flap := clampf(.55 + .6 * sin(_t * 1.84 + i), 0, 1)
		var a := sin(phase) * flap
		var tip := sin(phase - .83) * flap
		var span := (16 - i * 1.1) * (1 - way * .32)
		var ink := Color(Color("28243d"), .78 * minf(1, minf(way, 1 - way) * 7))
		_birds.draw_set_transform(at, deg_to_rad(-13 + 26 * way), Vector2.ONE * span)
		_birds.draw_circle(Vector2(.05, 0), .16, ink)
		for side: int in [-1, 1]:
			var end := Vector2(side, -.2 - tip * .67)
			var points := PackedVector2Array()
			var index := PackedInt32Array()
			for k in 7:
				var u := k / 6.0
				points.append(Vector2(.13, 0).bezier_interpolate(Vector2(.4 * side, -.29 - a * .29), Vector2(.69 * side, -.35 - a * .29), end, u))
				points.append(Vector2(-.15, .05).bezier_interpolate(Vector2(.32 * side, -.16 - a * .25), Vector2(.7 * side, -.24 - a * .25), end, u))
				if k > 0:
					index.append_array([k * 2 - 2, k * 2 - 1, k * 2, k * 2 - 1, k * 2 + 1, k * 2])
			RenderingServer.canvas_item_add_triangle_array(_birds.get_canvas_item(), index, points, PackedColorArray([ink]))
	_birds.draw_set_transform(Vector2.ZERO)

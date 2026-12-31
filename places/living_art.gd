class_name LivingArt
extends Node2D
## Живі деталі картини: дим, вогонь, вода, туман, птахи. Координати 0..1 від картини, тож працює на будь-якому екрані.

## вид: [назва, колір]
const KINDS := {
	"smoke": ["Дим", "d8d2ca"], "fire": ["Вогонь", "ff9a3c"], "glow": ["Світло", "ffc46b"], "sparks": ["Іскри", "ff9a3c"], "motes": ["Світляки", "ffe9a8"],
	"water": ["Блиск води", "bff4ff"], "fall": ["Водоспад", "d6f6ff"], "fog": ["Туман", "c9c4e6"], "rays": ["Промені", "ffe6b0"], "petals": ["Пелюстки", "e2a6ff"],
	"portal": ["Портал", "b06bff"], "birds": ["Птахи", "28243d"], "weather": ["Погода гри", "ffffff"]}

var art := ""
## Приглушення разом із картиною.
var dimmed := 1.0

var _fx := FxGroup.new()
var _sky := Node2D.new()
var _t := randf() * 40
var _size := Vector2(1254, 623)


func _init() -> void:
	add_child(_fx)
	add_child(_sky)
	_sky.draw.connect(_draw_birds)


## Картина та її місце: верхній лівий кут і масштаб.
func fit(name_: String, art_size: Vector2, at: Vector2, k: float) -> void:
	art = name_
	_size = art_size
	position = at
	scale = Vector2(k, k)


func step(dt: float) -> void:
	_t += dt
	_fx.begin()
	var u := _size.y * .01
	var i := 0
	for q: Dictionary in Places.live(art):
		i += 1
		var w: float = q.get("power", 1.0) * _hour(q.get("when", "")) * dimmed
		if w > .01 and q.kind != "birds":
			call("_" + String(q.kind), Vector2(q.x, q.y) * _size, u * float(q.get("size", 1.0)), Color(q.get("tone", KINDS[q.kind][1])), w, i * 3.7)
	_fx.finish()
	_sky.queue_redraw()


static func _hour(when: String) -> float:
	return Game.air.light if when == "day" else 1 - Game.air.light if when == "night" else 1.0


func _light(name_: String, at: Vector2, half: Vector2, c: Color, power: float, turn := 0.0) -> void:
	_fx.light(name_).quad(at, half, turn, Color(c.r * power, c.g * power, c.b * power, 0))


func _haze(at: Vector2, half: Vector2, c: Color, a: float, turn := 0.0) -> void:
	_fx.dark("smoke").quad(at, half, turn, Color(c.r * a, c.g * a, c.b * a, a))


func _smoke(at: Vector2, u: float, c: Color, w: float, s: float) -> void:
	var wind := Game.air.breeze(_t)
	for i in 9:
		var p := fmod((_t + s) * .13 + i / 9.0, 1.0)
		_haze(at + Vector2(-p * (3 + wind * 5) + sin(7 * p + _t + s) * p, -13 * p) * u, Vector2(1, 1.2) * (1.4 + 4.4 * p) * u, c, .55 * w * (1 - p) * smoothstep(0, .2, p), i * 2.1 + _t * .2)


func _fire(at: Vector2, u: float, c: Color, w: float, s: float) -> void:
	var ramp := "ice" if c.b > .75 and c.r < .6 else "arcane" if c.b > .75 else "venom" if c.g > c.r else "torch"
	_fx.flame(ramp, 2, at - Vector2(0, 2.6 * u), Vector2(4.4, 4.8) * u, 0, 0, s, .72 * minf(1, w))
	_light("dot", at - Vector2(0, 2 * u), Vector2.ONE * 13 * u, c, .26 * w * _flicker(s))


func _flicker(s: float) -> float:
	return .82 + .1 * sin(5.3 * _t + s) + .065 * sin(9.7 * _t + s * 2) + .04 * sin(17 * _t + s)


func _glow(at: Vector2, u: float, c: Color, w: float, s: float) -> void:
	_light("dot", at, Vector2.ONE * 9 * u, c, .34 * w * _flicker(s))
	_light("dot", at, Vector2.ONE * 3 * u, c.lerp(Color.WHITE, .4), .4 * w * _flicker(s + 1))


func _sparks(at: Vector2, u: float, c: Color, w: float, s: float) -> void:
	for i in 16:
		var p := fmod(i * .618 + (_t + s) * (.1 + .05 * (i % 3)), 1.0)
		var x := sin(i * 54.0) * 5 + sin(_t * 1.3 + i) * 2.4 * p
		_light("dot", at + Vector2(x, -22 * p) * u, Vector2.ONE * (.75 - .4 * p) * u, c, w * sin(p * PI))


func _motes(at: Vector2, u: float, c: Color, w: float, s: float) -> void:
	for i in 12:
		var a := i * 2.4 + s
		var p := at + Vector2(sin(_t * .21 + a) * 15 + sin(_t * .53 + a * 3) * 4, cos(_t * .17 + a * 1.7) * 8 + sin(_t * .41 + a) * 3) * u
		var pulse := pow(.5 + .5 * sin(_t * (.9 + i % 4 * .23) + a), 2)
		_light("dot", p, Vector2.ONE * 2.2 * u, c, .5 * w * pulse)
		_light("dot", p, Vector2.ONE * .55 * u, Color.WHITE, w * pulse)


func _water(at: Vector2, u: float, c: Color, w: float, s: float) -> void:
	for i in 22:
		var p := fmod(i * .618 + (_t + s) * .27, 1.0)
		var o := Vector2(sin(i * 12.9) * 10, sin(i * 78.2) * 2.4)
		_light("dot", at + (o + Vector2(p * .7, p * .3)) * u, Vector2(.35 + 1.3 * sin(PI * p), .27) * u, c, w * sin(PI * p))


func _fall(at: Vector2, u: float, c: Color, w: float, s: float) -> void:
	for i in 26:
		var p := fmod(i * .618 + (_t + s) * (.5 + .1 * (i % 3)), 1.0)
		_light("dot", at + Vector2(sin(i * 31.7) * 2.6, 11 * p * p + p * 3) * u, Vector2(.34, 2.3) * u, c, .5 * w * sin(PI * p))
	for i in 4:
		var p := fmod(i * .25 + (_t + s) * .16, 1.0)
		_haze(at + Vector2((i - 1.5) * 1.4 + sin(_t + i) * .5, 14 - 2.4 * p) * u, Vector2(3.2, 1.6) * (.6 + p) * u, c, .42 * w * sin(PI * p))


func _fog(at: Vector2, u: float, c: Color, w: float, s: float) -> void:
	for i in 6:
		var p := fmod(i / 6.0 + (_t + s) * .011, 1.0)
		_haze(at + Vector2((p - .5) * 96, sin(i * 2.3) * 4 + sin(_t * .2 + i) * 1.2) * u, Vector2(25, 7.5 + 2 * sin(i * 5.0)) * u, c, .34 * w * sin(PI * p), .05 * sin(i * 3.0))


func _rays(at: Vector2, u: float, c: Color, w: float, s: float) -> void:
	for i in 4:
		var a := .42 + (i - 1.5) * .16 + .015 * sin(_t * .2 + i)
		var way := Vector2.from_angle(PI / 2 + a)
		_light("dot", at + way * 26 * u, Vector2(2.6 + i % 2 * 1.6, 27) * u, c, .15 * w * (.6 + .4 * sin(_t * (.3 + .07 * i) + s + i * 2)), a)


func _petals(at: Vector2, u: float, c: Color, w: float, s: float) -> void:
	var wind := Game.air.breeze(_t)
	for i in 18:
		var p := fmod(i * .618 + (_t + s) * (.045 + .012 * (i % 3)), 1.0)
		var o := Vector2(sin(i * 17.3) * 34 - p * 9 * wind + sin(_t * .9 + i) * 2.4, (p - .5) * 48)
		var a := .85 * w * smoothstep(0, .1, p) * (1 - smoothstep(.86, 1, p))
		_fx.dark("dot").quad(at + o * u, Vector2(1.55, .85 * absf(cos(_t * 1.4 + i)) + .25) * u, _t * .7 + i, Color(c.r * a, c.g * a, c.b * a, a))


func _portal(at: Vector2, u: float, c: Color, w: float, s: float) -> void:
	var beat := .75 + .25 * sin(_t * 1.7 + s)
	_light("dot", at, Vector2.ONE * 12 * u, c, .42 * w * beat)
	_light("rune", at, Vector2.ONE * 8 * u, c, .5 * w, _t * .25)
	_light("ring", at, Vector2.ONE * 8.6 * u * (1 + .03 * beat), c, .6 * w * beat)
	for i in 10:
		var p := fmod(i * .618 + _t * .22, 1.0)
		_light("dot", at + Vector2.from_angle(i * 2.4 + p * 2.2) * 13 * (1 - p) * u, Vector2.ONE * .7 * u, c.lerp(Color.WHITE, .4), w * sin(PI * p))


## Дощ, сніг і туман, які зараз надворі.
func _weather(_at: Vector2, _u: float, c: Color, w: float, _s: float) -> void:
	var air := Game.air
	var u := _size.y * .01
	var rain := (air.weight(Climate.Weather.RAIN) + air.weight(Climate.Weather.THUNDER)) * w
	var wind := air.breeze(_t)
	if rain > .02:
		for i in 130:
			var p := fmod(i * .618 + _t * (1.1 + .2 * (i % 3)), 1.0)
			var x := fposmod(sin(i * 91.7) * .5 + .5 - p * .05 * wind, 1.0)
			_light("dot", Vector2(x * _size.x, p * _size.y), Vector2(.3, 4.6) * u, c.lerp(Tone.FROST, .5), .7 * rain, .08 + .08 * wind)
	var snow := air.weight(Climate.Weather.SNOW) * w
	if snow > .02:
		for i in 110:
			var p := fmod(i * .618 + _t * (.05 + .02 * (i % 4)), 1.0)
			var x := fposmod(sin(i * 91.7) * .5 + .5 + .02 * sin(_t * .7 + i) - p * .08 * wind, 1.0)
			_light("dot", Vector2(x * _size.x, p * _size.y), Vector2.ONE * (.35 + .16 * (i % 3)) * u, Color.WHITE, .8 * snow)
	var mist := air.weight(Climate.Weather.FOG) * w
	if mist > .02:
		_fog(_size * Vector2(.3, .62), u * 1.5, Color("cfd3e6"), 1.5 * mist, 0)
		_fog(_size * Vector2(.75, .75), u * 1.5, Color("cfd3e6"), 1.5 * mist, 40)


## Зграя пролітає раз на пів хвилини.
func _draw_birds() -> void:
	var u := _size.y * .01
	var n := 0
	for q: Dictionary in Places.live(art):
		if q.kind != "birds":
			continue
		n += 1
		var w: float = q.get("power", 1.0) * _hour(q.get("when", "")) * dimmed
		var pass_ := fmod(_t + n * 11, 27.0)
		var k: float = u * float(q.get("size", 1.0))
		for i in 6:
			var way := (pass_ - i * .42) / 14
			if way < 0 or way > 1 or w < .05:
				continue
			var at := Vector2(q.x, q.y) * _size + Vector2(-34 + 68 * way, -5 * sin(way * PI) + (1 if i % 2 == 0 else -1) * i * .7 + sin(_t * 1.6 + i) * .7) * k
			bird(_sky, at, deg_to_rad(-13 + 26 * way), (1.8 - i * .12) * (1 - way * .32) * k, _t + i * .2, Color(Color(q.get("tone", KINDS.birds[1])), .78 * w * minf(1, minf(way, 1 - way) * 7)))
	_sky.draw_set_transform(Vector2.ZERO)


static func bird(on: Node2D, at: Vector2, turn: float, span: float, t: float, ink: Color) -> void:
	var flap := clampf(.55 + .6 * sin(t * 1.84), 0, 1)
	var a := sin(t * 12) * flap
	var tip := sin(t * 12 - .83) * flap
	on.draw_set_transform(at, turn, Vector2.ONE * span)
	on.draw_circle(Vector2(.05, 0), .16, ink)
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
		RenderingServer.canvas_item_add_triangle_array(on.get_canvas_item(), index, points, PackedColorArray([ink]))

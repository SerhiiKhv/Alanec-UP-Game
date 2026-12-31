@tool
class_name CapitalLife
extends Node2D
## Життя столиці: перехожі й варта, фонтан, голуби, прапори, ліхтарі, гірлянди над крамницями.
## Усі точки — на картині 1774 × 887.

## Доріжки перехожих: середина, розмах уздовж, розмах углиб.
const LANES := [[546, 481, 24, 3], [438, 418, 32, 2], [647, 420, 32, 2], [537, 363, 21, 4], [346, 397, 4, 26], [745, 390, 6, 25], [546, 466, 19, 2], [339, 474, 5, 18], [754, 474, 3, 13]]
const FOUNTAIN := Vector2(544, 424)
const POSTS := [Vector2(529, 524), Vector2(565, 524)]
const LIGHTS := [Vector2(321, 367), Vector2(754, 361), Vector2(957, 451), Vector2(1145, 447), Vector2(1394, 441), Vector2(440, 582), Vector2(519, 520), Vector2(578, 520), Vector2(871, 842), Vector2(1528, 176)]
const FLAGS := [Vector2(244, 87), Vector2(319, 80), Vector2(416, 82), Vector2(486, 97), Vector2(775, 35), Vector2(1055, 34), Vector2(488, 325), Vector2(699, 333)]
const STALLS := [Vector2(435, 365), Vector2(644, 365), Vector2(435, 470), Vector2(655, 470)]
## Перехожі на аркуші: ліво, право, ступні, поділ, межа ніг, задня й передня нога, кут кроку. Останній — вартовий.
const PEOPLE := [[27, 181, 251, 217, 106, 67, 133, 24], [219, 364, 254, 171, 291, 275, 308, 22], [393, 557, 252, 201, 484, 453, 515, 24], [609, 720, 255, 255, 0, 0, 0, 0]]
const BIRDS := [Rect2(7, 319, 161, 151), Rect2(195, 367, 171, 95), Rect2(392, 272, 168, 208), Rect2(574, 337, 192, 146)]

var _art: Texture2D = preload("res://art/square/square_life.webp")
var _halo: Texture2D
var _t := 0.0
var _splash := -9.0
var _ink := Color.WHITE
var _lamps := 0.0


func splash() -> void:
	_splash = _t


func _ready() -> void:
	_halo = Ui.halo()


func _process(dt: float) -> void:
	_t += minf(dt, .08)
	queue_redraw()


## [перехожі, голуби, жвавість].
func _crowd() -> Array:
	if Engine.is_editor_hint():
		return [9, 5, 1.0]
	var air: Climate = Game.air
	var base: Array = [[3, 3], [7, 6], [9, 5], [6, 3], [4, 1], [2, 0]][air.sun]
	var wet := air.weight(Climate.Weather.RAIN) + air.weight(Climate.Weather.THUNDER) + air.weight(Climate.Weather.SNOW) * .6
	return [maxi(1, base[0] - roundi(wet * 3)), maxi(0, base[1] - roundi(wet * 5)), .86 + .17 * air.light + .16 * wet]


func _pool(c: Vector2, r: float, tone: Color, alpha: float, flat := 1.0) -> void:
	if alpha > 0:
		draw_texture_rect(_halo, Rect2(c - Vector2(r, r * flat), Vector2(r, r * flat) * 2), false, Color(tone, minf(1, alpha)))


func _draw() -> void:
	if _halo == null:
		return
	var light := 1.0 if Engine.is_editor_hint() else Game.air.light
	var wind := .4 if Engine.is_editor_hint() else Game.air.breeze(_t)
	_lamps = 1 - .88 * light
	_ink = Color("b966ff").lerp(Color.WHITE, light)
	var crowd := _crowd()
	for p: Vector2 in LIGHTS:
		_pool(p, 33, Tone.GOLD, _lamps * (.52 + .09 * sin(4 * _t + p.x)))
	for p: Vector2 in FLAGS:
		_flag(p, wind)
	for side: int in [-1, 1]:
		_passer(Vector2(957 + side * 42, 480), _t * .9 + side, 3, -side, 33)
		_passer(Vector2(868 + side * 29, 853), _t + side, 3, -side, 40)
	for i in range(3, mini(6, crowd[0])):
		_walk(i, crowd[2])
	_fountain()
	for i: int in crowd[1]:
		_pigeon(i)
	for i: int in crowd[0]:
		if i < 3 or i > 5:
			_walk(i, crowd[2])
	for i in 2:
		_passer(POSTS[i], _t + i, 3, 1 if i == 0 else -1, 35)
	for i in 4:
		_garland(i, wind)
	draw_set_transform(Vector2.ZERO)


func _walk(i: int, pace: float) -> void:
	var l: Array = LANES[i]
	var a := _t * .52 * pace + i * 2.4
	var at := Vector2(l[0] + l[2] * sin(a), l[1] + l[3] * cos(a))
	_passer(at, (at.x if l[2] >= l[3] else at.y) * .23 + i, i % 3, 1 if cos(a) >= 0 else -1, 26.0 if at.y < FOUNTAIN.y else 31.0 + i % 3)


func _passer(at: Vector2, stride: float, kind: int, face: int, tall: float) -> void:
	var f: Array = PEOPLE[kind]
	var u: float = tall / f[2]
	var guard := kind == 3
	var foot := Vector2((f[0] + f[1]) * .5, f[2])
	draw_set_transform(at, 0, Vector2(1, .056))
	draw_circle(Vector2.ZERO, tall * .32, Color(Tone.NIGHT, .345), true, -1, true)
	var base := Transform2D(0, Vector2(u * face, u), 0, at) * Transform2D(0, -foot)
	var step := sin(stride)
	if not guard:
		for side: int in [-1, 1]:
			var back := side < 0
			var pivot := Vector2(f[5] if back else f[6], f[3])
			var leg := Rect2(f[0] if back else f[4], f[3] - 6, (f[4] - f[0]) if back else (f[1] - f[4]), f[2] - f[3] + 6)
			_piece(base * Transform2D(0, Vector2(0, -maxf(0, cos(stride) * side) * 9)) * _spin(deg_to_rad(side * f[7] * (1 - step)), pivot), leg)
	var waist := Vector2(foot.x, f[3])
	_piece(base * _spin(deg_to_rad(step * (.64 if guard else 1.3)), waist) * Transform2D(0, Vector2(0, 0.0 if guard else -(1 - absf(step)) * 5)), Rect2(f[0], 0, f[1] - f[0], minf(f[2], f[3] + 6)))
	draw_set_transform(Vector2.ZERO)


static func _spin(a: float, pivot: Vector2) -> Transform2D:
	return Transform2D(0, pivot) * Transform2D(a, Vector2.ZERO) * Transform2D(0, -pivot)


func _piece(t: Transform2D, part: Rect2) -> void:
	draw_set_transform_matrix(t)
	draw_texture_rect_region(_art, part, part, _ink)


func _pigeon(i: int) -> void:
	var p := clampf((_t - _splash - i * .1) / 3, 0, 1)
	var flight := 0.0 if p >= 1 else sin(p * PI) * .98
	var a := _t * .72 + i * 4
	var dir := -1 if i % 2 == 0 else 1
	var at := FOUNTAIN + Vector2((i % 3 - 1) * 23 + cos(a) * 7 + dir * flight * 53, 45 + 13 * (i / 3) + 4 * sin(a))
	var pose := (2 if sin(_t * 28 + i) > 0 else 3) if flight > 0 else 1 if sin(a * 3) > .55 else 0
	var src: Rect2 = BIRDS[pose]
	var u := (20.0 if flight > 0 else 11.5) / src.size.x
	draw_set_transform(at, 0, Vector2(1, .22))
	draw_circle(Vector2.ZERO, 5, Color(Tone.TWILIGHT, .333), true, -1, true)
	draw_set_transform(at - Vector2(0, absf(sin(6 * a)) * .6 + flight * 76), 0, Vector2(u * dir, u))
	draw_texture_rect_region(_art, Rect2(Vector2(-src.size.x / 2, -src.size.y * [.96, .96, .73, .4][pose]), src.size), src, _ink)
	draw_set_transform(Vector2.ZERO)


## Струмені падають дугами, кола на воді лежать у площині майдану.
func _fountain() -> void:
	const CROWN := -43.0
	_pool(FOUNTAIN + Vector2(0, -6), 52, Tone.FROST, .3 + .27 * _lamps, .44)
	draw_set_transform(FOUNTAIN, 0, Vector2(1, .257))
	for i in 7:
		var p := fmod(i / 7.0 + _t * .7, 1)
		draw_arc(Vector2.ZERO, 11 + 29 * p, 0, TAU, 32, Color(Tone.FROST, .65 * (1 - p)), 1.6, true)
	draw_set_transform(FOUNTAIN)
	for i in 10:
		var side := 1 if i % 2 == 0 else -1
		var v := i % 5
		var lip := CROWN if v < 2 else -23.0
		var end := 3.0 if v == 4 else -2.0
		var rise := 12 + 4 * sin(_t * 2 + i)
		var drop := func(p: float) -> Vector2: return Vector2(side * (9 if v < 2 else 17) + side * (6 + v * 2.4) * p, lip + (end - lip) * p * p - rise * p * (1 - p))
		var phase := fmod(_t * 1.45 + i * .167, 1)
		draw_line(drop.call(phase), drop.call(minf(1, phase + .083)), Color(Tone.FROST, .77), 1.3, true)
		draw_circle(drop.call(1.0) + Vector2(5 * side * phase, 14 * phase * (phase - 1)), 1.2, Color(1, 1, 1, .85 * (1 - phase)), true, -1, true)
	for i in 16:
		var u := fmod(_t * 1.08 + i * .067, 1)
		draw_circle(Vector2((i % 7 - 3) * u * 3, CROWN - 4 - 79 * u * (1 - u)), 1.35, Color(Tone.FROST, (1 - u) * .9), true, -1, true)
	var p := (_t - _splash) / 1.2
	if p >= 0 and p <= 1:
		draw_set_transform(FOUNTAIN, 0, Vector2(1, .28))
		draw_arc(Vector2.ZERO, 5 + p * 39, 0, TAU, 40, Color(1, 1, 1, .92 * (1 - p)), 2.7, true)
	draw_set_transform(Vector2.ZERO)


func _flag(at: Vector2, wind: float) -> void:
	var bend := wind * (4 + 2 * sin(_t * 2.8 + at.x))
	var points := PackedVector2Array()
	for i in 7:
		points.append(at + Vector2.ZERO.bezier_interpolate(Vector2(-8, -3), Vector2(-14, 3), Vector2(-22, -bend), i / 6.0))
	points.append(at + Vector2(-18, 5 - bend))
	for i in 7:
		points.append(at + Vector2(-22, 11 - bend).bezier_interpolate(Vector2(-15, 13 + bend * .1), Vector2(-8, 13 + bend * .3), Vector2(0, 11), i / 6.0))
	var ink := PackedColorArray()
	for q in points:
		ink.append(Tone.PEACH.lerp(Tone.PLUM, clampf((q.y - at.y + 4) / 18, 0, 1)))
	draw_polygon(points, ink)
	points.append(points[0])
	draw_polyline(points, Tone.GOLD, .9, true)
	draw_circle(at + Vector2(-8, 5.5), 2, Tone.GOLD, true, -1, true)
	draw_line(at, at + Vector2(0, 21), Color("241036"), 1.6, true)


func _garland(i: int, wind: float) -> void:
	var c: Vector2 = STALLS[i]
	_pool(c + Vector2(0, 20), 47, Tone.GOLD, (.18 + .11 * (.5 + .5 * sin(_t * 2.3 + i))) * (.6 + _lamps), .49)
	for j in range(-3, 4):
		var end := absi(j) == 3
		var at := c + Vector2(j * 14, -12 + j * (-1.3 if i % 2 == 0 else 1.3))
		var bulb := at + Vector2(wind * sin(_t * 2 + i + j * .16) * (4 if end else 2), 10 if end else 5)
		draw_line(at, bulb, Color("241036"), 1, true)
		draw_circle(bulb, 3.1 if end else 2.05, Tone.GOLD, true, -1, true)
		_pool(bulb, 21 if end else 9, Tone.GOLD, _lamps * (.56 + .19 * sin(_t * 2 + j)))

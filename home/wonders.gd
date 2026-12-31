class_name Wonders
extends Node2D
## Рідкісні небесні явища над долиною: веселка, метеори, дракон.

const W := 1774.0
const H := 887.0
const SPECTRUM := [Color("ff685e"), Color("ffae64"), Color("ffec89"), Color("94e9b1"), Color("71d3ff"), Color("aea2ff"), Color("d686f7")]

var valley: Valley


func _process(_dt: float) -> void:
	visible = valley != null and valley.air.wonder != Climate.Wonder.NONE
	if visible:
		queue_redraw()


func _draw() -> void:
	match valley.air.wonder:
		Climate.Wonder.RAINBOW:
			_rainbow()
		Climate.Wonder.METEORS:
			_meteors(valley._t)
		Climate.Wonder.DRAGON:
			_dragon(valley._t)


func _rainbow() -> void:
	var radius := minf(W * .275, H * .56)
	var c := Vector2(W * .665, H * .065 + radius)
	var band := H * .006
	for i in SPECTRUM.size():
		var points := PackedVector2Array()
		var tones := PackedColorArray()
		for k in 73:
			var p := c + Vector2.from_angle(deg_to_rad(201 + 138.0 * k / 72)) * (radius - band * i)
			points.append(p)
			tones.append(Color(SPECTRUM[i], .39 * (1 - clampf((p.y - H * .07) / (H * .28), 0, 1))))
		draw_polyline_colors(points, tones, band * 1.2, true)


func _meteors(t: float) -> void:
	for i in 7:
		var phase := fmod(t * .16 + i * .143, 1.0)
		if phase > .18:
			continue
		var u := phase / .18
		var head := Vector2(W * (.46 + .077 * i) - H * u * .27, H * (.03 + u * .24))
		var light := Color(Tone.FROST, sin(u * PI))
		draw_polyline_colors(PackedVector2Array([head, head + Vector2(.17, -.15) * H]), PackedColorArray([light, Color(light, 0)]), H * .003, true)
		draw_circle(head, H * .004, light, true, -1, true)


func _dragon(t: float) -> void:
	var p := fmod(t / 22 + .19, 1.0)
	var ink := Color(Color("150a22"), minf(.81, minf(p, 1 - p) * 7))
	var flap := sin(t * 3.6)
	draw_set_transform(Vector2(W * (.96 - p * .58), H * (.131 + .031 * sin(t * .44) - .005 * flap)), 0, Vector2.ONE * H * .00105)
	_wing(-24 + flap * 19, -15, ink)
	var body := PackedVector2Array([Vector2(-44, -4), Vector2(-35, -10), Vector2(-24, -15), Vector2(-29, -8)])
	_cubic(body, Vector2(-22, -5), Vector2(-15, -1), Vector2(-6, -6))
	_cubic(body, Vector2(18, -13), Vector2(27, 17), Vector2(66, 6 + 8 * sin(t * 1.8)))
	_cubic(body, Vector2(30, 24), Vector2(14, 4), Vector2(4, 6))
	_quad(body, Vector2(-12, 10), Vector2(-30, -3))
	body.append(Vector2(-43, -1))
	draw_colored_polygon(body, ink)
	_wing(-14 + flap * 30, 3, ink)
	draw_set_transform(Vector2.ZERO)


## Перетинка крила двома опуклими смугами від плеча до кінця.
func _wing(lift: float, sweep: float, ink: Color) -> void:
	var top := PackedVector2Array([Vector2(-9, 1)])
	_quad(top, Vector2(-14 + sweep, lift * .73), Vector2(12 + sweep, lift))
	top.append(Vector2(49 + sweep, lift * 1.16))
	var low := PackedVector2Array([Vector2(6, 4), Vector2(30, lift * .2)])
	_quad(low, Vector2(27 + sweep, lift * .58), Vector2(42 + sweep, lift * .54))
	_quad(low, Vector2(31 + sweep, lift * .72), Vector2(49 + sweep, lift * 1.16))
	var n := 14
	for i in n:
		var a := _along(top, float(i) / n)
		var b := _along(top, float(i + 1) / n)
		var c := _along(low, float(i + 1) / n)
		var d := _along(low, float(i) / n)
		draw_primitive(PackedVector2Array([a, b, c]), PackedColorArray([ink, ink, ink]), PackedVector2Array())
		draw_primitive(PackedVector2Array([a, c, d]), PackedColorArray([ink, ink, ink]), PackedVector2Array())


static func _along(line: PackedVector2Array, u: float) -> Vector2:
	var x := u * (line.size() - 1)
	var i := mini(int(x), line.size() - 2)
	return line[i].lerp(line[i + 1], x - i)


static func _quad(out: PackedVector2Array, c: Vector2, to: Vector2) -> void:
	var from := out[-1]
	for i in range(1, 9):
		var u := i / 8.0
		out.append(from.lerp(c, u).lerp(c.lerp(to, u), u))


static func _cubic(out: PackedVector2Array, a: Vector2, b: Vector2, to: Vector2) -> void:
	var from := out[-1]
	for i in range(1, 9):
		out.append(from.bezier_interpolate(a, b, to, i / 8.0))

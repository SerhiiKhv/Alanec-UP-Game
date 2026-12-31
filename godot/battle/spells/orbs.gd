class_name Orbs
extends Spell
## Сфера стихії: стискається над долонею, летить дугою й розквітає на цілі. Світло, темрява, отрута, аркана.

const RELEASE := .92
const FLIGHT := .26

var _hit := {}


func _init() -> void:
	clip = "spear"
	length = 1.9


func _from() -> Vector2:
	return b.hero.palm() + Vector2(34, -4)


func _way(i: int, u: float) -> Vector2:
	var to := b.marks[i].center()
	return _from().lerp(to, u) + Vector2(0, -90 * sin(PI * u) * (1.0 if i % 2 == 0 else -.5))


func step(t: float, dt: float) -> void:
	var m := b.magic
	var h := _from()
	if t < RELEASE:
		var k := smoothstep(.12, .85, t)
		b.focus(Vector2(400, 330), 1 + .1 * k)
		b.dim = .3 * k
		if t > .12 and randf() < dt * (30 + 80 * k):
			m.gather(h, randf_range(60, 140), randf_range(1.5, 3.8), tint)
		b.light(h, 70, 150 + 120 * k, tint, (1.2 + .3 * sin(t * 40)) * k * 1.4)
	if once("go", t >= RELEASE):
		m.ring(h, 96, tint, .26)
		m.pulse(h, 260, tint, 2.4, .22)
		b.shake = maxf(b.shake, .35)
	if t >= RELEASE:
		b.dim *= exp(-dt * 1.8)
		if t < 1.5:
			b.focus(Vector2(b.target.home.x - 110, 326), 1.06)
		for i in b.marks.size():
			var u := (t - RELEASE - i * .07) / FLIGHT
			if u < 0 or _hit.has(i):
				continue
			var at := _way(i, minf(u, 1))
			b.light(at, 70, 240, tint, 2)
			for j in 3:
				m.ember(Magic.around(at, 14, 14), Vector2(-randf() * 160, randf_range(-60, 60)), randf_range(1.6, 4.4), randf_range(.2, .6), tint)
			if u >= 1:
				_hit[i] = true
				b.magic_hit(b.marks[i], b.marks[i].center(), tint, b.cue.ramp)
				b.strike(b.marks[i], 1, tint)


func under(t: float, g: FxGroup) -> void:
	hero_rune(g, t, 150 * Calc.ease_out(Calc.clamp01(t / .4)), t, smoothstep(.05, .35, t) * (1 - smoothstep(.95, 1.3, t)) * .85)


func _ball(g: FxGroup, at: Vector2, r: float, t: float) -> void:
	g.light("dot").quad(at, Vector2.ONE * r * 3, 0, Magic._light(tint, .55))
	g.flame(b.cue.ramp, 1, at, Vector2.ONE * r * 1.7, 0, .22 + .06 * sin(t * 9), 3.3, 1)
	g.light("ring").quad(at, Vector2.ONE * r * 1.25, 0, Magic._light(tint, .7))
	g.light("star").quad(at, Vector2.ONE * r * 1.9, t * 3, Magic._light(Color.WHITE, .7))


func over(t: float, g: FxGroup) -> void:
	if t > .12 and t < RELEASE:
		_ball(g, _from(), 6 + 26 * smoothstep(.12, .86, t), t)
	elif t >= RELEASE:
		for i in b.marks.size():
			var u := (t - RELEASE - i * .07) / FLIGHT
			if not _hit.has(i):
				_ball(g, _way(i, clampf(u, 0, 1)), 32, t)

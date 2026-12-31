class_name Meteor
extends Spell
## Метеор: небо розпікається, меч указує ціль, удар накриває ворогів.

const FALL := 1.42
const SLAM := 1.52
const IMPACT := 1.95

var _at := Vector2.INF
## Куди впаде: середина між цілями.
var _spot := Vector2(930, 526)
var _u := 0.0
var _hit := false


func _init() -> void:
	clip = "meteor"
	tint = Magic.HOT
	length = 3.6


func step(t: float, dt: float) -> void:
	var m := b.magic
	var tip := b.hero.to_stage(b.hero.pose.tip)
	if once("aim", true):
		_spot = b.marks.reduce(func(a: Vector2, q: Foe) -> Vector2: return a + q.at, Vector2.ZERO) / b.marks.size() + Vector2(0, 6)
	if t < IMPACT:
		var k := smoothstep(0.1, 1.2, t)
		b.dim = 0.52 * k
		b.redden = 0.75 * k
		if t < FALL:
			b.focus(Vector2(430, 272), 1.03 + 0.05 * k)
		else:
			b.focus(Vector2(760, 300), 1)
		b.light(tip, 70, 260, tint, smoothstep(0.4, 0.9, t) * (1 - smoothstep(1.5, 1.7, t)) * (1.3 + 0.4 * sin(t * 38)))
		b.light(_spot - Vector2(0, 30), 90, 330, tint, 1.1 * smoothstep(0.7, 1.4, t))
		if randf() < dt * 80 * k:
			m.ember(Vector2(randf() * 1300, randf_range(420, 612)), Vector2(randf_range(-40, 40), -randf_range(70, 260)), randf_range(1.2, 3), randf_range(0.7, 1.8))
		if t > 0.45 and t < 1.5 and randf() < dt * 60:
			m.gather(tip, randf_range(70, 150), randf_range(1.4, 3.2), tint)
		b.shake = maxf(b.shake, 0.22 * smoothstep(0.8, 1.9, t))
	if once("slam", t >= SLAM):
		m.ring(tip, 80, tint, 0.25)
	if t >= FALL and t < IMPACT:
		_u = (t - FALL) / (IMPACT - FALL)
		var e := _u * _u * (3 - 2 * _u) * 0.35 + _u * _u * 0.65
		_at = Vector2(lerpf(430, _spot.x, e), lerpf(-250, _spot.y - 60, e))
		b.light(_at, 110, 520, tint, 1.2 + 2.4 * _u)
		for i in 4:
			m.ember(_at - Vector2(randf_range(-20, 130), randf_range(-10, 150)), -Vector2(randf() * 220, randf() * 260), randf_range(3, 8), randf_range(0.25, 0.7))
		if randf() < dt * 60:
			m.smoke(_at - Vector2(90, 110), 1, Color(.16, .09, .09), Vector2(30, 30), 0.55, 34, 100, 1, 30)
	if once("boom", t >= IMPACT):
		_boom(m)
	if _hit:
		b.dim *= exp(-dt * 1.3)
		b.redden *= exp(-dt * 1.6)
		if t < 2.6:
			b.focus(Vector2(780, 310), 1.05)
		if t < 3 and randf() < dt * 40:
			m.ember(_spot + Vector2(randf_range(-280, 280), randf_range(-30, 10)), Vector2(randf_range(-40, 40), -randf_range(60, 220)), randf_range(1.2, 3.4), randf_range(0.6, 1.5))
		if t < 2.7:
			b.light(_spot - Vector2(0, 50), 100, 420, tint, 1.6 * (1 - smoothstep(1.95, 2.7, t)))


func _boom(m: Magic) -> void:
	_at = Vector2.INF
	_hit = true
	b.freeze = 0.13
	b.slow = 0.55
	b.shake = 2.1
	b.white = 1
	b.sound("impact")
	m.wave(_spot - Vector2(0, 90), 1.7, 0.75)
	m.wave(_spot - Vector2(0, 60), 0.9, 1.1)
	m.pulse(_spot - Vector2(0, 90), 720, tint, 3.4, 1.1, 130)
	for q: Array in [[0, -90, 250, 1.15], [-120, -40, 170, 0.95], [135, -46, 175, 1.0], [10, -190, 170, 1.25], [-40, -20, 200, 0.8]]:
		m.burst(_spot + Vector2(q[0], q[1]), q[2], "fire", q[3])
	for i in 9:
		m.flame(_spot + Vector2(randf_range(-240, 240), randf_range(-34, -6)), randf_range(44, 86), "torch", randf_range(0.9, 1.7), 2, 0, randf_range(0.15, 0.5))
	m.cracks(_spot, 270, 2.6)
	m.ring(_spot, 620, Color(1, .62, .3, 0), 0.7, 0.2)
	m.ring(_spot - Vector2(0, 90), 430, Color(1, .8, .5, 0), 0.45)
	m.sparks(_spot - Vector2(0, 60), 80, tint, 1250, 1.3, 4.5, _spot.y + 22)
	m.chips(_spot - Vector2(0, 30), 30, Magic.Kind.ROCK, 980, 19, _spot.y + 26)
	m.smoke(_spot - Vector2(0, 80), 26, Color(.17, .11, .11), Vector2(190, 80), 0.7, 70, 190, 2.6, 150, 190)
	for i in 30:
		m.dust(_spot + Vector2(randf_range(-260, 260), randf_range(-10, 14)), 1, -1 if randf() < 0.5 else 1)
	for q in b.marks:
		if b.lands(q):
			q.act("hurt")
			q.burn = 1.3
			q.flash = .5
		b.strike(q, 1, tint)


func under(t: float, g: FxGroup) -> void:
	hero_rune(g, t, 165 * Calc.ease_out(Calc.clamp01(t / 0.5)), t, smoothstep(0.1, 0.5, t) * (1 - smoothstep(1.5, 1.9, t)) * 0.8)
	b.magic.rune_floor(g, _spot, 330 * Calc.ease_out(Calc.clamp01((t - 0.55) / 0.6)), -t * 0.8, Color(1, .34, .10, 0), smoothstep(0.55, 1.2, t) * (1 - smoothstep(1.9, 2.0, t)) * 1.15)
	if _u > 0 and not _hit:
		g.dark("dot").on_floor(_spot, 120 + 190 * _u, 0, Color(0, 0, 0, 0.75 * _u), 0.25)


func over(t: float, g: FxGroup) -> void:
	var tip := b.hero.to_stage(b.hero.pose.tip)
	var k := smoothstep(0.4, 0.9, t) * (1 - smoothstep(1.55, 1.8, t))
	if k > 0:
		g.ribbon("bolt").line(PackedVector2Array([b.hero.to_stage(b.hero.pose.mid), tip]), 20, Color(k, .45 * k, .1 * k, 0), 0.8, 1)
		g.light("star").quad(tip, Vector2(80 + 16 * sin(t * 50), 80), t * 2, Color(k, .62 * k, .25 * k, 0))
		g.flame("fire", 2, tip - Vector2(0, 26 * k), Vector2(30 * k + 6, 56 * k + 8), 0, 0, 1.7, k)
	var s := smoothstep(0.7, 1.4, t) * (1 - smoothstep(1.95, 2.3, t))
	if s > 0:
		g.flame("fire", 1, Vector2(470, -40), Vector2(430, 170), 0, 0.12 + 0.1 * sin(t * 2), 2.4, s * 0.75)
		g.light("dot").quad(Vector2(480, -20), Vector2(560, 230), 0, Color(.75 * s, .28 * s, .07 * s, 0))
	if _at != Vector2.INF:
		var a := Vector2(500, 700).angle()
		var z := 0.85 + 0.3 * _u
		g.flame("fire", 0, _at - Vector2(96, 134) * z, Vector2(330, 150) * z, a, 0, 5.2, 1)
		g.flame("fire", 0, _at - Vector2(40, 56) * z, Vector2(230, 118) * z, a, 0, 8.8, 1)
		g.solid("rock").quad(_at, Vector2.ONE * 72 * z, t * 5, Color(1.25, 1.1, 1.05, 1))
		g.light("dot").quad(_at + Vector2(14, 18), Vector2.ONE * 190 * z, 0, Color(.95, .45, .13, 0))

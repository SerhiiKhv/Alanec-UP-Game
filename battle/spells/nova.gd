class_name Nova
extends Spell
## Велике закляття: меч здіймається, під кожним ворогом спалахує коло, і з неба падає стовп сили.

const FALL := 1.5

var _hit := false


func _init() -> void:
	clip = "meteor"
	length = 3.1


func step(t: float, dt: float) -> void:
	var m := b.magic
	var tip := b.hero.to_stage(b.hero.pose.tip)
	if t < FALL:
		var k := smoothstep(.1, 1.2, t)
		b.dim = .5 * k
		b.focus(Vector2(430, 280), 1.03 + .05 * k)
		b.light(tip, 70, 260, tint, k * (1.2 + .4 * sin(t * 38)))
		if t > .3 and randf() < dt * 70:
			m.gather(tip, randf_range(70, 160), randf_range(1.4, 3.4), tint)
		for q in b.marks:
			b.light(q.at - Vector2(0, 30), 80, 200, tint, .8 * smoothstep(.6, 1.4, t))
	else:
		b.dim *= exp(-dt * 1.5)
		if t < 2.4:
			b.focus(Vector2(820, 312), 1.05)
	for i in b.marks.size():
		var q := b.marks[i]
		if once("hit%d" % i, t >= FALL + i * .09):
			_hit = true
			b.freeze = .08
			b.slow = .7
			b.shake = maxf(b.shake, 1.5)
			b.white = maxf(b.white, .55)
			m.bolt(Vector2(q.at.x, -40), q.at, tint, 16, .22, .1, 2, 4)
			b.magic_hit(q, q.center(), tint, b.cue.ramp, 1.25)
			m.wave(q.center(), 1.1, .6)
			m.cracks(q.at, 170, 2)
			b.strike(q, 1, tint)
	if _hit and randf() < dt * 60:
		var q: Foe = b.marks.pick_random()
		m.ember(q.at + Vector2(randf_range(-110, 110), randf_range(-20, 6)), Vector2(0, -randf_range(80, 300)), randf_range(1.4, 3.8), randf_range(.5, 1.3), tint)


func under(t: float, g: FxGroup) -> void:
	hero_rune(g, t, 165 * Calc.ease_out(Calc.clamp01(t / .5)), t, smoothstep(.1, .5, t) * (1 - smoothstep(1.5, 1.9, t)) * .8)
	for q in b.marks:
		b.magic.rune_floor(g, q.at, 170 * Calc.ease_out(Calc.clamp01((t - .5) / .6)), -t, tint, smoothstep(.5, 1.1, t) * (1 - smoothstep(1.9, 2.4, t)))


func over(t: float, g: FxGroup) -> void:
	var tip := b.hero.to_stage(b.hero.pose.tip)
	var k := smoothstep(.4, .9, t) * (1 - smoothstep(1.55, 1.8, t))
	if k > 0:
		g.ribbon("bolt").line(PackedVector2Array([b.hero.to_stage(b.hero.pose.mid), tip]), 20, Magic._light(tint, k), .8, 1)
		g.light("star").quad(tip, Vector2.ONE * (80 + 16 * sin(t * 50)), t * 2, Magic._light(tint.lerp(Color.WHITE, .4), k))
	for i in b.marks.size():
		var u := t - FALL - i * .09
		if u < 0 or u > .7:
			continue
		var a := pow(1 - u / .7, 1.6)
		var at := b.marks[i].at
		g.light("dot").quad(Vector2(at.x, at.y - 330), Vector2(70 + 120 * u, 420), 0, Magic._light(tint, a * .9))
		g.light("dot").quad(Vector2(at.x, at.y - 330), Vector2(26 + 30 * u, 420), 0, Magic._light(Color.WHITE, a * .8))

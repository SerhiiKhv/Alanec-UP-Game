class_name SparkBolt
extends Spell
## Іскра: меч ловить блискавку з неба, випад спрямовує її дугою в ціль, далі вона стрибає по сусідах.

const SKY := 0.33
const RELEASE := 0.60


func _init() -> void:
	clip = "spark"
	tint = Magic.VOLT
	length = 1.6


func step(t: float, dt: float) -> void:
	var m := b.magic
	var tip := b.hero.to_stage(b.hero.pose.tip)
	var mid := b.hero.to_stage(b.hero.pose.mid)
	var target := b.target.center()
	if t < RELEASE:
		b.focus(Vector2(380, 272), 1 + 0.08 * smoothstep(0.1, 0.5, t))
	else:
		b.focus(Vector2(b.target.home.x - 200, 310), 1.04)
	b.dim = 0.34 * smoothstep(0.05, 0.35, t) if t < 0.95 else b.dim * exp(-dt * 5)
	if once("sky", t >= SKY):
		m.bolt(tip + Vector2(-90, -260), tip, tint, 8, 0.17, 0.36, 3)
		m.pulse(tip + Vector2(0, 40), 420, tint, 1.7, 0.25)
		b.white = 0.35
		b.shake = maxf(b.shake, 0.3)
		m.sparks(tip, 12, tint, 360)
		b.sound("magic")
	if t > SKY and t < 1.0:
		var q := mid.lerp(tip, randf())
		b.light(tip, 60, 240, tint, randf_range(0.5, 1.2))
		if randf() < dt * 46:
			m.bolt(q, Magic.around(q, 46, 46), tint, 2.2, 0.07, 0.6, 0, 3, false)
		if randf() < dt * 50:
			m.sparks(q, 1, tint, 240, 0.35)
	if once("go", t >= RELEASE):
		m.ring(tip, 70, tint, 0.2)
		m.wave(target, 0.6, 0.35)
		b.shake = maxf(b.shake, 0.6)
		b.white = 0.5
		b.freeze = 0.05
		for q in b.marks:
			if b.lands(q):
				q.act("hurt")
				q.zap = 0.62
				q.flash = 0.6
				q.spark = Color(.86, .88, 1)
			b.strike(q, 1, tint)
		m.sparks(target, 30, tint, 680)
		m.ring(target, 120, tint, 0.3)
		m.smoke(target, 6, Color(.30, .28, .45), Vector2(30, 20), 0.35)
	var beats := [0.60, 0.68, 0.77, 0.86]
	for i in 4:
		if once("beat%d" % i, t >= beats[i]):
			var via := Vector2(lerpf(tip.x, target.x, 0.46) + randf_range(-26, 26), 128 + randf_range(-16, 16))
			m.bolt(tip, Magic.around(target, 24, 40), tint, 7 if i else 12, 0.10, 0.26, 3, 5, true, via)
			m.pulse(target, 330, tint, 2.2 - i * 0.4, 0.14)
			for j in range(1, b.marks.size()):
				m.bolt(b.marks[j - 1].center(), Magic.around(b.marks[j].center(), 20, 30), tint, 7, 0.10, 0.3, 2, 5)
	if b.target.zap > 0 and randf() < dt * 40:
		m.bolt(target + Vector2(randf_range(-60, 80), randf_range(-70, 150)), target + Vector2(randf_range(-60, 80), randf_range(-70, 150)), tint, 2.6, 0.07, 0.6, 0, 4, false)


func under(t: float, g: FxGroup) -> void:
	hero_rune(g, t, 132 * Calc.ease_out(Calc.clamp01(t / 0.25)), t * 1.6, smoothstep(0.03, 0.2, t) * (1 - smoothstep(0.8, 1.1, t)) * 0.75)


func over(t: float, g: FxGroup) -> void:
	if t <= SKY or t >= 1.05:
		return
	var a := 1 - smoothstep(0.85, 1.05, t)
	var tip := b.hero.to_stage(b.hero.pose.tip)
	var blade := PackedVector2Array([b.hero.to_stage(b.hero.pose.mid), tip])
	g.ribbon("bolt").line(blade, 15, Color(.5 * a, .55 * a, a, 0), 0.8, 1)
	g.ribbon("bolt").line(blade, 5, Color(a, a, a, 0))
	g.light("star").quad(tip, Vector2(54 + 14 * sin(t * 70), 54), t * 3, Color(.7 * a, .75 * a, a, 0))

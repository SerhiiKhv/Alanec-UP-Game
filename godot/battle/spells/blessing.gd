class_name Blessing
extends Spell
## Сила на себе: зцілення, щит, посилення, зілля. Герой стоїть, навколо здіймається світло.


func _init() -> void:
	clip = ""
	length = 1.15


func step(t: float, dt: float) -> void:
	var m := b.magic
	var c := b.hero.center()
	b.focus(Vector2(430, 322), 1.07)
	b.dim = .16 * smoothstep(0, .3, t) * (1 - smoothstep(.8, 1.1, t))
	b.light(c, 80, 260, tint, 1.4 * sin(PI * minf(1, t / length)))
	if t < .85 and randf() < dt * 90:
		m.ember(b.hero.rig.home + Vector2(randf_range(-105, 105), randf_range(-16, 8)), Vector2(0, -randf_range(90, 320)), randf_range(1.4, 3.6), randf_range(.5, 1.1), tint)
	if once("go", t >= .28):
		m.ring(c, 190, tint, .45)
		m.ring(b.hero.rig.home, 260, tint, .6, .22)
		m.pulse(c, 340, tint, 1.7, .6)
		b.sound("armor" if b.act == "ward" else "magic")
		var gain: int = -b.cue.loss.hero.hp
		if gain > 0:
			b.vital.hero.hp += gain
			b.hurt.emit(b.hero, -gain, c, Color(.55, 1, .7), "")
		if b.cue.gain > 0:
			b.vital.hero.shield += b.cue.gain
			b.hurt.emit(b.hero, 0, c, Color(.7, .9, 1), "Щит +%d" % b.cue.gain)


func under(t: float, g: FxGroup) -> void:
	hero_rune(g, t, 150 * Calc.ease_out(Calc.clamp01(t / .3)), t * 1.4, smoothstep(0, .2, t) * (1 - smoothstep(.8, 1.1, t)) * .9)


func over(t: float, g: FxGroup) -> void:
	if b.act != "ward":
		return
	var c := b.hero.center() + Vector2(6, 10)
	var k := smoothstep(.1, .32, t) * (1 - smoothstep(.8, 1.12, t))
	g.light("ring").quad(c, Vector2(150, 190) * (.8 + .2 * Calc.ease_out(Calc.clamp01(t / .3))), 0, Magic._light(tint, k * 1.1))
	g.light("dot").quad(c, Vector2(170, 215), 0, Magic._light(tint, k * .28))
	g.light("star").quad(c + Vector2.from_angle(-2.2 + t * 1.6) * Vector2(130, 165), Vector2(46, 46), t * 3, Magic._light(Color.WHITE, k))

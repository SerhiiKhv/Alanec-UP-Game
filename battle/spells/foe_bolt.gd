class_name FoeBolt
extends Spell
## Чари ворога: сфера з його руки летить у героя.

const FLIGHT := .24

var _go := .86
var _hit := false


func _init() -> void:
	clip = ""
	length = 1.5


func _from() -> Vector2:
	return b.by.center() + Vector2(-96, -34)


func _to() -> Vector2:
	return b.hero.center() + Vector2(18, -6)


func step(t: float, dt: float) -> void:
	var m := b.magic
	var h := _from()
	if t < _go:
		var k := smoothstep(.2, .8, t)
		b.focus(Vector2(b.by.home.x - 130, 318), 1 + .08 * k)
		b.dim = .22 * k
		b.light(h, 70, 120 + 120 * k, tint, 1.5 * k)
		if t > .3 and randf() < dt * 80:
			m.gather(h, randf_range(60, 130), randf_range(1.5, 3.6), tint)
		return
	var u := (t - _go) / FLIGHT
	if not _hit:
		b.focus(Vector2(600, 322), 1.04)
		var at := h.lerp(_to(), minf(u, 1))
		b.light(at, 70, 240, tint, 2)
		for j in 3:
			m.ember(Magic.around(at, 12, 12), Vector2(randf() * 180, randf_range(-60, 60)), randf_range(1.6, 4), randf_range(.2, .6), tint)
	if u >= 1 and not _hit:
		_hit = true
		var big: bool = b.cue.heavy
		b.strike(b.hero, 1, tint)
		if b.lands(b.hero):
			b.hero.play("hurtBig" if big else "hurtSmall")
			b.magic_hit(b.hero, _to(), tint, b.cue.ramp, 1.3 if big else .9)
		else:
			m.ring(_to() + Vector2(-60, 0), 90, tint, .3)
	if _hit:
		b.dim *= exp(-dt * 4)
		if t < 1.4:
			b.focus(Vector2(470, 322), 1.05)


func under(t: float, g: FxGroup) -> void:
	b.magic.rune_floor(g, b.by.position, 130 * Calc.ease_out(Calc.clamp01(t / .4)), -t, tint, smoothstep(.05, .35, t) * (1 - smoothstep(.9, 1.2, t)) * .8)


func over(t: float, g: FxGroup) -> void:
	if t < .3 or _hit:
		return
	var u := clampf((t - _go) / FLIGHT, 0, 1)
	var at := _from().lerp(_to(), u)
	var r := (34.0 if b.cue.heavy else 25.0) * smoothstep(.3, .8, t)
	g.light("dot").quad(at, Vector2.ONE * r * 3, 0, Magic._light(tint, .55))
	g.flame(b.cue.ramp, 0 if u > 0 else 1, at, Vector2(r * (3 if u > 0 else 1.7), r * 1.7), (_to() - _from()).angle() if u > 0 else 0.0, .2, 5.1, 1)
	g.light("star").quad(at, Vector2.ONE * r * 1.8, t * 4, Magic._light(Color.WHITE, .7))

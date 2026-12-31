class_name FireSpear
extends Spell
## Вогняний спис: формується біля долоні, летить у голема, вибухає й підпалює.

const RELEASE := 0.92
const FLIGHT := 0.19

var _from: Vector2
var _angle := 0.0
var _at := Vector2.INF
var _hit := false


func _init() -> void:
	title = "Вогняний спис"
	clip = "spear"
	tint = Magic.HOT
	length = 2.1


func _aim(from: Vector2) -> float:
	return (b.golem.center() + Vector2(0, 4) - from).angle()


func step(t: float, dt: float) -> void:
	var m := b.magic
	var h := b.hero.palm()
	var target := b.golem.center()
	if t < RELEASE:
		var k := smoothstep(0.12, 0.85, t)
		b.focus(Vector2(400, 330), 1 + 0.10 * k)
		b.dim = 0.30 * k
		if t > 0.12 and randf() < dt * (30 + 80 * k):
			m.gather(h + Vector2(26, 0), randf_range(60, 130), randf_range(1.5, 3.6), tint)
		if randf() < dt * 40 * k:
			m.ember(Magic.around(b.hero.rig.home, 120, 14), Vector2(0, -randf_range(60, 200)), randf_range(1.2, 2.8), randf_range(0.5, 1))
		b.light(h + Vector2(44, -6), 70, 150 + 110 * k, tint, (1.25 + 0.35 * sin(t * 47) * sin(t * 31)) * k * 1.5)
	if once("go", t >= RELEASE):
		_from = h + Vector2(100, 0)
		_angle = _aim(h)
		m.ring(h + Vector2(22, 0), 96, tint, 0.26)
		m.pulse(h + Vector2(30, 0), 260, tint, 2.6, 0.22)
		m.sparks(h + Vector2(10, 0), 22, tint, 560, 0.7, 3.2, INF, PI, 1.3)
		m.wave(h + Vector2(20, 0), 0.45, 0.3)
		b.shake = maxf(b.shake, 0.4)
	if t >= RELEASE and not _hit:
		var u := (t - RELEASE) / FLIGHT
		_at = _from.lerp(target + Vector2(0, 4), u)
		b.focus(Vector2(640, 330), 1.05)
		b.dim = 0.30
		b.light(_at + Vector2(-20, 10), 70, 260, tint, 2.6)
		for i in 4:
			m.ember(_at + Vector2(-randf_range(20, 150), randf_range(-12, 12)), Vector2(-randf() * 200, randf_range(-110, 40)), randf_range(2, 5), randf_range(0.2, 0.6))
		if randf() < dt * 80:
			m.smoke(_at - Vector2(110, 0), 1, Color(.20, .13, .13), Vector2(12, 8), 0.4, 16, 48, 0.7, 20)
		if u >= 1:
			_hit = true
			b.fire_hit(b.golem, target)
			b.damage(b.golem, 46, tint, "Горіння")
	if _hit:
		b.dim *= exp(-dt * 2.2)
		if t < 1.5:
			b.focus(Vector2(700, 330), 1.06)


func under(t: float, g: FxGroup) -> void:
	hero_rune(g, t, 150 * Calc.ease_out(Calc.clamp01(t / 0.4)), t, smoothstep(0.05, 0.35, t) * (1 - smoothstep(0.95, 1.3, t)) * 0.85)


## Хвіст починається біля долоні: полум'я не закриває обличчя.
func _spear(g: FxGroup, at: Vector2, angle: float, size: float, k: float, jitter := 0.0) -> void:
	var d := Vector2.from_angle(angle) * size
	g.flame("fire", 0, at - d * 0.52, Vector2(size * 1.35, size * 0.44), angle, 0, 3.1, k)
	g.flame("fire", 0, at - d * 0.22, Vector2(size * 0.95, size * 0.26), angle, 0, 7.7, k)
	g.light("dot").quad(at - d * 0.1, Vector2(size * 1.2, size * 0.46), angle, Color(.55 * k, .21 * k, .045 * k, 0))
	g.top("lance").quad(Magic.around(at + d * 0.18, jitter, jitter), Vector2(size, size * 0.165), angle, Color(k, k, k, 0.85 * k))
	g.light("star").quad(at + d * 1.02, Vector2.ONE * size * 0.5, 0, Color(.9 * k, .6 * k, .25 * k, 0))


func over(t: float, g: FxGroup) -> void:
	var h := b.hero.palm()
	if t < RELEASE and t > 0.12:
		var k := smoothstep(0.12, 0.86, t)
		var a := _aim(h) * smoothstep(0.3, 0.8, t)
		var size := 16 + 84 * k
		g.light("dot").quad(h + Vector2(10, 0), Vector2.ONE * (60 * k + 14), 0, Color(.75 * k, .32 * k, .07 * k, 0))
		_spear(g, h + Vector2(18 + size * 0.86, -2 + size * 0.86 * sin(a)), a, size, smoothstep(0.12, 0.34, t), k * 1.3)
	if t >= 0.90 and t < 1.16:
		b.magic.rune_gate(g, h + Vector2(22, 0), 74 * Calc.ease_out(Calc.clamp01((t - 0.9) / 0.08)), t * 5, tint, 1 - smoothstep(0.98, 1.16, t))
	if _at != Vector2.INF and not _hit:
		_spear(g, _at - Vector2(46, 46 * tan(_angle)), _angle, 122, 1)

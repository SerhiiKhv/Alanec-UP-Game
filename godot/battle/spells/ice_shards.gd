class_name IceShards
extends Spell
## Льодяні уламки: п'ять кристалів ростуть над головою й летять по черзі в цілі.

class Shard:
	var at: Vector2
	var now: Vector2
	var born: float
	var go: float
	var target: Foe
	var jitter: Vector2
	var size: float
	var phase: float
	var flying := false
	var hit := false

var _list: Array[Shard] = []
var _finished := 0.0


func _init() -> void:
	clip = "shards"
	tint = Magic.COLD
	length = 2.7


func _prepare() -> void:
	for i in 5:
		var s := Shard.new()
		s.at = Vector2(232 + i * 56, 188 - 44 * sin(PI * (i + 0.5) / 5))
		s.now = s.at
		s.born = 0.24 + i * 0.065
		s.go = 0.98 + i * 0.066
		s.target = b.marks[i % b.marks.size()]
		s.jitter = Vector2(randf_range(-30, 30), randf_range(-50, 46))
		s.size = randf_range(0.9, 1.12)
		s.phase = randf() * 9
		_list.append(s)


func step(t: float, dt: float) -> void:
	var m := b.magic
	if _list.is_empty():
		_prepare()
	if t < 1.02:
		var k := smoothstep(0.15, 0.8, t)
		b.focus(Vector2(400, 310), 1 + 0.09 * k)
		b.dim = 0.22 * k
		b.light(Vector2(330, 170), 90, 230, tint, 1.25 * smoothstep(0.25, 0.7, t))
		if t > 0.15 and randf() < dt * 40:
			m.ember(b.hero.rig.home + Vector2(randf_range(-130, 130), -randf() * 160), Vector2(randf_range(-30, 30), -randf_range(20, 90)), randf_range(1, 2.3), randf_range(0.4, 0.9), tint)
	elif _finished == 0:
		b.focus(Vector2(740, 330), 1.04)
	for i in _list.size():
		var q := _list[i]
		if once("born%d" % i, t >= q.born):
			m.bit(Magic.Kind.STAR, q.at, 64, 0.26, tint)
			m.smoke(q.at, 2, Color(.62, .86, 1), Vector2(10, 14), 0.3, 12, 36, 0.6)
			m.sparks(q.at, 6, tint, 200, 0.7, 3.2, INF, -PI / 2, TAU, 200)
		if t < q.go or q.hit:
			continue
		var to := q.target.center() + q.jitter
		var u := (t - q.go) / 0.19
		if not q.flying:
			q.flying = true
			m.ring(q.at, 44, tint, 0.2)
		q.now = q.at.lerp(to, Calc.clamp01(u * u * (0.35 + 0.65 * u)))
		b.light(q.now, 60, 170, tint, 1)
		if randf() < dt * 90:
			var p := m.bit(Magic.Kind.SMOKE, q.now, 7, 0.4, Color(.65, .88, 1))
			p.grow = 22
			p.alpha = 0.34
		m.bit(Magic.Kind.DOT, Magic.around(q.now, 8, 8), randf_range(1, 3), randf_range(0.15, 0.45), tint)
		if u >= 1:
			q.hit = true
			b.ice_hit(q.target, to)
			b.strike(q.target, 1.0 / _list.filter(func(x: Shard) -> bool: return x.target == q.target).size(), tint)
	if _finished == 0 and _list.all(func(q: Shard) -> bool: return q.hit):
		_finished = t
		b.shake = maxf(b.shake, 0.5)
	if _finished > 0:
		b.dim *= exp(-dt * 3)
		if t < _finished + 0.7:
			b.focus(Vector2(860, 350), 1.06)


func under(t: float, g: FxGroup) -> void:
	hero_rune(g, t, 150 * Calc.ease_out(Calc.clamp01(t / 0.4)), -t, smoothstep(0.05, 0.35, t) * (1 - smoothstep(1.15, 1.5, t)) * 0.8)


func over(t: float, g: FxGroup) -> void:
	for q in _list:
		if t < q.born or q.hit:
			continue
		var u := Calc.clamp01((t - q.born) / 0.2)
		var k := q.size * (Calc.ease_out(u) * 1.12 if u < 1 else 1.0)
		var aim := (q.target.center() + q.jitter - q.at).angle() + PI / 2
		var a := aim if q.flying else lerpf(-0.25 + 0.12 * sin(t * 3 + q.phase), aim, smoothstep(0.66, 0.94, t))
		var at := q.now if q.flying else q.at + Vector2(0, 5 * sin(t * 4 + q.phase))
		g.light("dot").quad(at, Vector2.ONE * 52 * k, 0, Color(.10, .34, .55, 0))
		if q.flying:
			g.light("dot").quad(at + Vector2(-sin(a), cos(a)) * 46, Vector2(11, 86), a, Color(.22, .55, .85, 0))
		g.solid("ice").quad(at, Vector2(13, 38) * k, a, Color.WHITE)

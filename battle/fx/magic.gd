class_name Magic
extends RefCounted
## Частинки, вибухи, блискавки, тріщини й лід. Рахує їхній рух і розкладає по шарах FxGroup.

const HOT := Color(1, .50, .14, 0)
const COLD := Color(.38, .80, 1, 0)
const VOLT := Color(.58, .62, 1, 0)
const GOLD := Color(1, .80, .42, 0)
const LIMIT := 700

enum Kind { DOT, SPARK, SMOKE, STAR, ICE, ROCK }

class Bit:
	var kind: Kind
	var at: Vector2
	var speed := Vector2.ZERO
	var gravity := 0.0
	var drag := 0.0
	var age := 0.0
	var life := 0.6
	var size := 6.0
	var grow := -1.0
	var color := Color.WHITE
	var alpha := 1.0
	var angle := randf() * TAU
	var spin := 0.0
	var floor_y := INF
	var flicker := false
	var pull := Vector2.INF

class Flame:
	var at: Vector2
	var size: float
	var ramp: String
	var life: float
	var age := 0.0
	var grain: float
	var kind := 1
	var rise := 0.0

class Pulse:
	var at: Vector2
	var radius: float
	var color: Color
	var power: float
	var life: float
	var height: float
	var age := 0.0

class Ring:
	var at: Vector2
	var radius: float
	var color: Color
	var life: float
	var flat: float
	var age := 0.0

class Wave:
	var at: Vector2
	var power: float
	var life: float
	var age := 0.0

class Mark:
	var kind: String
	var at: Vector2
	var radius: float
	var life: float
	var age := 0.0

class Bolt:
	var from: Vector2
	var to: Vector2
	var via := Vector2.INF
	var color: Color
	var width: float
	var life: float
	var rough: float
	var forks := 2
	var depth := 5
	var flare := true
	var age := 0.0
	var next := 0.0
	var path := PackedVector2Array()
	var branches: Array[PackedVector2Array] = []

class Spikes:
	var owner: Foe
	var at: Vector2
	var life := 1.35
	var age := 0.0
	var list: Array[Dictionary] = []

var bits: Array[Bit] = []
var flames: Array[Flame] = []
var pulses: Array[Pulse] = []
var waves: Array[Wave] = []
var rings: Array[Ring] = []
var decals: Array[Mark] = []
var bolts: Array[Bolt] = []
var spikes: Array[Spikes] = []
var time := 0.0


static func around(at: Vector2, x: float, y: float) -> Vector2:
	return at + Vector2(randf_range(-x, x), randf_range(-y, y))


func bit(kind: Kind, at: Vector2, size: float, life: float, color: Color) -> Bit:
	var b := Bit.new()
	b.kind = kind
	b.at = at
	b.size = size
	b.life = life
	b.color = color
	bits.append(b)
	return b


func ember(at: Vector2, speed: Vector2, size: float, life: float, color := HOT) -> void:
	var b := bit(Kind.DOT, at, size, life, color)
	b.speed = speed
	b.flicker = true


## Іскра, яку притягує точка: накопичення сили.
func gather(to: Vector2, radius: float, size: float, color: Color) -> void:
	bit(Kind.DOT, to + Vector2.from_angle(randf() * TAU) * radius, size, 0.35, color).pull = to


func sparks(at: Vector2, n: int, color: Color, fastest := 620.0, life := 0.7, size := 3.2, floor_y := INF, dir := -PI / 2, wide := TAU, gravity := 900.0) -> void:
	for i in n:
		var b := bit(Kind.SPARK, around(at, 10, 10), randf_range(1.4, size), randf_range(0.22, life), color)
		b.speed = Vector2.from_angle(dir + (randf() - 0.5) * wide) * randf_range(160, fastest)
		b.gravity = gravity
		b.drag = 1.6
		b.floor_y = floor_y


func chips(at: Vector2, n: int, kind: Kind, fastest: float, size: float, floor_y: float) -> void:
	for i in n:
		var b := bit(kind, around(at, 30, 24), randf_range(3.5, size), randf_range(0.6, 1.25), Color.WHITE)
		b.speed = Vector2.from_angle(-PI * randf()) * randf_range(150, fastest)
		b.gravity = 1350
		b.spin = randf_range(-12, 12)
		b.floor_y = floor_y


func smoke(at: Vector2, n: int, color: Color, spread := Vector2(30, 20), alpha := 0.5, size := 34.0, to := 88.0, life := 1.3, speed := 70.0, up := 90.0) -> void:
	for i in n:
		var b := bit(Kind.SMOKE, around(at, spread.x, spread.y), randf_range(minf(14, size), size), randf_range(minf(0.6, life), life), color)
		b.speed = Vector2(randf_range(-1, 1) * speed, -randf_range(10, up))
		b.drag = 1.7
		b.grow = randf_range(minf(46, to), to)
		b.alpha = alpha
		b.spin = randf_range(-1, 1)


func dust(at: Vector2, n := 5, dir := 0) -> void:
	for i in n:
		var s := dir if dir else (1 if i % 2 else -1)
		var b := bit(Kind.SMOKE, at + Vector2(s * randf() * 16, randf_range(-3, 4)), randf_range(6, 12), randf_range(0.35, 0.75), Color(.70, .54, .46))
		b.speed = Vector2(s * randf_range(30, 170), -randf_range(6, 46))
		b.drag = 3.4
		b.grow = randf_range(20, 44)
		b.alpha = 0.36
		b.spin = randf_range(-1, 1)


func pulse(at: Vector2, radius: float, color: Color, power: float, life := 0.4, height := 70.0) -> void:
	var p := Pulse.new()
	p.at = at
	p.radius = radius
	p.color = color
	p.power = power
	p.life = life
	p.height = height
	pulses.append(p)


func wave(at: Vector2, power := 1.0, life := 0.5) -> void:
	var w := Wave.new()
	w.at = at
	w.power = power
	w.life = life
	waves.append(w)


func ring(at: Vector2, radius: float, color: Color, life := 0.35, flat := 1.0) -> void:
	var r := Ring.new()
	r.at = at
	r.radius = radius
	r.color = color
	r.life = life
	r.flat = flat
	rings.append(r)


func flame(at: Vector2, size: float, ramp: String, life: float, kind := 1, rise := 0.0, delay := 0.0) -> void:
	var f := Flame.new()
	f.at = at
	f.size = size
	f.ramp = ramp
	f.life = life
	f.kind = kind
	f.rise = rise
	f.age = -delay
	f.grain = randf() * 9
	flames.append(f)


func burst(at: Vector2, size: float, ramp: String, life := 0.72) -> void:
	flame(at, size * 1.12, ramp, life)
	flame(at + Vector2(randf_range(-size, size) * 0.2, -size * 0.12), size * 0.8, ramp, life * 1.15, 1, 0, 0.07)


func decal(kind: String, at: Vector2, radius: float, life: float) -> void:
	var d := Mark.new()
	d.kind = kind
	d.at = at
	d.radius = radius
	d.life = life
	decals.append(d)


func cracks(at: Vector2, radius: float, life := 2.2) -> void:
	decal("crack", at, radius, life)
	decal("scorch", at, radius * 0.9, life * 1.5)


func bolt(from: Vector2, to: Vector2, color: Color, width := 9.0, life := 0.12, rough := 0.34, forks := 2, depth := 5, flare := true, via := Vector2.INF) -> void:
	var b := Bolt.new()
	b.from = from
	b.to = to
	b.color = color
	b.width = width
	b.life = life
	b.rough = rough
	b.forks = forks
	b.depth = depth
	b.flare = flare
	b.via = via
	bolts.append(b)


static func _jag(points: PackedVector2Array, rough: float, depth: int) -> PackedVector2Array:
	var p := points
	for d in depth:
		var q := PackedVector2Array([p[0]])
		for i in range(1, p.size()):
			var u := p[i - 1]
			var v := p[i]
			q.append((u + v) / 2 + (v - u).orthogonal() * (randf() - 0.5) * rough)
			q.append(v)
		p = q
	return p


## Крижані вістря навколо ніг ворога.
func freeze(foe: Foe, wide: float) -> void:
	for s in spikes:
		if s.owner == foe:
			return
	var s := Spikes.new()
	s.owner = foe
	s.at = foe.position
	for i in 9:
		var u := (i - 4) / 4.0 + randf_range(-0.06, 0.06)
		var front := i % 2 == 1
		s.list.append({
			"at": foe.position + Vector2(u * 128 * wide, (13 if front else -5) + randf_range(-3, 3)),
			"h": (74 + 66 * (1 - absf(u) * 0.7) * randf_range(0.75, 1.1)) * wide * (0.62 if front else 1.0),
			"w": randf_range(11, 17) * wide, "a": u * 0.55 + randf_range(-0.08, 0.08),
			"d": 0.03 + absf(u) * 0.10 + randf() * 0.04, "b": randf_range(0.84, 1.06), "front": front,
		})
	spikes.append(s)


func step(dt: float) -> void:
	time += dt
	for q in bits:
		q.age += dt
		q.speed.y += q.gravity * dt
		if q.drag > 0:
			q.speed *= exp(-q.drag * dt)
		if q.pull != Vector2.INF:
			var d := (q.pull - q.at).normalized()
			var u := q.age / q.life
			q.speed = d * (120 + 720 * u) + d.orthogonal() * -230 * (1 - u)
		q.at += q.speed * dt
		q.angle += q.spin * dt
		if q.at.y > q.floor_y:
			q.at.y = q.floor_y
			q.speed *= Vector2(0.55, -0.36)
			q.spin *= 0.5
	bits = bits.filter(func(q: Bit) -> bool: return q.age < q.life)
	if bits.size() > LIMIT:
		bits = bits.slice(bits.size() - LIMIT)
	for list: Array in [flames, pulses, waves, rings, decals, bolts]:
		var i := list.size() - 1
		while i >= 0:
			list[i].age += dt
			if list[i].age >= list[i].life:
				list.remove_at(i)
			i -= 1
	for b in bolts:
		if b.age < b.next:
			continue
		b.next = b.age + 0.034
		var line := PackedVector2Array([b.from, b.to]) if b.via == Vector2.INF else PackedVector2Array([b.from, b.via, b.to])
		b.path = _jag(line, b.rough, b.depth)
		b.branches.clear()
		var along := b.to - b.from
		for i in b.forks:
			var s := b.path[int(randf_range(0.15, 0.8) * b.path.size())]
			b.branches.append(_jag(PackedVector2Array([s, s + along.rotated(randf_range(-1.1, 1.1)) * randf_range(0.12, 0.34)]), b.rough, 4))
	for s in spikes:
		s.age += dt
		if s.age > s.life:
			for q in s.list:
				for i in 5:
					var c := bit(Kind.ICE, q.at + Vector2(sin(q.a), -cos(q.a)) * q.h * randf(), randf_range(3, 9), randf_range(0.4, 0.9), Color.WHITE)
					c.speed = Vector2(randf_range(-260, 260), -randf_range(40, 340))
					c.gravity = 1200
					c.spin = randf_range(-14, 14)
					c.floor_y = s.at.y + 4
			smoke(s.at + Vector2(0, -50), 9, Color(.72, .90, 1), Vector2(80, 40), 0.3, 34, 88, 0.8)
			sparks(s.at + Vector2(0, -60), 16, COLD, 420, 0.7, 3.2, INF, -PI / 2, TAU, 500)
	spikes = spikes.filter(func(s: Spikes) -> bool: return s.age <= s.life)


## Знаки на підлозі, під бійцями.
func draw_ground(g: FxGroup) -> void:
	for q in decals:
		var u := q.age / q.life
		var r := q.radius * Calc.ease_out(Calc.clamp01(q.age / 0.12))
		if q.kind == "crack":
			var e := 1 - smoothstep(0.25, 0.8, u)
			g.solid("crack").on_floor(q.at, r, 0, Color(e, e, e, e), 0.25)
		else:
			var a := 1 - smoothstep(0.55, 1.0, u)
			g.dark("scorch").on_floor(q.at, r * 1.05, 0.4, Color(.02 * a, .01 * a, .015 * a, .62 * a), 0.25)
	for q in rings:
		if q.flat < 1:
			var u := q.age / q.life
			g.light("ring").on_floor(q.at, q.radius * Calc.ease_out(u), 0, q.color * pow(1 - u, 1.5), q.flat)


func draw_spikes(g: FxGroup, front: bool) -> void:
	for s in spikes:
		for q in s.list:
			var u: float = (s.age - q.d) / 0.13
			if q.front != front or u <= 0:
				continue
			var grown: float = Calc.ease_out(u) * 1.1 if u < 1 else 1 + 0.1 * exp(-(u - 1) * 3) * cos((u - 1) * 6)
			var h: float = q.h * grown
			g.solid("ice").quad(q.at + Vector2(sin(q.a), -cos(q.a)) * h * 0.47, Vector2(q.w, h * 0.5), q.a, Color(q.b, q.b, q.b, 1))


## Усе, що летить поверх бійців.
func draw_front(g: FxGroup) -> void:
	var dot := g.light("dot")
	for q in flames:
		if q.age < 0:
			continue
		var u := q.age / q.life
		var r := q.size * (0.42 + 0.72 * Calc.ease_out(Calc.clamp01(u * 1.5)))
		g.flame(q.ramp, q.kind, q.at - Vector2(0, q.rise * u), Vector2(r, r), 0, u, q.grain, 1)
		if u < 0.3 and q.kind == 1:
			dot.quad(q.at, Vector2.ONE * q.size * 1.35, 0, _light(FxGroup.RAMP[q.ramp][1], (1 - u / 0.3) * 0.42))
	for q in bits:
		var u := q.age / q.life
		var a := q.alpha * (1 - u)
		var r := lerpf(q.size, q.grow, Calc.ease_out(u)) if q.grow > 0 else q.size
		match q.kind:
			Kind.DOT:
				dot.quad(q.at, Vector2(r, r) * 2.2, 0, _light(q.color, a * (0.6 + 0.4 * sin(time * 31 + q.angle) if q.flicker else 1.0)))
			Kind.SPARK:
				dot.quad(q.at, Vector2(clampf(q.speed.length() * 0.03, 3, 34) + r, r * 1.25), q.speed.angle(), _light(q.color, a * 1.5))
			Kind.SMOKE:
				var s: float = q.alpha * sin(PI * sqrt(u)) * 0.95
				g.dark("smoke").quad(q.at, Vector2(r, r), q.angle, Color(q.color.r * s, q.color.g * s, q.color.b * s, s))
			Kind.STAR:
				g.light("star").quad(q.at, Vector2(r, r), q.angle * 0.1, _light(q.color, sin(PI * u)))
			Kind.ICE:
				var s := 1 - smoothstep(0.7, 1.0, u)
				g.solid("ice").quad(q.at, Vector2(r * 0.55, r * 1.6), q.angle, Color(s, s, s, s))
			Kind.ROCK:
				var s := 1 - smoothstep(0.7, 1.0, u)
				g.solid("rock").quad(q.at, Vector2(r, r), q.angle, Color(s * 0.85, s * 0.8, s * 0.85, s))
	for q in rings:
		if q.flat >= 1:
			var u := q.age / q.life
			var r := q.radius * (0.15 + 0.85 * Calc.ease_out(u))
			g.light("ring").quad(q.at, Vector2(r, r), 0, _light(q.color, pow(1 - u, 1.4)))
	for q in bolts:
		if q.path.is_empty():
			continue
		var u := q.age / q.life
		var a := (1 - u * u) * randf_range(0.7, 1.0)
		var o := g.ribbon("bolt")
		o.line(q.path, q.width * 3.4, _light(q.color, a * 0.8), 0.8, 1)
		o.line(q.path, q.width, _light(Color(1, 1, 1.08), a * 1.2))
		for f in q.branches:
			o.line(f, q.width * 1.7, _light(q.color, a * 0.7), 1, 0.2)
			o.line(f, q.width * 0.5, _light(Color.WHITE, a), 1, 0.2)
		if q.flare:
			g.light("star").quad(q.to, Vector2.ONE * q.width * 9, randf(), _light(q.color, a))


static func _light(c: Color, k: float) -> Color:
	return Color(c.r * k, c.g * k, c.b * k, 0)


## Коло рун під ногами.
func rune_floor(g: FxGroup, at: Vector2, radius: float, turn: float, c: Color, k: float) -> void:
	if k <= 0:
		return
	g.light("rune").on_floor(at, radius, turn * 0.9, _light(c, k), 0.25)
	g.light("rune").on_floor(at, radius * 0.62, -turn * 1.4, _light(c, k * 0.7), 0.25)
	g.light("dot").on_floor(at, radius * 1.5, 0, _light(c, k * 0.32), 0.27)


## Коло рун перед долонею, видно майже збоку.
func rune_gate(g: FxGroup, at: Vector2, radius: float, turn: float, c: Color, k: float) -> void:
	if k <= 0:
		return
	var d := Vector2.from_angle(turn) * radius
	g.light("rune").put(Transform2D(Vector2(d.x * 0.3, d.y), Vector2(-d.y * 0.3, d.x), at), _light(c, k))

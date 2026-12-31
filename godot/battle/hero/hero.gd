class_name Hero
extends Figure
## Герой на сцені: програє кліпи й збирає видимі шари в одну сітку.

const ARMS := {
	"hang": {"up": "upN1", "fo": "foN1", "pau": "pauN", "rest": 106.0, "tilt": -0.75},
	"up": {"up": "upN3", "fo": "foN3"},
	"out": {"up": "upN4", "fo": "foreN", "pau": "pauN4", "rest": 0.0, "tilt": 15.8},
}

var rig: HeroRig
var pose: HeroPose
var clip_name := ""
var t := 0.0
var time := 0.0
var calm := 1.0

var _hair := Spring.new(120, 9)
var _hair_y := Spring.new(120, 10)
var _pouch := Spring.new(110, 7)
var _skirt := Spring.new(70, 8)
var _last := Vector2.INF
var _slots: Array[FigureMesh] = []


func _init() -> void:
	sheet = Sheet.read("res://battle/art/hero.json")
	rig = HeroRig.new(sheet)
	ground = rig.home.y
	for i in 12:
		_slots.append(FigureMesh.new())
	pose = rig.solve(0, 0, 1)


func play(name: String, to_enemy := NAN) -> void:
	clip_name = name
	rig.use(name, to_enemy)
	t = 0.0


func playing() -> bool:
	return not clip_name.is_empty()


func clip() -> Dictionary:
	return rig.clip


func step(dt: float) -> void:
	time += dt
	if playing():
		t += dt
		if t >= rig.clip.len:
			play("")
	calm = Calc.clamp01(1.0 - minf(t, rig.clip.len - t) * 6.0) if playing() else 1.0
	pose = rig.solve(t, time, calm)
	if _last != Vector2.INF and dt > 0.0:
		var v := (pose.neck - _last) / dt
		_hair.step(clampf(-v.x * 0.011, -11, 11) + sin(time * 2.1) * 1.7 + sin(time * 3.7 + 1.0) * 0.7, dt)
		_hair_y.step(clampf(-v.y * 0.012, -8, 8), dt)
		_pouch.step(clampf(-v.x * 0.022, -16, 16) + sin(time * 1.9 - 1.0) * 0.9, dt)
		_skirt.step(clampf(-v.x * 0.02, -14, 14) + sin(time * 1.6) * 2.2, dt)
	_last = pose.neck


func to_stage(p: Vector2) -> Vector2:
	return pose.root * p


func palm() -> Vector2:
	return to_stage(Calc.ray(pose.wrist_f, pose.fore_f + pose.hand_f - 12.0, 27.0))


func center() -> Vector2:
	return to_stage(pose.pelvis.lerp(pose.neck, 0.45))


## Шари від найдальшого до найближчого. Під час переходу шар нової пози лягає одразу на такий самий шар старої.
func build(out: FigureMesh) -> void:
	for s in _slots:
		s.clear()
	_draw_leg(_slots[1], pose.leg_f, 0.84, "")
	_draw_leg(_slots[3], pose.leg_n, 1.0, "N")
	for skin: Array in pose.skins:
		_draw_skin(skin[0], skin[1])
	for i in 9:
		out.append(_slots[i])
	_pin(out, "sword", pose.grip, pose.sword)
	out.append(_slots[9])
	out.part(sheet, pose.hand, pose.root * pose.hand_xf)
	out.append(_slots[11])


func _pin(o: FigureMesh, layer: String, at: Vector2, deg: float, shade := 1.0, alpha := 1.0) -> void:
	o.part(sheet, layer, pose.root * Calc.hook(at, deg, sheet.parts[layer].joint), shade, alpha)


## Шар між двома суглобами: повертається й трохи тягнеться вздовж кістки.
func _bone(o: FigureMesh, layer: String, a: Vector2, b: Vector2, shade := 1.0, alpha := 1.0) -> void:
	var p := sheet.parts[layer]
	var to := (b - a).angle()
	var rest := deg_to_rad(p.rest)
	var m := Transform2D(to, Vector2.ZERO) * Transform2D.IDENTITY.scaled(Vector2(a.distance_to(b) / p.length, 1.0)) * Transform2D(-rest, Vector2.ZERO)
	m.origin = a - m * p.joint
	o.quad(sheet, layer, pose.root * m, Vector2.from_angle(to - rest), shade, alpha)


func _draw_leg(o: FigureMesh, l: HeroPose.Leg, shade: float, side: String) -> void:
	_bone(o, "thigh" + side, l.hip, l.knee, shade)
	_pin(o, "foot" + side, l.ankle, l.sole, shade)
	_bone(o, "shin" + side, l.knee, l.ankle, shade)
	var bend := (l.thigh - sheet.parts["thigh" + side].rest + l.shin - sheet.parts["shin" + side].rest) / 2.0
	_pin(o, "knee" + side, l.knee, bend, shade)


func _draw_skin(name: String, alpha: float) -> void:
	var q: Dictionary = HeroPoses.DATA[name]
	var e: Dictionary = q.parts
	var m := HeroRig.measure(name)
	var arm: Dictionary = ARMS[e.arm]
	var p := pose
	var q_neck := Calc.vec(q.N)
	var q_pelvis := Calc.vec(q.P)
	var body_dir := Vector2.from_angle(deg_to_rad(p.chest_angle - m.sa))
	var front: bool = e.has("front")
	var top: bool = e.has("top")

	# Корпус: низ іде за тазом, верх за грудьми, сумка на пружині.
	var pouch_xf := Calc.turn(Vector2(q.pouch[0], q.pouch[1]), _pouch.x)
	var trunk := func(v: Vector2) -> Vector2:
		var w := smoothstep(q.pouch[2], q.pouch[2] + 22.0, v.y) * smoothstep(q.pouch[3] + 4.0, q.pouch[3] - 14.0, v.x)
		if w > 0.0:
			v = v.lerp(pouch_xf * v, w)
		var a := p.low(v - q_pelvis)
		var l := Calc.spin(v - q_neck, -m.sa)
		w = smoothstep(0.10, 0.70, 1.0 - l.y / m.sl)
		if w > 0.0:
			a = a.lerp(p.chest(Vector2(l.x * (1.0 + 0.014 * p.breath * w), l.y)), w)
		return p.root * a
	# Поли сорочки йдуть за стегнами й трохи відстають від руху.
	var flap := func(o: FigureMesh, layer: String, rest: float, thigh: float, hip: Vector2, band: Array, most: float) -> void:
		var d := clampf(Calc.wrap_deg(thigh - rest - p.pelvis_angle), -70, 70) * most + _skirt.x * 0.5
		o.grid(sheet, layer, 3, 7, Vector2.from_angle(deg_to_rad(p.pelvis_angle + d * 0.7)), func(v: Vector2) -> Vector2:
			var w := smoothstep(band[0], band[1], v.y)
			return p.root * p.low(hip + Calc.spin(v - hip, d * w) - q_pelvis), alpha)
	var plate := func(o: FigureMesh, layer: String, at: Vector2, angle: float, rest: float, tilt: float, f: float) -> void:
		_pin(o, layer, at, Calc.wrap_deg(angle - rest) * f + (p.chest_angle - tilt) * (1.0 - f), 1.0, alpha)

	var back := _slots[7] if front else _slots[0]
	var hand := sheet.parts[e.haF]
	_bone(back, e.upF, p.shoulder_f, p.elbow_f, 0.94, alpha)
	if name == "raise":
		var along: float = p.fore_f - sheet.parts[e.foF].rest
		var on_hilt := Calc.wrap_deg(p.sword - hand.blade - along) * 0.85 * smoothstep(0.0, 1.0, p.two_hands)
		_pin(_slots[9], e.haF, p.wrist_f, along + on_hilt, 0.97, alpha)
	else:
		var fix := -9.8 if name == "hit" else 3.5 if name == "lunge" else 0.0
		_pin(back, e.haF, p.wrist_f, p.fore_f + p.hand_f - hand.rest + fix, 0.97, alpha)
	_bone(back, e.foF, p.elbow_f, p.wrist_f, 0.97, alpha)
	if e.has("pauF"):
		plate.call(_slots[7] if front else _slots[6], e.pauF, p.shoulder_f, p.upper_f, q.uF, m.sa, 0.55)

	flap.call(_slots[2], e.skF, m.tF, p.leg_f.thigh, Calc.vec(q.HF), q.sk.F, 0.92)
	if e.has("skM"):
		flap.call(_slots[4], e.skM, (m.tF + m.tN) / 2.0, (p.leg_f.thigh + p.leg_n.thigh) / 2.0, q_pelvis, q.sk.M, 0.8)
	flap.call(_slots[4], e.skN, m.tN, p.leg_n.thigh, Calc.vec(q.HN), q.sk.N, 0.85)

	# Голова: волосся на потилиці й маківці ворушиться.
	var h := sheet.parts[e.head]
	var tilt: float = p.head - q.ha
	var head_xf := p.root * Calc.hook(p.neck, tilt, Calc.vec(e.neck) if e.has("neck") else q_neck)
	_slots[6 if top else 5].grid(sheet, e.head, 7, 7, Vector2.from_angle(deg_to_rad(tilt)), func(v: Vector2) -> Vector2:
		var w := smoothstep(0.60, 0.0, (v.x - h.org.x) / 80.0) * smoothstep(0.0, 44.0, v.y - h.org.y)
		return head_xf * (v + Vector2(_hair.x, _hair_y.x) * w), alpha)
	_slots[5 if top else 6].grid(sheet, e.body, 9, 10, body_dir, trunk, alpha)

	_bone(_slots[8], arm.up, p.shoulder_n, p.elbow_n, 1.0, alpha)
	if arm.has("pau"):
		plate.call(_slots[8], arm.pau, p.shoulder_n, p.upper_n, arm.rest, arm.tilt, 0.35)
	if e.has("scarf"):
		_slots[8].grid(sheet, e.scarf, 7, 4, body_dir, trunk, alpha)
	_bone(_slots[11], arm.fo, p.elbow_n, p.wrist_n, 1.0, alpha)

class_name HeroRig
extends RefCounted
## Скелет героя: з кліпу й часу рахує всі суглоби. Плащ не додавати: герой в обладунках.

const LEGS := {
	"N": {"thigh": 109.0, "shin": 108.6, "sole": 45.0, "at": 8.0, "toe": Vector2(-4, 43), "heel": Vector2(-4, 43)},
	"F": {"thigh": 108.0, "shin": 106.6, "sole": 36.0, "at": -4.0, "toe": Vector2(42, 35), "heel": Vector2(-10, 35)},
}
const FEET := {"N": -76.0, "F": 57.0}
const GROUPS := {
	"T": ["h", "sa", "sl", "pa"],
	"A": ["uN", "fN", "rel"],
	"B": ["uF", "fF", "hF", "two"],
	"H": ["ha"],
}
## Плечі, стегна й довжина рук беруться з тієї пози, яку зараз видно.
const BUILD := ["snx", "sny", "sfx", "sfy", "hnx", "hny", "hfx", "hfy", "lun", "lfn", "luf", "lff"]
const SWORD_LENGTH := 229.0

static var _measures: Dictionary = {}
static var _hilt: Vector2
static var _cache: Dictionary = {}

var sheet: Sheet
var home := Vector2(300, 532)
var scale := 0.70
var tracks: Dictionary = {}
var clip: Dictionary = {}
var distance := 266.0


func _init(s: Sheet) -> void:
	sheet = s
	if _measures.is_empty():
		_measure()


## Намальована поза -> числа скелета.
static func _measure() -> void:
	for n: String in HeroPoses.DATA:
		var q: Dictionary = HeroPoses.DATA[n]
		var v := func(k: String) -> Vector2: return Calc.vec(q[k])
		var d: Vector2 = v.call("N") - v.call("P")
		var sa := rad_to_deg(atan2(d.x, -d.y))
		var sn := Calc.spin(v.call("SN") - v.call("N"), -sa)
		var sf := Calc.spin(v.call("SF") - v.call("N"), -sa)
		var hn: Vector2 = v.call("HN") - v.call("P")
		var hf: Vector2 = v.call("HF") - v.call("P")
		_measures[n] = {
			"h": q.g - q.P[1], "sa": sa, "sl": d.length(), "pa": 0.0,
			"snx": sn.x, "sny": sn.y, "sfx": sf.x, "sfy": sf.y,
			"hnx": hn.x, "hny": hn.y, "hfx": hf.x, "hfy": hf.y,
			"uN": q.uN, "fN": q.fN, "rel": q.sw - q.fN,
			"lun": v.call("SN").distance_to(v.call("EN")), "lfn": v.call("EN").distance_to(v.call("WN")),
			"uF": q.uF, "fF": q.fF, "hF": q.hF,
			"luf": v.call("SF").distance_to(v.call("EF")), "lff": v.call("EF").distance_to(v.call("WF")),
			"two": q.two, "ha": q.ha,
			"tN": Calc.heading(v.call("HN"), v.call("KN")), "tF": Calc.heading(v.call("HF"), v.call("KF")),
		}
	_hilt = Calc.spin(Calc.vec(HeroPoses.DATA.raise.WF) - Vector2(1306, 33), 189.3)


static func measure(pose: String) -> Dictionary:
	return _measures[pose]


func use(name: String, to_enemy := NAN) -> void:
	if not is_nan(to_enemy):
		distance = to_enemy
	if name.is_empty():
		clip = {}
		tracks = {}
		return
	clip = HeroClips.DATA[name]
	if not _cache.has(name):
		_cache[name] = _bake(clip)
	tracks = _cache[name]


## Після правки кліпу криві рахуються наново.
static func forget() -> void:
	_cache.clear()


static func _bake(c: Dictionary) -> Dictionary:
	var out := {}
	for g: String in GROUPS:
		for channel: String in GROUPS[g]:
			var tr := Track.new()
			for k: Array in c[g]:
				var own: Dictionary = k[2] if k.size() > 2 else {}
				tr.add(k[0], own.get(channel, _measures[k[1]][channel]), k.size() > 3)
			out[channel] = tr.bake()
	var adv := Track.new()
	var off := Track.new()
	for k: Array in c.X:
		adv.add(k[0], k[1], k.size() > 3)
		off.add(k[0], k[2], k.size() > 3)
	out["adv"] = adv.bake()
	out["off"] = off.bake()
	return out


## Одна поза або короткий перехід між двома.
func skins(t: float) -> Array:
	if clip.is_empty():
		return [["stand", 1.0, 1.0]]
	var list: Array = clip.skin
	var i := 0
	while i < list.size() - 1 and t >= list[i + 1][0]:
		i += 1
	var s: Array = list[i]
	var u: float = (t - s[0]) / s[2] if i > 0 else 1.0
	if u < 1.0:
		return [[list[i - 1][1], 1.0 - smoothstep(0.5, 1.0, u), u], [s[1], smoothstep(0.0, 0.6, u), u]]
	return [[s[1], 1.0, 1.0]]


## Ступня або стоїть на місці, або летить дугою до наступної опори.
func foot(side: String, t: float) -> HeroPose.Foot:
	var f := HeroPose.Foot.new()
	f.x = FEET[side]
	for s: Array in clip.get("steps", []):
		if s[0] != side or t < s[1]:
			continue
		var to: float = s[3] * distance + s[4]
		var end_angle: float = s[6] if s.size() > 6 else 0.0
		if t >= s[2]:
			f.x = to
			f.angle = end_angle
			continue
		var u: float = (t - s[1]) / (s[2] - s[1])
		var e := u * u * (3.0 - 2.0 * u)
		f.lift = s[5] * sin(PI * pow(u, 0.85))
		var roll := ((34.0 if u < 0.5 else 12.0) * (1.0 - u) - 15.0 * u) if to >= f.x else 9.0
		f.angle = lerpf(f.angle, end_angle, e) + sin(PI * u) * roll * (1.0 if side == "F" else 0.35)
		f.x = lerpf(f.x, to, e)
		f.moving = true
		break
	return f


## Чиста функція: час -> усі суглоби. calm = 1 у стійці, 0 під час руху.
func solve(t: float, time: float, calm: float) -> HeroPose:
	var p := HeroPose.new()
	p.skins = skins(t)
	var first: Dictionary = _measures[p.skins[0][0]]
	var build := first
	var heel: float = HeroPoses.DATA[p.skins[0][0]].heel
	if p.skins.size() > 1:
		var u := smoothstep(0.0, 1.0, p.skins[1][2])
		var second: Dictionary = _measures[p.skins[1][0]]
		build = {}
		for n: String in BUILD:
			build[n] = lerpf(first[n], second[n], u)
		heel = lerpf(heel, HeroPoses.DATA[p.skins[1][0]].heel, u)
	var rest: Dictionary = _measures.stand
	var v := func(n: String) -> float: return tracks[n].at(t) if tracks.has(n) else rest.get(n, 0.0)

	var b := sin(time * 1.9)
	var b2 := sin(time * 1.9 - 0.8)
	var b3 := sin(time * 1.9 - 1.6)
	var slow := sin(time * 0.62)
	p.breath = calm * b
	p.root = Transform2D(0.0, Vector2.ONE * scale, 0.0, home)
	p.advance = v.call("adv") * distance + v.call("off") + calm * 2.4 * slow
	p.pelvis = Vector2(p.advance, -v.call("h") + calm * (1.4 + 1.4 * b2))
	p.pelvis_angle = v.call("pa")
	var lean: float = v.call("sa") + calm * (0.6 * b - 0.45 * slow)
	var spine: float = v.call("sl") + calm * 1.8 * b
	p.chest_angle = lean + calm * 0.5 * b2

	p.foot_n = foot("N", t)
	p.foot_f = foot("F", t)
	var hip_n := Vector2(build.hnx, build.hny)
	var hip_f := Vector2(build.hfx, build.hfy)
	# Таз опускається рівно настільки, щоб обидві ноги діставали до своєї опори.
	var drop := 0.0
	for q: Array in [[p.foot_n, LEGS.N, hip_n], [p.foot_f, LEGS.F, hip_f]]:
		var h := p.low(q[2])
		var a := _ankle(q[0], q[1], maxf(q[0].angle, heel))
		var reach: float = q[1].thigh + q[1].shin - 1.0
		var dx := a.x - h.x
		var need := a.y - h.y - sqrt(maxf(0.0, reach * reach - dx * dx))
		drop = 0.5 * (drop + need + Vector2(drop - need, 5.0).length())
	p.pelvis.y += drop
	p.leg_n = _leg(p.low(hip_n), p.foot_n, LEGS.N)
	p.leg_f = _leg(p.low(hip_f), p.foot_f, LEGS.F)

	p.neck = p.pelvis + Vector2(sin(deg_to_rad(lean)), -cos(deg_to_rad(lean))) * spine
	p.shoulder_n = p.chest(Vector2(build.snx, build.sny - calm * 1.2 * b))
	p.shoulder_f = p.chest(Vector2(build.sfx, build.sfy - calm * 1.2 * b))
	p.upper_n = v.call("uN") + calm * b2
	p.fore_n = v.call("fN") + calm * 1.5 * b3
	p.sword_to_arm = v.call("rel") + calm * 1.4 * sin(time * 1.9 - 2.1)
	p.sword = p.fore_n + p.sword_to_arm
	p.elbow_n = Calc.ray(p.shoulder_n, p.upper_n, build.lun)
	p.wrist_n = Calc.ray(p.elbow_n, p.fore_n, build.lfn)
	p.hand = "handA" if p.sword_to_arm > -24.0 else "handB" if p.sword_to_arm > -88.0 else "haN3"
	var hp := sheet.parts[p.hand]
	p.hand_xf = Calc.hook(p.wrist_n, Calc.wrap_deg(p.sword - hp.blade), hp.joint)
	p.grip = p.hand_xf * hp.grip
	p.tip = Calc.ray(p.grip, p.sword, SWORD_LENGTH)
	p.mid = Calc.ray(p.grip, p.sword, 70.0)

	p.upper_f = v.call("uF") + calm * 1.2 * b3
	p.fore_f = v.call("fF") + calm * 2.0 * sin(time * 1.9 - 2.2)
	p.elbow_f = Calc.ray(p.shoulder_f, p.upper_f, build.luf)
	p.wrist_f = Calc.ray(p.elbow_f, p.fore_f, build.lff)
	p.two_hands = v.call("two")
	if p.two_hands > 0.001:
		_grab_hilt(p, build.luf, build.lff)
	p.hand_f = v.call("hF")
	p.head = v.call("ha") + calm * (0.9 * sin(time * 1.9 - 1.1) + 1.3 * slow)
	return p


## Кісточка ступні, що спирається на носок (кут > 0) або на п'яту.
static func _ankle(f: HeroPose.Foot, leg: Dictionary, angle: float) -> Vector2:
	var pivot: Vector2 = leg.toe if angle >= 0.0 else leg.heel
	return Vector2(f.x, leg.at - leg.sole - f.lift) + pivot - Calc.spin(pivot, angle)


static func _leg(hip: Vector2, f: HeroPose.Foot, leg: Dictionary) -> HeroPose.Leg:
	var out := HeroPose.Leg.new()
	var reach: float = leg.thigh + leg.shin - 0.4
	var angle := f.angle
	if _ankle(f, leg, angle).distance_to(hip) > reach:
		var hi := 60.0
		for i in 14:
			var m := (angle + hi) / 2.0
			if _ankle(f, leg, m).distance_to(hip) > reach:
				angle = m
			else:
				hi = m
		angle = hi
	var a := _ankle(f, leg, angle)
	var d := a - hip
	var far := d.length()
	if far > reach:
		a = hip + d / far * reach
		far = reach
	far = maxf(far, 40.0)
	var bend := acos(clampf((leg.thigh ** 2 + far * far - leg.shin ** 2) / (2.0 * leg.thigh * far), -1.0, 1.0))
	var thigh := (a - hip).angle() - bend
	out.hip = hip
	out.knee = hip + Vector2.from_angle(thigh) * leg.thigh
	out.ankle = a
	out.thigh = rad_to_deg(thigh)
	out.shin = Calc.heading(out.knee, a)
	out.sole = angle
	return out


## Друга рука береться за руків'я: лікоть рахує зворотна кінематика.
func _grab_hilt(p: HeroPose, l1: float, l2: float) -> void:
	var target := p.grip + Calc.spin(_hilt, p.sword)
	var d := clampf(p.shoulder_f.distance_to(target), absf(l1 - l2) + 2.0, l1 + l2 - 0.5)
	var bend := rad_to_deg(acos(clampf((l1 * l1 + d * d - l2 * l2) / (2.0 * l1 * d), -1.0, 1.0)))
	var elbow := Calc.ray(p.shoulder_f, Calc.heading(p.shoulder_f, target) + bend, l1)
	var wrist := Calc.ray(elbow, Calc.heading(elbow, target), l2)
	var k := smoothstep(0.0, 1.0, p.two_hands)
	p.elbow_f = p.elbow_f.lerp(elbow, k)
	p.wrist_f = p.wrist_f.lerp(wrist, k)
	p.upper_f = Calc.heading(p.shoulder_f, p.elbow_f)
	p.fore_f = Calc.heading(p.elbow_f, p.wrist_f)

extends "res://studio/puppet.gd"
## Герой: намальовані пози, кути рук і корпуса, кроки.

const TITLES := {"slash": "Удар мечем", "spear": "Закляття з долоні", "shards": "Закляття над головою", "spark": "Блискавка з меча", "meteor": "Велике закляття",
	"hurtBig": "Сильний удар по герою", "hurtSmall": "Слабкий удар по герою", "cheer": "Перемога", "dodge": "Ухилення", "guard": "Захист"}
const ROWS := [["skin", "Малюнок"], ["T", "Корпус"], ["H", "Голова"], ["A", "Рука з мечем"], ["B", "Вільна рука"], ["X", "Рух уперед"], ["steps", "Кроки"]]
const POSES := [["stand", "Стійка"], ["raise", "Меч угорі"], ["lunge", "Випад"], ["hit", "Удар прийнято"], ["cast", "Чари"]]
const CHANNELS := {"h": ["Висота таза", 120, 260], "sa": ["Нахил корпуса", -60, 60], "sl": ["Довжина спини", 100, 190], "pa": ["Нахил таза", -45, 45],
	"uN": ["Плече", -400, 400], "fN": ["Передпліччя", -400, 400], "rel": ["Меч до руки", -200, 120],
	"uF": ["Плече", -500, 400], "fF": ["Передпліччя", -500, 400], "hF": ["Кисть", -90, 90], "two": ["Тримає меч двома", 0, 1], "ha": ["Нахил голови", -60, 60]}

var _calm := 0.0


func _init(b: Battle) -> void:
	battle = b
	figure = b.hero
	file = HeroClips.PATH
	data = HeroClips.DATA
	clip = "slash"


func title(name: String) -> String:
	return TITLES.get(name, name)


func rows() -> Array:
	return ROWS.filter(func(q: Array) -> bool: return now().has(q[0]))


func changed() -> void:
	HeroRig.forget()


func _hero() -> Hero:
	return figure as Hero


func show_at(t: float) -> void:
	var h := _hero()
	var foe := battle.foes[0]
	var far := NAN
	if now().has("reach"):
		far = (foe.home.x + (0.0 if foe is Golem else 74.0) - h.rig.home.x) / h.rig.scale - now().reach
	elif now().X.any(func(k: Array) -> bool: return k[1] != 0):
		far = 266.0
	h.clip_name = clip
	h.rig.use(clip, far)
	h.t = clampf(t, 0, now().len - .0001)
	h.step(0)


func advance(dt: float) -> void:
	_hero().step(dt)


func _seen(t: float) -> String:
	return _hero().rig.skins(t)[-1][0]


func handles() -> Array:
	var h := _hero()
	var p := h.pose
	var s := func(v: Vector2) -> Vector2: return h.to_stage(v)
	var out := [
		{"id": "pelvis", "title": "Таз", "kind": "move", "at": s.call(p.pelvis)},
		{"id": "sa", "title": "Корпус", "kind": "turn", "at": s.call(p.neck), "pivot": s.call(p.pelvis)},
		{"id": "ha", "title": "Голова", "kind": "turn", "at": s.call(Calc.ray(p.neck, p.head - 84, 74)), "pivot": s.call(p.neck)},
		{"id": "uN", "title": "Лікоть", "kind": "turn", "at": s.call(p.elbow_n), "pivot": s.call(p.shoulder_n)},
		{"id": "fN", "title": "Рука з мечем", "kind": "turn", "at": s.call(p.wrist_n), "pivot": s.call(p.elbow_n)},
		{"id": "rel", "title": "Меч", "kind": "turn", "at": s.call(p.grip.lerp(p.tip, .72)), "pivot": s.call(p.grip)},
		{"id": "foot_N", "title": "Ближня нога", "kind": "move", "at": s.call(p.leg_n.ankle)},
		{"id": "foot_F", "title": "Дальня нога", "kind": "move", "at": s.call(p.leg_f.ankle)}]
	if p.two_hands < .5:
		out.append_array([
			{"id": "uF", "title": "Лікоть", "kind": "turn", "at": s.call(p.elbow_f), "pivot": s.call(p.shoulder_f)},
			{"id": "fF", "title": "Вільна рука", "kind": "turn", "at": s.call(p.wrist_f), "pivot": s.call(p.elbow_f)},
			{"id": "hF", "title": "Долоня", "kind": "turn", "at": s.call(Calc.ray(p.wrist_f, p.fore_f + p.hand_f, 46)), "pivot": s.call(p.wrist_f)}])
	return out


func drag(h: Dictionary, from: Vector2, to: Vector2, t: float) -> void:
	var move := (to - from) / _hero().rig.scale
	match h.id:
		"pelvis":
			_shift("T", {"h": -move.y}, t)
			var i := add_key("X", t)
			now().X[i][2] = snappedf(now().X[i][2] + move.x, .1)
		"foot_N", "foot_F":
			_foot(h.id[-1], move, t)
		"uN":
			var d := swing(h.pivot, from, to)
			_shift("A", {"uN": d, "fN": d}, t)
		"fN", "rel":
			_shift("A", {h.id: swing(h.pivot, from, to)}, t)
		"uF":
			var d := swing(h.pivot, from, to)
			_shift("B", {"uF": d, "fF": d}, t)
		"fF", "hF":
			_shift("B", {h.id: swing(h.pivot, from, to)}, t)
		"sa":
			_shift("T", {"sa": swing(h.pivot, from, to)}, t)
		"ha":
			_shift("H", {"ha": swing(h.pivot, from, to)}, t)
	changed()


func _shift(group: String, by: Dictionary, t: float) -> void:
	var i := add_key(group, t)
	var k: Array = now()[group][i]
	if k.size() < 3:
		k.append({})
	for c: String in by:
		k[2][c] = snappedf(_value(k, c) + by[c], .1)


static func _value(k: Array, channel: String) -> float:
	return (k[2] as Dictionary).get(channel, HeroRig.measure(k[1])[channel]) if k.size() > 2 else HeroRig.measure(k[1])[channel]


## Нога, що летить, міняє свій крок. Нога, що стоїть, міняє місце останнього кроку.
func _foot(side: String, move: Vector2, t: float) -> void:
	var last: Array = []
	for k: Array in now().get("steps", []):
		if k[0] == side and k[1] <= t:
			last = k
	if last.is_empty():
		return
	last[4] = snappedf(last[4] + move.x, .1)
	if t < last[2]:
		last[5] = snappedf(maxf(0, last[5] - move.y), .1)


func add_key(row: String, t: float) -> int:
	t = snappedf(t, .005)
	if row == "steps":
		var steps: Array = now().steps
		var side := "N"
		if steps and steps[-1][0] == "N":
			side = "F"
		var x := _hero().pose.foot_n.x if side == "N" else _hero().pose.foot_f.x
		steps.append([side, t, snappedf(minf(t + .22, now().len), .005), 0.0, snappedf(x, .1), 24.0])
		steps.sort_custom(func(a: Array, b: Array) -> bool: return a[1] < b[1])
		return steps.find_custom(func(k: Array) -> bool: return k[1] == t and k[0] == side)
	var slot := _slot(row, t)
	if slot[1]:
		return slot[0]
	var k: Array
	if row == "skin":
		k = [t, _seen(t), .08]
	elif row == "X":
		k = [t, snappedf(_track("adv", t), .001), snappedf(_track("off", t), .1)]
	else:
		var own := {}
		for c: String in HeroRig.GROUPS[row]:
			own[c] = snappedf(_track(c, t), .1)
		k = [t, _seen(t), own]
	now()[row].insert(slot[0], k)
	changed()
	return slot[0]


func _track(channel: String, t: float) -> float:
	_hero().rig.use(clip)
	return _hero().rig.tracks[channel].at(t)


func fields(row: String, i: int) -> Array:
	var len_: float = now().len
	match row:
		"skin":
			var out := [["Малюнок", [1], POSES]]
			if i > 0:
				out.append(["Перехід, с", [2], 0.02, 0.4, .005])
			return out
		"X":
			return [["Шлях до ворога", [1], -1.0, 1.5, .01], ["Зсув", [2], -300, 300, .5], ["Різка зупинка", [3], [["", "Ні"], ["c", "Так, мить удару"]]]]
		"steps":
			return [["Нога", [0], [["N", "Ближня"], ["F", "Дальня"]]], ["Відрив", [1], 0, len_, .005], ["Опора", [2], 0, len_, .005], ["Шлях до ворога", [3], 0, 1, .01],
				["Місце", [4], -500, 500, 1], ["Висота", [5], 0, 160, 1]]
	var out := [["Взято з пози", [1], POSES]]
	for c: String in HeroRig.GROUPS[row]:
		out.append([CHANNELS[c][0], [2, c], CHANNELS[c][1], CHANNELS[c][2], .05 if c == "two" else .1])
	out.append(["Різка зупинка", [3], [["", "Ні"], ["c", "Так, мить удару"]]])
	return out


func read(row: String, i: int, path: Array) -> Variant:
	var k: Array = now()[row][i]
	if path.size() == 2:
		return _value(k, path[1])
	if path[0] >= k.size():
		return ""
	return k[path[0]]


func write(row: String, i: int, path: Array, v: Variant) -> void:
	var k: Array = now()[row][i]
	if path[0] == 3 and row != "steps":
		if k.size() < 3:
			k.append({})
		k.resize(4 if v else 3)
		if v:
			k[3] = v
	elif path.size() == 2:
		if k.size() < 3:
			k.append({})
		k[2][path[1]] = snappedf(v, .01)
	elif path[0] == 1 and row in ["T", "A", "B", "H"]:
		# Інша поза-основа, але видимі кути лишаються на місці.
		var own := {}
		for c: String in HeroRig.GROUPS[row]:
			own[c] = snappedf(_value(k, c), .1)
		k[1] = v
		if k.size() < 3:
			k.append({})
		k[2] = own
	else:
		k[path[0]] = v
	changed()


func trouble() -> String:
	var bad := super()
	if bad:
		return bad
	var rig := _hero().rig
	rig.use("")
	var stand := rig.solve(0, 0, 0)
	rig.use(clip, 266)
	var last := rig.solve(now().len, 0, 0)
	if last.tip.distance_to(stand.tip) > .5 or absf(last.advance) > .5:
		return "Наприкінці герой має повернутися в стійку, інакше в бою він смикнеться"
	return ""

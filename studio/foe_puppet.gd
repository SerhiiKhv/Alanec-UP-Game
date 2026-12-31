extends "res://studio/puppet.gd"
## Вороги: голем і тінь мають кути частин, решта перемикає шість намальованих поз.

const MOVES := {"strike": "Удар", "cast": "Чари", "mend": "Лікування", "brace": "Щит", "hurt": "Удар прийнято", "dodge": "Ухилення",
	"golemHit": "Удар", "golemHurt": "Удар прийнято", "golemBrace": "Щит", "golemDodge": "Ухилення", "shadeHit": "Удар", "shadeHurt": "Удар прийнято", "shadeDodge": "Ухилення"}
## назва, від, до, спокій
const CHANNELS := {"pose": ["Малюнок", 0, 5, 0], "adv": ["Рух до героя", -1, 1.3, 0], "hipY": ["Таз униз", -60, 80, 0], "torso": ["Корпус", -60, 60, 0],
	"armUL": ["Ліве плече", -180, 220, 0], "armFL": ["Лівий кулак", -180, 180, 0], "armUR": ["Праве плече", -180, 180, 0], "armFR": ["Правий кулак", -180, 180, 0],
	"footLy": ["Ліва нога", -120, 0, 0], "footRy": ["Права нога", -120, 0, 0], "lift": ["Висота польоту", -40, 120, 0], "rot": ["Нахил тіла", -60, 60, 0],
	"head": ["Голова", -60, 60, 0], "armU": ["Плече", -180, 180, 0], "armF": ["Лезо", -180, 180, 0], "fade": ["Видимість", 0, 1, 1], "glow": ["Сяйво", 0, 2, 0]}
const HAS := {"TANK": ["adv", "hipY", "torso", "armUL", "armFL", "armUR", "armFR", "footLy", "footRy", "glow"], "GRUNT": ["adv", "lift", "rot", "head", "armU", "armF", "fade", "glow"]}
const POSES := [[0, "Спокій"], [1, "Стійка"], [2, "Замах"], [3, "Випад"], [4, "Удар прийнято"], [5, "Чари"]]
const SHAPES := [["", "Рівномірно"], ["s", "Плавно"], ["i", "Розгін"], ["o", "Гальмування"]]

var _role := ""


func _init(b: Battle) -> void:
	battle = b
	figure = b.foes[0]
	_role = b.foes[0].role
	file = FoeClips.PATH
	data = FoeClips.DATA
	clip = names()[0]


func names() -> Array:
	var out := []
	for c: String in (figure as Foe).clips().values():
		if not out.has(c):
			out.append(c)
	return out


func title(name: String) -> String:
	return MOVES.get(name, name)


func _all() -> Array:
	return HAS.get(_role, ["pose", "adv", "glow"])


func rows() -> Array:
	return _all().filter(func(c: String) -> bool: return now().has(c)).map(func(c: String) -> Array: return [c, CHANNELS[c][0]])


func spare() -> Array:
	return _all().filter(func(c: String) -> bool: return not now().has(c)).map(func(c: String) -> Array: return [c, CHANNELS[c][0]])


func _foe() -> Foe:
	return figure as Foe


func show_at(t: float) -> void:
	var f := _foe()
	f.clip = clip
	f.attacking = clip in ["strike", "golemHit", "shadeHit"]
	f.t = clampf(t, 0, now().len - .0001)
	f.step(0, battle.hero.rig.home)
	if f is Posed:
		(f as Posed)._age = 1


func advance(dt: float) -> void:
	_foe().step(dt, battle.hero.rig.home)


func handles() -> Array:
	var f := _foe()
	var out := [{"id": "adv", "title": "Рух до героя", "kind": "move", "at": f.at + Vector2(0, 14)}]
	if f is Golem:
		var b := (f as Golem).bones
		var tip := func(n: String) -> Vector2:
			var p := f.sheet.parts[n]
			return b[n] * (p.org + p.size * Vector2(.5, .82))
		out.append_array([
			{"id": "hipY", "title": "Таз", "kind": "move", "at": b.pelvis * Vector2(320, 300)},
			{"id": "torso", "title": "Корпус", "kind": "turn", "at": b.torso * Vector2(320, 80), "pivot": b.pelvis * Vector2(320, 246)},
			{"id": "armUL", "title": "Ліве плече", "kind": "turn", "at": b.armUL * Vector2(128, 238), "pivot": b.torso * Vector2(152, 112)},
			{"id": "armFL", "title": "Лівий кулак", "kind": "turn", "at": tip.call("armFL"), "pivot": b.armUL * Vector2(128, 238)},
			{"id": "armUR", "title": "Праве плече", "kind": "turn", "at": b.armUR * Vector2(512, 212), "pivot": b.torso * Vector2(442, 112)},
			{"id": "armFR", "title": "Правий кулак", "kind": "turn", "at": tip.call("armFR"), "pivot": b.armUR * Vector2(512, 212)},
			{"id": "footLy", "title": "Ліва нога", "kind": "move", "at": tip.call("shinL")},
			{"id": "footRy", "title": "Права нога", "kind": "move", "at": tip.call("shinR")}])
	elif f is Shade:
		var s := f as Shade
		var elbow := s._base * (s._arm * Shade.ELBOW)
		out.append_array([
			{"id": "lift", "title": "Висота", "kind": "move", "at": s.warp(Vector2(205, 300))},
			{"id": "rot", "title": "Нахил тіла", "kind": "turn", "at": s.warp(Vector2(196, 150)), "pivot": s._base * Vector2(200, 260)},
			{"id": "head", "title": "Голова", "kind": "turn", "at": s.warp(Vector2(190, 40)), "pivot": s._base * Shade.NECK},
			{"id": "armU", "title": "Лікоть", "kind": "turn", "at": elbow, "pivot": s._base * Shade.SHOULDER},
			{"id": "armF", "title": "Лезо", "kind": "turn", "at": s.blade[1], "pivot": elbow}])
	return out


func drag(h: Dictionary, from: Vector2, to: Vector2, t: float) -> void:
	var f := _foe()
	var by := swing(h.pivot, from, to) if h.kind == "turn" else 0.0
	match h.id:
		"adv":
			var v := f.ch("adv")
			var hero_x := battle.hero.rig.home.x
			var way := hero_x + (f.reach * (f.size / .585 if f is Golem else 1.0)) - f.home.x
			var x := clampf(f.at.x + to.x - from.x, hero_x + 40, f.home.x + 250)
			by = ((x - f.home.x) / way if x < f.home.x else -(x - f.home.x) / 250) - v
		"hipY", "footLy", "footRy":
			by = (to.y - from.y) / f.size
		"lift":
			by = from.y - to.y
	if not now().has(h.id):
		add_row(h.id)
	var i := add_key(h.id, t)
	var c: Array = CHANNELS[h.id]
	now()[h.id][i][1] = snappedf(clampf(now()[h.id][i][1] + by, c[1], c[2]), .001 if h.id == "adv" else .1)


func add_row(row: String) -> void:
	var rest: float = CHANNELS[row][3]
	now()[row] = [[0.0, rest], [now().len, rest, "s"]]


func add_key(row: String, t: float) -> int:
	t = snappedf(t, .005)
	var slot := _slot(row, t)
	if slot[1]:
		return slot[0]
	var f := _foe()
	f.clip = clip
	f.t = t
	now()[row].insert(slot[0], [t, float(f._pose()) if row == "pose" else snappedf(f.ch(row, CHANNELS[row][3]), .001)] + ([] if row == "pose" else ["s"]))
	return slot[0]


func fields(row: String, _i: int) -> Array:
	var c: Array = CHANNELS[row]
	if row == "pose":
		return [["Малюнок", [1], POSES]]
	return [[c[0], [1], c[1], c[2], .01 if c[2] <= 2 else .1], ["Перехід сюди", [2], SHAPES]]


func read(row: String, i: int, path: Array) -> Variant:
	var k: Array = now()[row][i]
	return k[path[0]] if path[0] < k.size() else ""


func write(row: String, i: int, path: Array, v: Variant) -> void:
	var k: Array = now()[row][i]
	if path[0] == 2:
		k.resize(3 if v else 2)
		if v:
			k[2] = v
	else:
		k[path[0]] = v

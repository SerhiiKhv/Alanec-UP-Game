extends SceneTree
## godot --headless --path godot --script res://tests/run.gd
## Рухи героя мають збігатися з затвердженим прикладом, ступні стояти, суглоби не вивертатись.

var failed := 0


func check(ok: bool, text: String) -> void:
	if not ok:
		failed += 1
		printerr("ПОМИЛКА: ", text)


func _init() -> void:
	hero_matches_reference()
	hero_stands_firm()
	print("Тести пройдено" if failed == 0 else "Помилок: %d" % failed)
	quit(1 if failed else 0)


func hero_matches_reference() -> void:
	var ref: Dictionary = JSON.parse_string(FileAccess.get_file_as_string("res://tests/reference.json"))
	var rig := HeroRig.new(Sheet.read("res://battle/art/hero.json"))
	var worst := 0.0
	for name: String in ref.clips:
		rig.use(name, ref.D)
		for q: Dictionary in ref.clips[name].poses:
			var p := rig.solve(q.t, 0, 0)
			var now := {
				"pelvis": p.pelvis, "neck": p.neck, "elbowSword": p.elbow_n, "handSword": p.wrist_n, "swordTip": p.tip,
				"elbowFree": p.elbow_f, "handFree": p.wrist_f, "kneeNear": p.leg_n.knee, "ankleNear": p.leg_n.ankle,
				"kneeFar": p.leg_f.knee, "ankleFar": p.leg_f.ankle,
			}
			for k: String in now:
				var d: float = now[k].distance_to(Calc.vec(q[k]))
				worst = maxf(worst, d)
				check(d < 0.5, "%s %.3f %s: %.2f px" % [name, q.t, k, d])
			check(p.skins.size() == q.skins.size() and p.skins[0][0] == q.skins[0][0], "%s %.3f: видима поза" % [name, q.t])
	print("Герой проти прикладу: найбільша різниця %.3f px" % worst)


func hero_stands_firm() -> void:
	var rig := HeroRig.new(Sheet.read("res://battle/art/hero.json"))
	var stand := rig.solve(0, 0, 0)
	for name: String in HeroClips.DATA:
		rig.use(name, 266)
		var plant := {}
		var t := 0.0
		while t <= rig.clip.len:
			var p := rig.solve(t, 0, 0)
			check(p.tip.is_finite() and p.wrist_f.is_finite(), "%s %.2f: число" % [name, t])
			for q: Array in [["N", p.foot_n, p.leg_n], ["F", p.foot_f, p.leg_f]]:
				var f: HeroPose.Foot = q[1]
				if f.moving:
					plant.erase(q[0])
					continue
				var pivot: Vector2 = HeroRig.LEGS[q[0]].toe if q[2].sole >= 0 else HeroRig.LEGS[q[0]].heel
				var on: Vector2 = q[2].ankle + Calc.spin(pivot, q[2].sole)
				if plant.has(q[0]):
					check(on.distance_to(plant[q[0]]) < 0.5, "%s %.2f: ступня %s ковзає" % [name, t, q[0]])
				else:
					plant[q[0]] = on
			var elbow := Calc.wrap_deg(p.fore_n - p.upper_n)
			check(elbow > -55 and elbow < 41, "%s %.2f: лікоть %.0f" % [name, t, elbow])
			t += 1.0 / 120
		var last := rig.solve(rig.clip.len, 0, 0)
		check(last.tip.distance_to(stand.tip) < 0.5, name + ": кінець не збігається зі стійкою")

extends SceneTree
## godot --headless --path . --script res://tests/run.gd
## Сцени бійців: усі потрібні рухи є, мить удару позначено, ступні стоять, меч торкається цілі, рух закінчується стійкою.

const HERO := ["idle", "slash", "spear", "shards", "spark", "meteor", "hurtBig", "hurtSmall", "cheer", "dodge", "guard"]
const FOE := ["strike", "cast", "mend", "brace", "hurt", "dodge"]

var failed := 0


func check(ok: bool, text: String) -> void:
	if not ok:
		failed += 1
		printerr("ПОМИЛКА: ", text)


## Зауваження до вигляду: збірку не зупиняє, бо рухи править власник.
func note(ok: bool, text: String) -> void:
	if not ok:
		print("ЗАУВАЖЕННЯ: ", text)


func _init() -> void:
	await process_frame
	hero()
	foes()
	print("Тести пройдено" if failed == 0 else "Помилок: %d" % failed)
	quit(1 if failed else 0)


func hero() -> void:
	var h: Variant = load("res://battle/hero/hero.tscn").instantiate()
	h.position = Vector2(300, 532)
	h.scale = Vector2(.7, .7)
	root.add_child(h)
	for n: String in HERO:
		check(h.player.has_animation(n), "герой не має руху " + n)
		tracks(h, n)
	for n: String in HERO.slice(1):
		for way: float in [250.0, 420.0, 640.0]:
			h.player.play("idle")
			h.player.advance(0)
			h.charge(n, h.home.x + (way + h.reach) * h.scale.x)
			var a: Animation = h.player.get_animation(n)
			var hit := a.get_marker_time("hit") if a.has_marker("hit") else -1.0
			var stand := [Vector2.INF, Vector2.INF]
			var slip := 0.0
			var t := 0.0
			while t < a.length - .02:
				h.step(1.0 / 120)
				t += 1.0 / 120
				check(h.tip().is_finite(), "%s %.2f: число" % [n, t])
				if t < .15:
					continue
				for i in 2:
					var at: Vector2 = h.foot_on_floor(i)
					if h.lift(i) < 1.5:
						if stand[i] != Vector2.INF:
							slip = maxf(slip, at.distance_to(stand[i]))
						stand[i] = at if stand[i] == Vector2.INF else stand[i]
					else:
						stand[i] = Vector2.INF
				if n == "slash" and absf(t - hit) < .005:
					note(absf(h.tip().x - (h.home.x + (way + h.reach) * h.scale.x)) < 90, "меч не дістає цілі: шлях %d, різниця %.0f" % [way, h.tip().x - (h.home.x + (way + h.reach) * h.scale.x)])
			note(slip < 14, "%s: ступня ковзає на %.1f" % [n, slip])
			for i in 30:
				h.step(1.0 / 60)
			check(not h.playing(), n + ": не повернувся до спокою")
	h.free()


func foes() -> void:
	for role: String in ["TANK", "GRUNT", "ASSASSIN", "BERSERK", "BOSS", "EMBER", "FROST", "HEALER", "MAGE"]:
		var m: Variant = load("res://battle/foes/foe.gd").make(role)
		root.add_child(m)
		m.settle_at(Vector2(900, 530), 1)
		for what: String in FOE:
			var n: String = m.stand_ins.get(StringName(what), StringName(what))
			check(m.player.has_animation(n), "%s не має руху %s" % [role, n])
			tracks(m, n)
			m.act(what)
			check(m.playing(), "%s: %s не почався" % [role, what])
			if what == "strike":
				check(m.beat() > .1, role + ": немає маркера hit")
				var near := INF
				for i in 400:
					m.step(1.0 / 120, Vector2(300, 532))
					near = minf(near, m.position.x)
				note(near < 700, role + ": не підходить до героя")
			else:
				for i in 300:
					m.step(1.0 / 60, Vector2(300, 532))
			check(not m.playing(), "%s: %s не закінчується" % [role, what])
			check(m.position.distance_to(m.home) < 1, "%s: %s не повертає на місце" % [role, what])
		m.die()
		for i in 120:
			m.step(1.0 / 60, Vector2(300, 532))
		check(m.gone(), role + ": не зникає")
		m.free()


## Кожна доріжка має вести до справжнього вузла.
func tracks(f: Node, n: String) -> void:
	var a: Animation = f.get_node("AnimationPlayer").get_animation(n)
	for i in a.get_track_count():
		var path := a.track_get_path(i)
		check(f.has_node(NodePath(path.get_concatenated_names())), "%s: доріжка веде в нікуди: %s" % [n, path])

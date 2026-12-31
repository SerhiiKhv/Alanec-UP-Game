extends SceneTree
## godot --headless --path godot --script res://tests/soak.gd
## Багато дій поспіль за різної частоти кадрів: бій не зависає, числа скінченні, кожен удар рахується один раз.

const EXPECT := {"slash": 1, "spear": 1, "shards": 5, "spark": 1, "meteor": 2, "golem": 1, "shade": 1, "win": 0}
const BEATS := [1.0 / 60, 1.0 / 60, 1.0 / 30, 1.0 / 120, 0.05]


func _init() -> void:
	await process_frame
	var b: Battle = load("res://battle/colosseum.tscn").instantiate()
	root.add_child(b)
	await process_frame
	b.set_process(false)
	var hits := [0]
	b.hurt.connect(func(_f: Figure, _n: int, _at: Vector2, _c: Color, _s: String) -> void: hits[0] += 1)
	var bad := 0
	var frames := 0
	var step_us := 0
	var show_us := 0
	var worst := 0
	for round_ in 6:
		for name: String in EXPECT:
			hits[0] = 0
			if not b.perform(name):
				printerr("ПОМИЛКА: дія не почалась: ", name)
				bad += 1
			var n := 0
			while b.busy() and n < 1500:
				var t0 := Time.get_ticks_usec()
				b.step(BEATS[(round_ + n) % 5])
				var t1 := Time.get_ticks_usec()
				b.show_frame()
				var t2 := Time.get_ticks_usec()
				step_us += t1 - t0
				show_us += t2 - t1
				worst = maxi(worst, t2 - t0)
				frames += 1
				n += 1
				if not (b.hero.pose.tip.is_finite() and b.golem.at.is_finite() and b.shade.at.is_finite() and b.camera.position.is_finite()):
					printerr("ПОМИЛКА: нескінченне число: ", name)
					bad += 1
			if n >= 1500 or hits[0] != EXPECT[name]:
				printerr("ПОМИЛКА: %s: кадрів %d, влучань %d замість %d" % [name, n, hits[0], EXPECT[name]])
				bad += 1
	print("48 дій, %d кадрів, розрахунок %.2f мс, показ %.2f мс, найдовший %.1f мс" % [frames, step_us / 1000.0 / frames, show_us / 1000.0 / frames, worst / 1000.0])
	print("Прогін пройдено" if bad == 0 else "Помилок: %d" % bad)
	b.free()
	quit(1 if bad else 0)

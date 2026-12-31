extends Node
## godot --headless --fixed-fps 60 --path godot --audio-driver Dummy res://tests/war.tscn [-- тека для кадрів]
## Шлях гравця пальцем: тераса, локації, бій до перемоги, нагорода, повернення; підземелля із загадкою.

var failed := 0
var shots := ""
var shot := 0


func check(ok: bool, text: String) -> void:
	if not ok:
		failed += 1
		printerr("ПОМИЛКА: ", text)


func wait(seconds: float) -> void:
	await get_tree().create_timer(seconds).timeout


func tap(c: Control) -> void:
	var at := c.get_global_transform_with_canvas() * (c.size / 2)
	for down: bool in [true, false]:
		var e := InputEventScreenTouch.new()
		e.position = get_window().get_final_transform() * at
		e.pressed = down
		Input.parse_input_event(e)
		await wait(.06)


func snap(name_: String) -> void:
	if shots:
		await RenderingServer.frame_post_draw
		get_viewport().get_texture().get_image().save_png("%s/%d_%s.png" % [shots, shot, name_])
		shot += 1


## Видима кнопка за написом.
func button(words: String, from: Node = get_tree().root) -> Button:
	for b: Button in from.find_children("*", "Button", true, false):
		if b.is_visible_in_tree() and (b.text.begins_with(words) or (b is BattleHud.Order and b._words.begins_with(words))):
			return b
	return null


func press(words: String) -> bool:
	var b := button(words)
	check(b != null, "немає кнопки «%s»" % words)
	if b == null:
		return false
	var s := b.get_parent()
	while s and not s is ScrollContainer:
		s = s.get_parent()
	if s:
		(s as ScrollContainer).ensure_control_visible(b)
		await wait(.1)
	await tap(b)
	return true


func hud() -> BattleHud:
	return get_tree().get_first_node_in_group("battle_hud")


## Б'є, доки бій триває, пробуючи навички й захист.
func play() -> void:
	var n := 0
	var idle := 0.0
	while Game.world.w.fight and idle < 25 and n < 60:
		var h := hud()
		var f: Dictionary = Game.world.w.fight
		if Duel.in_chamber(f):
			if not Screens.windows.is_empty():
				return
		elif Duel.hero_turn(f) and not h.battle.busy() and h.battle.fight.wave == f.wave and Screens.windows.is_empty() and not h._orders.attack.disabled:
			idle = 0
			n += 1
			if n % 4 == 2:
				await tap(h._orders.skills)
				await wait(.2)
				var use := button("Застосувати", h._menu)
				if n == 2:
					await snap("навички")
				if use and not use.disabled:
					await tap(use)
				else:
					await tap(h._orders.skills)
					await tap(h._orders.attack)
			elif n == 5:
				await tap(h._orders.defend)
			else:
				await tap(h._orders.attack)
		await wait(.1)
		idle += .1
	check(idle < 25, "бій не завис")


func expect(kind: Variant) -> void:
	for i in 100:
		if Screens.windows and is_instance_of(Screens.windows[-1], kind):
			await wait(.4)
			return
		if Screens.windows and Screens.windows[-1] is RewardWindow:
			await press("Продовжити")
		await wait(.1)


func strong() -> void:
	var h := Duel.hero(Game.world.w.fight)
	h.atk *= 9
	h.hp = h.maxHp


func arrive(kind: Variant) -> void:
	# Сцена вантажиться у справжньому часі, а годинник гри тут прискорений.
	var end := Time.get_ticks_msec() + 25000
	while Time.get_ticks_msec() < end:
		await wait(.1)
		if is_instance_of(get_tree().current_scene, kind) and not Screens._going:
			return
	check(false, "перехід не завершився")


func _ready() -> void:
	var tree := get_tree()
	tree.current_scene = null
	var a := OS.get_cmdline_user_args()
	shots = a[0] if a else ""
	Game.folder = "user://check/"
	DirAccess.make_dir_recursive_absolute("user://check/history")
	await wait(.1)
	Game.fixed_ms = 1798800000000
	check(Game.import_text(FileAccess.get_file_as_string("res://tests/sample_hero.txt")), "зразок читається")
	Game.newborn = false
	Game.world.w.fight = null
	Game.world.w.result = null
	tree.change_scene_to_file("res://home/terrace.tscn")
	await wait(1)
	await close_all()

	# Кнопки тераси.
	for q: Array in [["Квести", QuestsWindow], ["Столиця", Capital], ["Локації", Atlas]]:
		if await press(q[0]):
			await wait(.4)
			check(Screens.windows.size() == 1 and is_instance_of(Screens.windows[0], q[1]), "«%s» відкривається" % q[0])
			await close_all()

	# Тренування з атласу: вікно відкривається знову після бою.
	Screens.open(Atlas.new())
	await wait(.4)
	RegionPlace.fight("training")
	strong()
	await arrive(Battle)
	await wait(.6)
	await snap("бій")
	var foe := hud()._taps.get_child(0) as Control
	await tap(foe)
	await tap(foe)
	await wait(.4)
	check(Screens.windows.size() == 1 and Screens.windows[0] is FoeWindow, "повторний дотик показує ворога")
	await snap("ворог")
	await close_all()
	await play()
	await expect(ResultWindow)
	check(Screens.windows.size() == 1 and Screens.windows[0] is ResultWindow, "підсумок бою")
	await snap("підсумок")
	await press("Повернутися")
	await arrive(Terrace)
	await wait(.5)
	check(Game.world.w.result == null, "підсумок прийнято")
	check(Screens.windows.any(func(w: Control) -> bool: return w is Atlas), "атлас відкрився знову")
	await close_all()

	# Незакінчений бій чекає на терасі.
	RegionPlace.fight("training")
	await arrive(Battle)
	Screens.go("terrace")
	await arrive(Terrace)
	await wait(.3)
	await press("Повернутися до бою")
	await arrive(Battle)
	Screens.back()
	await wait(.4)
	await press("Відступити")
	await wait(1)
	await press("Повернутися")
	await arrive(Terrace)
	check(not Game.world.w.fight and not Game.world.w.result, "відступ завершує бій")
	await close_all()

	# Підземелля.
	var now: int = Game.now_ms()
	Game.world.w.rifts.append(War.rift("r777", "DUNGEON", clampi(Game.life.level, 1, 100), now, now + 9000000, 777))
	Game.world.w.rifts[-1].tries = 3
	RegionPlace.fight("r777", "TIDE")
	check(Game.world.w.fight != null, "підземелля почато")
	if Game.world.w.fight:
		strong()
		await arrive(Battle)
		await play()
		await expect(DepthsRooms)
		check(Screens.windows.size() == 1 and Screens.windows[0] is DepthsRooms, "загадка після першої кімнати")
		await snap("загадка")
		var p := Duel.puzzle(Game.world.w.fight)
		for i: int in p.answer:
			await press(p.options[i])
			await wait(.2)
		check(Game.world.w.fight.depthsV1.seal == "SOLVED", "правильна відповідь знімає печатку")
		await wait(.4)
		await snap("кімнати")
		Game.world.explore({"enter": "FIRE"})
		Screens.windows[-1]._leave()
		strong()
		await wait(1)
		await play()
		await expect(ResultWindow)
		await snap("перемога")
		check(Game.world.w.result and Game.world.w.result.won, "підземелля пройдено")
		await wait(.6)
		await expect(ResultWindow)
		await press("Повернутися")
		await arrive(Terrace)
		await wait(.6)
		await snap("після")
	print("Похід: ", "пройдено" if failed == 0 else "помилок %d" % failed)
	tree.quit(1 if failed else 0)


func close_all() -> void:
	for i in 12:
		if Screens.windows.is_empty():
			return
		Screens.windows[-1].close()
		await wait(.3)

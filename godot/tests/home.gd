extends Node
## godot --headless --path godot --audio-driver Dummy res://tests/home.tscn
## Головний екран пальцем: вікна, гортання сумки, дії з речами, збереження, похід на арену й назад.

var failed := 0


func check(ok: bool, text: String) -> void:
	if not ok:
		failed += 1
		printerr("ПОМИЛКА: ", text)


func wait(n := 8) -> void:
	for i in n:
		await get_tree().process_frame


func touch(at: Vector2, down: bool) -> void:
	var e := InputEventScreenTouch.new()
	e.position = get_window().get_final_transform() * at
	e.pressed = down
	Input.parse_input_event(e)


func tap(at: Vector2) -> void:
	touch(at, true)
	await wait(3)
	touch(at, false)
	await wait()


func center(c: Control) -> Vector2:
	return c.get_global_transform_with_canvas() * (c.size / 2)


func _ready() -> void:
	# Сцени далі змінюються, а перевірка лишається.
	var tree := get_tree()
	tree.current_scene = null
	var root := tree.root
	var game := Game
	var screens := Screens
	await wait()
	DirAccess.make_dir_recursive_absolute("user://check")
	for f in DirAccess.get_files_at("user://check/history"):
		DirAccess.remove_absolute("user://check/history/" + f)
	DirAccess.remove_absolute("user://check/progress.sav")
	game.folder = "user://check/"
	game.start()
	check(game.newborn and game.gear.items.size() == 1 and game.life.level == 1, "новий герой")
	var text := FileAccess.get_file_as_string("res://tests/sample_hero.txt")
	check(not game.import_text(text.replace("i\txp\t", "i\txp\t9")), "змінений файл не приймається")
	check(game.import_text(text), "файл прогресу приймається")
	check(game.fields.xp == ProgressFile.decode(text).xp and game.gear.gold > 0 and game.gear.items.size() > 5, "речі й досвід на місці")
	text = game.export_text()
	game.fields.gear = ""
	game.start()
	check(game.export_text() == text, "збереження читається після перезапуску")
	FileAccess.open("user://check/progress.sav", FileAccess.WRITE).store_string("зіпсовано")
	game.start()
	check(not game.newborn and game.warning != "", "зіпсоване збереження відновлюється з копії")
	game.import_text(text)
	for i in 60:
		game.gear.items.append(Item.make(game.gear.next_id, i % 8, i % 3, 80 + i % 40, i % 50))
		game.gear.next_id += 1
	game.gear.gold = 5000
	game.lock(1, false)

	tree.change_scene_to_file("res://home/terrace.tscn")
	await wait(20)
	var t: Terrace = tree.current_scene
	check(t.get_node("%Windows").get_child_count() == 0, "зайвих вікон немає")
	await tap(center(t.get_node("%Bag")))
	await wait(30)
	check(screens.windows.size() == 1 and screens.windows[0] is BagWindow, "кнопка відкриває інвентар")
	var bag: BagWindow = screens.windows[0]
	var list: ScrollContainer = bag.find_child("BagScroll", true, false)
	var from := center(list)
	touch(from, true)
	for k in 14:
		var d := InputEventScreenDrag.new()
		d.relative = Vector2(0, -12) * root.get_final_transform().get_scale().y
		d.position = root.get_final_transform() * (from - Vector2(0, 12 * (k + 1)))
		Input.parse_input_event(d)
		await wait(1)
	touch(from - Vector2(0, 168), false)
	await wait()
	check(list.scroll_vertical > 60, "сумка гортається пальцем: %d" % list.scroll_vertical)
	check(screens.windows.size() == 1, "гортання не відкриває речі")
	await wait(90)
	list.scroll_vertical = 0
	await wait()
	var tile: GearTile = list.get_child(0).get_child(0) if list.get_child(0) is HFlowContainer else null
	for c in list.get_children():
		if c is HFlowContainer:
			tile = c.get_child(0)
	var i := tile.item
	await tap(center(tile))
	check(screens.windows.size() == 2 and screens.windows[1] is ItemWindow, "дотик відкриває річ")
	var gold: int = game.gear.gold
	check(game.upgrade(i.id) or game.gear.shards == 0, "покращення")
	check(game.equip(i.id) == (game.life.level >= Item.MIN_LEVEL[i.tier]), "одягання за рівнем")
	check(game.gear.gold <= gold, "золото")
	var plain: Item = game.gear.items[-3]
	game.lock(plain.id, true)
	check(not game.sell(plain.id), "захищена річ не продається")
	game.lock(plain.id, false)
	check(game.sell(plain.id) == (plain.tier < 4), "продаж")
	await wait(20)
	screens.back()
	await tree.create_timer(.3).timeout
	check(screens.windows.size() == 1, "«Назад» закриває верхнє вікно")
	for k in 3:
		bag.show_tab(k)
		await wait()
	screens.back()
	await tree.create_timer(.3).timeout
	for w: GameWindow in [ProfileWindow.new(0), ProfileWindow.new(1), ProfileWindow.new(2), ProfileWindow.new(3), SettingsWindow.new(0), SettingsWindow.new(1), SettingsWindow.new(2)]:
		t.open(w)
		await wait()
		w.close()
		await tree.create_timer(.2).timeout
	check(screens.windows.is_empty(), "усі вікна закрито")
	t._set_looking(true)
	await tree.create_timer(.5).timeout
	check(not t.get_node("%Hud").visible, "огляд ховає кнопки")
	await tap(Vector2(650, 300))
	await tree.create_timer(.5).timeout
	check(t.get_node("%Hud").visible, "дотик повертає кнопки")
	screens.go("colosseum")
	await tree.create_timer(1.6).timeout
	check(tree.current_scene is Battle, "похід на арену")
	screens.back()
	await tree.create_timer(1.6).timeout
	check(tree.current_scene is Terrace, "повернення на терасу")
	var last: String = game.export_text()
	game.start()
	check(game.export_text() == last, "усі зміни збережено")
	check(not ProgressFile.decode(last).is_empty(), "файл чинний для старої версії")
	print("Головний екран: ", "пройдено" if failed == 0 else "помилок %d" % failed)
	tree.quit(1 if failed else 0)

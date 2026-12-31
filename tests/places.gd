extends Node
## godot --headless --path . --audio-driver Dummy res://tests/places.tscn
## Майстерня місць мишкою: кожне місце відкривається, табличка й жива деталь пересуваються, правки зберігаються.

var failed := 0
var studio: Control


func check(ok: bool, text: String) -> void:
	if not ok:
		failed += 1
		printerr("ПОМИЛКА: ", text)


func wait(n := 3) -> void:
	for i in n:
		await get_tree().process_frame


var _last := Vector2.ZERO


func mouse(at: Vector2, down: Variant = null) -> void:
	var e: InputEventMouse
	if down == null:
		e = InputEventMouseMotion.new()
		e.button_mask = MOUSE_BUTTON_MASK_LEFT
	else:
		e = InputEventMouseButton.new()
		e.button_index = MOUSE_BUTTON_LEFT
		e.pressed = down
	e.position = get_window().get_final_transform() * at
	e.global_position = e.position
	if e is InputEventMouseMotion:
		e.relative = get_window().get_final_transform().basis_xform(at - _last)
	_last = at
	Input.parse_input_event(e)
	await wait()


func drag(from: Vector2, by: Vector2) -> void:
	await mouse(from, true)
	for i in 6:
		await mouse(from + by * (i + 1) / 6.0)
	await mouse(from + by, false)


func _ready() -> void:
	var start := FileAccess.get_file_as_string(Places.PATH).replace("\r", "")
	check(Places.text() == start, "файл зберігається без зайвих змін")
	for art: String in Places.DATA:
		check(Ui.tex(art) != null, "немає картини " + art)
		for q: Dictionary in Places.live(art):
			check(LivingArt.KINDS.has(q.kind) and q.x > -.1 and q.x < 1.1 and q.y > -.1 and q.y < 1.1, "%s: %s" % [art, q])
	studio = load("res://studio/places_studio.tscn").instantiate()
	studio.path = "user://places_check.json"
	add_child(studio)
	await wait(6)
	for i in studio._all.size():
		studio.show_place(i)
		await wait(2)
		check(studio.place.art_name() != "", "місце %s" % studio._all[i][0])
		var ids: Array = studio.place.placed.map(func(q: Dictionary) -> String: return q.id)
		for id: String in ids:
			check(ids.count(id) == 1, "%s: дві таблички %s" % [studio._all[i][0], id])
	check(Places.text() == start, "перегляд нічого не змінює")

	var canvas: Control = studio._canvas
	studio.show_place(1)
	await wait()
	var spot: Dictionary = studio._spot_of("talk")
	var node := spot.node as Control
	await drag(canvas.position + canvas.seen(node.position + node.size / 2), Vector2(-60, 40))
	var own := Places.spot("plaza_district_0", "talk")
	check(own and own.x < .47 and own.y > .56, "табличка пересунулася: %s" % own)
	studio._own_spot("talk").text = "Привітатися"
	studio.place.redraw()
	await wait()
	check(studio._spot_of("talk").words == "Привітатися", "новий напис видно")

	var n := Places.live("plaza_district_0").size()
	studio.add("portal")
	await wait()
	check(Places.live("plaza_district_0").size() == n + 1, "жива деталь додається")
	await drag(canvas.position + canvas.dot(Places.live("plaza_district_0")[-1]), Vector2(90, -50))
	check(Places.live("plaza_district_0")[-1].x > .55, "жива деталь пересувається")
	studio._zoom(2, Vector2(650, 300))
	await wait()
	var was: float = Places.live("plaza_district_0")[-1].x
	await drag(canvas.position + canvas.dot(Places.live("plaza_district_0")[-1]), Vector2(90, 0))
	check(absf(Places.live("plaza_district_0")[-1].x - was - .037) < .01, "зблизька рух точніший: %.3f" % (Places.live("plaza_district_0")[-1].x - was))
	studio.save()
	var saved: Dictionary = JSON.parse_string(FileAccess.get_file_as_string("user://places_check.json"))
	check(saved.plaza_district_0.spots.talk.text == "Привітатися" and saved.plaza_district_0.live[-1].kind == "portal", "збережено")
	studio.drop()
	check(Places.live("plaza_district_0").size() == n, "деталь прибирається")
	for i in 20:
		studio.undo()
	await wait()
	Places.DATA = JSON.parse_string(Places.text())
	check(Places.text() == start, "скасування повертає все")
	print("Місця: ", "пройдено" if failed == 0 else "помилок %d" % failed)
	get_tree().quit(1 if failed else 0)

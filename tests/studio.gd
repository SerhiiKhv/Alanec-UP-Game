extends Node
## godot --headless --path . --audio-driver Dummy res://tests/studio.tscn
## Майстерня мишкою: тягнути точку, скасувати, пересунути ключ, додати, прибрати, зберегти.

var failed := 0
var studio: Control


func check(ok: bool, text: String) -> void:
	if not ok:
		failed += 1
		printerr("ПОМИЛКА: ", text)


func wait(n := 3) -> void:
	for i in n:
		await get_tree().process_frame


func mouse(at: Vector2, down: Variant = null, twice := false) -> void:
	var e: InputEventMouse
	if down == null:
		e = InputEventMouseMotion.new()
		e.button_mask = MOUSE_BUTTON_MASK_LEFT
	else:
		e = InputEventMouseButton.new()
		e.button_index = MOUSE_BUTTON_LEFT
		e.pressed = down
		e.double_click = twice
	e.position = get_window().get_final_transform() * at
	e.global_position = e.position
	Input.parse_input_event(e)
	await wait()


func drag(from: Vector2, to: Vector2) -> void:
	await mouse(from, true)
	for i in 6:
		await mouse(from.lerp(to, (i + 1) / 6.0))
	await mouse(to, false)


func key(code: Key, ctrl := false) -> void:
	var e := InputEventKey.new()
	e.keycode = code
	e.pressed = true
	e.ctrl_pressed = ctrl
	Input.parse_input_event(e)
	await wait()


func dot(id: String) -> Vector2:
	for h: Dictionary in studio.puppet.handles():
		if h.id == id:
			return studio._over.position + studio._over.seen(h.at)
	check(false, "немає точки " + id)
	return Vector2.ZERO


func _ready() -> void:
	for path: String in [HeroClips.PATH, FoeClips.PATH]:
		check(Motions.text(Motions.read(path)) == FileAccess.get_file_as_string(path).replace("\r", ""), "файл зберігається без зайвих змін: " + path)
	studio = load("res://studio/studio.tscn").instantiate()
	studio.folder = "user://check"
	DirAccess.make_dir_recursive_absolute("user://check")
	add_child(studio)
	await wait(6)
	for role: Array in studio.CAST:
		studio.take(role[0])
		await wait()
		for name_: String in studio.puppet.names():
			studio.pick(name_)
			check(studio.puppet.trouble() == "", "%s %s: %s" % [role[1], name_, studio.puppet.trouble()])
			for u: float in [0.0, .3, .6, 1.0]:
				studio.seek(u * studio.puppet.now().len)
				await wait(1)
			for r: Array in studio.puppet.rows():
				studio.choose(r[0], 0)
				await wait(1)

	studio.take("HERO")
	studio.pick("slash")
	studio.seek(.43)
	await wait()
	var before := Motions.text(HeroClips.DATA)
	var n: int = HeroClips.DATA.slash.A.size()
	var from := dot("fN")
	await drag(from, from + Vector2(26, 34))
	check(HeroClips.DATA.slash.A.size() == n + 1, "точка додає ключ у вибраний час")
	check(dot("fN").distance_to(from) > 15, "рука пішла за мишкою")
	check(HeroClips.DATA.slash.A.any(func(k: Array) -> bool: return k[0] == .43), "ключ стоїть на 0,43 с")
	await key(KEY_Z, true)
	check(Motions.text(HeroClips.DATA) == before, "скасування повертає все")
	await key(KEY_Z, false)
	studio.redo()
	check(HeroClips.DATA.slash.A.size() == n + 1, "повтор")

	var line: Control = studio._line
	var spot: Vector2 = line.position + line.spot("H", 2)
	await drag(spot, spot + Vector2(20, 0))
	check(HeroClips.DATA.slash.H[2][0] > .52, "ключ пересувається в часі: %s" % HeroClips.DATA.slash.H[2][0])
	n = HeroClips.DATA.slash.H.size()
	var empty := line.position + Vector2(line.x_of(1.2), line.spot("H", 0).y)
	await mouse(empty, true, true)
	await mouse(empty, false)
	check(HeroClips.DATA.slash.H.size() == n + 1, "подвійний клік додає ключ")
	await key(KEY_DELETE)
	check(HeroClips.DATA.slash.H.size() == n, "Delete прибирає ключ")

	studio.take("TANK")
	studio.pick("golemHit")
	studio.seek(.88)
	await wait()
	from = dot("armUL")
	var was: float = FoeClips.DATA.golemHit.armUL[3][1]
	await drag(from, from + Vector2(-30, 10))
	check(absf(FoeClips.DATA.golemHit.armUL[3][1] - was) > 3, "плече голема повертається")
	studio.save()
	for path: String in [HeroClips.PATH, FoeClips.PATH]:
		check(FileAccess.get_file_as_string("user://check/%s.json" % path.md5_text()) == Motions.text(HeroClips.DATA if path == HeroClips.PATH else FoeClips.DATA), "збережено: " + path)
	studio.toggle()
	await wait(40)
	check(studio.time > 0 and studio.playing, "показ іде")
	print("Майстерня: ", "пройдено" if failed == 0 else "помилок %d" % failed)
	get_tree().quit(1 if failed else 0)

extends SceneTree
## Кадри головного екрана: xvfb-run godot --path godot --script res://tests/home_shots.gd -- тека година вікно [зразок]
## вікно: none, hints, profile0..3, bag0..2, item, filters, bulk, kits, settings0..2, travel

func _init() -> void:
	await process_frame
	var a := OS.get_cmdline_user_args()
	var game: Node = root.get_node("Game")
	if a.size() > 3:
		game._apply(ProgressFile.decode(FileAccess.get_file_as_string(a[3])))
	game.newborn = false
	var air := Climate.at(1798800000000, 0)
	air.set_hour(a[1].to_float())
	air.sky = Climate.Weather.CLEAR
	air.previous = air.sky
	game.air = air
	var t: Node = load("res://home/terrace.tscn").instantiate()
	root.add_child(t)
	await process_frame
	t.valley.set_process(false)
	t.valley.relight(air)
	for i in 240:
		t.valley.step(1.0 / 60)
	var w: String = a[2]
	var n := w.right(1).to_int()
	if w == "hints":
		t._toggle_hints()
	elif w.begins_with("profile"):
		t.open(load("res://home/profile_window.gd").new(n))
	elif w.begins_with("settings"):
		t.open(load("res://home/settings_window.gd").new(n))
	elif w == "travel":
		t._travel()
	elif w != "none":
		var bag: Node = load("res://home/bag_window.gd").new()
		t.open(bag)
		match w:
			"bag1", "bag2":
				bag.show_tab(n)
			"item":
				bag._open(game.gear.items[3])
			"filters":
				bag._filters()
			"bulk":
				bag._bulk()
			"kits":
				bag._kits()
	for i in 40:
		await process_frame
	await create_timer(.4).timeout
	await RenderingServer.frame_post_draw
	root.get_texture().get_image().save_png("%s/%s_%s.png" % [a[0], w, a[1]])
	quit()

extends SceneTree
## Кадри вікон: xvfb-run godot --path . --script res://tests/window_shots.gd -- тека зразок година вікно...
## вікно: life/quests_window:true або life/quests_window:true@метод:аргумент (метод викликається після відкриття).


func _init() -> void:
	await process_frame
	# Між кадрами малювання вимкнено: без відеокарти воно дуже повільне. Потрібен --fixed-fps 60.
	RenderingServer.render_loop_enabled = false
	var a := OS.get_cmdline_user_args()
	var game: Node = root.get_node("Game")
	var screens: Node = root.get_node("Screens")
	game.folder = "user://check/"
	DirAccess.make_dir_recursive_absolute("user://check/history")
	if a[1] != "-":
		game.import_text(FileAccess.get_file_as_string(a[1]))
	game.newborn = false
	var t: Node = load("res://home/terrace.tscn").instantiate()
	root.add_child(t)
	current_scene = t
	var air := Climate.at(1798800000000, 0)
	air.set_hour(a[2].to_float())
	air.sky = Climate.Weather.CLEAR
	air.previous = air.sky
	game.air = air
	t.valley.relight(air)
	await create_timer(.5).timeout
	while screens.windows.size():
		screens.windows[-1].close()
		await create_timer(.3).timeout
	for i in range(3, a.size()):
		var what := a[i].get_slice("@", 0)
		var w: Node = load("res://%s.gd" % what.get_slice(":", 0)).new.callv(_args(what))
		screens.open(w)
		for k in 6:
			await process_frame
		for call_ in a[i].split("@").slice(1):
			w.callv(call_.get_slice(":", 0), _args(call_))
			for k in 6:
				await process_frame
		await create_timer(.6).timeout
		await _drawn()
		root.get_texture().get_image().save_png("%s/w%d.png" % [a[0], i - 3])
		while screens.windows.size():
			screens.windows[-1].queue_free()
			screens.windows.pop_back()
			await process_frame
	quit()


func _drawn() -> void:
	RenderingServer.render_loop_enabled = true
	for k in 3:
		await RenderingServer.frame_post_draw
	RenderingServer.render_loop_enabled = false


static func _args(text: String) -> Array:
	return Array(text.split(":").slice(1)).map(func(s: String) -> Variant: return str_to_var(s) if str_to_var(s) != null else s)

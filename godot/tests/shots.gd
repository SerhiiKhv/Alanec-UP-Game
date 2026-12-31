extends SceneTree
## Кадри арени без вікна гри: xvfb-run godot --path godot --script res://tests/shots.gd -- дія "0.3,0.62" тека
func _init() -> void:
	await process_frame
	seed(7)
	var a := OS.get_cmdline_user_args()
	var b: Battle = load("res://battle/colosseum.tscn").instantiate()
	root.add_child(b)
	await process_frame
	b.set_process(false)
	for i in 60:
		b.step(1.0 / 60)
	if a[0] != "idle":
		b.perform(a[0])
	var done := 0
	for s: String in a[1].split(","):
		var n := roundi(s.to_float() * 60)
		while done < n:
			b.step(1.0 / 60)
			done += 1
		b.show_frame()
		await process_frame
		await process_frame
		await RenderingServer.frame_post_draw
		root.get_texture().get_image().save_png("%s/%s_%s.png" % [a[2], a[0], s])
	quit()

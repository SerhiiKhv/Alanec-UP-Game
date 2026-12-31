extends SceneTree
## godot --headless --path godot --script res://tests/compile.gd — чи всі скрипти й сцени читаються.


func _init() -> void:
	await process_frame
	var bad := 0
	for path in _all("res://"):
		var r := load(path)
		if r == null or (r is GDScript and not r.can_instantiate() and not r.is_abstract()):
			bad += 1
			printerr("Не читається: ", path)
	print("Скрипти й сцени: помилок %d" % bad)
	quit(1 if bad else 0)


func _all(dir: String) -> PackedStringArray:
	var out := PackedStringArray()
	for f in DirAccess.get_files_at(dir):
		if f.get_extension() in ["gd", "tscn"]:
			out.append(dir.path_join(f))
	for d in DirAccess.get_directories_at(dir):
		if not d.begins_with("."):
			out.append_array(_all(dir.path_join(d)))
	return out

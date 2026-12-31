extends SceneTree
## godot --headless --path . --script res://tests/places.gd
## Сцени місць і арен: відкриваються, гра знаходить усі свої таблички, розповіді читаються, таблички в межах екрана.

const WINDOWS := {"res://town/district.gd": ["tavern", "library", "temple", "bank", "garden", "stable", "coliseum", "dark", "palace"], "res://town/shop.gd": [0, 1, 2, 3, 4], "res://places/trail_place.gd": ["TOWER", "ICE", "FIRE"],
	"res://places/region_place.gd": ["WOOD", "CAVE", "MIRE", "RUINS", "KEEP"], "res://town/capital.gd": [], "res://town/guild_place.gd": [], "res://town/market_place.gd": [], "res://town/house_place.gd": [], "res://places/atlas.gd": [], "res://places/far_lands.gd": []}
## Ці таблички з'являються не завжди.
const RARE := ["omen"]

var bad := 0


func check(ok: bool, words: String) -> void:
	if not ok:
		bad += 1
		printerr("ПОМИЛКА: ", words)


## Зауваження до вигляду: збірку не зупиняє.
func note(ok: bool, words: String) -> void:
	if not ok:
		print("ЗАУВАЖЕННЯ: ", words)


func _init() -> void:
	await process_frame
	var game: Node = root.get_node("Game")
	game.folder = "user://check/"
	DirAccess.make_dir_recursive_absolute("user://check/history")
	game.newborn = false
	var layer := Control.new()
	layer.size = Vector2(1300, 600)
	root.add_child(layer)
	var seen := 0
	for path: String in WINDOWS:
		for args: Array in (WINDOWS[path].map(func(a: Variant) -> Array: return [a]) if WINDOWS[path] else [[]]):
			var w: Variant = load(path).new.callv(args)
			layer.add_child(w)
			await process_frame
			await process_frame
			for s: Variant in w.view.signs():
				var name := "%s %s: %s" % [path.get_file(), args, s.name]
				note(s.visible or String(s.name) in RARE, name + " ні до чого не під'єднано")
				check(s.action.is_valid() or not s.visible, name + " без справи")
				if s.visible:
					var at: Vector2 = w.view.on_screen(s.position + s.size / 2)
					note(Rect2(0, 0, 1300, 600).has_point(at), name + " за краєм екрана")
				seen += 1
			w.queue_free()
			root.get_node("Screens").windows.clear()
	for folder: String in ["res://places/scenes", "res://battle/arenas", "res://places/effects"]:
		for f in DirAccess.get_files_at(folder):
			if f.ends_with(".tscn"):
				var n: Node = load(folder + "/" + f).instantiate()
				root.add_child(n)
				await process_frame
				if n is Arena:
					n.dim(.5, 1)
				n.free()
				seen += 1
	print("Місця: %d перевірок, помилок %d" % [seen, bad])
	quit(1 if bad else 0)

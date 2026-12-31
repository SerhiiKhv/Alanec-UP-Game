extends SceneTree
## Кадри бою: xvfb-run godot --path godot --script res://tests/shots.gd -- збереження бій ролі тека дія=0.3,0.62 ...
## Змінна HP змінює здоров'я ворогів у стільки разів.
## бій: training, coliseum, trial:TOWER або номер розлому@шлях. ролі: BOSS,MAGE або "-". дія: attack, h3, ultimate, enemy:1, idle.

const TICK := 1.0 / 60


func _init() -> void:
	# Класи бою тут без типів: сценарій читається раніше за автозавантаження.
	await process_frame
	seed(7)
	var a := OS.get_cmdline_user_args()
	var game: Node = root.get_node("Game")
	game.folder = "user://check/"
	DirAccess.make_dir_recursive_absolute("user://check/history")
	if a[0] != "-":
		game.import_text(FileAccess.get_file_as_string(a[0]))
	game.newborn = false
	game.world.w.fight = null
	game.world.w.result = null
	var where := a[1].split("@")
	var started: bool = game.world.start(where[0], where[1] if where.size() > 1 else "")
	print("[0] бій почато: ", started)
	var f: Dictionary = game.world.w.fight
	cast(f, a[2])
	var b: Variant = load("res://battle/colosseum.tscn").instantiate()
	root.add_child(b)
	current_scene = b
	await process_frame
	var hud: Variant = b.get_node("HudLayer/Hud")
	b.set_process(false)
	hud.set_process(false)
	hud._wait = 1e9
	for i in 60:
		b.step(TICK)
	for k in range(4, a.size()):
		var what := a[k].get_slice("=", 0)
		var name := what.get_slice(":", 0)
		var to := maxi(1, what.get_slice(":", 1).to_int())
		if name == "enemy":
			game.world.w.fight.current = "e%d" % to if Duel.unit(game.world.w.fight, "e%d" % to) else Duel.foes(game.world.w.fight)[to - 1].id
			b.fight = game.world.w.fight
			var turn: Dictionary = game.world.enemy_turn()
			print("[0] ", turn.get("action", "немає дії"))
			b.show_turn(turn)
			hud._refresh()
		elif name == "menu":
			hud._order(what.get_slice(":", 1))
		elif name != "idle":
			var g: Dictionary = game.world.w.fight
			g.current = "hero"
			Duel.hero(g).mp = Duel.hero(g).maxMp
			g.energy = 100
			g.cd = {}
			if name == "ult":
				for id: String in g.skills.keys():
					if War.skill(id).kind == "ULTIMATE":
						g.skills.erase(id)
				g.skills[what.get_slice(":", 1)] = 5
				name = "ultimate"
				to = 1
			elif War.skill(name):
				g.skills[name] = 5
			b.fight = g
			hud._target = Duel.foes(g)[mini(to, Duel.foes(g).size()) - 1].id
			hud._do(name)
		var done := 0
		for s: String in a[k].get_slice("=", 1).split(","):
			var n := roundi(s.to_float() * 60)
			while done < n:
				b.step(TICK)
				hud._process(TICK)
				done += 1
			b.show_frame()
			hud._plates.queue_redraw()
			await process_frame
			await process_frame
			await RenderingServer.frame_post_draw
			root.get_texture().get_image().save_png("%s/%d_%s.png" % [a[3], k - 4, s])
		var guard := 0
		while b.busy() and guard < 900:
			b.step(TICK)
			hud._process(TICK)
			guard += 1
	quit()


## Ставить потрібних ворогів замість тих, що випали.
static func cast(f: Dictionary, roles: String) -> void:
	if roles == "-":
		return
	var hero := Duel.hero(f)
	var like: Dictionary = Duel.foes(f)[0]
	f.units = [hero]
	f.current = "hero"
	for role in roles.split(","):
		var u: Dictionary = like.duplicate(true)
		u.role = role
		u.id = "e%d" % f.units.size()
		u.maxHp = maxi(1, int(u.maxHp * OS.get_environment("HP").to_float())) if OS.get_environment("HP") else u.maxHp * 4
		u.hp = u.maxHp
		f.units.append(u)
